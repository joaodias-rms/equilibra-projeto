package com.project.equilibra.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowPeriodFilter
import com.project.equilibra.domain.CashFlowSortOption
import com.project.equilibra.domain.CashFlowSummary
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.CategorySummary
import com.project.equilibra.domain.formatDateForDisplay
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.domain.label
import com.project.equilibra.ui.theme.EquilibraExpenseContainerDark
import com.project.equilibra.ui.theme.EquilibraExpenseContainerLight
import com.project.equilibra.ui.theme.EquilibraExpenseDark
import com.project.equilibra.ui.theme.EquilibraExpenseLight
import com.project.equilibra.ui.theme.EquilibraIncomeContainerDark
import com.project.equilibra.ui.theme.EquilibraIncomeContainerLight
import com.project.equilibra.ui.theme.EquilibraIncomeDark
import com.project.equilibra.ui.theme.EquilibraIncomeLight
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.StatementFilterState
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementScreen(
    entries: List<CashFlowEntry>,
    summary: CashFlowSummary,
    categorySummaries: List<CategorySummary>,
    categories: List<CashFlowCategory>,
    filters: StatementFilterState,
    isLoading: Boolean,
    onPeriodFilterChange: (CashFlowPeriodFilter) -> Unit,
    onCustomStartDateFilterChange: (String) -> Unit,
    onCustomEndDateFilterChange: (String) -> Unit,
    onCategoryFilterChange: (CashFlowCategory?) -> Unit,
    onTypeFilterChange: (CashFlowType?) -> Unit,
    onMinAmountFilterChange: (String) -> Unit,
    onMaxAmountFilterChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (CashFlowSortOption) -> Unit,
    onClearFiltersClick: () -> Unit,
    onExportCsvClick: () -> String,
    onEditClick: (CashFlowEntry) -> Unit,
    onDeleteClick: (Long) -> Unit,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    var entryPendingDeletion by remember { mutableStateOf<CashFlowEntry?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SummaryHeader(summary = summary)
        }

        item {
            OutlinedButton(onClick = onBackClick, modifier = Modifier.fillMaxWidth()) {
                Text("Novo lançamento")
            }
        }

        item {
            StatementFilters(
                filters = filters,
                categories = categories,
                onPeriodFilterChange = onPeriodFilterChange,
                onCustomStartDateFilterChange = onCustomStartDateFilterChange,
                onCustomEndDateFilterChange = onCustomEndDateFilterChange,
                onCategoryFilterChange = onCategoryFilterChange,
                onTypeFilterChange = onTypeFilterChange,
                onMinAmountFilterChange = onMinAmountFilterChange,
                onMaxAmountFilterChange = onMaxAmountFilterChange,
                onSearchQueryChange = onSearchQueryChange,
                onSortOptionChange = onSortOptionChange,
                onClearFiltersClick = onClearFiltersClick,
            )
        }

        item {
            DashboardSection(
                entriesCount = entries.size,
                categorySummaries = categorySummaries,
                onExportCsvClick = {
                    shareCsv(
                        context = context,
                        csvContent = onExportCsvClick(),
                    )
                },
            )
        }

        when {
            isLoading -> item { Text("Carregando lançamentos...") }
            entries.isEmpty() -> item { EmptyStatement() }
            else -> items(entries, key = { it.id }) { entry ->
                EntryCard(
                    entry = entry,
                    onEditClick = onEditClick,
                    onDeleteClick = { entryPendingDeletion = entry },
                )
            }
        }
    }

    entryPendingDeletion?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryPendingDeletion = null },
            title = { Text("Excluir lançamento") },
            text = { Text("Deseja excluir \"${entry.description}\"? Esta ação não pode ser desfeita.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClick(entry.id)
                        entryPendingDeletion = null
                    },
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDeletion = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SummaryHeader(summary: CashFlowSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Saldo do período",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = formatMoney(summary.balanceInCents),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Receitas: ${formatMoney(summary.totalIncomeInCents)}")
                Text("Despesas: ${formatMoney(summary.totalExpenseInCents)}")
            }
        }
    }
}

