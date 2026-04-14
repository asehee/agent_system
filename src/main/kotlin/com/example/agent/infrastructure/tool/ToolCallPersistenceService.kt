package com.example.agent.infrastructure.tool

import com.example.agent.domain.agent.ToolCall
import com.example.agent.infrastructure.persistence.repository.ToolCallJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ToolCallPersistenceService(
    private val toolCallRepository: ToolCallJpaRepository
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun createPendingToolCall(toolCall: ToolCall): ToolCall =
        toolCallRepository.save(toolCall)

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun finishToolCallSuccess(toolCallId: String, output: Map<String, Any>, startedAt: LocalDateTime) {
        val toolCall = getToolCall(toolCallId)
        toolCall.markSucceeded(output, startedAt)
        toolCallRepository.save(toolCall)
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun finishToolCallFailure(toolCallId: String, code: String?, message: String, startedAt: LocalDateTime) {
        val toolCall = getToolCall(toolCallId)
        toolCall.markFailed(code, message, startedAt)
        toolCallRepository.save(toolCall)
    }

    @Transactional(readOnly = true)
    fun getToolCall(toolCallId: String): ToolCall =
        toolCallRepository.findById(toolCallId).orElseThrow {
            IllegalArgumentException("Tool call not found: $toolCallId")
        }
}
