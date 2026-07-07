package com.project.equilibra.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CashFlowEntryEntity::class,
        CashFlowCategoryEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class CashFlowDatabase : RoomDatabase() {
    abstract fun cashFlowEntryDao(): CashFlowEntryDao
    abstract fun cashFlowCategoryDao(): CashFlowCategoryDao

    companion object {
        fun create(context: Context): CashFlowDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                CashFlowDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        private const val DATABASE_NAME = "finance_flow.db"

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cash_flow_categories (
                        id INTEGER PRIMARY KEY NOT NULL,
                        user_id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        is_default INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_flow_categories_user_id ON cash_flow_categories(user_id)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_cash_flow_categories_user_id_name ON cash_flow_categories(user_id, name)")
                defaultCategoryRows().forEach { row ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO cash_flow_categories(id, user_id, name, is_default) VALUES(${row.id}, '${row.userId}', '${row.name}', 1)",
                    )
                }
                db.execSQL(
                    """
                    CREATE TABLE cash_flow_entries_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        user_id TEXT NOT NULL,
                        amount_cents INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        date_epoch_day INTEGER NOT NULL,
                        type INTEGER NOT NULL,
                        category_id INTEGER NOT NULL,
                        receipt_ref TEXT NOT NULL,
                        recurrence_group_id TEXT,
                        recurrence_frequency INTEGER NOT NULL DEFAULT 0,
                        recurrence_index INTEGER NOT NULL DEFAULT 0,
                        recurrence_end_epoch_day INTEGER,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        FOREIGN KEY(category_id) REFERENCES cash_flow_categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO cash_flow_entries_new(
                        id,
                        user_id,
                        amount_cents,
                        description,
                        date_epoch_day,
                        type,
                        category_id,
                        receipt_ref,
                        recurrence_group_id,
                        recurrence_frequency,
                        recurrence_index,
                        recurrence_end_epoch_day,
                        created_at,
                        updated_at
                    )
                    SELECT
                        id,
                        user_id,
                        amount_cents,
                        description,
                        CAST(julianday(date) - julianday('1970-01-01') AS INTEGER),
                        CASE type WHEN 'Income' THEN 1 ELSE 2 END,
                        CASE category
                            WHEN 'Food' THEN 1
                            WHEN 'Transport' THEN 2
                            WHEN 'Salary' THEN 3
                            WHEN 'Leisure' THEN 4
                            WHEN 'Bills' THEN 5
                            WHEN 'Investments' THEN 6
                            WHEN 'Health' THEN 7
                            WHEN 'Education' THEN 8
                            ELSE 9
                        END,
                        receipt,
                        NULL,
                        0,
                        0,
                        NULL,
                        0,
                        0
                    FROM cash_flow_entries
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE cash_flow_entries")
                db.execSQL("ALTER TABLE cash_flow_entries_new RENAME TO cash_flow_entries")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_flow_entries_user_id ON cash_flow_entries(user_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_flow_entries_date_epoch_day ON cash_flow_entries(date_epoch_day)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_flow_entries_category_id ON cash_flow_entries(category_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_flow_entries_type ON cash_flow_entries(type)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cash_flow_entries ADD COLUMN recurrence_group_id TEXT")
                db.execSQL("ALTER TABLE cash_flow_entries ADD COLUMN recurrence_frequency INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cash_flow_entries ADD COLUMN recurrence_index INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cash_flow_entries ADD COLUMN recurrence_end_epoch_day INTEGER")
            }
        }
    }
}

private data class DefaultCategorySeed(
    val id: Long,
    val userId: String,
    val name: String,
)

private fun defaultCategoryRows(userId: String = CashFlowRoomRepository.DEFAULT_CATEGORY_USER_ID): List<DefaultCategorySeed> =
    listOf(
        DefaultCategorySeed(1, userId, "Alimentação"),
        DefaultCategorySeed(2, userId, "Transporte"),
        DefaultCategorySeed(3, userId, "Salário"),
        DefaultCategorySeed(4, userId, "Lazer"),
        DefaultCategorySeed(5, userId, "Contas"),
        DefaultCategorySeed(6, userId, "Investimentos"),
        DefaultCategorySeed(7, userId, "Saúde"),
        DefaultCategorySeed(8, userId, "Educação"),
        DefaultCategorySeed(9, userId, "Outros"),
    )
