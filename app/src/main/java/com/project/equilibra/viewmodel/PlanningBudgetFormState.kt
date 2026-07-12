package com.project.equilibra.viewmodel

data class PlanningBudgetFormState(
    val generalLimit: String = "",
    val categoryLimits: Map<Long, String> = emptyMap(),
)
