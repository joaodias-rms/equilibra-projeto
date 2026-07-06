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
    private var nextId = 1L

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

    fun seed(vararg seededEntries: CashFlowEntry) {
        entries += seededEntries
        nextId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
    }
}
