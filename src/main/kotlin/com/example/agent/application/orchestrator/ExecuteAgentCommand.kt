package com.example.agent.application.orchestrator

data class ExecuteAgentCommand(
    val taskType: String,
    val input: Map<String, Any>,
    val preferredModel: String? = null
)
