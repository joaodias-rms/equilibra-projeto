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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForDisplay
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.BalanceProjectionPoint
import com.project.equilibra.viewmodel.BudgetStatus
import com.project.equilibra.viewmodel.FinancialGoalState
import com.project.equilibra.viewmodel.PlanningAlert
import com.project.equilibra.viewmodel.PlanningAlertSeverity
import com.project.equilibra.viewmodel.PlanningDashboardState
import java.time.LocalDate

private enum class PlanningTab(val label: String) {
    Goals("Metas"),
    Planning("Planejamento"),
}

@Composable
fun PlanningScreen(
    state: PlanningDashboardState,
) {
    var selectedTab by remember { mutableStateOf(PlanningTab.Goals) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Metas e Planejamento",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                PlanningTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label) },
                    )
                }
            }
        }

        when (selectedTab) {
            PlanningTab.Goals -> GoalsContent(state = state)
            PlanningTab.Planning -> PlanningContent(state = state)
        }
    }
}

@Composable
private fun GoalsContent(state: PlanningDashboardState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SummaryCard(
                title = "Resumo geral",
                primary = "${state.goals.size} meta(s) ativa(s)",
                secondary = "Saldo previsto: ${formatMoney(state.expectedBalanceInCents)}",
            )
        }
        state.mainGoal?.let { goal ->
            item {
                GoalCard(title = "Meta principal", goal = goal)
            }
        }
        item {
            SectionCard(title = "Lista de metas") {
                if (state.goals.isEmpty()) {
                    MutedText("Nenhuma meta cadastrada.")
                } else {
                    state.goals.forEach { goal ->
                        GoalProgressLine(goal = goal)
                    }
                }
            }
        }
        item {
            GoalCard(title = "Reserva de emergência", goal = state.emergencyReserve)
        }
        item {
            SectionCard(title = "Criar meta") {
                Text(
                    text = "Exemplo: guardar ${formatMoney(500_000)} para uma viagem.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = {}) {
                    Text("Nova meta")
                }
            }
        }
    }
}

@Composable
private fun PlanningContent(state: PlanningDashboardState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SummaryCard(
                title = "Saldo previsto",
                primary = formatMoney(state.expectedBalanceInCents),
                secondary = "Considera lançamentos recorrentes e agendados.",
            )
        }
        item {
            BudgetCard(title = "Orçamento geral", budget = state.generalBudget)
        }
        item {
            SectionCard(title = "Orçamento por categoria") {
                state.categoryBudgets.forEach { budget ->
                    BudgetProgressLine(budget = budget)
                }
            }
        }
        item {
            SectionCard(title = "Alertas") {
                if (state.alerts.isEmpty()) {
                    MutedText("Nenhum limite próximo ou ultrapassado.")
                } else {
                    state.alerts.forEach { alert ->
                        AlertLine(alert = alert)
                    }
                }
            }
        }
        item {
            SectionCard(title = "Próximos lançamentos") {
                if (state.upcomingEntries.isEmpty()) {
                    MutedText("Nenhum lançamento agendado.")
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
            SectionCard(title = "Projeção futura") {
                state.projection.forEach { point ->
                    ProjectionLine(point = point)
                }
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
        if (goal.description.isNotBlank()) {
            MutedText(goal.description)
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
            Text(goal.title, style = MaterialTheme.typography.bodyLarge)
            Text("${(goal.progress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier.fillMaxWidth(),
        )
        MutedText("${formatMoney(goal.currentInCents)} de ${formatMoney(goal.targetInCents)}")
    }
}

@Composable
private fun BudgetCard(
    title: String,
    budget: BudgetStatus,
) {
    SectionCard(title = title) {
        BudgetProgressLine(budget = budget)
    }
}

@Composable
private fun BudgetProgressLine(budget: BudgetStatus) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(budget.title, style = MaterialTheme.typography.bodyLarge)
            Text("${(budget.usage * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { budget.usage.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        MutedText("${formatMoney(budget.spentInCents)} de ${formatMoney(budget.limitInCents)}")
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
        Text(alert.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = color)
        MutedText(alert.message)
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
            )
        }
    }
}
