package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowType

data class StatementFilterState(
    val period: CashFlowPeriodFilter = CashFlowPeriodFilter.Month,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val category: CashFlowCategory? = null,
    val type: CashFlowType? = null,
    val minAmount: String = "",
    val maxAmount: String = "",
    val searchQuery: String = "",
    val sortOption: CashFlowSortOption = CashFlowSortOption.DateNewest,
    val errorMessage: String? = null,
)
