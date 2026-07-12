package com.project.equilibra.viewmodel

data class FinancialGoalState(
    val title: String,
    val targetInCents: Long,
    val currentInCents: Long,
    val description: String = "",
    val type: GoalType = GoalType.Other,
    val deadline: String = "",
    val reminder: String = "",
    val priority: GoalPriority = GoalPriority.Medium,
    val iconColor: String = "",
) {
    val progress: Float = if (targetInCents <= 0L) {
        0f
    } else {
        (currentInCents.toFloat() / targetInCents).coerceIn(0f, 1f)
    }
}

enum class GoalType {
    Trip,
    EmergencyReserve,
    Purchase,
    Other,
}

enum class GoalPriority {
    Low,
    Medium,
    High,
}

data class GoalFormState(
    val type: GoalType = GoalType.Trip,
    val name: String = "",
    val targetAmount: String = "",
    val savedAmount: String = "",
    val deadline: String = "",
    val noDeadline: Boolean = false,
    val reminder: String = "",
    val priority: GoalPriority = GoalPriority.Medium,
    val observation: String = "",
    val iconColor: String = "",
    val suggestedMonthlyInCents: Long? = null,
    val remainingInCents: Long = 0,
    val errorMessage: String? = null,
)
