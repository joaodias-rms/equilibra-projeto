package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowSummary
import com.project.equilibra.domain.CategorySummary

data class HomeDashboardState(
    val availableSummary: CashFlowSummary = CashFlowSummary(0, 0),
    val monthlySummary: CashFlowSummary = CashFlowSummary(0, 0),
    val upcomingPayments: List<CashFlowEntry> = emptyList(),
    val topExpenses: List<CategorySummary> = emptyList(),
    val latestEntries: List<CashFlowEntry> = emptyList(),
    val budgetAlerts: List<PlanningAlert> = emptyList(),
)
