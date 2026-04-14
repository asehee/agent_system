package com.example.agent.application.orchestrator

import com.example.agent.domain.agent.AgentRun
import com.example.agent.domain.agent.AgentRunStatus
import com.example.agent.domain.agent.AgentStep
import com.example.agent.domain.agent.AgentStepType
import com.example.agent.domain.agent.StepStatus
import com.example.agent.infrastructure.persistence.repository.AgentRunJpaRepository
import com.example.agent.infrastructure.persistence.repository.AgentStepJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class AgentRunPersistenceService(
    private val agentRunRepository: AgentRunJpaRepository,
    private val agentStepRepository: AgentStepJpaRepository
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun createRun(taskType: String, input: Map<String, Any>, modelName: String, maxTurns: Int): AgentRun =
        agentRunRepository.save(
            AgentRun(
                taskType = taskType,
                userInput = input,
                modelProvider = "openai",
                modelName = modelName,
                maxTurns = maxTurns
            )
        )

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun markRunRunning(runId: String) {
        val run = getRun(runId)
        run.markRunning()
        agentRunRepository.save(run)
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun recordRunUsage(
        runId: String,
        inputTokens: Int = 0,
        outputTokens: Int = 0,
        costUsd: BigDecimal = BigDecimal.ZERO,
        latencyMs: Int = 0,
        currentTurn: Int? = null
    ) {
        val run = getRun(runId)
        run.accumulateUsage(inputTokens, outputTokens, costUsd, latencyMs, currentTurn)
        agentRunRepository.save(run)
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun markRunSucceeded(runId: String, finalOutput: Map<String, Any>) {
        val run = getRun(runId)
        run.markSucceeded(finalOutput)
        agentRunRepository.save(run)
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun markRunFailed(runId: String, code: String?, message: String) {
        val run = getRun(runId)
        if (run.status != AgentRunStatus.SUCCEEDED) {
            run.markFailed(code, message)
            agentRunRepository.save(run)
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun saveStep(
        runId: String,
        turnIndex: Int,
        stepIndex: Int,
        type: AgentStepType,
        name: String? = null,
        input: Map<String, Any>? = null,
        output: Map<String, Any>? = null,
        status: StepStatus = StepStatus.SUCCEEDED,
        inputTokens: Int = 0,
        outputTokens: Int = 0,
        costUsd: BigDecimal = BigDecimal.ZERO,
        latencyMs: Int = 0,
        errorCode: String? = null,
        errorMessage: String? = null
    ): AgentStep =
        agentStepRepository.save(
            AgentStep(
                runId = runId,
                turnIndex = turnIndex,
                stepIndex = stepIndex,
                type = type,
                status = status,
                name = name,
                input = input,
                output = output,
                inputTokens = inputTokens,
                outputTokens = outputTokens,
                costUsd = costUsd,
                latencyMs = latencyMs,
                errorCode = errorCode,
                errorMessage = errorMessage,
                createdAt = LocalDateTime.now()
            )
        )

    @Transactional(readOnly = true)
    fun getRun(runId: String): AgentRun =
        agentRunRepository.findById(runId).orElseThrow {
            IllegalArgumentException("Agent run not found: $runId")
        }
}
