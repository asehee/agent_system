package com.example.agent.domain.agent

enum class AgentStepType {
    MODEL_CALL,
    MODEL_RESPONSE,
    TOOL_CALL,
    TOOL_RESULT,
    SYSTEM_DECISION,
    RETRY,
    FINAL_OUTPUT,
    ERROR
}
