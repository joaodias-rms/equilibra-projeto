package com.project.equilibra.domain

import java.time.LocalDate

data class CashFlowEntry(
    val id: Long = 0,
    val amountInCents: Long,
    val description: String,
    val date: LocalDate,
    val type: CashFlowType,
    val category: CashFlowCategory,
    val receipt: String,
)

enum class CashFlowType {
    Income,
    Expense,
}

enum class CashFlowCategory(val label: String) {
    Food("Alimentação"),
    Transport("Transporte"),
    Salary("Salário"),
    Leisure("Lazer"),
    Bills("Contas"),
    Investments("Investimentos"),
    Health("Saúde"),
    Education("Educação"),
    Other("Outros"),
}

enum class CashFlowPeriodFilter(val label: String) {
    All("Tudo"),
    Today("Hoje"),
    Week("Semana"),
    Month("Mês"),
    Year("Ano"),
    Custom("Personalizado"),
}

enum class CashFlowSortOption(val label: String) {
    DateNewest("Data mais recente"),
    DateOldest("Data mais antiga"),
    AmountHighest("Maior valor"),
    AmountLowest("Menor valor"),
    Category("Categoria"),
    Type("Tipo"),
}

data class CashFlowFilters(
    val period: CashFlowPeriodFilter = CashFlowPeriodFilter.All,
    val customStartDate: LocalDate? = null,
    val customEndDate: LocalDate? = null,
    val category: CashFlowCategory? = null,
    val type: CashFlowType? = null,
    val minAmountInCents: Long? = null,
    val maxAmountInCents: Long? = null,
    val searchQuery: String = "",
    val sortOption: CashFlowSortOption = CashFlowSortOption.DateNewest,
)

data class CashFlowSummary(
    val totalIncomeInCents: Long,
    val totalExpenseInCents: Long,
) {
    val balanceInCents: Long = totalIncomeInCents - totalExpenseInCents
}

data class CategorySummary(
    val category: CashFlowCategory,
    val totalInCents: Long,
)
