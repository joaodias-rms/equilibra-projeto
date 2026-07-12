package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowEntry

data class PlanningDashboardState(
    val goals: List<FinancialGoalState> = emptyList(),
    val mainGoal: FinancialGoalState? = null,
    val suggestedGoal: FinancialGoalState? = null,
    val emergencyReserve: FinancialGoalState = FinancialGoalState(
        title = "Reserva de emergência",
        targetInCents = 0,
        currentInCents = 0,
    ),
    val expectedBalanceInCents: Long = 0,
    val generalBudget: BudgetStatus = BudgetStatus(
        title = "Orçamento geral",
        limitInCents = 0,
        spentInCents = 0,
    ),
    val categoryBudgets: List<BudgetStatus> = emptyList(),
    val alerts: List<PlanningAlert> = emptyList(),
    val upcomingEntries: List<CashFlowEntry> = emptyList(),
    val projection: List<BalanceProjectionPoint> = emptyList(),
)
