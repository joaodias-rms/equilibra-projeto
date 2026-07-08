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
import com.project.equilibra.domain.generateRecurringEntries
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
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val BUDGET_NEAR_LIMIT_THRESHOLD = 0.8f

data class EntryFormState(
    val editingEntryId: Long? = null,
    val amount: String = "",
    val description: String = "",
    val date: String = formatDateForDisplay(LocalDate.now()),
    val type: CashFlowType = CashFlowType.Income,
    val category: CashFlowCategory = CashFlowCategory.Food,
    val newCategoryName: String = "",
    val receipt: String = "",
    val isRecurring: Boolean = false,
    val hasRecurrenceEndDate: Boolean = false,
    val recurrenceEndDate: String = "",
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
    val goalForm: GoalFormState = GoalFormState(),
    val planningBudgetForm: PlanningBudgetFormState = PlanningBudgetFormState(),
    val createdGoals: List<FinancialGoalState> = emptyList(),
    val filters: StatementFilterState = StatementFilterState(),
    val entries: List<CashFlowEntry> = emptyList(),
    val categories: List<CashFlowCategory> = CashFlowCategory.defaultCategories,
    val filteredEntries: List<CashFlowEntry> = emptyList(),
    val summary: CashFlowSummary = CashFlowSummary(0, 0),
    val filteredSummary: CashFlowSummary = CashFlowSummary(0, 0),
    val categorySummaries: List<CategorySummary> = emptyList(),
    val home: HomeDashboardState = HomeDashboardState(),
    val planning: PlanningDashboardState = PlanningDashboardState(),
    val isLoading: Boolean = false,
)

data class PlanningBudgetFormState(
    val generalLimit: String = "",
    val categoryLimits: Map<Long, String> = emptyMap(),
)

data class HomeDashboardState(
    val availableSummary: CashFlowSummary = CashFlowSummary(0, 0),
    val monthlySummary: CashFlowSummary = CashFlowSummary(0, 0),
    val upcomingPayments: List<CashFlowEntry> = emptyList(),
    val topExpenses: List<CategorySummary> = emptyList(),
    val latestEntries: List<CashFlowEntry> = emptyList(),
    val budgetAlerts: List<PlanningAlert> = emptyList(),
)

data class PlanningDashboardState(
    val goals: List<FinancialGoalState> = emptyList(),
    val mainGoal: FinancialGoalState? = null,
    val suggestedGoal: FinancialGoalState? = null,
    val emergencyReserve: FinancialGoalState = FinancialGoalState(
        title = "Reserva de emergência",
        targetInCents = 0,
        currentInCents = 0,
    ),
    val expectedBalanceInCents: Long = 0,
    val generalBudget: BudgetStatus = BudgetStatus(
        title = "Orçamento geral",
        limitInCents = 0,
        spentInCents = 0,
    ),
    val categoryBudgets: List<BudgetStatus> = emptyList(),
    val alerts: List<PlanningAlert> = emptyList(),
    val upcomingEntries: List<CashFlowEntry> = emptyList(),
    val projection: List<BalanceProjectionPoint> = emptyList(),
)

data class FinancialGoalState(
    val title: String,
    val targetInCents: Long,
    val currentInCents: Long,
    val description: String = "",
    val type: GoalType = GoalType.Other,
    val deadline: String = "",
    val reminder: String = "",
    val priority: GoalPriority = GoalPriority.Medium,
    val iconColor: String = "",
) {
    val progress: Float = if (targetInCents <= 0L) {
        0f
    } else {
        (currentInCents.toFloat() / targetInCents).coerceIn(0f, 1f)
    }
}

enum class GoalType {
    Trip,
    EmergencyReserve,
    Purchase,
    Other,
}

enum class GoalPriority {
    Low,
    Medium,
    High,
}

