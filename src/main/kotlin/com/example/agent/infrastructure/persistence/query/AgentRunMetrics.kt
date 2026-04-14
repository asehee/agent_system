package com.example.agent.infrastructure.persistence.query

import com.example.agent.domain.agent.AgentRunStatus
import java.math.BigDecimal

data class AgentStatusCount(
    val status: AgentRunStatus,
    val count: Long
)

data class ToolFailureRate(
    val toolName: String,
    val totalCount: Long,
    val failedCount: Long
) {
    val failureRate: Double
        get() = if (totalCount == 0L) 0.0 else failedCount.toDouble() / totalCount.toDouble()
}

data class TaskCostSummary(
    val taskType: String,
    val totalCostUsd: BigDecimal
)
