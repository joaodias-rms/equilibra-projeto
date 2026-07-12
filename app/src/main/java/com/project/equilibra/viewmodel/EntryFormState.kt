package com.project.equilibra.viewmodel

import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForDisplay
import java.time.LocalDate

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
