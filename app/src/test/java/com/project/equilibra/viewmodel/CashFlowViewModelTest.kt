package com.project.equilibra.viewmodel

import com.project.equilibra.data.CashFlowRepository
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class CashFlowViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: InMemoryCashFlowRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = InMemoryCashFlowRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun saveEntryPersistsAndUpdatesFilteredSummary() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onAmountChange("120,50")
        viewModel.onDescriptionChange("Mercado")
        viewModel.onDateChange(formatDateForDisplay(LocalDate.now()))
        viewModel.onTypeChange(CashFlowType.Expense)
        viewModel.onCategoryChange(CashFlowCategory.Food)
        viewModel.saveEntry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.entries.size)
        assertEquals("Mercado", state.entries.first().description)
        assertEquals(12050L, state.filteredSummary.totalExpenseInCents)
        assertEquals(listOf(CashFlowCategory.Food), state.categorySummaries.map { it.category })
    }

    @Test
    fun editEntryUpdatesExistingRecord() = runTest(testDispatcher) {
        repository.seed(
            entry(
                id = 1,
                amountInCents = 5000,
                description = "Transporte",
                category = CashFlowCategory.Transport,
            ),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.startEditing(viewModel.uiState.value.entries.first())
        viewModel.onAmountChange("75,00")
        viewModel.onDescriptionChange("Ônibus")
        viewModel.saveEntry()
        advanceUntilIdle()

        val entry = viewModel.uiState.value.entries.single()
        assertEquals(1L, entry.id)
        assertEquals("Ônibus", entry.description)
        assertEquals(7500L, entry.amountInCents)
    }

    @Test
    fun deleteEntryRemovesRecordAndRecalculatesState() = runTest(testDispatcher) {
        repository.seed(
            entry(id = 1, amountInCents = 10000, description = "Conta"),
            entry(id = 2, amountInCents = 50000, description = "Salário", type = CashFlowType.Income),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteEntry(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf(2L), state.entries.map { it.id })
        assertEquals(0L, state.filteredSummary.totalExpenseInCents)
    }

    @Test
    fun filtersAndSortsEntries() = runTest(testDispatcher) {
        repository.seed(
            entry(id = 1, amountInCents = 15000, description = "Mercado", category = CashFlowCategory.Food),
            entry(id = 2, amountInCents = 3000, description = "Padaria", category = CashFlowCategory.Food),
            entry(id = 3, amountInCents = 8000, description = "Cinema", category = CashFlowCategory.Leisure),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPeriodFilterChange(CashFlowPeriodFilter.All)
        viewModel.onCategoryFilterChange(CashFlowCategory.Food)
        viewModel.onSortOptionChange(CashFlowSortOption.AmountLowest)
        advanceUntilIdle()

        assertEquals(listOf(2L, 1L), viewModel.uiState.value.filteredEntries.map { it.id })
    }

    @Test
    fun exportFilteredEntriesToCsvUsesCurrentFilter() = runTest(testDispatcher) {
        repository.seed(
            entry(id = 1, amountInCents = 15000, description = "Mercado", category = CashFlowCategory.Food),
            entry(id = 2, amountInCents = 8000, description = "Cinema", category = CashFlowCategory.Leisure),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPeriodFilterChange(CashFlowPeriodFilter.All)
        viewModel.onCategoryFilterChange(CashFlowCategory.Leisure)
        advanceUntilIdle()

        val csv = viewModel.exportFilteredEntriesToCsv()
        assertEquals(true, csv.contains("Cinema"))
        assertEquals(false, csv.contains("Mercado"))
    }

    @Test
    fun saveRecurringEntryCreatesMonthlyOccurrences() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onAmountChange("39,90")
        viewModel.onDescriptionChange("Netflix")
        viewModel.onDateChange("10/07/2026")
        viewModel.onTypeChange(CashFlowType.Expense)
        viewModel.onCategoryChange(CashFlowCategory.Leisure)
        viewModel.onRecurringChange(true)
        viewModel.onRecurrenceEndDateEnabledChange(true)
        viewModel.onRecurrenceEndDateChange("10/09/2026")
        viewModel.saveEntry()
        advanceUntilIdle()

        val entries = viewModel.uiState.value.entries.sortedBy { it.date }
        assertEquals(3, entries.size)
        assertEquals(
            listOf(
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 8, 10),
                LocalDate.of(2026, 9, 10),
            ),
            entries.map { it.date },
        )
        assertEquals(3, viewModel.uiState.value.home.upcomingPayments.size)
    }

    @Test
    fun planningBudgetAlertAppearsOnHomeWhenCategoryIsNearLimit() = runTest(testDispatcher) {
        repository.seed(
            entry(
                id = 1,
                amountInCents = 70_000,
                description = "Mercado do mês",
                date = LocalDate.now(),
                category = CashFlowCategory.Food,
            ),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        val planningAlert = viewModel.uiState.value.planning.alerts.first()
        assertEquals("Alimentação perto do limite", planningAlert.title)
        assertEquals(PlanningAlertSeverity.Warning, planningAlert.severity)
        assertEquals(planningAlert, viewModel.uiState.value.home.budgetAlerts.first())
    }

    @Test
    fun planningBudgetLimitsCanBeEdited() = runTest(testDispatcher) {
        repository.seed(
            entry(
                id = 1,
                amountInCents = 70_000,
                description = "Mercado do mês",
                date = LocalDate.now(),
                category = CashFlowCategory.Food,
            ),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategoryBudgetLimitChange(CashFlowCategory.Food, "1.000,00")
        val foodBudget = viewModel.uiState.value.planning.categoryBudgets
            .first { it.category == CashFlowCategory.Food }
        assertEquals(100_000L, foodBudget.limitInCents)
        assertEquals(false, foodBudget.isNearLimit)

        viewModel.onGeneralBudgetLimitChange("50,00")
        val generalBudget = viewModel.uiState.value.planning.generalBudget
        assertEquals(5_000L, generalBudget.limitInCents)
        assertEquals(true, generalBudget.isOverLimit)
    }

    @Test
    fun futureProjectionUsesCurrentLocaleForMonthLabels() = runTest(testDispatcher) {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val expectedMonthLabel = LocalDate.now().month.getDisplayName(TextStyle.SHORT, Locale.US)
            assertEquals(expectedMonthLabel, viewModel.uiState.value.planning.projection.first().label)
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun planningStartsWithoutCreatedGoalsAndKeepsSuggestedGoal() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(emptyList<FinancialGoalState>(), viewModel.uiState.value.planning.goals)
        assertEquals("Viagem", viewModel.uiState.value.planning.suggestedGoal?.title)
    }

    @Test
    fun goalFormCalculatesSuggestedMonthlyAmountAndCreatesGoal() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val deadline = YearMonth.now().plusMonths(3)
        val deadlineText = "${deadline.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${deadline.year}"

        viewModel.onGoalNameChange("Viagem para Gramado")
        viewModel.onGoalTargetAmountChange("5.000,00")
        viewModel.onGoalSavedAmountChange("500,00")
        viewModel.onGoalDeadlineChange(deadlineText)

        val expectedInstallments = ChronoUnit.MONTHS.between(YearMonth.now(), deadline).toInt() + 1
        assertEquals(450_000L, viewModel.uiState.value.goalForm.remainingInCents)
        assertEquals(
            kotlin.math.ceil(450_000 / expectedInstallments.toDouble()).toLong(),
            viewModel.uiState.value.goalForm.suggestedMonthlyInCents,
        )

        assertEquals(true, viewModel.createGoal())
        val createdGoal = viewModel.uiState.value.planning.goals.first()
        assertEquals("Viagem para Gramado", createdGoal.title)
        assertEquals(500_000L, createdGoal.targetInCents)
        assertEquals(50_000L, createdGoal.currentInCents)
    }

    private fun createViewModel(): CashFlowViewModel =
        CashFlowViewModel(
            repository = repository,
            ioDispatcher = testDispatcher,
        )

    private fun entry(
        id: Long,
        amountInCents: Long,
        description: String,
        date: LocalDate = LocalDate.now(),
        type: CashFlowType = CashFlowType.Expense,
        category: CashFlowCategory = CashFlowCategory.Bills,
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

private class InMemoryCashFlowRepository : CashFlowRepository {
    private val entries = mutableListOf<CashFlowEntry>()
    private val categories = CashFlowCategory.defaultCategories.toMutableList()
    private var nextId = 1L
    private var nextCategoryId = 100L

    override fun save(entry: CashFlowEntry) {
        entries += entry.copy(id = nextId++)
    }

    override fun update(entry: CashFlowEntry) {
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) {
            entries[index] = entry
        }
    }

    override fun delete(entryId: Long) {
        entries.removeAll { it.id == entryId }
    }

    override fun listAll(): List<CashFlowEntry> = entries.toList()

    override fun listCategories(): List<CashFlowCategory> = categories.toList()

    override fun createCategory(name: String): CashFlowCategory {
        categories.firstOrNull { it.name == name }?.let { return it }
        val category = CashFlowCategory(
            id = nextCategoryId++,
            name = name,
            isDefault = false,
        )
        categories += category
        return category
    }

    fun seed(vararg seededEntries: CashFlowEntry) {
        entries += seededEntries
        nextId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
    }
}
