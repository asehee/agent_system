package com.example.agent.infrastructure.persistence.repository

import com.example.agent.domain.agent.AgentRun
import org.springframework.data.jpa.repository.JpaRepository

interface AgentRunJpaRepository : JpaRepository<AgentRun, String>
