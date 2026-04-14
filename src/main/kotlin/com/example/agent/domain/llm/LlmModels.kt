package com.example.agent.domain.llm

import java.math.BigDecimal

data class LlmUsage(
    val inputTokens: Int,
    val outputTokens: Int,
    val costUsd: BigDecimal,
    val latencyMs: Int
)

data class LlmToolCall(
    val toolName: String,
    val arguments: Map<String, Any>,
    val callId: String? = null
)

data class LlmResponse(
    val text: String? = null,
    val toolCall: LlmToolCall? = null,
    val usage: LlmUsage,
    val raw: Map<String, Any>? = null,
    val outputItems: List<Map<String, Any>> = emptyList()
)

data class ToolDescriptor(
    val name: String,
    val description: String,
    val inputSchema: Map<String, Any>
)

data class LlmGenerateCommand(
    val model: String,
    val instructions: String? = null,
    val inputItems: List<Map<String, Any>>,
    val tools: List<ToolDescriptor> = emptyList(),
    val toolChoice: String = "auto"
)

interface LlmClient {
    fun generate(command: LlmGenerateCommand): LlmResponse
}
