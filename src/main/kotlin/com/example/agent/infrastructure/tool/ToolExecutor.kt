package com.example.agent.infrastructure.tool

import com.example.agent.application.approval.ApprovalPolicyService
import com.example.agent.domain.agent.StepStatus
import com.example.agent.domain.agent.ToolCall
import com.example.agent.domain.tool.ToolExecutionContext
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class ToolExecutor(
    private val toolRegistry: ToolRegistry,
    private val toolCallPersistenceService: ToolCallPersistenceService,
    private val approvalPolicyService: ApprovalPolicyService
) {
    fun execute(
        toolName: String,
        rawInput: Map<String, Any>,
        context: ToolExecutionContext,
        stepId: String? = null
    ): Map<String, Any> {
        val tool = toolRegistry.get(toolName)
            ?: throw IllegalArgumentException("Tool not found: $toolName")

        val validatedInput = tool.validate(rawInput)
        val approval = approvalPolicyService.decide(tool)
        val toolCall = toolCallPersistenceService.createPendingToolCall(
            ToolCall(
                runId = context.runId,
                stepId = stepId,
                toolName = tool.name,
                toolInput = validatedInput,
                sideEffectLevel = tool.sideEffectLevel,
                requiresApproval = tool.requiresApproval,
                status = StepStatus.PENDING
            ).apply {
                markStarted(approval.approved, approval.reason)
            }
        )

        if (!approval.approved) {
            toolCallPersistenceService.finishToolCallFailure(
                toolCall.id,
                "APPROVAL_REQUIRED",
                approval.reason ?: "Approval required",
                LocalDateTime.now()
            )
            throw IllegalStateException(approval.reason ?: "Approval required")
        }

        val startedAt = LocalDateTime.now()

        return try {
            val result = tool.execute(validatedInput, context)
            toolCallPersistenceService.finishToolCallSuccess(toolCall.id, result, startedAt)
            result
        } catch (exception: Exception) {
            toolCallPersistenceService.finishToolCallFailure(
                toolCall.id,
                "TOOL_EXECUTION_FAILED",
                exception.message ?: "Unknown tool error",
                startedAt
            )
            throw exception
        }
    }
}
