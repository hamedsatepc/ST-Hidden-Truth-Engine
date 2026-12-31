package com.hamedsate.sthiddentruth

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class InvestigationRecord(
    val id: Long,
    val title: String,
    val inputText: String,
    val createdAt: Long
)

/** Private, on-device history for user-created investigation cases. */
class InvestigationStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "st_investigations.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE investigations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                input_text TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_investigations_created ON investigations(created_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Migrations will be added here when the schema changes.
    }

    fun save(inputText: String, title: String? = null): Long {
        require(inputText.isNotBlank()) { "Investigation text cannot be blank." }
        require(inputText.length <= 30_000) { "Investigation text exceeds 30,000 characters." }
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: inputText.lineSequence().first().trim().take(72).ifBlank { "Untitled investigation" }
        val values = ContentValues().apply {
            put("title", cleanTitle)
            put("input_text", inputText)
            put("created_at", System.currentTimeMillis())
        }
        val id = writableDatabase.insertOrThrow("investigations", null, values)
        writableDatabase.execSQL(
            "DELETE FROM investigations WHERE id NOT IN (SELECT id FROM investigations ORDER BY created_at DESC LIMIT 100)"
        )
        return id
    }

    fun list(): List<InvestigationRecord> {
        val records = mutableListOf<InvestigationRecord>()
        readableDatabase.query(
            "investigations",
            arrayOf("id", "title", "input_text", "created_at"),
            null, null, null, null, "created_at DESC", "100"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                records += InvestigationRecord(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    inputText = cursor.getString(2),
                    createdAt = cursor.getLong(3)
                )
            }
        }
        return records
    }

    fun delete(id: Long): Boolean =
        writableDatabase.delete("investigations", "id = ?", arrayOf(id.toString())) > 0

    fun get(id: Long): InvestigationRecord? =
        readableDatabase.query(
            "investigations",
            arrayOf("id", "title", "input_text", "created_at"),
            "id = ?", arrayOf(id.toString()), null, null, null, "1"
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else InvestigationRecord(
                cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3)
            )
        }
}
