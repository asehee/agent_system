package com.example.agent.domain.agent

import com.example.agent.infrastructure.json.JsonMapConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
    name = "tool_call",
    indexes = [
        Index(name = "idx_tool_call_run_created_at", columnList = "run_id, created_at"),
        Index(name = "idx_tool_call_tool_name_created_at", columnList = "tool_name, created_at")
    ]
)
class ToolCall(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: String = UUID.randomUUID().toString(),

    @Column(name = "run_id", nullable = false)
    var runId: String,

    @Column(name = "step_id")
    var stepId: String? = null,

    @Column(name = "tool_name", nullable = false)
    var toolName: String,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "tool_input", nullable = false, columnDefinition = "text")
    var toolInput: Map<String, Any>,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "tool_output", columnDefinition = "text")
    var toolOutput: Map<String, Any>? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "side_effect_level", nullable = false)
    var sideEffectLevel: SideEffectLevel = SideEffectLevel.READ,

    @Column(name = "requires_approval", nullable = false)
    var requiresApproval: Boolean = false,

    @Column(name = "approved")
    var approved: Boolean? = null,

    @Column(name = "approval_reason")
    var approvalReason: String? = null,

    @Column(name = "started_at")
    var startedAt: LocalDateTime? = null,

    @Column(name = "ended_at")
    var endedAt: LocalDateTime? = null,

    @Column(name = "latency_ms", nullable = false)
    var latencyMs: Int = 0,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: StepStatus = StepStatus.PENDING,

    @Column(name = "error_code")
    var errorCode: String? = null,

    @Column(name = "error_message", columnDefinition = "text")
    var errorMessage: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
) {
    fun markStarted(approved: Boolean?, approvalReason: String?, now: LocalDateTime = LocalDateTime.now()) {
        startedAt = now
        this.approved = approved
        this.approvalReason = approvalReason
    }

    fun markSucceeded(output: Map<String, Any>, startedAt: LocalDateTime) {
        toolOutput = output
        status = StepStatus.SUCCEEDED
        val finishedAt = LocalDateTime.now()
        endedAt = finishedAt
        latencyMs = Duration.between(startedAt, finishedAt).toMillis().toInt()
    }

    fun markFailed(code: String?, message: String, startedAt: LocalDateTime) {
        status = StepStatus.FAILED
        errorCode = code
        errorMessage = message
        val finishedAt = LocalDateTime.now()
        endedAt = finishedAt
        latencyMs = Duration.between(startedAt, finishedAt).toMillis().toInt()
    }
}
