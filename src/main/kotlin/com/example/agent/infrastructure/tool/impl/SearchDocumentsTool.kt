package com.example.agent.infrastructure.tool.impl

import com.example.agent.domain.agent.SideEffectLevel
import com.example.agent.domain.tool.AgentTool
import com.example.agent.domain.tool.ToolExecutionContext
import org.springframework.stereotype.Component

@Component
class SearchDocumentsTool : AgentTool {
    override val name: String = "search_documents"
    override val description: String = "Search internal documents by keyword and return short snippets."
    override val sideEffectLevel: SideEffectLevel = SideEffectLevel.READ
    override val requiresApproval: Boolean = false

    override fun inputSchema(): Map<String, Any> =
        mapOf(
            "type" to "object",
            "properties" to mapOf(
                "query" to mapOf("type" to "string"),
                "limit" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 20)
            ),
            "required" to listOf("query")
        )

    override fun validate(rawInput: Map<String, Any>): Map<String, Any> {
        val query = rawInput["query"] as? String
            ?: throw IllegalArgumentException("query is required")
        val limit = (rawInput["limit"] as? Number)?.toInt() ?: 5

        require(query.isNotBlank()) { "query must not be blank" }
        require(limit in 1..20) { "limit must be between 1 and 20" }

        return mapOf(
            "query" to query,
            "limit" to limit
        )
    }

    override fun execute(input: Map<String, Any>, context: ToolExecutionContext): Map<String, Any> {
        val query = input["query"] as String
        return mapOf(
            "items" to listOf(
                mapOf(
                    "title" to "Incident Response Guide",
                    "snippet" to "Example match for \"$query\" in run ${context.runId}"
                )
            )
        )
    }
}
