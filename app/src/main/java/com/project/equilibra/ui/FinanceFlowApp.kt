package com.project.equilibra.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.project.equilibra.R
import com.project.equilibra.auth.data.DisabledAuthRepository
import com.project.equilibra.auth.data.FirebaseAuthRepository
import com.project.equilibra.data.local.CashFlowDatabase
import com.project.equilibra.data.local.CashFlowRoomRepository
import com.project.equilibra.ui.screens.EntryScreen
import com.project.equilibra.ui.screens.GoalCreationScreen
import com.project.equilibra.ui.screens.HomeScreen
import com.project.equilibra.ui.screens.LoginScreen
import com.project.equilibra.ui.screens.PlanningScreen
import com.project.equilibra.ui.screens.StatementScreen
import com.project.equilibra.viewmodel.AuthViewModel
import com.project.equilibra.viewmodel.CashFlowViewModel

private enum class AppScreen {
    Home,
    Entry,
    Statement,
    Planning,
    GoalCreation,
}

private data class BottomDestination(
    val screen: AppScreen,
    val labelRes: Int,
    val icon: ImageVector,
)

@Composable
fun FinanceFlowApp() {
    val context = LocalContext.current.applicationContext
    val authRepository = remember(context) {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            FirebaseAuthRepository(FirebaseAuth.getInstance())
        } else {
            DisabledAuthRepository()
        }
    }
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(authRepository),
    )
    val authState by authViewModel.uiState.collectAsState()
    var currentScreen by remember { mutableStateOf(AppScreen.Home) }
    val user = authState.user

    if (user == null) {
        LoginScreen(
            state = authState,
            onEmailChange = authViewModel::onEmailChange,
            onPasswordChange = authViewModel::onPasswordChange,
            onSignInClick = authViewModel::signIn,
            onSignUpClick = authViewModel::signUp,
        )
        return
    }

    LaunchedEffect(user.id) {
        currentScreen = AppScreen.Home
    }

    val database = remember(context) {
        CashFlowDatabase.create(context)
    }
    val repository = remember(database, user.id) {
        CashFlowRoomRepository(database = database, ownerUserId = user.id)
    }
    val viewModel: CashFlowViewModel = viewModel(
        factory = CashFlowViewModel.Factory(repository),
        key = "cash-flow-${user.id}",
    )
    val uiState by viewModel.uiState.collectAsState()
    val userName = user.displayName
        ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
        ?: "Usuário"

    Scaffold(
        bottomBar = {
            EquilibraBottomNavigation(
                currentScreen = currentScreen,
                onDestinationSelected = { destination ->
                    when (destination) {
                        AppScreen.Home -> currentScreen = AppScreen.Home
                        AppScreen.Entry -> {
                            viewModel.cancelEditing()
                            currentScreen = AppScreen.Entry
                        }
                        AppScreen.Statement -> {
                            viewModel.refreshEntries()
                            currentScreen = AppScreen.Statement
                        }
                        AppScreen.Planning -> currentScreen = AppScreen.Planning
                        AppScreen.GoalCreation -> currentScreen = AppScreen.Planning
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentScreen) {
                AppScreen.Home -> HomeScreen(
                    userName = userName,
                    state = uiState.home,
                    onNewTransactionClick = {
                        viewModel.cancelEditing()
                        currentScreen = AppScreen.Entry
                    },
                )

                AppScreen.Entry -> EntryScreen(
                    state = uiState.form,
                    categories = uiState.categories,
                    onAmountChange = viewModel::onAmountChange,
                    onDescriptionChange = viewModel::onDescriptionChange,
                    onDateChange = viewModel::onDateChange,
                    onTypeChange = viewModel::onTypeChange,
                    onCategoryChange = viewModel::onCategoryChange,
                    onNewCategoryNameChange = viewModel::onNewCategoryNameChange,
                    onCreateCategoryClick = viewModel::createCategoryFromForm,
                    onReceiptChange = viewModel::onReceiptChange,
                    onRecurringChange = viewModel::onRecurringChange,
                    onRecurrenceEndDateEnabledChange = viewModel::onRecurrenceEndDateEnabledChange,
                    onRecurrenceEndDateChange = viewModel::onRecurrenceEndDateChange,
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
                    categories = uiState.categories,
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
                    onBackClick = {
                        viewModel.cancelEditing()
                        currentScreen = AppScreen.Entry
                    },
                )

                AppScreen.Planning -> PlanningScreen(
                    state = uiState.planning,
                    budgetForm = uiState.planningBudgetForm,
                    onCreateGoalClick = {
                        viewModel.resetGoalForm()
                        currentScreen = AppScreen.GoalCreation
                    },
                    onGeneralBudgetLimitChange = viewModel::onGeneralBudgetLimitChange,
                    onCategoryBudgetLimitChange = viewModel::onCategoryBudgetLimitChange,
                )

                AppScreen.GoalCreation -> GoalCreationScreen(
                    state = uiState.goalForm,
                    onTypeChange = viewModel::onGoalTypeChange,
                    onNameChange = viewModel::onGoalNameChange,
                    onTargetAmountChange = viewModel::onGoalTargetAmountChange,
                    onSavedAmountChange = viewModel::onGoalSavedAmountChange,
                    onDeadlineChange = viewModel::onGoalDeadlineChange,
                    onNoDeadlineChange = viewModel::onGoalNoDeadlineChange,
                    onReminderChange = viewModel::onGoalReminderChange,
                    onPriorityChange = viewModel::onGoalPriorityChange,
                    onObservationChange = viewModel::onGoalObservationChange,
                    onIconColorChange = viewModel::onGoalIconColorChange,
                    onCreateClick = {
                        if (viewModel.createGoal()) {
                            currentScreen = AppScreen.Planning
                        }
                    },
                    onBackClick = {
                        viewModel.resetGoalForm()
                        currentScreen = AppScreen.Planning
                    },
                )
            }
        }
    }
}

@Composable
private fun EquilibraBottomNavigation(
    currentScreen: AppScreen,
    onDestinationSelected: (AppScreen) -> Unit,
) {
    val destinations = listOf(
        BottomDestination(
            screen = AppScreen.Home,
            labelRes = R.string.nav_home,
            icon = Icons.Filled.Home,
        ),
        BottomDestination(
            screen = AppScreen.Entry,
            labelRes = R.string.nav_new_entry,
            icon = Icons.Filled.AddCircle,
        ),
        BottomDestination(
            screen = AppScreen.Statement,
            labelRes = R.string.nav_statement,
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
        ),
        BottomDestination(
            screen = AppScreen.Planning,
            labelRes = R.string.nav_planning,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
        ),
    )

    NavigationBar {
        destinations.forEach { destination ->
            NavigationBarItem(
                selected = currentScreen == destination.screen ||
                    (currentScreen == AppScreen.GoalCreation && destination.screen == AppScreen.Planning),
                onClick = { onDestinationSelected(destination.screen) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = stringResource(destination.labelRes),
                    )
                },
            )
        }
    }
}