data class GoalFormState(
    val type: GoalType = GoalType.Trip,
    val name: String = "",
    val targetAmount: String = "",
    val savedAmount: String = "",
    val deadline: String = "",
    val noDeadline: Boolean = false,
    val reminder: String = "",
    val priority: GoalPriority = GoalPriority.Medium,
    val observation: String = "",
    val iconColor: String = "",
    val suggestedMonthlyInCents: Long? = null,
    val remainingInCents: Long = 0,
    val errorMessage: String? = null,
)

data class BudgetStatus(
    val title: String,
    val limitInCents: Long,
    val spentInCents: Long,
    val category: CashFlowCategory? = null,
) {
    val usage: Float = if (limitInCents <= 0L) {
        0f
    } else {
        (spentInCents.toFloat() / limitInCents).coerceAtLeast(0f)
    }

    val isNearLimit: Boolean = usage >= BUDGET_NEAR_LIMIT_THRESHOLD && usage < 1f
    val isOverLimit: Boolean = usage >= 1f
}

data class PlanningAlert(
    val title: String,
    val message: String,
    val severity: PlanningAlertSeverity,
)

enum class PlanningAlertSeverity {
    Info,
    Warning,
    Critical,
}

data class BalanceProjectionPoint(
    val label: String,
    val balanceInCents: Long,
)

