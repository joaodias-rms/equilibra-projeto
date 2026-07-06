package com.project.equilibra.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.project.equilibra.data.CashFlowRepository
import com.project.equilibra.domain.CashFlowCategory
import com.project.equilibra.domain.CashFlowEntry
import com.project.equilibra.domain.CashFlowType
import com.project.equilibra.domain.formatDateForStorage
import com.project.equilibra.domain.parseStoredDate

class CashFlowDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION),
    CashFlowRepository {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_ENTRIES (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_AMOUNT_CENTS INTEGER NOT NULL,
                $COLUMN_DESCRIPTION TEXT NOT NULL,
                $COLUMN_DATE TEXT NOT NULL,
                $COLUMN_TYPE TEXT NOT NULL,
                $COLUMN_CATEGORY TEXT NOT NULL,
                $COLUMN_RECEIPT TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_ENTRIES ADD COLUMN $COLUMN_CATEGORY TEXT NOT NULL DEFAULT '${CashFlowCategory.Other.name}'")
            db.execSQL("ALTER TABLE $TABLE_ENTRIES ADD COLUMN $COLUMN_RECEIPT TEXT NOT NULL DEFAULT ''")
        }
    }

    override fun save(entry: CashFlowEntry) {
        writableDatabase.use { database ->
            database.insertOrThrow(TABLE_ENTRIES, null, entry.toContentValues(includeId = false))
        }
    }

    override fun update(entry: CashFlowEntry) {
        writableDatabase.use { database ->
            database.update(
                TABLE_ENTRIES,
                entry.toContentValues(includeId = false),
                "$COLUMN_ID = ?",
                arrayOf(entry.id.toString()),
            )
        }
    }

    override fun delete(entryId: Long) {
        writableDatabase.use { database ->
            database.delete(
                TABLE_ENTRIES,
                "$COLUMN_ID = ?",
                arrayOf(entryId.toString()),
            )
        }
    }

    override fun listAll(): List<CashFlowEntry> {
        val entries = mutableListOf<CashFlowEntry>()
        readableDatabase.use { database ->
            database.query(
                TABLE_ENTRIES,
                arrayOf(
                    COLUMN_ID,
                    COLUMN_AMOUNT_CENTS,
                    COLUMN_DESCRIPTION,
                    COLUMN_DATE,
                    COLUMN_TYPE,
                    COLUMN_CATEGORY,
                    COLUMN_RECEIPT,
                ),
                null,
                null,
                null,
                null,
                "$COLUMN_DATE DESC, $COLUMN_ID DESC",
            ).use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
                val amountIndex = cursor.getColumnIndexOrThrow(COLUMN_AMOUNT_CENTS)
                val descriptionIndex = cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)
                val dateIndex = cursor.getColumnIndexOrThrow(COLUMN_DATE)
                val typeIndex = cursor.getColumnIndexOrThrow(COLUMN_TYPE)
                val categoryIndex = cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)
                val receiptIndex = cursor.getColumnIndexOrThrow(COLUMN_RECEIPT)

                while (cursor.moveToNext()) {
                    entries += CashFlowEntry(
                        id = cursor.getLong(idIndex),
                        amountInCents = cursor.getLong(amountIndex),
                        description = cursor.getString(descriptionIndex),
                        date = parseStoredDate(cursor.getString(dateIndex)),
                        type = CashFlowType.valueOf(cursor.getString(typeIndex)),
                        category = CashFlowCategory.valueOf(cursor.getString(categoryIndex)),
                        receipt = cursor.getString(receiptIndex),
                    )
                }
            }
        }

        return entries
    }

    private fun CashFlowEntry.toContentValues(includeId: Boolean): ContentValues =
        ContentValues().apply {
            if (includeId) {
                put(COLUMN_ID, id)
            }
            put(COLUMN_AMOUNT_CENTS, amountInCents)
            put(COLUMN_DESCRIPTION, description)
            put(COLUMN_DATE, formatDateForStorage(date))
            put(COLUMN_TYPE, type.name)
            put(COLUMN_CATEGORY, category.name)
            put(COLUMN_RECEIPT, receipt)
        }

    private companion object {
        const val DATABASE_NAME = "finance_flow.db"
        const val DATABASE_VERSION = 2
        const val TABLE_ENTRIES = "cash_flow_entries"
        const val COLUMN_ID = "id"
        const val COLUMN_AMOUNT_CENTS = "amount_cents"
        const val COLUMN_DESCRIPTION = "description"
        const val COLUMN_DATE = "date"
        const val COLUMN_TYPE = "type"
        const val COLUMN_CATEGORY = "category"
        const val COLUMN_RECEIPT = "receipt"
    }
}
