package com.example.agent.infrastructure.persistence.repository

import com.example.agent.domain.agent.EvalResult
import org.springframework.data.jpa.repository.JpaRepository

interface EvalResultJpaRepository : JpaRepository<EvalResult, String>
