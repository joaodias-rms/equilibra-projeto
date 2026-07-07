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
    val recurrence: CashFlowRecurrence = CashFlowRecurrence.None,
)

enum class CashFlowType {
    Income,
    Expense,
}

enum class CashFlowRecurrenceFrequency {
    Monthly,
}

sealed interface CashFlowRecurrence {
    data object None : CashFlowRecurrence

    data class Scheduled(
        val groupId: String,
        val frequency: CashFlowRecurrenceFrequency,
        val occurrenceIndex: Int,
        val endDate: LocalDate?,
    ) : CashFlowRecurrence
}

data class CashFlowCategory(
    val id: Long,
    val name: String,
    val isDefault: Boolean = false,
) {
    val label: String = name

    companion object {
        val Food = CashFlowCategory(1, "Alimentação", isDefault = true)
        val Transport = CashFlowCategory(2, "Transporte", isDefault = true)
        val Salary = CashFlowCategory(3, "Salário", isDefault = true)
        val Leisure = CashFlowCategory(4, "Lazer", isDefault = true)
        val Bills = CashFlowCategory(5, "Contas", isDefault = true)
        val Investments = CashFlowCategory(6, "Investimentos", isDefault = true)
        val Health = CashFlowCategory(7, "Saúde", isDefault = true)
        val Education = CashFlowCategory(8, "Educação", isDefault = true)
        val Other = CashFlowCategory(9, "Outros", isDefault = true)

        val defaultCategories = listOf(
            Food,
            Transport,
            Salary,
            Leisure,
            Bills,
            Investments,
            Health,
            Education,
            Other,
        )
    }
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
