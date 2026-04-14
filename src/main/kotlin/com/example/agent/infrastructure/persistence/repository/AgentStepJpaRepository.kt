package com.example.agent.infrastructure.persistence.repository

import com.example.agent.domain.agent.AgentStep
import org.springframework.data.jpa.repository.JpaRepository

interface AgentStepJpaRepository : JpaRepository<AgentStep, String>
