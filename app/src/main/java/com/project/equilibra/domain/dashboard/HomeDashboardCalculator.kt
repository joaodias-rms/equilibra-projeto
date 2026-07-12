package com.project.equilibra.domain.dashboard

import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.calculateExpenseByCategory
import com.project.equilibra.domain.calculateSummary
import com.project.equilibra.viewmodel.HomeDashboardState
import com.project.equilibra.viewmodel.PlanningAlert
import com.project.equilibra.viewmodel.PlanningDashboardState
import java.time.LocalDate

private const val HOME_LIST_LIMIT = 3

fun buildHomeDashboard(
    entries: List<CashFlowEntry>,
    planningAlerts: List<PlanningAlert>,
    today: LocalDate = LocalDate.now(),
): HomeDashboardState {
    val firstDayOfMonth = today.withDayOfMonth(1)
    val monthEntries = entries.filter { entry ->
        !entry.date.isBefore(firstDayOfMonth) && !entry.date.isAfter(today)
    }
    val upcomingPayments = entries
        .filter { it.type == CashFlowType.Expense && !it.date.isBefore(today) }
        .sortedWith(compareBy<CashFlowEntry> { it.date }.thenByDescending { it.id })
        .take(HOME_LIST_LIMIT)
    val latestEntries = entries
        .sortedWith(compareByDescending<CashFlowEntry> { it.date }.thenByDescending { it.id })
        .take(HOME_LIST_LIMIT)

    return HomeDashboardState(
        availableSummary = calculateSummary(entries),
        monthlySummary = calculateSummary(monthEntries),
        upcomingPayments = upcomingPayments,
        topExpenses = calculateExpenseByCategory(monthEntries).take(HOME_LIST_LIMIT),
        latestEntries = latestEntries,
        budgetAlerts = planningAlerts.take(HOME_LIST_LIMIT),
    )
}