class CashFlowViewModel(
    private val repository: CashFlowRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CashFlowUiState())
    val uiState: StateFlow<CashFlowUiState> = _uiState.asStateFlow()

    init {
        refreshData()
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

    fun onNewCategoryNameChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(newCategoryName = value, errorMessage = null, successMessage = null))
        }
    }

    fun createCategoryFromForm() {
        val categoryName = _uiState.value.form.newCategoryName.trim()
        if (categoryName.isBlank()) {
            _uiState.update { state ->
                state.copy(form = state.form.copy(errorMessage = "Informe o nome da nova categoria."))
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                withContext(ioDispatcher) {
                    val category = repository.createCategory(categoryName)
                    val categories = repository.listCategories()
                    category to categories
                }
            }.onSuccess { (category, categories) ->
                _uiState.update { state ->
                    state.copy(
                        categories = categories,
                        form = state.form.copy(
                            category = category,
                            newCategoryName = "",
                            successMessage = "Categoria criada.",
                            errorMessage = null,
                        ),
                    )
                }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(form = state.form.copy(errorMessage = error.message ?: "Não foi possível criar a categoria."))
                }
            }
        }
    }

    fun onReceiptChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(receipt = value, errorMessage = null, successMessage = null))
        }
    }

    fun onGoalTypeChange(type: GoalType) {
        updateGoalForm { it.copy(type = type, errorMessage = null) }
    }

    fun onGoalNameChange(value: String) {
        updateGoalForm { it.copy(name = value, errorMessage = null) }
    }

    fun onGoalTargetAmountChange(value: String) {
        updateGoalForm { it.copy(targetAmount = value, errorMessage = null) }
    }

    fun onGoalSavedAmountChange(value: String) {
        updateGoalForm { it.copy(savedAmount = value, errorMessage = null) }
    }

    fun onGoalDeadlineChange(value: String) {
        updateGoalForm { it.copy(deadline = value, errorMessage = null) }
    }

    fun onGoalNoDeadlineChange(noDeadline: Boolean) {
        updateGoalForm {
            it.copy(
                noDeadline = noDeadline,
                deadline = if (noDeadline) "" else it.deadline,
                errorMessage = null,
            )
        }
    }

    fun onGoalReminderChange(value: String) {
        updateGoalForm { it.copy(reminder = value, errorMessage = null) }
    }

    fun onGoalPriorityChange(priority: GoalPriority) {
        updateGoalForm { it.copy(priority = priority, errorMessage = null) }
    }

    fun onGoalObservationChange(value: String) {
        updateGoalForm { it.copy(observation = value, errorMessage = null) }
    }

    fun onGoalIconColorChange(value: String) {
        updateGoalForm { it.copy(iconColor = value, errorMessage = null) }
    }

    fun resetGoalForm() {
        _uiState.update { it.copy(goalForm = GoalFormState()) }
    }

    fun onGeneralBudgetLimitChange(value: String) {
        _uiState.update { state ->
            state.copy(
                planningBudgetForm = state.planningBudgetForm.copy(generalLimit = value),
            ).withEntries(state.entries)
        }
    }

    fun onCategoryBudgetLimitChange(category: CashFlowCategory, value: String) {
        _uiState.update { state ->
            state.copy(
                planningBudgetForm = state.planningBudgetForm.copy(
                    categoryLimits = state.planningBudgetForm.categoryLimits + (category.id to value),
                ),
            ).withEntries(state.entries)
        }
    }

    fun createGoal(): Boolean {
        val form = _uiState.value.goalForm
        val targetAmount = parseMoneyToCents(form.targetAmount)
        if (targetAmount == null) {
            updateGoalForm { it.copy(errorMessage = "Informe o valor desejado da meta.") }
            return false
        }
        val savedAmount = form.savedAmount.takeIf { it.isNotBlank() }?.let(::parseMoneyToCents) ?: 0L
        val goalName = form.name.trim()
        if (goalName.isBlank()) {
            updateGoalForm { it.copy(errorMessage = "Informe o nome da meta.") }
            return false
        }
        if (!form.noDeadline && form.deadline.isBlank()) {
            updateGoalForm { it.copy(errorMessage = "Informe um prazo ou marque sem prazo.") }
            return false
        }
        if (!form.noDeadline && parseGoalDeadline(form.deadline) == null) {
            updateGoalForm { it.copy(errorMessage = "Informe o prazo no formato mês e ano.") }
            return false
        }

        val goal = FinancialGoalState(
            title = goalName,
            targetInCents = targetAmount,
            currentInCents = savedAmount.coerceAtMost(targetAmount),
            description = form.observation.trim(),
            type = form.type,
            deadline = if (form.noDeadline) "" else form.deadline.trim(),
            reminder = form.reminder.trim(),
            priority = form.priority,
            iconColor = form.iconColor.trim(),
        )

        _uiState.update { state ->
            val goals = state.createdGoals + goal
            state.copy(
                createdGoals = goals,
                goalForm = GoalFormState(),
                planning = buildPlanningDashboard(
                    entries = state.entries,
                    createdGoals = goals,
                    budgetForm = state.planningBudgetForm,
                ),
            )
        }
        return true
    }

    fun onRecurringChange(isRecurring: Boolean) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    isRecurring = isRecurring,
                    hasRecurrenceEndDate = if (isRecurring) state.form.hasRecurrenceEndDate else false,
                    recurrenceEndDate = if (isRecurring) state.form.recurrenceEndDate else "",
                    errorMessage = null,
                    successMessage = null,
                ),
            )
        }
    }

    fun onRecurrenceEndDateEnabledChange(hasEndDate: Boolean) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    hasRecurrenceEndDate = hasEndDate,
                    recurrenceEndDate = if (hasEndDate) state.form.recurrenceEndDate else "",
                    errorMessage = null,
                    successMessage = null,
                ),
            )
        }
    }

    fun onRecurrenceEndDateChange(value: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(recurrenceEndDate = value, errorMessage = null, successMessage = null))
        }
    }

    fun saveEntry() {
        val form = _uiState.value.form
        val recurrenceEndDate = if (form.isRecurring && form.hasRecurrenceEndDate) {
            parseInputDate(form.recurrenceEndDate)
                ?: return _uiState.update { state ->
                    state.copy(form = state.form.copy(errorMessage = "Informe uma data final válida para a recorrência."))
                }
        } else {
            null
        }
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

            is CashFlowInputResult.Valid -> {
                if (form.isRecurring && recurrenceEndDate != null && recurrenceEndDate.isBefore(result.entry.date)) {
                    _uiState.update { state ->
                        state.copy(form = state.form.copy(errorMessage = "A data final deve ser igual ou posterior à data inicial."))
                    }
                    return
                }
                persistEntry(
                    entry = result.entry,
                    isEditing = form.isEditing,
                    isRecurring = form.isRecurring,
                    recurrenceEndDate = recurrenceEndDate,
                )
            }
        }
    }

    fun startEditing(entry: CashFlowEntry) {
        _uiState.update {
            it.copy(
                form = EntryFormState(
                    editingEntryId = entry.id,
                    amount = formatMoney(entry.amountInCents)
                        .replace("R$", "")
                        .replace("$", "")
                        .trim(),
                    description = entry.description,
                    date = formatDateForDisplay(entry.date),
                    type = entry.type,
                    category = entry.category,
                    newCategoryName = "",
                    receipt = entry.receipt,
                    isRecurring = false,
                    hasRecurrenceEndDate = false,
                    recurrenceEndDate = "",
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

    fun refreshData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val data = withContext(ioDispatcher) {
                repository.listCategories() to repository.listAll()
            }
            _uiState.update { state ->
                val (categories, entries) = data
                val selectedCategory = categories.firstOrNull { it.id == state.form.category.id }
                    ?: categories.firstOrNull()
                    ?: CashFlowCategory.Other

                state.copy(
                    categories = categories,
                    form = state.form.copy(category = selectedCategory),
                    isLoading = false,
                ).withEntries(entries)
            }
        }
    }

    fun refreshEntries() {
        refreshData()
    }

    private fun persistEntry(
        entry: CashFlowEntry,
        isEditing: Boolean,
        isRecurring: Boolean,
        recurrenceEndDate: LocalDate?,
    ) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                if (isEditing) {
                    repository.update(entry)
                } else if (isRecurring) {
                    generateRecurringEntries(
                        firstEntry = entry,
                        endDate = recurrenceEndDate,
                        groupId = "rec-${System.currentTimeMillis()}",
                    ).forEach(repository::save)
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
                            } else if (isRecurring) {
                                "Lançamentos recorrentes criados com sucesso."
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

    private fun updateGoalForm(transform: (GoalFormState) -> GoalFormState) {
        _uiState.update { state ->
            state.copy(goalForm = transform(state.goalForm).withCalculatedPlanning())
        }
    }

    private fun GoalFormState.withCalculatedPlanning(): GoalFormState {
        val targetAmount = parseMoneyToCents(targetAmount) ?: 0L
        val savedAmount = savedAmount.takeIf { it.isNotBlank() }?.let(::parseMoneyToCents) ?: 0L
        val remaining = (targetAmount - savedAmount).coerceAtLeast(0)
        val suggestedMonthly = if (noDeadline || remaining == 0L) {
            null
        } else {
            parseGoalDeadline(deadline)?.let { deadlineMonth ->
                val currentMonth = YearMonth.now()
                val monthsUntilDeadline = ChronoUnit.MONTHS
                    .between(currentMonth, deadlineMonth)
                    .toInt() + 1
                val installmentCount = monthsUntilDeadline.coerceAtLeast(1)
                kotlin.math.ceil(remaining / installmentCount.toDouble()).toLong()
            }
        }

        return copy(
            remainingInCents = remaining,
            suggestedMonthlyInCents = suggestedMonthly,
        )
    }

    private fun parseGoalDeadline(value: String): YearMonth? {
        val normalizedValue = value
            .lowercase(Locale.getDefault())
            .replace("de", " ")
            .replace("/", " ")
            .replace("-", " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (normalizedValue.size < 2) return null

        val month = monthNumberByName[normalizedValue.first()] ?: return null
        val year = normalizedValue
            .drop(1)
            .firstNotNullOfOrNull { it.toIntOrNull() }
            ?: return null

        return runCatching { YearMonth.of(year, month) }.getOrNull()
    }

    private fun CashFlowUiState.withEntries(newEntries: List<CashFlowEntry>): CashFlowUiState =
        buildPlanningDashboard(newEntries, createdGoals, planningBudgetForm).let { planningState ->
            copy(
                entries = newEntries,
                summary = calculateSummary(newEntries),
                home = buildHomeDashboard(newEntries, planningState),
                planning = planningState,
            ).recalculateFilteredEntries()
        }

    private fun buildHomeDashboard(
        entries: List<CashFlowEntry>,
        planningState: PlanningDashboardState,
    ): HomeDashboardState {
        val today = LocalDate.now()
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
            budgetAlerts = planningState.alerts.take(HOME_LIST_LIMIT),
        )
    }

    private fun buildPlanningDashboard(
        entries: List<CashFlowEntry>,
        createdGoals: List<FinancialGoalState>,
        budgetForm: PlanningBudgetFormState,
    ): PlanningDashboardState {
        val today = LocalDate.now()
        val firstDayOfMonth = today.withDayOfMonth(1)
        val currentMonthEntries = entries.filter { entry ->
            !entry.date.isBefore(firstDayOfMonth) && !entry.date.isAfter(today)
        }
        val currentBalance = calculateSummary(entries.filter { !it.date.isAfter(today) }).balanceInCents
        val futureEntries = entries
            .filter { !it.date.isBefore(today) }
            .sortedWith(compareBy<CashFlowEntry> { it.date }.thenByDescending { it.id })
        val expectedBalance = calculateSummary(entries).balanceInCents
        val categoryBudgets = buildCategoryBudgets(currentMonthEntries, budgetForm)
        val generalBudget = BudgetStatus(
            title = "Orçamento geral",
            limitInCents = budgetForm.generalLimit.toLimitOrNull()
                ?: categoryBudgets.sumOf { it.limitInCents },
            spentInCents = categoryBudgets.sumOf { it.spentInCents },
        )
        val alerts = buildPlanningAlerts(categoryBudgets, generalBudget)
        val reserveTarget = calculateEmergencyReserveTarget(entries, today)
        val emergencyReserve = FinancialGoalState(
            title = "Reserva de emergência",
            targetInCents = reserveTarget,
            currentInCents = currentBalance.coerceAtLeast(0),
            description = "Objetivo sugerido: seis meses de despesas médias.",
            type = GoalType.EmergencyReserve,
        )
        val mainGoal = FinancialGoalState(
            title = "Viagem",
            targetInCents = 500_000,
            currentInCents = currentBalance.coerceAtMost(500_000).coerceAtLeast(0),
            description = "Guardar R$ 5.000 para uma viagem.",
            type = GoalType.Trip,
        )

        return PlanningDashboardState(
            goals = createdGoals,
            mainGoal = createdGoals.firstOrNull(),
            suggestedGoal = mainGoal,
            emergencyReserve = emergencyReserve,
            expectedBalanceInCents = expectedBalance,
            generalBudget = generalBudget,
            categoryBudgets = categoryBudgets,
            alerts = alerts,
            upcomingEntries = futureEntries.take(PLANNING_LIST_LIMIT),
            projection = buildBalanceProjection(entries, today),
        )
    }

    private fun buildCategoryBudgets(
        entries: List<CashFlowEntry>,
        budgetForm: PlanningBudgetFormState,
    ): List<BudgetStatus> {
        val expensesByCategory = entries
            .filter { it.type == CashFlowType.Expense }
            .groupBy { it.category.id }
            .mapValues { (_, categoryEntries) -> categoryEntries.sumOf { it.amountInCents } }

        return defaultCategoryBudgetLimits.map { (category, limit) ->
            BudgetStatus(
                title = category.label,
                limitInCents = budgetForm.categoryLimits[category.id].toLimitOrNull() ?: limit,
                spentInCents = expensesByCategory[category.id] ?: 0,
                category = category,
            )
        }
    }

    private fun String?.toLimitOrNull(): Long? =
        this
            ?.takeIf { it.isNotBlank() }
            ?.let(::parseMoneyToCents)

    private fun buildPlanningAlerts(
        categoryBudgets: List<BudgetStatus>,
        generalBudget: BudgetStatus,
    ): List<PlanningAlert> =
        (categoryBudgets + generalBudget)
            .filter { it.isNearLimit || it.isOverLimit }
            .sortedByDescending { it.usage }
            .map { budget ->
                val percent = (budget.usage * 100).toInt()
                if (budget.isOverLimit) {
                    PlanningAlert(
                        title = "${budget.title} ultrapassou o limite",
                        message = "Uso atual em $percent% do orçamento mensal.",
                        severity = PlanningAlertSeverity.Critical,
                    )
                } else {
                    PlanningAlert(
                        title = "${budget.title} perto do limite",
                        message = "Uso atual em $percent% do orçamento mensal.",
                        severity = PlanningAlertSeverity.Warning,
                    )
                }
            }

    private fun calculateEmergencyReserveTarget(
        entries: List<CashFlowEntry>,
        today: LocalDate,
    ): Long {
        val recentExpenses = entries.filter { entry ->
            entry.type == CashFlowType.Expense &&
                entry.date.isBefore(today.plusDays(1)) &&
                !entry.date.isBefore(today.minusMonths(3))
        }
        val totalRecentExpenses = recentExpenses.sumOf { it.amountInCents }
        val monthlyAverage = if (totalRecentExpenses == 0L) {
            0L
        } else {
            totalRecentExpenses / 3
        }

        return monthlyAverage * 6
    }

    private fun buildBalanceProjection(
        entries: List<CashFlowEntry>,
        today: LocalDate,
    ): List<BalanceProjectionPoint> {
        val currentBalance = calculateSummary(entries.filter { !it.date.isAfter(today) }).balanceInCents
        var projectedBalance = currentBalance

        return (0..2).map { monthOffset ->
            val projectionDate = today.plusMonths(monthOffset.toLong())
            val endOfMonth = projectionDate.withDayOfMonth(projectionDate.lengthOfMonth())
            val startDate = if (monthOffset == 0) today.plusDays(1) else projectionDate.withDayOfMonth(1)
            val monthEntries = entries.filter { entry ->
                !entry.date.isBefore(startDate) && !entry.date.isAfter(endOfMonth)
            }
            projectedBalance += calculateSummary(monthEntries).balanceInCents

            BalanceProjectionPoint(
                label = projectionDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                balanceInCents = projectedBalance,
            )
        }
    }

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

    private companion object {
        const val HOME_LIST_LIMIT = 3
        const val PLANNING_LIST_LIMIT = 5

        val defaultCategoryBudgetLimits = mapOf(
            CashFlowCategory.Food to 80_000L,
            CashFlowCategory.Transport to 40_000L,
            CashFlowCategory.Leisure to 30_000L,
            CashFlowCategory.Bills to 150_000L,
            CashFlowCategory.Health to 30_000L,
            CashFlowCategory.Education to 30_000L,
            CashFlowCategory.Other to 20_000L,
        )

        val monthNumberByName = mapOf(
            "janeiro" to 1,
            "jan" to 1,
            "january" to 1,
            "fevereiro" to 2,
            "fev" to 2,
            "february" to 2,
            "feb" to 2,
            "março" to 3,
            "marco" to 3,
            "mar" to 3,
            "march" to 3,
            "abril" to 4,
            "abr" to 4,
            "april" to 4,
            "apr" to 4,
            "maio" to 5,
            "mai" to 5,
            "may" to 5,
            "junho" to 6,
            "jun" to 6,
            "june" to 6,
            "julho" to 7,
            "jul" to 7,
            "july" to 7,
            "agosto" to 8,
            "ago" to 8,
            "august" to 8,
            "aug" to 8,
            "setembro" to 9,
            "set" to 9,
            "september" to 9,
            "sep" to 9,
            "outubro" to 10,
            "out" to 10,
            "october" to 10,
            "oct" to 10,
            "novembro" to 11,
            "nov" to 11,
            "november" to 11,
            "dezembro" to 12,
            "dez" to 12,
            "december" to 12,
            "dec" to 12,
        )
    }
}
