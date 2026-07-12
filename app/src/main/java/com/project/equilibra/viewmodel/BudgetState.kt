package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowCategory

private const val BUDGET_NEAR_LIMIT_THRESHOLD = 0.8f

data class BudgetStatus(
    val title: String,
    val limitInCents: Long,
    val spentInCents: Long,
    val category: CashFlowCategory? = null,
) {
    val usage: Float = if (limitInCents <= 0L) {
        0f
    } else {
        (spentInCents.toFloat() / limitInCents).coerceAtLeast(0f)
    }

    val isNearLimit: Boolean = usage >= BUDGET_NEAR_LIMIT_THRESHOLD && usage < 1f
    val isOverLimit: Boolean = usage >= 1f
}

data class PlanningAlert(
    val title: String,
    val message: String,
    val severity: PlanningAlertSeverity,
)

enum class PlanningAlertSeverity {
    Info,
    Warning,
    Critical,
}

data class BalanceProjectionPoint(
    val label: String,
    val balanceInCents: Long,
)