@Composable
private fun StatementFilters(
    filters: StatementFilterState,
    categories: List<CashFlowCategory>,
    onPeriodFilterChange: (CashFlowPeriodFilter) -> Unit,
    onCustomStartDateFilterChange: (String) -> Unit,
    onCustomEndDateFilterChange: (String) -> Unit,
    onCategoryFilterChange: (CashFlowCategory?) -> Unit,
    onTypeFilterChange: (CashFlowType?) -> Unit,
    onMinAmountFilterChange: (String) -> Unit,
    onMaxAmountFilterChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (CashFlowSortOption) -> Unit,
    onClearFiltersClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Filtros", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = filters.summaryLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Recolher" else "Expandir")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = filters.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar por nome") },
                        singleLine = true,
                    )
                    PeriodDropdown(
                        selectedPeriod = filters.period,
                        onPeriodFilterChange = onPeriodFilterChange,
                    )
                    SortDropdown(
                        selectedSortOption = filters.sortOption,
                        onSortOptionChange = onSortOptionChange,
                    )
                    if (filters.period == CashFlowPeriodFilter.Custom) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = filters.customStartDate,
                                onValueChange = onCustomStartDateFilterChange,
                                modifier = Modifier.weight(1f),
                                label = { Text("Início") },
                                placeholder = { Text("dd/mm/aaaa") },
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = filters.customEndDate,
                                onValueChange = onCustomEndDateFilterChange,
                                modifier = Modifier.weight(1f),
                                label = { Text("Fim") },
                                placeholder = { Text("dd/mm/aaaa") },
                                singleLine = true,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryFilterDropdown(
                            categories = categories,
                            selectedCategory = filters.category,
                            onCategoryFilterChange = onCategoryFilterChange,
                            modifier = Modifier.weight(1f),
                        )
                        TypeFilterDropdown(
                            selectedType = filters.type,
                            onTypeFilterChange = onTypeFilterChange,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = filters.minAmount,
                            onValueChange = onMinAmountFilterChange,
                            modifier = Modifier.weight(1f),
                            label = { Text("Valor mín.") },
                            prefix = { Text("R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = filters.maxAmount,
                            onValueChange = onMaxAmountFilterChange,
                            modifier = Modifier.weight(1f),
                            label = { Text("Valor máx.") },
                            prefix = { Text("R$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                        )
                    }
                    filters.errorMessage?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = onClearFiltersClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Limpar filtros")
                    }
                }
            }

            if (!expanded && filters.errorMessage != null) {
                Text(
                    text = filters.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun DashboardSection(
    entriesCount: Int,
    categorySummaries: List<CategorySummary>,
    onExportCsvClick: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Dashboard", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$entriesCount lançamento(s) no extrato",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onExportCsvClick) {
                    Text("Exportar CSV")
                }
            }
            if (categorySummaries.isEmpty()) {
                Text(
                    text = "Sem despesas no período filtrado.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(
                    text = "Despesas por categoria",
                    style = MaterialTheme.typography.titleSmall,
                )
                categorySummaries.take(5).forEach { categorySummary ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(categorySummary.category.label)
                        Text(formatMoney(categorySummary.totalInCents))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDropdown(
    selectedPeriod: CashFlowPeriodFilter,
    onPeriodFilterChange: (CashFlowPeriodFilter) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedPeriod.label,
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text("Período") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            CashFlowPeriodFilter.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(period.label) },
                    onClick = {
                        onPeriodFilterChange(period)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortDropdown(
    selectedSortOption: CashFlowSortOption,
    onSortOptionChange: (CashFlowSortOption) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedSortOption.label,
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text("Ordenar por") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            CashFlowSortOption.entries.forEach { sortOption ->
                DropdownMenuItem(
                    text = { Text(sortOption.label) },
                    onClick = {
                        onSortOptionChange(sortOption)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterDropdown(
    categories: List<CashFlowCategory>,
    selectedCategory: CashFlowCategory?,
    onCategoryFilterChange: (CashFlowCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedCategory?.label ?: "Todas",
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text("Categoria") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("Todas") },
                onClick = {
                    onCategoryFilterChange(null)
                    expanded = false
                },
            )
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label) },
                    onClick = {
                        onCategoryFilterChange(category)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeFilterDropdown(
    selectedType: CashFlowType?,
    onTypeFilterChange: (CashFlowType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedType?.label() ?: "Todos",
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text("Tipo") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("Todos") },
                onClick = {
                    onTypeFilterChange(null)
                    expanded = false
                },
            )
            CashFlowType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.label()) },
                    onClick = {
                        onTypeFilterChange(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: CashFlowEntry,
    onEditClick: (CashFlowEntry) -> Unit,
    onDeleteClick: (Long) -> Unit,
) {
    val isIncome = entry.type == CashFlowType.Income
    val isDarkTheme = isSystemInDarkTheme()
    val accentColor = when {
        isIncome && isDarkTheme -> EquilibraIncomeDark
        isIncome -> EquilibraIncomeLight
        isDarkTheme -> EquilibraExpenseDark
        else -> EquilibraExpenseLight
    }
    val backgroundColor = when {
        isIncome && isDarkTheme -> EquilibraIncomeContainerDark
        isIncome -> EquilibraIncomeContainerLight
        isDarkTheme -> EquilibraExpenseContainerDark
        else -> EquilibraExpenseContainerLight
    }
    val sign = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .background(backgroundColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = sign,
                        style = MaterialTheme.typography.titleLarge,
                        color = accentColor,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatDateForDisplay(entry.date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "$sign ${formatMoney(entry.amountInCents)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(entry.type.label()) },
                )
                AssistChip(
                    onClick = {},
                    label = { Text(entry.category.label) },
                )
            }
            if (entry.receipt.isNotBlank()) {
                Text(
                    text = "Comprovante: ${entry.receipt}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { onEditClick(entry) }) {
                    Text("Editar")
                }
                TextButton(onClick = { onDeleteClick(entry.id) }) {
                    Text("Excluir")
                }
            }
        }
    }
}

@Composable
private fun EmptyStatement() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Nenhum lançamento encontrado.",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Cadastre uma movimentação ou ajuste os filtros do extrato.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun StatementFilterState.summaryLabel(): String {
    val activeFilters = buildList {
        add(period.label)
        category?.let { add(it.label) }
        type?.let { add(it.label()) }
        if (searchQuery.isNotBlank()) add("Busca: $searchQuery")
        if (minAmount.isNotBlank()) add("Mín. R$ $minAmount")
        if (maxAmount.isNotBlank()) add("Máx. R$ $maxAmount")
        if (period == CashFlowPeriodFilter.Custom) {
            val start = customStartDate.ifBlank { "..." }
            val end = customEndDate.ifBlank { "..." }
            add("$start a $end")
        }
    }

    return activeFilters.joinToString(separator = " • ")
}

private fun shareCsv(context: android.content.Context, csvContent: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "extrato-equilibra.csv")
        putExtra(Intent.EXTRA_TEXT, csvContent)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Exportar extrato CSV"))
}

@Preview
@Composable
private fun StatementScreenPreview() {
    EquilibraTheme {
        Surface {
            StatementScreen(
                entries = listOf(
                    CashFlowEntry(
                        id = 1,
                        amountInCents = 350000,
                        description = "Salário",
                        date = LocalDate.now(),
                        type = CashFlowType.Income,
                        category = CashFlowCategory.Salary,
                        receipt = "Holerite",
                    ),
                    CashFlowEntry(
                        id = 2,
                        amountInCents = 120000,
                        description = "Aluguel",
                        date = LocalDate.now(),
                        type = CashFlowType.Expense,
                        category = CashFlowCategory.Bills,
                        receipt = "",
                    ),
                ),
                summary = CashFlowSummary(350000, 120000),
                categorySummaries = listOf(CategorySummary(CashFlowCategory.Bills, 120000)),
                categories = CashFlowCategory.defaultCategories,
                filters = StatementFilterState(),
                isLoading = false,
                onPeriodFilterChange = {},
                onCustomStartDateFilterChange = {},
                onCustomEndDateFilterChange = {},
                onCategoryFilterChange = {},
                onTypeFilterChange = {},
                onMinAmountFilterChange = {},
                onMaxAmountFilterChange = {},
                onSearchQueryChange = {},
                onSortOptionChange = {},
                onClearFiltersClick = {},
                onExportCsvClick = { "" },
                onEditClick = {},
                onDeleteClick = {},
                onBackClick = {},
            )
        }
    }
}
