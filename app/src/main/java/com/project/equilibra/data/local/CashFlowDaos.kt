package com.project.equilibra.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface CashFlowCategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(category: CashFlowCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertAll(categories: List<CashFlowCategoryEntity>)

    @Query(
        """
        SELECT * FROM cash_flow_categories
        WHERE user_id IN (:defaultUserId, :ownerUserId)
        ORDER BY is_default DESC, name COLLATE NOCASE ASC
        """,
    )
    fun listForUser(ownerUserId: String, defaultUserId: String): List<CashFlowCategoryEntity>

    @Query(
        """
        SELECT * FROM cash_flow_categories
        WHERE name = :name AND user_id IN (:defaultUserId, :ownerUserId)
        LIMIT 1
        """,
    )
    fun findByName(ownerUserId: String, defaultUserId: String, name: String): CashFlowCategoryEntity?

    @Query("SELECT * FROM cash_flow_categories WHERE id = :id LIMIT 1")
    fun findById(id: Long): CashFlowCategoryEntity?
}

@Dao
interface CashFlowEntryDao {
    @Insert
    fun insert(entry: CashFlowEntryEntity)

    @Update
    fun update(entry: CashFlowEntryEntity)

    @Query("DELETE FROM cash_flow_entries WHERE id = :entryId AND user_id = :ownerUserId")
    fun delete(entryId: Long, ownerUserId: String)

    @Query(
        """
        SELECT
            e.id,
            e.user_id,
            e.amount_cents,
            e.description,
            e.date_epoch_day,
            e.type,
            e.category_id,
            c.name AS category_name,
            c.is_default AS category_is_default,
            e.receipt_ref,
            e.recurrence_group_id,
            e.recurrence_frequency,
            e.recurrence_index,
            e.recurrence_end_epoch_day,
            e.created_at,
            e.updated_at
        FROM cash_flow_entries e
        INNER JOIN cash_flow_categories c ON c.id = e.category_id
        WHERE e.user_id = :ownerUserId
        ORDER BY e.date_epoch_day DESC, e.id DESC
        """,
    )
    fun listForUser(ownerUserId: String): List<CashFlowEntryWithCategory>
}
