package com.example.agent.domain.agent

import com.example.agent.infrastructure.json.JsonMapConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
    name = "agent_run",
    indexes = [
        Index(name = "idx_agent_run_status_created_at", columnList = "status, created_at"),
        Index(name = "idx_agent_run_task_type_created_at", columnList = "task_type, created_at")
    ]
)
class AgentRun(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: String = UUID.randomUUID().toString(),

    @Column(name = "task_type", nullable = false)
    var taskType: String,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "user_input", nullable = false, columnDefinition = "text")
    var userInput: Map<String, Any> = emptyMap(),

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: AgentRunStatus = AgentRunStatus.PENDING,

    @Column(name = "model_provider")
    var modelProvider: String? = null,

    @Column(name = "model_name")
    var modelName: String? = null,

    @Column(name = "started_at")
    var startedAt: LocalDateTime? = null,

    @Column(name = "ended_at")
    var endedAt: LocalDateTime? = null,

    @Column(name = "total_input_tokens", nullable = false)
    var totalInputTokens: Int = 0,

    @Column(name = "total_output_tokens", nullable = false)
    var totalOutputTokens: Int = 0,

    @Column(name = "total_cost_usd", nullable = false, precision = 12, scale = 6)
    var totalCostUsd: BigDecimal = BigDecimal.ZERO,

    @Column(name = "total_latency_ms", nullable = false)
    var totalLatencyMs: Int = 0,

    @Column(name = "max_turns", nullable = false)
    var maxTurns: Int = 12,

    @Column(name = "current_turn", nullable = false)
    var currentTurn: Int = 0,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "final_output", columnDefinition = "text")
    var finalOutput: Map<String, Any>? = null,

    @Column(name = "error_code")
    var errorCode: String? = null,

    @Column(name = "error_message", columnDefinition = "text")
    var errorMessage: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
) {
    @PreUpdate
    fun preUpdate() {
        updatedAt = LocalDateTime.now()
    }

    fun markRunning(now: LocalDateTime = LocalDateTime.now()) {
        status = AgentRunStatus.RUNNING
        startedAt = now
    }

    fun markSucceeded(finalOutput: Map<String, Any>, now: LocalDateTime = LocalDateTime.now()) {
        status = AgentRunStatus.SUCCEEDED
        endedAt = now
        this.finalOutput = finalOutput
    }

    fun markFailed(code: String?, message: String, now: LocalDateTime = LocalDateTime.now()) {
        status = AgentRunStatus.FAILED
        endedAt = now
        errorCode = code
        errorMessage = message
    }

    fun accumulateUsage(
        inputTokens: Int = 0,
        outputTokens: Int = 0,
        costUsd: BigDecimal = BigDecimal.ZERO,
        latencyMs: Int = 0,
        currentTurn: Int? = null
    ) {
        totalInputTokens += inputTokens
        totalOutputTokens += outputTokens
        totalCostUsd = totalCostUsd.add(costUsd)
        totalLatencyMs += latencyMs
        currentTurn?.let { this.currentTurn = it }
    }
}
