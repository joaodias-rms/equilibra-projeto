package com.project.equilibra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.project.equilibra.R
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForDisplay
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.ui.localizedLabel
import com.project.equilibra.ui.localizedMessage
import com.project.equilibra.ui.localizedTitle
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.BalanceProjectionPoint
import com.project.equilibra.viewmodel.BudgetStatus
import com.project.equilibra.viewmodel.FinancialGoalState
import com.project.equilibra.viewmodel.GoalType
import com.project.equilibra.viewmodel.PlanningBudgetFormState
import com.project.equilibra.viewmodel.PlanningAlert
import com.project.equilibra.viewmodel.PlanningAlertSeverity
import com.project.equilibra.viewmodel.PlanningDashboardState
import java.time.LocalDate

private enum class PlanningTab(val labelRes: Int) {
    Goals(R.string.goals_tab),
    Planning(R.string.planning_tab),
}

@Composable
fun PlanningScreen(
    state: PlanningDashboardState,
    budgetForm: PlanningBudgetFormState,
    onCreateGoalClick: () -> Unit,
    onGeneralBudgetLimitChange: (String) -> Unit,
    onCategoryBudgetLimitChange: (CashFlowCategory, String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(PlanningTab.Goals) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.planning_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                PlanningTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        }

        when (selectedTab) {
            PlanningTab.Goals -> GoalsContent(
                state = state,
                onCreateGoalClick = onCreateGoalClick,
            )
            PlanningTab.Planning -> PlanningContent(
                state = state,
                budgetForm = budgetForm,
                onGeneralBudgetLimitChange = onGeneralBudgetLimitChange,
                onCategoryBudgetLimitChange = onCategoryBudgetLimitChange,
            )
        }
    }
}

@Composable
private fun GoalsContent(
    state: PlanningDashboardState,
    onCreateGoalClick: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SummaryCard(
                title = stringResource(R.string.general_summary),
                primary = stringResource(R.string.active_goals_count, state.goals.size),
                secondary = stringResource(R.string.expected_balance_label, formatMoney(state.expectedBalanceInCents)),
            )
        }
        if (state.goals.isEmpty()) {
            item {
                EmptyGoalsCard(onCreateGoalClick = onCreateGoalClick)
            }
            state.suggestedGoal?.let { goal ->
                item {
                    GoalCard(title = stringResource(R.string.suggested_goal), goal = goal)
                }
            }
        } else {
            state.mainGoal?.let { goal ->
                item {
                    GoalCard(title = stringResource(R.string.main_goal), goal = goal)
                }
            }
            item {
                SectionCard(title = stringResource(R.string.goals_list)) {
                    state.goals.forEach { goal ->
                        GoalProgressLine(goal = goal)
                    }
                }
            }
        }
        item {
            GoalCard(title = stringResource(R.string.emergency_reserve), goal = state.emergencyReserve)
        }
        item {
            SectionCard(title = stringResource(R.string.create_goal)) {
                Text(
                    text = stringResource(R.string.create_goal_example, formatMoney(500_000)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onCreateGoalClick) {
                    Text(stringResource(R.string.new_goal))
                }
            }
        }
    }
}

