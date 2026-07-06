package com.project.equilibra.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.equilibra.data.CashFlowRepository
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowFilters
import com.project.equilibra.domain.CashFlowInputResult
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowSummary
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.CategorySummary
import com.project.equilibra.domain.applyCashFlowFilters
import com.project.equilibra.domain.calculateExpenseByCategory
import com.project.equilibra.domain.calculateSummary
import com.project.equilibra.domain.exportEntriesToCsv
import com.project.equilibra.domain.formatDateForDisplay
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.domain.parseInputDate
import com.project.equilibra.domain.parseMoneyToCents
import com.project.equilibra.domain.validateCashFlowInput
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class EntryFormState(
    val editingEntryId: Long? = null,
    val amount: String = "",
    val description: String = "",
    val date: String = formatDateForDisplay(LocalDate.now()),
    val type: CashFlowType = CashFlowType.Income,
    val category: CashFlowCategory = CashFlowCategory.Food,
    val receipt: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
) {
    val isEditing: Boolean = editingEntryId != null
}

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

data class CashFlowUiState(
    val form: EntryFormState = EntryFormState(),
    val filters: StatementFilterState = StatementFilterState(),
    val entries: List<CashFlowEntry> = emptyList(),
    val filteredEntries: List<CashFlowEntry> = emptyList(),
    val summary: CashFlowSummary = CashFlowSummary(0, 0),
    val filteredSummary: CashFlowSummary = CashFlowSummary(0, 0),
    val categorySummaries: List<CategorySummary> = emptyList(),
    val isLoading: Boolean = false,
)

