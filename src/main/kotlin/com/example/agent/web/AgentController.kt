package com.example.agent.web

import com.example.agent.application.orchestrator.AgentOrchestratorService
import com.example.agent.application.orchestrator.ExecuteAgentCommand
import com.example.agent.domain.result.TaskResult
import com.example.agent.web.dto.ExecuteAgentRequest
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/agents")
class AgentController(
    private val agentOrchestratorService: AgentOrchestratorService
) {
    @PostMapping("/execute")
    fun execute(@Valid @RequestBody request: ExecuteAgentRequest): TaskResult =
        agentOrchestratorService.execute(
            ExecuteAgentCommand(
                taskType = request.taskType,
                input = request.input,
                preferredModel = request.preferredModel
            )
        )
}
