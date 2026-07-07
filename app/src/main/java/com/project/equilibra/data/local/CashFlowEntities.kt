package com.project.equilibra.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cash_flow_categories",
    indices = [
        Index("user_id"),
        Index(value = ["user_id", "name"], unique = true),
    ],
)
data class CashFlowCategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: String,
    val name: String,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean,
)

@Entity(
    tableName = "cash_flow_entries",
    foreignKeys = [
        ForeignKey(
            entity = CashFlowCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("user_id"),
        Index("date_epoch_day"),
        Index("category_id"),
        Index("type"),
    ],
)
data class CashFlowEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "amount_cents")
    val amountCents: Long,
    val description: String,
    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Int,
    val type: Int,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "receipt_ref")
    val receiptRef: String,
    @ColumnInfo(name = "recurrence_group_id")
    val recurrenceGroupId: String?,
    @ColumnInfo(name = "recurrence_frequency")
    val recurrenceFrequency: Int,
    @ColumnInfo(name = "recurrence_index")
    val recurrenceIndex: Int,
    @ColumnInfo(name = "recurrence_end_epoch_day")
    val recurrenceEndEpochDay: Int?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

data class CashFlowEntryWithCategory(
    val id: Long,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "amount_cents")
    val amountCents: Long,
    val description: String,
    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Int,
    val type: Int,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "category_name")
    val categoryName: String,
    @ColumnInfo(name = "category_is_default")
    val categoryIsDefault: Boolean,
    @ColumnInfo(name = "receipt_ref")
    val receiptRef: String,
    @ColumnInfo(name = "recurrence_group_id")
    val recurrenceGroupId: String?,
    @ColumnInfo(name = "recurrence_frequency")
    val recurrenceFrequency: Int,
    @ColumnInfo(name = "recurrence_index")
    val recurrenceIndex: Int,
    @ColumnInfo(name = "recurrence_end_epoch_day")
    val recurrenceEndEpochDay: Int?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
