package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowSummary
import com.project.equilibra.domain.CategorySummary

data class CashFlowUiState(
    val form: EntryFormState = EntryFormState(),
    val goalForm: GoalFormState = GoalFormState(),
    val planningBudgetForm: PlanningBudgetFormState = PlanningBudgetFormState(),
    val createdGoals: List<FinancialGoalState> = emptyList(),
    val filters: StatementFilterState = StatementFilterState(),
    val entries: List<CashFlowEntry> = emptyList(),
    val categories: List<CashFlowCategory> = CashFlowCategory.defaultCategories,
    val filteredEntries: List<CashFlowEntry> = emptyList(),
    val summary: CashFlowSummary = CashFlowSummary(0, 0),
    val filteredSummary: CashFlowSummary = CashFlowSummary(0, 0),
    val categorySummaries: List<CategorySummary> = emptyList(),
    val home: HomeDashboardState = HomeDashboardState(),
    val planning: PlanningDashboardState = PlanningDashboardState(),
    val isLoading: Boolean = false,
)
