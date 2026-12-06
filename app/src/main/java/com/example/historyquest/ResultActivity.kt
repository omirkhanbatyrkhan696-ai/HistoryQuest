package com.example.historyquest

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class ResultActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)
        val db = DbHelper(this)

        val score = intent.getIntExtra("score", -1)
        findViewById<TextView>(R.id.tvScore).text =
            if (score >= 0) "Нәтиже: $score / $TOTAL_STAGES" else "Нәтижелер тарихы"

        val photoFile = File(filesDir, "quest_photo.jpg")
        if (photoFile.exists()) {
            try {
                val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                if (bitmap != null) {
                    findViewById<ImageView>(R.id.ivCapturedPhoto).setImageBitmap(bitmap)
                    findViewById<View>(R.id.cardPhoto).visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        findViewById<ListView>(R.id.listHistory).adapter =
            ArrayAdapter(this, R.layout.item_history, db.history())

        val btnRetry = findViewById<Button>(R.id.btnRetry)
        val canRetry = db.doneStageIds().size == TOTAL_STAGES && db.wrongStageIds().isNotEmpty()
        btnRetry.visibility = if (canRetry) View.VISIBLE else View.GONE
        btnRetry.setOnClickListener {
            // Тек қате орындалған кезеңдерді қайталау
            startActivity(Intent(this, QuestActivity::class.java).putExtra(QuestActivity.EXTRA_MODE, "retry"))
            finish()
        }
        findViewById<Button>(R.id.btnHome).setOnClickListener { finish() }
    }
}
