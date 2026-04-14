package com.example.agent.web.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty

data class ExecuteAgentRequest(
    @field:NotBlank
    val taskType: String,

    @field:NotEmpty
    val input: Map<String, Any>,

    val preferredModel: String? = null
)
