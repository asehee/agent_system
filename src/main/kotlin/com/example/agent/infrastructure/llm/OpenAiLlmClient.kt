package com.example.agent.infrastructure.llm

import com.example.agent.domain.llm.LlmClient
import com.example.agent.domain.llm.LlmGenerateCommand
import com.example.agent.domain.llm.LlmResponse
import com.example.agent.domain.llm.LlmToolCall
import com.example.agent.domain.llm.LlmUsage
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant

@Component
class OpenAiLlmClient(
    restClientBuilder: RestClient.Builder,
    private val objectMapper: ObjectMapper,
    @Value("\${agent.llm.stub-mode:true}")
    private val stubMode: Boolean,
    @Value("\${agent.llm.openai.api-key:}")
    private val apiKey: String,
    @Value("\${agent.llm.openai.base-url:https://api.openai.com/v1}")
    private val baseUrl: String
) : LlmClient {
    private val restClient: RestClient = restClientBuilder
        .baseUrl(baseUrl)
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .build()

    override fun generate(command: LlmGenerateCommand): LlmResponse {
        if (stubMode) {
            val lastInput = command.inputItems.lastOrNull()?.let(objectMapper::writeValueAsString) ?: "{}"
            return LlmResponse(
                text = """
                    {
                      "summary": "Stub response for task execution",
                      "actions": ["Review user input", "Replace stub LLM adapter"],
                      "confidence": 0.42,
                      "requiresHumanReview": true
                    }
                """.trimIndent(),
                usage = LlmUsage(
                    inputTokens = lastInput.length / 4,
                    outputTokens = 48,
                    costUsd = BigDecimal.ZERO,
                    latencyMs = 5
                ),
                raw = mapOf("stubMode" to true, "model" to command.model)
            )
        }

        require(apiKey.isNotBlank()) {
            "agent.llm.openai.api-key must be configured when stub mode is disabled."
        }
        return generateWithResponsesApi(command)
    }

    private fun generateWithResponsesApi(command: LlmGenerateCommand): LlmResponse {
        val requestBody = linkedMapOf<String, Any>(
            "model" to command.model,
            "input" to command.inputItems,
            "tool_choice" to command.toolChoice,
            "parallel_tool_calls" to false
        )
        command.instructions?.let { requestBody["instructions"] = it }
        if (command.tools.isNotEmpty()) {
            requestBody["tools"] = command.tools.map {
                mapOf(
                    "type" to "function",
                    "name" to it.name,
                    "description" to it.description,
                    "parameters" to it.inputSchema,
                    "strict" to true
                )
            }
        }

        val startedAt = Instant.now()
        val responseTree = restClient.post()
            .uri("/responses")
            .header(HttpHeaders.AUTHORIZATION, "Bearer $apiKey")
            .body(requestBody)
            .retrieve()
            .body(JsonNode::class.java)
            ?: throw IllegalStateException("OpenAI Responses API returned an empty body")
        val latencyMs = Duration.between(startedAt, Instant.now()).toMillis().toInt()
        val usageNode = responseTree.path("usage")
        val outputNode = responseTree.path("output")
        val topLevelOutputText = responseTree.path("output_text").takeIf { !it.isMissingNode && !it.isNull }?.asText()

        return LlmResponse(
            text = topLevelOutputText ?: extractOutputText(outputNode),
            toolCall = parseToolCall(outputNode),
            usage = LlmUsage(
                inputTokens = usageNode.path("input_tokens").asInt(0),
                outputTokens = usageNode.path("output_tokens").asInt(0),
                costUsd = BigDecimal.ZERO,
                latencyMs = latencyMs
            ),
            raw = objectMapper.convertValue(responseTree, object : TypeReference<Map<String, Any>>() {}),
            outputItems = parseOutputItems(outputNode)
        )
    }

    private fun parseOutputItems(outputNode: JsonNode): List<Map<String, Any>> {
        if (!outputNode.isArray) {
            return emptyList()
        }

        return outputNode.map { objectMapper.convertValue(it, object : TypeReference<Map<String, Any>>() {}) }
    }

    private fun parseToolCall(outputNode: JsonNode): LlmToolCall? {
        if (!outputNode.isArray) {
            return null
        }

        val functionCallNode = outputNode.asSequence().firstOrNull { it.path("type").asText() == "function_call" } ?: return null
        val argumentsText = functionCallNode.path("arguments").asText("{}")
        val arguments = objectMapper.readValue(argumentsText, object : TypeReference<Map<String, Any>>() {})
        return LlmToolCall(
            toolName = functionCallNode.path("name").asText(),
            arguments = arguments,
            callId = functionCallNode.path("call_id").takeIf { !it.isMissingNode && !it.isNull }?.asText()
        )
    }

    private fun extractOutputText(outputNode: JsonNode): String? {
        if (!outputNode.isArray) {
            return null
        }

        val textParts = mutableListOf<String>()
        outputNode.forEach { item ->
            if (item.path("type").asText() == "message") {
                item.path("content").forEach { content ->
                    val contentType = content.path("type").asText()
                    when {
                        contentType == "output_text" && content.hasNonNull("text") -> {
                            textParts.add(content.path("text").asText())
                        }

                        contentType == "text" && content.path("text").hasNonNull("value") -> {
                            textParts.add(content.path("text").path("value").asText())
                        }
                    }
                }
            }
        }

        return textParts.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun JsonNode.asSequence(): Sequence<JsonNode> = iterator().asSequence()
}
