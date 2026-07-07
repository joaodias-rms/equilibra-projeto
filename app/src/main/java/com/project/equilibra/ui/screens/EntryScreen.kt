package com.project.equilibra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForDisplay
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.EntryFormState
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    state: EntryFormState,
    categories: List<CashFlowCategory>,
    onAmountChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onTypeChange: (CashFlowType) -> Unit,
    onCategoryChange: (CashFlowCategory) -> Unit,
    onNewCategoryNameChange: (String) -> Unit,
    onCreateCategoryClick: () -> Unit,
    onReceiptChange: (String) -> Unit,
    onRecurringChange: (Boolean) -> Unit,
    onRecurrenceEndDateEnabledChange: (Boolean) -> Unit,
    onRecurrenceEndDateChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onCancelEditingClick: () -> Unit,
    onStatementClick: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showRecurrenceEndDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = if (state.isEditing) "Editar lançamento" else "Novo lançamento",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Registre receitas e despesas para acompanhar seu fluxo de caixa.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

            OutlinedTextField(
                value = state.amount,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Valor") },
                prefix = { Text("R$") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Descrição") },
                placeholder = { Text("Ex.: Salário, Aluguel") },
                singleLine = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.date,
                    onValueChange = onDateChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("Data") },
                    placeholder = { Text("dd/mm/aaaa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.padding(top = 8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp),
                ) {
                    Text("Escolher")
                }
            }

            Text(
                text = "Tipo",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.type == CashFlowType.Income,
                    onClick = { onTypeChange(CashFlowType.Income) },
                    label = { Text("Receita") },
                )
                FilterChip(
                    selected = state.type == CashFlowType.Expense,
                    onClick = { onTypeChange(CashFlowType.Expense) },
                    label = { Text("Despesa") },
                )
            }

            CategoryDropdown(
                categories = categories,
                selectedCategory = state.category,
                onCategoryChange = onCategoryChange,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.newCategoryName,
                    onValueChange = onNewCategoryNameChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("Nova categoria") },
                    placeholder = { Text("Ex.: Pets") },
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = onCreateCategoryClick,
                    modifier = Modifier.padding(top = 8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp),
                ) {
                    Text("Adicionar")
                }
            }

            OutlinedTextField(
                value = state.receipt,
                onValueChange = onReceiptChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Comprovante") },
                placeholder = { Text("Ex.: nota fiscal, link ou código") },
                minLines = 2,
            )

            RecurrenceFields(
                isRecurring = state.isRecurring,
                hasEndDate = state.hasRecurrenceEndDate,
                endDate = state.recurrenceEndDate,
                onRecurringChange = onRecurringChange,
                onEndDateEnabledChange = onRecurrenceEndDateEnabledChange,
                onEndDateChange = onRecurrenceEndDateChange,
                onPickEndDateClick = { showRecurrenceEndDatePicker = true },
            )

            state.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            state.successMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = onSaveClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isEditing) "Atualizar" else "Salvar")
            }
            if (state.isEditing) {
                OutlinedButton(
                    onClick = onCancelEditingClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Cancelar edição")
                }
            }
            OutlinedButton(
                onClick = onStatementClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Exibir extrato")
            }
    }

    if (showDatePicker) {
        FinanceDatePickerDialog(
            onDismiss = { showDatePicker = false },
            onDateSelected = { selectedDate ->
                onDateChange(formatDateForDisplay(selectedDate))
                showDatePicker = false
            },
        )
    }

    if (showRecurrenceEndDatePicker) {
        FinanceDatePickerDialog(
            onDismiss = { showRecurrenceEndDatePicker = false },
            onDateSelected = { selectedDate ->
                onRecurrenceEndDateChange(formatDateForDisplay(selectedDate))
                showRecurrenceEndDatePicker = false
            },
        )
    }
}

@Composable
private fun RecurrenceFields(
    isRecurring: Boolean,
    hasEndDate: Boolean,
    endDate: String,
    onRecurringChange: (Boolean) -> Unit,
    onEndDateEnabledChange: (Boolean) -> Unit,
    onEndDateChange: (String) -> Unit,
    onPickEndDateClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Recorrência mensal", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Cria próximas ocorrências automaticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = isRecurring,
                onCheckedChange = onRecurringChange,
            )
        }

        if (isRecurring) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = hasEndDate,
                    onCheckedChange = onEndDateEnabledChange,
                )
                Column {
                    Text("Prazo definido", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (hasEndDate) "Gerar até a data final." else "Gerar próximos 12 meses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (hasEndDate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = onEndDateChange,
                        modifier = Modifier.weight(1f),
                        label = { Text("Data final") },
                        placeholder = { Text("dd/mm/aaaa") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        singleLine = true,
                    )
                    OutlinedButton(
                        onClick = onPickEndDateClick,
                        modifier = Modifier.padding(top = 8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp),
                    ) {
                        Text("Escolher")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
    categories: List<CashFlowCategory>,
    selectedCategory: CashFlowCategory,
    onCategoryChange: (CashFlowCategory) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedCategory.label,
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
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label) },
                    onClick = {
                        onCategoryChange(category)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinanceDatePickerDialog(
    onDismiss: () -> Unit,
    onDateSelected: (java.time.LocalDate) -> Unit,
) {
    val datePickerState = rememberDatePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val selectedDate = Instant
                            .ofEpochMilli(selectedMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(selectedDate)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("Selecionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}

@Preview
@Composable
private fun EntryScreenPreview() {
    EquilibraTheme {
        Surface {
            EntryScreen(
                state = EntryFormState(),
                categories = CashFlowCategory.defaultCategories,
                onAmountChange = {},
                onDescriptionChange = {},
                onDateChange = {},
                onTypeChange = {},
                onCategoryChange = {},
                onNewCategoryNameChange = {},
                onCreateCategoryClick = {},
                onReceiptChange = {},
                onRecurringChange = {},
                onRecurrenceEndDateEnabledChange = {},
                onRecurrenceEndDateChange = {},
                onSaveClick = {},
                onCancelEditingClick = {},
                onStatementClick = {},
            )
        }
    }
}
