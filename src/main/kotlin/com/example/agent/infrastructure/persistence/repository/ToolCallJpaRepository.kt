package com.example.agent.infrastructure.persistence.repository

import com.example.agent.domain.agent.ToolCall
import org.springframework.data.jpa.repository.JpaRepository

interface ToolCallJpaRepository : JpaRepository<ToolCall, String>