class CashFlowViewModel(
    private val repository: CashFlowRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CashFlowUiState())
    val uiState: StateFlow<CashFlowUiState> = _uiState.asStateFlow()

    init {
        refreshEntries()
    }

    fun onAmountChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(amount = value, errorMessage = null, successMessage = null))
        }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(description = value, errorMessage = null, successMessage = null))
        }
    }

    fun onDateChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(date = value, errorMessage = null, successMessage = null))
        }
    }

    fun onTypeChange(type: CashFlowType) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(type = type, errorMessage = null, successMessage = null))
        }
    }

    fun onCategoryChange(category: CashFlowCategory) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(category = category, errorMessage = null, successMessage = null))
        }
    }

    fun onReceiptChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(receipt = value, errorMessage = null, successMessage = null))
        }
    }

    fun saveEntry() {
        val form = _uiState.value.form
        when (
            val result = validateCashFlowInput(
                amountText = form.amount,
                description = form.description,
                dateText = form.date,
                type = form.type,
                category = form.category,
                receipt = form.receipt,
                id = form.editingEntryId ?: 0,
            )
        ) {
            is CashFlowInputResult.Invalid -> {
                _uiState.update { state ->
                    state.copy(form = state.form.copy(errorMessage = result.message, successMessage = null))
                }
            }

            is CashFlowInputResult.Valid -> persistEntry(result.entry, isEditing = form.isEditing)
        }
    }

    fun startEditing(entry: CashFlowEntry) {
        _uiState.update {
            it.copy(
                form = EntryFormState(
                    editingEntryId = entry.id,
                    amount = formatMoney(entry.amountInCents).replace("R$", "").trim(),
                    description = entry.description,
                    date = formatDateForDisplay(entry.date),
                    type = entry.type,
                    category = entry.category,
                    receipt = entry.receipt,
                ),
            )
        }
    }

    fun cancelEditing() {
        _uiState.update {
            it.copy(form = EntryFormState())
        }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch {
            val entries = withContext(ioDispatcher) {
                repository.delete(entryId)
                repository.listAll()
            }
            _uiState.update { state ->
                state.withEntries(entries)
            }
        }
    }

    fun onPeriodFilterChange(period: CashFlowPeriodFilter) {
        updateFilters { it.copy(period = period, errorMessage = null) }
    }

    fun onCustomStartDateFilterChange(value: String) {
        updateFilters { it.copy(customStartDate = value, period = CashFlowPeriodFilter.Custom, errorMessage = null) }
    }

    fun onCustomEndDateFilterChange(value: String) {
        updateFilters { it.copy(customEndDate = value, period = CashFlowPeriodFilter.Custom, errorMessage = null) }
    }

    fun onCategoryFilterChange(category: CashFlowCategory?) {
        updateFilters { it.copy(category = category, errorMessage = null) }
    }

    fun onTypeFilterChange(type: CashFlowType?) {
        updateFilters { it.copy(type = type, errorMessage = null) }
    }

    fun onMinAmountFilterChange(value: String) {
        updateFilters { it.copy(minAmount = value, errorMessage = null) }
    }

    fun onMaxAmountFilterChange(value: String) {
        updateFilters { it.copy(maxAmount = value, errorMessage = null) }
    }

    fun onSearchQueryChange(value: String) {
        updateFilters { it.copy(searchQuery = value, errorMessage = null) }
    }

    fun onSortOptionChange(sortOption: CashFlowSortOption) {
        updateFilters { it.copy(sortOption = sortOption, errorMessage = null) }
    }

    fun clearFilters() {
        _uiState.update { state ->
            state.copy(filters = StatementFilterState()).recalculateFilteredEntries()
        }
    }

    fun exportFilteredEntriesToCsv(): String = exportEntriesToCsv(_uiState.value.filteredEntries)

    fun refreshEntries() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val entries = withContext(ioDispatcher) {
                repository.listAll()
            }
            _uiState.update {
                it.withEntries(entries).copy(isLoading = false)
            }
        }
    }

    private fun persistEntry(entry: CashFlowEntry, isEditing: Boolean) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                if (isEditing) {
                    repository.update(entry)
                } else {
                    repository.save(entry)
                }
                repository.listAll()
            }.also { entries ->
                _uiState.update {
                    it.withEntries(entries).copy(
                        form = EntryFormState(
                            successMessage = if (isEditing) {
                                "Lançamento atualizado com sucesso."
                            } else {
                                "Lançamento salvo com sucesso."
                            },
                        ),
                    )
                }
            }
        }
    }

    private fun updateFilters(transform: (StatementFilterState) -> StatementFilterState) {
        _uiState.update { state ->
            state.copy(filters = transform(state.filters)).recalculateFilteredEntries()
        }
    }

    private fun CashFlowUiState.withEntries(newEntries: List<CashFlowEntry>): CashFlowUiState =
        copy(
            entries = newEntries,
            summary = calculateSummary(newEntries),
        ).recalculateFilteredEntries()

    private fun CashFlowUiState.recalculateFilteredEntries(): CashFlowUiState {
        val parsedFilters = filters.toParsedFilters()
        val filtered = applyCashFlowFilters(entries, parsedFilters.filters)
        return copy(
            filters = filters.copy(errorMessage = parsedFilters.errorMessage),
            filteredEntries = filtered,
            filteredSummary = calculateSummary(filtered),
            categorySummaries = calculateExpenseByCategory(filtered),
        )
    }

    private fun StatementFilterState.toParsedFilters(): ParsedFilters {
        val parsedStartDate = customStartDate.takeIf { it.isNotBlank() }?.let(::parseInputDate)
        val parsedEndDate = customEndDate.takeIf { it.isNotBlank() }?.let(::parseInputDate)
        val parsedMinAmount = minAmount.takeIf { it.isNotBlank() }?.let(::parseMoneyToCents)
        val parsedMaxAmount = maxAmount.takeIf { it.isNotBlank() }?.let(::parseMoneyToCents)
        val errorMessage = when {
            customStartDate.isNotBlank() && parsedStartDate == null -> "Data inicial inválida."
            customEndDate.isNotBlank() && parsedEndDate == null -> "Data final inválida."
            minAmount.isNotBlank() && parsedMinAmount == null -> "Valor mínimo inválido."
            maxAmount.isNotBlank() && parsedMaxAmount == null -> "Valor máximo inválido."
            else -> null
        }

        return ParsedFilters(
            filters = CashFlowFilters(
                period = period,
                customStartDate = parsedStartDate,
                customEndDate = parsedEndDate,
                category = category,
                type = type,
                minAmountInCents = parsedMinAmount,
                maxAmountInCents = parsedMaxAmount,
                searchQuery = searchQuery,
                sortOption = sortOption,
            ),
            errorMessage = errorMessage,
        )
    }

    private data class ParsedFilters(
        val filters: CashFlowFilters,
        val errorMessage: String?,
    )

    class Factory(
        private val repository: CashFlowRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CashFlowViewModel::class.java)) {
                return CashFlowViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel desconhecida: ${modelClass.name}")
        }
    }
}
