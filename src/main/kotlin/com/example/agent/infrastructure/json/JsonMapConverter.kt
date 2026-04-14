package com.example.agent.infrastructure.json

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter

@Converter
class JsonMapConverter : AttributeConverter<Map<String, Any>?, String?> {
    override fun convertToDatabaseColumn(attribute: Map<String, Any>?): String? =
        attribute?.let(JsonSupport::stringify)

    override fun convertToEntityAttribute(dbData: String?): Map<String, Any>? =
        dbData?.let(JsonSupport::readMap)
}