@Composable
private fun PlanningContent(
    state: PlanningDashboardState,
    budgetForm: PlanningBudgetFormState,
    onGeneralBudgetLimitChange: (String) -> Unit,
    onCategoryBudgetLimitChange: (CashFlowCategory, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SummaryCard(
                title = stringResource(R.string.expected_balance),
                primary = formatMoney(state.expectedBalanceInCents),
                secondary = stringResource(R.string.expected_balance_description),
            )
        }
        item {
            BudgetCard(
                title = stringResource(R.string.general_budget),
                budget = state.generalBudget,
                limitValue = budgetForm.generalLimit.ifBlank { state.generalBudget.limitInCents.toMoneyInput() },
                onLimitChange = onGeneralBudgetLimitChange,
            )
        }
        item {
            SectionCard(title = stringResource(R.string.budget_by_category)) {
                state.categoryBudgets.forEach { budget ->
                    BudgetProgressLine(
                        budget = budget,
                        limitValue = budget.category
                            ?.let { category -> budgetForm.categoryLimits[category.id] }
                            .orEmpty()
                            .ifBlank { budget.limitInCents.toMoneyInput() },
                        onLimitChange = { value ->
                            budget.category?.let { category ->
                                onCategoryBudgetLimitChange(category, value)
                            }
                        },
                    )
                }
            }
        }
        item {
            SectionCard(title = stringResource(R.string.alerts)) {
                if (state.alerts.isEmpty()) {
                    MutedText(stringResource(R.string.no_alerts))
                } else {
                    state.alerts.forEach { alert ->
                        AlertLine(alert = alert)
                    }
                }
            }
        }
        item {
            SectionCard(title = stringResource(R.string.upcoming_entries)) {
                if (state.upcomingEntries.isEmpty()) {
                    MutedText(stringResource(R.string.no_scheduled_entry))
                } else {
                    state.upcomingEntries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(entry.description, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${formatDateForDisplay(entry.date)} · ${formatMoney(entry.amountInCents)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionCard(title = stringResource(R.string.future_projection)) {
                state.projection.forEach { point ->
                    ProjectionLine(point = point)
                }
            }
        }
    }
}

@Composable
private fun EmptyGoalsCard(
    onCreateGoalClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.empty_goals_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.empty_goals_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )
            OutlinedButton(onClick = onCreateGoalClick) {
                Text(stringResource(R.string.new_goal))
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    primary: String,
    secondary: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(primary, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(secondary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun GoalCard(
    title: String,
    goal: FinancialGoalState,
) {
    SectionCard(title = title) {
        GoalProgressLine(goal = goal)
        val description = goal.localizedDescription()
        if (description.isNotBlank()) {
            MutedText(description)
        }
    }
}

@Composable
private fun GoalProgressLine(goal: FinancialGoalState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(goal.localizedTitle(), style = MaterialTheme.typography.bodyLarge)
            Text("${(goal.progress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier.fillMaxWidth(),
        )
        MutedText(stringResource(R.string.progress_of, formatMoney(goal.currentInCents), formatMoney(goal.targetInCents)))
    }
}

@Composable
private fun FinancialGoalState.localizedTitle(): String =
    when {
        type == GoalType.EmergencyReserve -> stringResource(R.string.emergency_reserve)
        type == GoalType.Trip && title == "Viagem" -> stringResource(R.string.goal_trip_default_title)
        else -> title
    }

@Composable
private fun FinancialGoalState.localizedDescription(): String =
    when {
        type == GoalType.EmergencyReserve -> stringResource(R.string.emergency_reserve_description)
        type == GoalType.Trip && description == "Guardar R$ 5.000 para uma viagem." ->
            stringResource(R.string.goal_trip_default_description, formatMoney(targetInCents))
        else -> description
    }

@Composable
private fun BudgetCard(
    title: String,
    budget: BudgetStatus,
    limitValue: String,
    onLimitChange: (String) -> Unit,
) {
    SectionCard(title = title) {
        BudgetProgressLine(
            budget = budget,
            limitValue = limitValue,
            onLimitChange = onLimitChange,
        )
    }
}

@Composable
private fun BudgetProgressLine(
    budget: BudgetStatus,
    limitValue: String,
    onLimitChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(budget.category?.localizedLabel() ?: budget.title, style = MaterialTheme.typography.bodyLarge)
            Text("${(budget.usage * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { budget.usage.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        MutedText(stringResource(R.string.progress_of, formatMoney(budget.spentInCents), formatMoney(budget.limitInCents)))
        OutlinedTextField(
            value = limitValue,
            onValueChange = onLimitChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.monthly_budget_limit)) },
            prefix = { Text(stringResource(R.string.currency_prefix)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

@Composable
private fun AlertLine(alert: PlanningAlert) {
    val color = when (alert.severity) {
        PlanningAlertSeverity.Critical -> MaterialTheme.colorScheme.error
        PlanningAlertSeverity.Warning -> MaterialTheme.colorScheme.tertiary
        PlanningAlertSeverity.Info -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(alert.localizedTitle(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = color)
        MutedText(alert.localizedMessage())
    }
}

@Composable
private fun ProjectionLine(point: BalanceProjectionPoint) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(point.label.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge)
        Text(formatMoney(point.balanceInCents), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun Long.toMoneyInput(): String =
    formatMoney(this)
        .replace("R$", "")
        .replace("$", "")
        .trim()

@Preview
@Composable
private fun PlanningScreenPreview() {
    EquilibraTheme {
        Surface {
            PlanningScreen(
                state = PlanningDashboardState(
                    goals = listOf(
                        FinancialGoalState("Viagem", 500_000, 220_000, "Guardar R$ 5.000 para uma viagem."),
                    ),
                    mainGoal = FinancialGoalState("Viagem", 500_000, 220_000),
                    emergencyReserve = FinancialGoalState("Reserva de emergência", 900_000, 220_000),
                    expectedBalanceInCents = 284_050,
                    generalBudget = BudgetStatus("Orçamento geral", 380_000, 310_000),
                    categoryBudgets = listOf(
                        BudgetStatus("Alimentação", 80_000, 72_000, CashFlowCategory.Food),
                        BudgetStatus("Lazer", 30_000, 18_000, CashFlowCategory.Leisure),
                    ),
                    alerts = listOf(
                        PlanningAlert("Alimentação perto do limite", "Uso atual em 90% do orçamento mensal.", PlanningAlertSeverity.Warning),
                    ),
                    upcomingEntries = listOf(
                        CashFlowEntry(
                            id = 1,
                            amountInCents = 3990,
                            description = "Netflix",
                            date = LocalDate.now(),
                            type = CashFlowType.Expense,
                            category = CashFlowCategory.Leisure,
                            receipt = "",
                        ),
                    ),
                    projection = listOf(
                        BalanceProjectionPoint("jul.", 284_050),
                        BalanceProjectionPoint("ago.", 244_150),
                    ),
                ),
                budgetForm = PlanningBudgetFormState(),
                onCreateGoalClick = {},
                onGeneralBudgetLimitChange = {},
                onCategoryBudgetLimitChange = { _, _ -> },
            )
        }
    }
}
