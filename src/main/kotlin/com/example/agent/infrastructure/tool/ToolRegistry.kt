package com.example.agent.infrastructure.tool

import com.example.agent.domain.llm.ToolDescriptor
import com.example.agent.domain.tool.AgentTool
import org.springframework.stereotype.Component

@Component
class ToolRegistry(
    tools: List<AgentTool>
) {
    private val toolMap = tools.associateBy { it.name }

    fun get(toolName: String): AgentTool? = toolMap[toolName]

    fun list(): List<ToolDescriptor> =
        toolMap.values.map {
            ToolDescriptor(
                name = it.name,
                description = it.description,
                inputSchema = it.inputSchema()
            )
        }
}
