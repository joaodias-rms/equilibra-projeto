package com.project.equilibra.data.local

import com.project.equilibra.data.CashFlowRepository
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowRecurrence
import com.project.equilibra.domain.CashFlowRecurrenceFrequency
import com.project.equilibra.domain.CashFlowType
import java.time.LocalDate

class CashFlowRoomRepository(
    private val database: CashFlowDatabase,
    private val ownerUserId: String,
    private val clockInMillis: () -> Long = { System.currentTimeMillis() },
) : CashFlowRepository {
    private val entryDao = database.cashFlowEntryDao()
    private val categoryDao = database.cashFlowCategoryDao()

    override fun save(entry: CashFlowEntry) {
        ensureDefaultCategories()
        val now = clockInMillis()
        entryDao.insert(
            entry.toEntity(
                ownerUserId = ownerUserId,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    override fun update(entry: CashFlowEntry) {
        ensureDefaultCategories()
        entryDao.update(
            entry.toEntity(
                ownerUserId = ownerUserId,
                createdAt = 0,
                updatedAt = clockInMillis(),
            ),
        )
    }

    override fun delete(entryId: Long) {
        entryDao.delete(entryId = entryId, ownerUserId = ownerUserId)
    }

    override fun listAll(): List<CashFlowEntry> =
        entryDao.listForUser(ownerUserId).map { it.toDomain() }

    override fun listCategories(): List<CashFlowCategory> {
        ensureDefaultCategories()
        return categoryDao
            .listForUser(ownerUserId = ownerUserId, defaultUserId = DEFAULT_CATEGORY_USER_ID)
            .map { it.toDomain() }
    }

    override fun createCategory(name: String): CashFlowCategory {
        val normalizedName = name.trim()
        require(normalizedName.isNotBlank()) { "Informe o nome da categoria." }

        categoryDao.findByName(
            ownerUserId = ownerUserId,
            defaultUserId = DEFAULT_CATEGORY_USER_ID,
            name = normalizedName,
        )?.let { return it.toDomain() }

        val insertedId = categoryDao.insert(
            CashFlowCategoryEntity(
                userId = ownerUserId,
                name = normalizedName,
                isDefault = false,
            ),
        )

        return categoryDao.findById(insertedId)?.toDomain()
            ?: CashFlowCategory(id = insertedId, name = normalizedName)
    }

    private fun ensureDefaultCategories() {
        categoryDao.insertAll(
            CashFlowCategory.defaultCategories.map { category ->
                CashFlowCategoryEntity(
                    id = category.id,
                    userId = DEFAULT_CATEGORY_USER_ID,
                    name = category.name,
                    isDefault = true,
                )
            },
        )
    }

    private fun CashFlowEntry.toEntity(
        ownerUserId: String,
        createdAt: Long,
        updatedAt: Long,
    ): CashFlowEntryEntity =
        CashFlowEntryEntity(
            id = id,
            userId = ownerUserId,
            amountCents = amountInCents,
            description = description,
            dateEpochDay = date.toEpochDay().toInt(),
            type = type.toStorageValue(),
            categoryId = category.id,
            receiptRef = receipt,
            recurrenceGroupId = (recurrence as? CashFlowRecurrence.Scheduled)?.groupId,
            recurrenceFrequency = recurrence.toStorageValue(),
            recurrenceIndex = (recurrence as? CashFlowRecurrence.Scheduled)?.occurrenceIndex ?: 0,
            recurrenceEndEpochDay = (recurrence as? CashFlowRecurrence.Scheduled)?.endDate?.toEpochDay()?.toInt(),
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    private fun CashFlowEntryWithCategory.toDomain(): CashFlowEntry =
        CashFlowEntry(
            id = id,
            amountInCents = amountCents,
            description = description,
            date = LocalDate.ofEpochDay(dateEpochDay.toLong()),
            type = type.toCashFlowType(),
            category = CashFlowCategory(
                id = categoryId,
                name = categoryName,
                isDefault = categoryIsDefault,
            ),
            receipt = receiptRef,
            recurrence = toCashFlowRecurrence(),
        )

    private fun CashFlowCategoryEntity.toDomain(): CashFlowCategory =
        CashFlowCategory(
            id = id,
            name = name,
            isDefault = isDefault,
        )

    private fun CashFlowType.toStorageValue(): Int = when (this) {
        CashFlowType.Income -> TYPE_INCOME
        CashFlowType.Expense -> TYPE_EXPENSE
    }

    private fun CashFlowRecurrence.toStorageValue(): Int = when (this) {
        CashFlowRecurrence.None -> RECURRENCE_NONE
        is CashFlowRecurrence.Scheduled -> when (frequency) {
            CashFlowRecurrenceFrequency.Monthly -> RECURRENCE_MONTHLY
        }
    }

    private fun CashFlowEntryWithCategory.toCashFlowRecurrence(): CashFlowRecurrence {
        val groupId = recurrenceGroupId
        return if (recurrenceFrequency == RECURRENCE_MONTHLY && groupId != null) {
            CashFlowRecurrence.Scheduled(
                groupId = groupId,
                frequency = CashFlowRecurrenceFrequency.Monthly,
                occurrenceIndex = recurrenceIndex,
                endDate = recurrenceEndEpochDay?.let { LocalDate.ofEpochDay(it.toLong()) },
            )
        } else {
            CashFlowRecurrence.None
        }
    }

    private fun Int.toCashFlowType(): CashFlowType = when (this) {
        TYPE_INCOME -> CashFlowType.Income
        else -> CashFlowType.Expense
    }

    companion object {
        const val DEFAULT_CATEGORY_USER_ID = "__default__"
        private const val TYPE_INCOME = 1
        private const val TYPE_EXPENSE = 2
        private const val RECURRENCE_NONE = 0
        private const val RECURRENCE_MONTHLY = 1
    }
}
