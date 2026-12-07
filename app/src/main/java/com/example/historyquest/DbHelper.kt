package com.example.historyquest

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.DateFormat
import java.util.Date

const val TOTAL_STAGES = 5

/** SQLite: кезеңдер, әрекеттер тарихы және нәтижелер. */
class DbHelper(context: Context) : SQLiteOpenHelper(context, "quest.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE stage_result(stage_id INTEGER PRIMARY KEY, correct INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE action_log(id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, ts INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE result(id INTEGER PRIMARY KEY AUTOINCREMENT, score INTEGER NOT NULL, total INTEGER NOT NULL, ts INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    /** Кезеңді аяқтау атомарлық: нәтиже + әрекет бір транзакцияда жазылады. */
    fun saveStage(stageId: Int, correct: Boolean) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT OR REPLACE INTO stage_result(stage_id, correct) VALUES (?, ?)",
                arrayOf<Any?>(stageId, if (correct) 1 else 0)
            )
            db.execSQL(
                "INSERT INTO action_log(text, ts) VALUES (?, ?)",
                arrayOf<Any?>("Кезең $stageId: " + if (correct) "дұрыс" else "қате", System.currentTimeMillis())
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearProgress() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("stage_result", null, null)
                       db.execSQL(
                "INSERT INTO action_log(text, ts) VALUES (?, ?)",
                arrayOf<Any?>("Жаңа квест басталды", System.currentTimeMillis())
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun doneStageIds(): List<Int> =
        ids("SELECT stage_id FROM stage_result ORDER BY stage_id", emptyArray())

    fun wrongStageIds(): List<Int> =
        ids("SELECT stage_id FROM stage_result WHERE correct = ? ORDER BY stage_id", arrayOf("0"))

    private fun ids(sql: String, args: Array<String>): List<Int> {
        val out = mutableListOf<Int>()
        readableDatabase.rawQuery(sql, args).use { c -> while (c.moveToNext()) out.add(c.getInt(0)) }
        return out
    }

    fun score(): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM stage_result WHERE correct = ?", arrayOf("1")
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun saveResult(score: Int, total: Int) {
        writableDatabase.execSQL(
            "INSERT INTO result(score, total, ts) VALUES (?, ?, ?)",
            arrayOf<Any?>(score, total, System.currentTimeMillis())
        )
    }

    fun history(): List<String> {
        val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        val out = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT score, total, ts FROM result ORDER BY id DESC LIMIT 10", null
        ).use { c ->
            while (c.moveToNext())
                out.add("🏁 ${df.format(Date(c.getLong(2)))} — ${c.getInt(0)}/${c.getInt(1)}")
        }
        readableDatabase.rawQuery(
            "SELECT text, ts FROM action_log ORDER BY id DESC LIMIT 20", null
        ).use { c ->
            while (c.moveToNext())
                out.add("• ${df.format(Date(c.getLong(1)))}  ${c.getString(0)}")
        }
        return out
    }
}
