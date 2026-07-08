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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.equilibra.R
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.ui.localizedLabel
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.GoalFormState
import com.project.equilibra.viewmodel.GoalPriority
import com.project.equilibra.viewmodel.GoalType

@Composable
fun GoalCreationScreen(
    state: GoalFormState,
    onTypeChange: (GoalType) -> Unit,
    onNameChange: (String) -> Unit,
    onTargetAmountChange: (String) -> Unit,
    onSavedAmountChange: (String) -> Unit,
    onDeadlineChange: (String) -> Unit,
    onNoDeadlineChange: (Boolean) -> Unit,
    onReminderChange: (String) -> Unit,
    onPriorityChange: (GoalPriority) -> Unit,
    onObservationChange: (String) -> Unit,
    onIconColorChange: (String) -> Unit,
    onCreateClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.goal_create_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedButton(onClick = onBackClick) {
                Text(stringResource(R.string.goal_back_to_planning))
            }
        }

        Text(
            text = stringResource(R.string.goal_objective_question),
            style = MaterialTheme.typography.titleMedium,
        )

        GoalTypeDropdown(
            selectedType = state.type,
            onTypeChange = onTypeChange,
        )

        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_name)) },
            placeholder = { Text(stringResource(R.string.goal_name_placeholder)) },
            singleLine = true,
        )

        OutlinedTextField(
            value = state.targetAmount,
            onValueChange = onTargetAmountChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_target_amount)) },
            prefix = { Text(stringResource(R.string.currency_prefix)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )

        OutlinedTextField(
            value = state.savedAmount,
            onValueChange = onSavedAmountChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_saved_amount)) },
            prefix = { Text(stringResource(R.string.currency_prefix)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.deadline,
                onValueChange = onDeadlineChange,
                modifier = Modifier.weight(1f),
                enabled = !state.noDeadline,
                label = { Text(stringResource(R.string.goal_deadline)) },
                placeholder = { Text(stringResource(R.string.goal_deadline_placeholder)) },
                singleLine = true,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.noDeadline,
                    onCheckedChange = onNoDeadlineChange,
                )
                Text(stringResource(R.string.goal_no_deadline))
            }
        }

        SummaryBlock(
            title = stringResource(R.string.goal_suggested_planning),
            text = state.suggestedMonthlyInCents?.let {
                stringResource(R.string.goal_suggested_monthly, formatMoney(it))
            } ?: stringResource(R.string.goal_suggested_without_deadline),
        )

        OutlinedTextField(
            value = state.reminder,
            onValueChange = onReminderChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_reminder)) },
            placeholder = { Text(stringResource(R.string.goal_reminder_placeholder)) },
            singleLine = true,
        )

        Text(
            text = stringResource(R.string.goal_add_details),
            style = MaterialTheme.typography.titleMedium,
        )

        PriorityDropdown(
            selectedPriority = state.priority,
            onPriorityChange = onPriorityChange,
        )

        OutlinedTextField(
            value = state.observation,
            onValueChange = onObservationChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_observation)) },
            placeholder = { Text(stringResource(R.string.goal_observation_placeholder)) },
            minLines = 2,
        )

        OutlinedTextField(
            value = state.iconColor,
            onValueChange = onIconColorChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.goal_icon_color)) },
            placeholder = { Text(stringResource(R.string.goal_icon_color_placeholder)) },
            singleLine = true,
        )

        SummaryBlock(
            title = stringResource(R.string.goal_summary),
            text = stringResource(R.string.goal_remaining_summary, formatMoney(state.remainingInCents)),
        )

        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Button(
            onClick = onCreateClick,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
        ) {
            Text(stringResource(R.string.goal_create_button))
        }
    }
}

@Composable
private fun SummaryBlock(
    title: String,
    text: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalTypeDropdown(
    selectedType: GoalType,
    onTypeChange: (GoalType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedType.localizedLabel(),
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text(stringResource(R.string.goal_type)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            GoalType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.localizedLabel()) },
                    onClick = {
                        onTypeChange(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityDropdown(
    selectedPriority: GoalPriority,
    onPriorityChange: (GoalPriority) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedPriority.localizedLabel(),
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            readOnly = true,
            label = { Text(stringResource(R.string.goal_priority)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            GoalPriority.entries.forEach { priority ->
                DropdownMenuItem(
                    text = { Text(priority.localizedLabel()) },
                    onClick = {
                        onPriorityChange(priority)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun GoalCreationScreenPreview() {
    EquilibraTheme {
        Surface {
            GoalCreationScreen(
                state = GoalFormState(
                    name = "Viagem para Gramado",
                    targetAmount = "5.000,00",
                    savedAmount = "500,00",
                    deadline = "Dezembro de 2026",
                    reminder = "Mensalmente, todo dia 5",
                    suggestedMonthlyInCents = 37500,
                    remainingInCents = 450000,
                ),
                onTypeChange = {},
                onNameChange = {},
                onTargetAmountChange = {},
                onSavedAmountChange = {},
                onDeadlineChange = {},
                onNoDeadlineChange = {},
                onReminderChange = {},
                onPriorityChange = {},
                onObservationChange = {},
                onIconColorChange = {},
                onCreateClick = {},
                onBackClick = {},
            )
        }
    }
}
