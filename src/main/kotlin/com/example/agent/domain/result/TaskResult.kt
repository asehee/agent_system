package com.example.agent.domain.result

data class TaskResult(
    val summary: String,
    val actions: List<String> = emptyList(),
    val confidence: Double,
    val requiresHumanReview: Boolean
) {
    init {
        require(confidence in 0.0..1.0) { "confidence must be between 0.0 and 1.0" }
    }
}
