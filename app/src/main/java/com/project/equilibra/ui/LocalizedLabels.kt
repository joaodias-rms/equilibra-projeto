package com.project.equilibra.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.equilibra.R
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowType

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
