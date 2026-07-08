package com.project.equilibra.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.equilibra.R
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.viewmodel.GoalPriority
import com.project.equilibra.viewmodel.GoalType
import com.project.equilibra.viewmodel.PlanningAlert
import com.project.equilibra.viewmodel.PlanningAlertSeverity

@Composable
fun CashFlowCategory.localizedLabel(): String = when (id) {
    CashFlowCategory.Food.id -> stringResource(R.string.category_food)
    CashFlowCategory.Transport.id -> stringResource(R.string.category_transport)
    CashFlowCategory.Salary.id -> stringResource(R.string.category_salary)
    CashFlowCategory.Leisure.id -> stringResource(R.string.category_leisure)
    CashFlowCategory.Bills.id -> stringResource(R.string.category_bills)
    CashFlowCategory.Investments.id -> stringResource(R.string.category_investments)
    CashFlowCategory.Health.id -> stringResource(R.string.category_health)
    CashFlowCategory.Education.id -> stringResource(R.string.category_education)
    CashFlowCategory.Other.id -> stringResource(R.string.category_other)
    else -> name
}

@Composable
fun CashFlowType.localizedLabel(): String = when (this) {
    CashFlowType.Income -> stringResource(R.string.income)
    CashFlowType.Expense -> stringResource(R.string.expense)
}

@Composable
fun CashFlowPeriodFilter.localizedLabel(): String = when (this) {
    CashFlowPeriodFilter.All -> stringResource(R.string.period_all)
    CashFlowPeriodFilter.Today -> stringResource(R.string.period_today)
    CashFlowPeriodFilter.Week -> stringResource(R.string.period_week)
    CashFlowPeriodFilter.Month -> stringResource(R.string.period_month)
    CashFlowPeriodFilter.Year -> stringResource(R.string.period_year)
    CashFlowPeriodFilter.Custom -> stringResource(R.string.period_custom)
}

@Composable
fun CashFlowSortOption.localizedLabel(): String = when (this) {
    CashFlowSortOption.DateNewest -> stringResource(R.string.sort_date_newest)
    CashFlowSortOption.DateOldest -> stringResource(R.string.sort_date_oldest)
    CashFlowSortOption.AmountHighest -> stringResource(R.string.sort_amount_highest)
    CashFlowSortOption.AmountLowest -> stringResource(R.string.sort_amount_lowest)
    CashFlowSortOption.Category -> stringResource(R.string.sort_category)
    CashFlowSortOption.Type -> stringResource(R.string.sort_type)
}

@Composable
fun GoalType.localizedLabel(): String = when (this) {
    GoalType.Trip -> stringResource(R.string.goal_type_trip)
    GoalType.EmergencyReserve -> stringResource(R.string.goal_type_emergency)
    GoalType.Purchase -> stringResource(R.string.goal_type_purchase)
    GoalType.Other -> stringResource(R.string.goal_type_other)
}

@Composable
fun GoalPriority.localizedLabel(): String = when (this) {
    GoalPriority.Low -> stringResource(R.string.goal_priority_low)
    GoalPriority.Medium -> stringResource(R.string.goal_priority_medium)
    GoalPriority.High -> stringResource(R.string.goal_priority_high)
}

@Composable
fun PlanningAlert.localizedTitle(): String {
    val budgetName = localizedBudgetName(title.substringBefore(" ultrapassou").substringBefore(" perto"))
    return when (severity) {
        PlanningAlertSeverity.Critical -> stringResource(R.string.alert_over_limit, budgetName)
        PlanningAlertSeverity.Warning -> stringResource(R.string.alert_near_limit, budgetName)
        PlanningAlertSeverity.Info -> title
    }
}

@Composable
fun PlanningAlert.localizedMessage(): String {
    val percent = Regex("(\\d+)%").find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()
    return percent?.let { stringResource(R.string.alert_usage_message, it) } ?: message
}

@Composable
private fun localizedBudgetName(rawName: String): String = when (rawName) {
    CashFlowCategory.Food.name -> stringResource(R.string.category_food)
    CashFlowCategory.Transport.name -> stringResource(R.string.category_transport)
    CashFlowCategory.Salary.name -> stringResource(R.string.category_salary)
    CashFlowCategory.Leisure.name -> stringResource(R.string.category_leisure)
    CashFlowCategory.Bills.name -> stringResource(R.string.category_bills)
    CashFlowCategory.Investments.name -> stringResource(R.string.category_investments)
    CashFlowCategory.Health.name -> stringResource(R.string.category_health)
    CashFlowCategory.Education.name -> stringResource(R.string.category_education)
    CashFlowCategory.Other.name -> stringResource(R.string.category_other)
    "Orçamento geral" -> stringResource(R.string.general_budget)
    else -> rawName
}
