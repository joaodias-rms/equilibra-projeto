package com.project.equilibra.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.equilibra.data.local.CashFlowDatabaseHelper
import com.project.equilibra.ui.screens.EntryScreen
import com.project.equilibra.ui.screens.StatementScreen
import com.project.equilibra.viewmodel.CashFlowViewModel

private enum class AppScreen {
    Entry,
    Statement,
}

@Composable
fun FinanceFlowApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) {
        CashFlowDatabaseHelper(context)
    }
    val viewModel: CashFlowViewModel = viewModel(
        factory = CashFlowViewModel.Factory(repository),
    )
    val uiState by viewModel.uiState.collectAsState()
    var currentScreen by remember { mutableStateOf(AppScreen.Entry) }

    when (currentScreen) {
        AppScreen.Entry -> EntryScreen(
            state = uiState.form,
            onAmountChange = viewModel::onAmountChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onDateChange = viewModel::onDateChange,
            onTypeChange = viewModel::onTypeChange,
            onCategoryChange = viewModel::onCategoryChange,
            onReceiptChange = viewModel::onReceiptChange,
            onSaveClick = viewModel::saveEntry,
            onCancelEditingClick = viewModel::cancelEditing,
            onStatementClick = {
                viewModel.refreshEntries()
                currentScreen = AppScreen.Statement
            },
        )

        AppScreen.Statement -> StatementScreen(
            entries = uiState.filteredEntries,
            summary = uiState.filteredSummary,
            categorySummaries = uiState.categorySummaries,
            filters = uiState.filters,
            isLoading = uiState.isLoading,
            onPeriodFilterChange = viewModel::onPeriodFilterChange,
            onCustomStartDateFilterChange = viewModel::onCustomStartDateFilterChange,
            onCustomEndDateFilterChange = viewModel::onCustomEndDateFilterChange,
            onCategoryFilterChange = viewModel::onCategoryFilterChange,
            onTypeFilterChange = viewModel::onTypeFilterChange,
            onMinAmountFilterChange = viewModel::onMinAmountFilterChange,
            onMaxAmountFilterChange = viewModel::onMaxAmountFilterChange,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onSortOptionChange = viewModel::onSortOptionChange,
            onClearFiltersClick = viewModel::clearFilters,
            onExportCsvClick = viewModel::exportFilteredEntriesToCsv,
            onEditClick = { entry ->
                viewModel.startEditing(entry)
                currentScreen = AppScreen.Entry
            },
            onDeleteClick = viewModel::deleteEntry,
            onBackClick = { currentScreen = AppScreen.Entry },
        )
    }
}
