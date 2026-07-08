package com.project.equilibra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.equilibra.R
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowSummary
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.CategorySummary
import com.project.equilibra.domain.formatMoney
import com.project.equilibra.ui.localizedLabel
import com.project.equilibra.ui.localizedMessage
import com.project.equilibra.ui.localizedTitle
import com.project.equilibra.ui.theme.EquilibraExpenseDark
import com.project.equilibra.ui.theme.EquilibraExpenseLight
import com.project.equilibra.ui.theme.EquilibraIncomeDark
import com.project.equilibra.ui.theme.EquilibraIncomeLight
import com.project.equilibra.ui.theme.EquilibraTheme
import com.project.equilibra.viewmodel.HomeDashboardState
import com.project.equilibra.viewmodel.PlanningAlert
import com.project.equilibra.viewmodel.PlanningAlertSeverity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    userName: String,
    state: HomeDashboardState,
    onNewTransactionClick: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BalanceCard(
                userName = userName,
                availableBalanceInCents = state.availableSummary.balanceInCents,
                onNewTransactionClick = onNewTransactionClick,
            )
        }
        item {
            MonthlySummaryRow(summary = state.monthlySummary)
        }
        if (state.budgetAlerts.isNotEmpty()) {
            item {
                HomeSection(title = stringResource(R.string.budget_alerts)) {
                    state.budgetAlerts.forEach { alert ->
                        AlertLine(alert = alert)
                    }
                }
            }
        }
        item {
            HomeSection(title = stringResource(R.string.upcoming_payments)) {
                if (state.upcomingPayments.isEmpty()) {
                    EmptyText(stringResource(R.string.no_upcoming_payment))
                } else {
                    state.upcomingPayments.forEach { entry ->
                        HomeLine(
                            title = entry.description,
                            middle = entry.date.homeDateLabel(),
                            trailing = formatMoney(entry.amountInCents),
                        )
                    }
                }
            }
        }
        item {
            HomeSection(title = stringResource(R.string.top_expenses)) {
                if (state.topExpenses.isEmpty()) {
                    EmptyText(stringResource(R.string.no_month_expense))
                } else {
                    state.topExpenses.forEach { summary ->
                            HomeLine(
                                title = summary.category.localizedLabel(),
                            trailing = formatMoney(summary.totalInCents),
                        )
                    }
                }
            }
        }
        item {
            HomeSection(title = stringResource(R.string.latest_movements)) {
                if (state.latestEntries.isEmpty()) {
                    EmptyText(stringResource(R.string.no_movements))
                } else {
                    state.latestEntries.forEach { entry ->
                        MovementLine(entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(
    userName: String,
    availableBalanceInCents: Long,
    onNewTransactionClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.hello_user, userName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column {
                Text(
                    text = stringResource(R.string.available_balance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
                Text(
                    text = formatMoney(availableBalanceInCents),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Button(
                onClick = onNewTransactionClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.new_transaction_plus))
            }
        }
    }
}

@Composable
private fun MonthlySummaryRow(summary: CashFlowSummary) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MonthlySummaryCard(
            title = stringResource(R.string.monthly_income),
            amountInCents = summary.totalIncomeInCents,
            color = if (isSystemInDarkTheme()) EquilibraIncomeDark else EquilibraIncomeLight,
            modifier = Modifier.weight(1f),
        )
        MonthlySummaryCard(
            title = stringResource(R.string.monthly_expense),
            amountInCents = summary.totalExpenseInCents,
            color = if (isSystemInDarkTheme()) EquilibraExpenseDark else EquilibraExpenseLight,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MonthlySummaryCard(
    title: String,
    amountInCents: Long,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMoney(amountInCents),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
        }
    }
}

@Composable
private fun HomeSection(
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            content()
        }
    }
}

@Composable
private fun HomeLine(
    title: String,
    middle: String? = null,
    trailing: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            middle?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun MovementLine(entry: CashFlowEntry) {
    val isIncome = entry.type == CashFlowType.Income
    val color = when {
        isIncome && isSystemInDarkTheme() -> EquilibraIncomeDark
        isIncome -> EquilibraIncomeLight
        isSystemInDarkTheme() -> EquilibraExpenseDark
        else -> EquilibraExpenseLight
    }
    val sign = if (isIncome) "+" else "-"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(entry.description, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = "$sign ${formatMoney(entry.amountInCents)}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = color,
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = alert.localizedTitle(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = color,
        )
        Text(
            text = alert.localizedMessage(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun LocalDate.homeDateLabel(): String =
    if (isEqual(LocalDate.now())) {
        stringResource(R.string.today)
    } else {
        format(DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault()))
    }

@Preview
@Composable
private fun HomeScreenPreview() {
    EquilibraTheme {
        Surface {
            HomeScreen(
                userName = "Usuário",
                state = HomeDashboardState(
                    availableSummary = CashFlowSummary(420000, 135950),
                    monthlySummary = CashFlowSummary(420000, 135950),
                    upcomingPayments = listOf(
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
                    topExpenses = listOf(
                        CategorySummary(CashFlowCategory.Food, 42000),
                        CategorySummary(CashFlowCategory.Transport, 21000),
                    ),
                    latestEntries = listOf(
                        CashFlowEntry(
                            id = 2,
                            amountInCents = 1840,
                            description = "Uber",
                            date = LocalDate.now(),
                            type = CashFlowType.Expense,
                            category = CashFlowCategory.Transport,
                            receipt = "",
                        ),
                    ),
                ),
                onNewTransactionClick = {},
            )
        }
    }
}
