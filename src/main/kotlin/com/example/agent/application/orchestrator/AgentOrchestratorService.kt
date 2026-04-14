package com.example.agent.application.orchestrator

import com.example.agent.application.eval.EvalService
import com.example.agent.domain.agent.AgentStepType
import com.example.agent.domain.agent.StepStatus
import com.example.agent.domain.llm.LlmClient
import com.example.agent.domain.llm.LlmGenerateCommand
import com.example.agent.domain.result.TaskResult
import com.example.agent.domain.tool.ToolExecutionContext
import com.example.agent.infrastructure.tool.ToolExecutor
import com.example.agent.infrastructure.tool.ToolRegistry
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service

@Service
class AgentOrchestratorService(
    private val runPersistenceService: AgentRunPersistenceService,
    private val toolRegistry: ToolRegistry,
    private val toolExecutor: ToolExecutor,
    private val llmClient: LlmClient,
    private val evalService: EvalService,
    private val objectMapper: ObjectMapper
) {
    companion object {
        private const val MAX_TURNS = 12
        private const val DEFAULT_MODEL = "gpt-5.4-thinking"
    }

    fun execute(command: ExecuteAgentCommand): TaskResult {
        val selectedModel = command.preferredModel ?: DEFAULT_MODEL
        val run = runPersistenceService.createRun(
            taskType = command.taskType,
            input = command.input,
            modelName = selectedModel,
            maxTurns = MAX_TURNS
        )
        runPersistenceService.markRunRunning(run.id)

        val state = ExecutionState(
            runId = run.id,
            taskType = command.taskType,
            conversationItems = mutableListOf(
                mapOf(
                    "role" to "user",
                    "content" to listOf(
                        mapOf(
                            "type" to "input_text",
                            "text" to objectMapper.writeValueAsString(command.input)
                        )
                    )
                )
            )
        )

        try {
            while (!state.done && state.turnIndex < MAX_TURNS) {
                runPersistenceService.recordRunUsage(run.id, currentTurn = state.turnIndex)

                runPersistenceService.saveStep(
                    runId = run.id,
                    turnIndex = state.turnIndex,
                    stepIndex = nextStepIndex(state),
                    type = AgentStepType.MODEL_CALL,
                    name = "llm.generate",
                    input = mapOf(
                        "instructions" to buildSystemPrompt(command.taskType),
                        "inputItems" to state.conversationItems,
                        "tools" to toolRegistry.list().map {
                            mapOf(
                                "name" to it.name,
                                "description" to it.description,
                                "inputSchema" to it.inputSchema
                            )
                        }
                    )
                )

                val llmResponse = llmClient.generate(
                    LlmGenerateCommand(
                        model = selectedModel,
                        instructions = buildSystemPrompt(command.taskType),
                        inputItems = state.conversationItems.toList(),
                        tools = toolRegistry.list(),
                        toolChoice = "auto"
                    )
                )

                runPersistenceService.saveStep(
                    runId = run.id,
                    turnIndex = state.turnIndex,
                    stepIndex = nextStepIndex(state),
                    type = AgentStepType.MODEL_RESPONSE,
                    output = buildModelResponsePayload(
                        llmResponse.text,
                        llmResponse.toolCall?.toolName,
                        llmResponse.toolCall?.arguments,
                        llmResponse.toolCall?.callId
                    ),
                    inputTokens = llmResponse.usage.inputTokens,
                    outputTokens = llmResponse.usage.outputTokens,
                    costUsd = llmResponse.usage.costUsd,
                    latencyMs = llmResponse.usage.latencyMs
                )

                runPersistenceService.recordRunUsage(
                    run.id,
                    inputTokens = llmResponse.usage.inputTokens,
                    outputTokens = llmResponse.usage.outputTokens,
                    costUsd = llmResponse.usage.costUsd,
                    latencyMs = llmResponse.usage.latencyMs,
                    currentTurn = state.turnIndex
                )

                val toolCall = llmResponse.toolCall
                if (toolCall != null) {
                    runPersistenceService.saveStep(
                        runId = run.id,
                        turnIndex = state.turnIndex,
                        stepIndex = nextStepIndex(state),
                        type = AgentStepType.TOOL_CALL,
                        name = toolCall.toolName,
                        input = toolCall.arguments
                    )

                    val toolResult = toolExecutor.execute(
                        toolName = toolCall.toolName,
                        rawInput = toolCall.arguments,
                        context = ToolExecutionContext(
                            runId = run.id,
                            turnIndex = state.turnIndex
                        )
                    )

                    runPersistenceService.saveStep(
                        runId = run.id,
                        turnIndex = state.turnIndex,
                        stepIndex = nextStepIndex(state),
                        type = AgentStepType.TOOL_RESULT,
                        name = toolCall.toolName,
                        output = toolResult
                    )

                    state.conversationItems.addAll(llmResponse.outputItems)
                    state.conversationItems.add(
                        mapOf(
                            "type" to "function_call_output",
                            "call_id" to requireNotNull(toolCall.callId) {
                                "LLM tool call is missing call_id"
                            },
                            "output" to objectMapper.writeValueAsString(toolResult)
                        )
                    )
                    state.turnIndex += 1
                    continue
                }

                val finalOutput = tryParseFinalOutput(llmResponse.text)
                val finalOutputMap = objectMapper.convertValue(finalOutput, object : TypeReference<Map<String, Any>>() {})
                state.conversationItems.addAll(llmResponse.outputItems)

                runPersistenceService.saveStep(
                    runId = run.id,
                    turnIndex = state.turnIndex,
                    stepIndex = nextStepIndex(state),
                    type = AgentStepType.FINAL_OUTPUT,
                    output = finalOutputMap
                )
                runPersistenceService.markRunSucceeded(run.id, finalOutputMap)
                evalService.evaluate(run.id, finalOutput)

                state.done = true
                state.finalOutput = finalOutput
                return finalOutput
            }

            throw IllegalStateException("Agent exceeded max turns")
        } catch (exception: Exception) {
            runPersistenceService.saveStep(
                runId = run.id,
                turnIndex = state.turnIndex,
                stepIndex = nextStepIndex(state),
                type = AgentStepType.ERROR,
                status = StepStatus.FAILED,
                errorCode = "AGENT_EXECUTION_FAILED",
                errorMessage = exception.message ?: "Unknown error"
            )
            runPersistenceService.markRunFailed(run.id, "AGENT_EXECUTION_FAILED", exception.message ?: "Unknown error")
            throw exception
        }
    }

    private fun nextStepIndex(state: ExecutionState): Int {
        val current = state.stepIndex
        state.stepIndex += 1
        return current
    }

    private fun buildSystemPrompt(taskType: String): String =
        """
        You are an agent for task type: $taskType.
        Use tools only when they match their intended purpose.
        Return final answer as JSON with shape:
        {"summary": string, "actions": string[], "confidence": number, "requiresHumanReview": boolean}
        Do not return plain prose outside JSON.
        """.trimIndent()

    private fun tryParseFinalOutput(text: String?): TaskResult {
        require(!text.isNullOrBlank()) { "LLM returned no final text" }
        return objectMapper.readValue(text, TaskResult::class.java)
    }

    private fun buildModelResponsePayload(
        text: String?,
        toolName: String?,
        arguments: Map<String, Any>?,
        callId: String?
    ): Map<String, Any> =
        buildMap {
            text?.let { put("text", it) }
            if (toolName != null && arguments != null) {
                put(
                    "toolCall",
                    mapOf(
                        "toolName" to toolName,
                        "arguments" to arguments,
                        "callId" to callId
                    )
                )
            }
        }
}
