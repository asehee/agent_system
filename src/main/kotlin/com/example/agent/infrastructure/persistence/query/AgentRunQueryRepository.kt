package com.example.agent.infrastructure.persistence.query

import com.example.agent.domain.agent.AgentRunStatus
import com.example.agent.domain.agent.QAgentRun.agentRun
import com.example.agent.domain.agent.QToolCall.toolCall
import com.example.agent.domain.agent.StepStatus
import com.querydsl.core.types.dsl.CaseBuilder
import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
class AgentRunQueryRepository(
    private val queryFactory: JPAQueryFactory
) {
    fun countRunsByStatusSince(from: LocalDateTime): List<AgentStatusCount> =
        queryFactory
            .select(
                Projections.constructor(
                    AgentStatusCount::class.java,
                    agentRun.status,
                    agentRun.count()
                )
            )
            .from(agentRun)
            .where(agentRun.createdAt.goe(from))
            .groupBy(agentRun.status)
            .fetch()

    fun averageLatencyOfSucceededRuns(taskType: String): Double? =
        queryFactory
            .select(agentRun.totalLatencyMs.avg())
            .from(agentRun)
            .where(
                agentRun.taskType.eq(taskType),
                agentRun.status.eq(AgentRunStatus.SUCCEEDED)
            )
            .fetchOne()

    fun sumCostByTaskTypeSince(from: LocalDateTime): List<TaskCostSummary> =
        queryFactory
            .select(
                Projections.constructor(
                    TaskCostSummary::class.java,
                    agentRun.taskType,
                    agentRun.totalCostUsd.sum()
                )
            )
            .from(agentRun)
            .where(agentRun.createdAt.goe(from))
            .groupBy(agentRun.taskType)
            .fetch()

    fun toolFailureRatesSince(from: LocalDateTime): List<ToolFailureRate> =
        queryFactory
            .select(
                Projections.constructor(
                    ToolFailureRate::class.java,
                    toolCall.toolName,
                    toolCall.count(),
                    CaseBuilder()
                        .`when`(toolCall.status.eq(StepStatus.FAILED))
                        .then(1L)
                        .otherwise(0L)
                        .sum()
                )
            )
            .from(toolCall)
            .where(toolCall.createdAt.goe(from))
            .groupBy(toolCall.toolName)
            .fetch()
}
