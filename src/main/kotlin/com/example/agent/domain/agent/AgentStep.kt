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
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
    name = "agent_step",
    indexes = [
        Index(name = "idx_agent_step_run_turn_step", columnList = "run_id, turn_index, step_index"),
        Index(name = "idx_agent_step_run_type_created_at", columnList = "run_id, type, created_at")
    ]
)
class AgentStep(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: String = UUID.randomUUID().toString(),

    @Column(name = "run_id", nullable = false)
    var runId: String,

    @Column(name = "turn_index", nullable = false)
    var turnIndex: Int,

    @Column(name = "step_index", nullable = false)
    var stepIndex: Int,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    var type: AgentStepType,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: StepStatus = StepStatus.PENDING,

    @Column(name = "name")
    var name: String? = null,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "input", columnDefinition = "text")
    var input: Map<String, Any>? = null,

    @Convert(converter = JsonMapConverter::class)
    @Column(name = "output", columnDefinition = "text")
    var output: Map<String, Any>? = null,

    @Column(name = "input_tokens", nullable = false)
    var inputTokens: Int = 0,

    @Column(name = "output_tokens", nullable = false)
    var outputTokens: Int = 0,

    @Column(name = "cost_usd", nullable = false, precision = 12, scale = 6)
    var costUsd: BigDecimal = BigDecimal.ZERO,

    @Column(name = "latency_ms", nullable = false)
    var latencyMs: Int = 0,

    @Column(name = "error_code")
    var errorCode: String? = null,

    @Column(name = "error_message", columnDefinition = "text")
    var errorMessage: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
)
