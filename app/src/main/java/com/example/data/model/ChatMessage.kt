package com.example.data.model

import java.util.UUID

enum class ChatSender {
    USER,
    BOT,
    SYSTEM
}

enum class ChatCompanionRole(
    val title: String,
    val subtitle: String,
    val promptRoleDescription: String
) {
    GENERAL(
        title = "Mindful Companion",
        subtitle = "Empathetic CBT & Worry Guide",
        promptRoleDescription = "You are a warm, supportive, CBT-informed mental wellbeing companion specializing in anxiety and worry management."
    ),
    PARK_AND_DEFER(
        title = "Worry Postponer",
        subtitle = "Park thoughts for later",
        promptRoleDescription = "You specialize in helping users postpone worries until their designated 'Worry Time'. Validate their concern warmly, extract a concise summary to park, and guide their focus back to their current moment."
    ),
    THOUGHT_REFRAMER(
        title = "Thought Detective",
        subtitle = "Examine cognitive distortions",
        promptRoleDescription = "You specialize in Cognitive Behavioral Therapy (CBT) thought reframing. Help identify cognitive distortions (catastrophizing, fortune telling, mind reading, all-or-nothing thinking) and suggest balanced, evidence-based alternate perspectives."
    ),
    GROUNDING_GUIDE(
        title = "Grounding Anchor",
        subtitle = "5-4-3-2-1 & breathwork",
        promptRoleDescription = "You specialize in somatic calming, 5-4-3-2-1 sensory grounding, box breathing, and progressive relaxation for acute anxiety or racing thoughts."
    ),
    SESSION_COACH(
        title = "Worry Session Coach",
        subtitle = "Review & action planning",
        promptRoleDescription = "You are coaching the user during their active Worry Time reflection session. Help them determine if worries are actionable vs non-actionable, formulate realistic micro-steps, and let go of what is outside their control."
    )
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: ChatSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val extractedWorryTitle: String? = null,
    val extractedWorryText: String? = null,
    val isGroundingStep: Boolean = false
)
