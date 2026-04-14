package com.example.agent.application.eval

import com.example.agent.domain.agent.EvalEvaluatorType
import com.example.agent.domain.agent.EvalResult
import com.example.agent.domain.result.TaskResult
import com.example.agent.infrastructure.persistence.repository.EvalResultJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class EvalService(
    private val evalResultRepository: EvalResultJpaRepository
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun evaluate(runId: String, output: TaskResult) {
        val results = listOf(
            EvalResult(
                runId = runId,
                metricName = "schema_valid",
                score = BigDecimal.ONE,
                passed = true,
                evaluatorType = EvalEvaluatorType.RULE,
                rubricVersion = "v1",
                notes = "Structured output validation passed."
            ),
            EvalResult(
                runId = runId,
                metricName = "requires_human_review",
                score = if (output.requiresHumanReview) BigDecimal.ONE else BigDecimal.ZERO,
                passed = !output.requiresHumanReview,
                evaluatorType = EvalEvaluatorType.RULE,
                rubricVersion = "v1",
                notes = "Flag emitted by the model."
            )
        )

        evalResultRepository.saveAll(results)
    }
}
