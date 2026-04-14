package com.example.agent.application.approval

import com.example.agent.domain.agent.SideEffectLevel
import com.example.agent.domain.tool.AgentTool
import org.springframework.stereotype.Service

data class ApprovalDecision(
    val approved: Boolean,
    val reason: String? = null
)

@Service
class ApprovalPolicyService {
    fun decide(tool: AgentTool): ApprovalDecision {
        if (tool.sideEffectLevel == SideEffectLevel.READ) {
            return ApprovalDecision(approved = true)
        }

        if (tool.requiresApproval) {
            return ApprovalDecision(
                approved = false,
                reason = "Tool ${tool.name} requires human approval."
            )
        }

        return ApprovalDecision(approved = true)
    }
}
