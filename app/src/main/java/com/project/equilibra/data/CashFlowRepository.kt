package com.project.equilibra.data

import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowCategory

interface CashFlowRepository {
    fun save(entry: CashFlowEntry)
    fun update(entry: CashFlowEntry)
    fun delete(entryId: Long)
    fun listAll(): List<CashFlowEntry>
    fun listCategories(): List<CashFlowCategory>
    fun createCategory(name: String): CashFlowCategory
}
