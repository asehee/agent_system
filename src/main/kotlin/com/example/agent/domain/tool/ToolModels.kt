package com.example.agent.domain.tool

import com.example.agent.domain.agent.SideEffectLevel

data class ToolExecutionContext(
    val runId: String,
    val userId: String? = null,
    val turnIndex: Int
)

interface AgentTool {
    val name: String
    val description: String
    val sideEffectLevel: SideEffectLevel
    val requiresApproval: Boolean

    fun inputSchema(): Map<String, Any>

    fun validate(rawInput: Map<String, Any>): Map<String, Any>

    fun execute(input: Map<String, Any>, context: ToolExecutionContext): Map<String, Any>
}
