package com.example.historyquest

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var db: DbHelper
    private lateinit var tvStatus: TextView
    private lateinit var btnContinue: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = DbHelper(this)
        tvStatus = findViewById(R.id.tvStatus)
        btnContinue = findViewById(R.id.btnContinue)

        findViewById<Button>(R.id.btnNew).setOnClickListener {
            db.clearProgress()
            try { File(filesDir, "quest_photo.jpg").delete() } catch (_: Exception) {}
            startQuest("new")
        }
        btnContinue.setOnClickListener { startQuest("resume") }
        findViewById<Button>(R.id.btnResults).setOnClickListener {
            startActivity(Intent(this, ResultActivity::class.java))
        }

        // Back: шығу растау диалогы
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Шығу")
                    .setMessage("Қолданбадан шыққыңыз келе ме?")
                    .setPositiveButton("Иә") { _, _ -> finish() }
                    .setNegativeButton("Жоқ", null)
                    .show()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        val done = db.doneStageIds().size
        val canResume = done in 1 until TOTAL_STAGES
        btnContinue.visibility = if (canResume) View.VISIBLE else View.GONE
        tvStatus.text = if (canResume) "Прогресс: $done / $TOTAL_STAGES кезең өтілді" else ""
    }

    private fun startQuest(mode: String) {
        startActivity(Intent(this, QuestActivity::class.java).putExtra(QuestActivity.EXTRA_MODE, mode))
    }
}
