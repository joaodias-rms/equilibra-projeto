package com.project.equilibra.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CashFlowRulesTest {
    @Test
    fun validateCashFlowInputAcceptsValidIncome() {
        val result = validateCashFlowInput(
            amountText = "1.250,90",
            description = "Salário",
            dateText = "10/03/2026",
            type = CashFlowType.Income,
            category = CashFlowCategory.Salary,
            receipt = "Holerite",
        )

        assertTrue(result is CashFlowInputResult.Valid)
        val entry = (result as CashFlowInputResult.Valid).entry
        assertEquals(125090L, entry.amountInCents)
        assertEquals("Salário", entry.description)
        assertEquals(LocalDate.of(2026, 3, 10), entry.date)
        assertEquals(CashFlowType.Income, entry.type)
        assertEquals(CashFlowCategory.Salary, entry.category)
        assertEquals("Holerite", entry.receipt)
    }

    @Test
    fun validateCashFlowInputRejectsInvalidAmount() {
        val result = validateCashFlowInput(
            amountText = "0",
            description = "Conta de luz",
            dateText = "12/03/2026",
            type = CashFlowType.Expense,
            category = CashFlowCategory.Bills,
            receipt = "",
        )

        assertEquals(
            CashFlowInputResult.Invalid("Informe um valor maior que zero."),
            result,
        )
    }

    @Test
    fun parseMoneyToCentsAcceptsDotDecimalInput() {
        assertEquals(125090L, parseMoneyToCents("1250.90"))
    }

    @Test
    fun calculateSummarySubtractsExpensesFromIncome() {
        val summary = calculateSummary(
            listOf(
                entry(
                    amountInCents = 50000,
                    description = "Freelance",
                    date = LocalDate.of(2026, 3, 10),
                    type = CashFlowType.Income,
                    category = CashFlowCategory.Salary,
                ),
                entry(
                    amountInCents = 12000,
                    description = "Internet",
                    date = LocalDate.of(2026, 3, 11),
                    type = CashFlowType.Expense,
                    category = CashFlowCategory.Bills,
                ),
            ),
        )

        assertEquals(50000L, summary.totalIncomeInCents)
        assertEquals(12000L, summary.totalExpenseInCents)
        assertEquals(38000L, summary.balanceInCents)
    }

    @Test
    fun applyCashFlowFiltersCombinesPeriodCategoryTypeAmountAndSearch() {
        val entries = listOf(
            entry(
                id = 1,
                amountInCents = 50000,
                description = "Salário mensal",
                date = LocalDate.of(2026, 6, 20),
                type = CashFlowType.Income,
                category = CashFlowCategory.Salary,
            ),
            entry(
                id = 2,
                amountInCents = 15000,
                description = "Mercado",
                date = LocalDate.of(2026, 6, 22),
                type = CashFlowType.Expense,
                category = CashFlowCategory.Food,
                receipt = "Cupom",
            ),
            entry(
                id = 3,
                amountInCents = 8000,
                description = "Cinema",
                date = LocalDate.of(2026, 5, 12),
                type = CashFlowType.Expense,
                category = CashFlowCategory.Leisure,
            ),
        )

        val filteredEntries = applyCashFlowFilters(
            entries = entries,
            filters = CashFlowFilters(
                period = CashFlowPeriodFilter.Month,
                category = CashFlowCategory.Food,
                type = CashFlowType.Expense,
                minAmountInCents = 10000,
                maxAmountInCents = 20000,
                searchQuery = "merc",
            ),
            today = LocalDate.of(2026, 6, 29),
        )

        assertEquals(listOf(entries[1]), filteredEntries)
    }

    @Test
    fun applyCashFlowFiltersSortsByHighestAmount() {
        val entries = listOf(
            entry(id = 1, amountInCents = 5000, description = "A"),
            entry(id = 2, amountInCents = 20000, description = "B"),
            entry(id = 3, amountInCents = 10000, description = "C"),
        )

        val sortedEntries = applyCashFlowFilters(
            entries = entries,
            filters = CashFlowFilters(
                sortOption = CashFlowSortOption.AmountHighest,
            ),
        )

        assertEquals(listOf(2L, 3L, 1L), sortedEntries.map { it.id })
    }

    @Test
    fun calculateExpenseByCategoryGroupsOnlyExpenses() {
        val summaries = calculateExpenseByCategory(
            listOf(
                entry(amountInCents = 50000, type = CashFlowType.Income, category = CashFlowCategory.Salary),
                entry(amountInCents = 12000, type = CashFlowType.Expense, category = CashFlowCategory.Food),
                entry(amountInCents = 8000, type = CashFlowType.Expense, category = CashFlowCategory.Food),
                entry(amountInCents = 3000, type = CashFlowType.Expense, category = CashFlowCategory.Transport),
            ),
        )

        assertEquals(
            listOf(
                CategorySummary(CashFlowCategory.Food, 20000),
                CategorySummary(CashFlowCategory.Transport, 3000L),
            ),
            summaries,
        )
    }

    @Test
    fun exportEntriesToCsvEscapesTextFields() {
        val csv = exportEntriesToCsv(
            listOf(
                entry(
                    amountInCents = 12345,
                    description = "Mercado, bairro",
                    date = LocalDate.of(2026, 7, 5),
                    type = CashFlowType.Expense,
                    category = CashFlowCategory.Food,
                    receipt = "Cupom \"123\"",
                ),
            ),
        )

        val expectedCsv = "data,descricao,tipo,categoria,valor,comprovante\n" +
            "2026-07-05,\"Mercado, bairro\",Despesa,Alimentação,123.45,\"Cupom \"\"123\"\"\""

        assertEquals(expectedCsv, csv)
    }

    private fun entry(
        id: Long = 0,
        amountInCents: Long,
        description: String = "Lançamento",
        date: LocalDate = LocalDate.of(2026, 7, 5),
        type: CashFlowType = CashFlowType.Expense,
        category: CashFlowCategory = CashFlowCategory.Other,
        receipt: String = "",
    ): CashFlowEntry =
        CashFlowEntry(
            id = id,
            amountInCents = amountInCents,
            description = description,
            date = date,
            type = type,
            category = category,
            receipt = receipt,
        )
}
