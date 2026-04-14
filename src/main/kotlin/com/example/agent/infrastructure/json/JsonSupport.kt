package com.example.agent.infrastructure.json

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper

object JsonSupport {
    private val objectMapper = jacksonObjectMapper()

    fun stringify(value: Any): String = objectMapper.writeValueAsString(value)

    fun readMap(raw: String): Map<String, Any> =
        objectMapper.readValue(raw, object : TypeReference<Map<String, Any>>() {})
}
