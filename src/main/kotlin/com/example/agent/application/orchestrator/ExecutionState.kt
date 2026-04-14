package com.example.agent.application.orchestrator

import com.example.agent.domain.result.TaskResult

data class ExecutionState(
    val runId: String,
    val taskType: String,
    var turnIndex: Int = 0,
    var stepIndex: Int = 0,
    var done: Boolean = false,
    var finalOutput: TaskResult? = null,
    val conversationItems: MutableList<Map<String, Any>> = mutableListOf()
)
