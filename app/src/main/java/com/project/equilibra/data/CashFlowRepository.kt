package com.project.equilibra.data

import com.project.equilibra.domain.CashFlowEntry

interface CashFlowRepository {
    fun save(entry: CashFlowEntry)
    fun update(entry: CashFlowEntry)
    fun delete(entryId: Long)
    fun listAll(): List<CashFlowEntry>
}
