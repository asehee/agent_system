package com.example.agent.domain.agent

import jakarta.persistence.Column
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
    name = "eval_result",
    indexes = [Index(name = "idx_eval_result_run_metric", columnList = "run_id, metric_name")]
)
class EvalResult(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: String = UUID.randomUUID().toString(),

    @Column(name = "run_id", nullable = false)
    var runId: String,

    @Column(name = "metric_name", nullable = false)
    var metricName: String,

    @Column(name = "score", nullable = false, precision = 8, scale = 4)
    var score: BigDecimal,

    @Column(name = "passed")
    var passed: Boolean? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluator_type", nullable = false)
    var evaluatorType: EvalEvaluatorType,

    @Column(name = "rubric_version")
    var rubricVersion: String? = null,

    @Column(name = "notes", columnDefinition = "text")
    var notes: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
)
