package de.kruemelopment.org.memo_sql.data.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import de.kruemelopment.org.memo_sql.data.model.Memo

class MemoDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLE_NAME (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Titel TEXT, " +
                "Thema TEXT, " +
                "Inhalt TEXT, " +
                "Datum TEXT, " +
                "Favorit TEXT, " +
                "Passwort TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (newVersion > oldVersion && oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN Passwort TEXT DEFAULT null")
        }
    }

    fun getAllMemos(): List<Memo> {
        val result = mutableListOf<Memo>()
        readableDatabase.query(
            TABLE_NAME,
            COLUMNS,
            null,
            null,
            null,
            null,
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toMemo())
            }
        }
        return result
    }

    fun getMemoById(id: Long): Memo? {
        readableDatabase.query(
            TABLE_NAME,
            COLUMNS,
            "ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toMemo() else null
        }
    }

    fun insertMemo(
        category: String,
        title: String,
        content: String,
        dateString: String,
        isFavorite: Boolean,
        password: String?
    ): Long {
        val values = ContentValues().apply {
            put("Titel", title)
            put("Thema", category)
            put("Inhalt", content)
            put("Datum", dateString)
            put("Favorit", if (isFavorite) "true" else "false")
            put("Passwort", password?.takeIf { it.isNotEmpty() })
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    fun updateMemo(
        id: Long,
        category: String,
        title: String,
        content: String,
        dateString: String,
        isFavorite: Boolean,
        password: String?
    ): Boolean {
        val values = ContentValues().apply {
            put("Titel", title)
            put("Thema", category)
            put("Inhalt", content)
            put("Datum", dateString)
            put("Favorit", if (isFavorite) "true" else "false")
            put("Passwort", password?.takeIf { it.isNotEmpty() })
        }
        return writableDatabase.update(TABLE_NAME, values, "ID = ?", arrayOf(id.toString())) > 0
    }

    fun updateFavorite(id: Long, isFavorite: Boolean): Boolean {
        val values = ContentValues().apply {
            put("Favorit", if (isFavorite) "true" else "false")
        }
        return writableDatabase.update(TABLE_NAME, values, "ID = ?", arrayOf(id.toString())) > 0
    }

    fun deleteMemo(id: Long): Boolean {
        return writableDatabase.delete(TABLE_NAME, "ID = ?", arrayOf(id.toString())) > 0
    }

    fun deleteAll() {
        writableDatabase.delete(TABLE_NAME, null, null)
    }

    private fun Cursor.toMemo(): Memo {
        return Memo(
            id = getLong(0),
            title = getString(1).orEmpty(),
            category = getString(2).orEmpty(),
            content = getString(3).orEmpty(),
            dateString = getString(4).orEmpty(),
            isFavorite = getString(5) == "true",
            password = getString(6)?.takeIf { it.isNotEmpty() }
        )
    }

    companion object {
        private const val DATABASE_NAME = "Memo.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_NAME = "default_table"
        private val COLUMNS = arrayOf("ID", "Titel", "Thema", "Inhalt", "Datum", "Favorit", "Passwort")
    }
}
