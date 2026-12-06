package com.example.historyquest

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.sqrt

class QuestActivity : AppCompatActivity(), SensorEventListener {

    companion object {
        const val EXTRA_MODE = "mode" // new | resume | retry
    }

    private lateinit var web: WebView
    private lateinit var db: DbHelper
    private lateinit var sm: SensorManager
    private var accel: Sensor? = null
    private var lastShake = 0L
    private var mode = "new"

    // Камера (рұқсатсыз: жүйелік камера қолданбасы арқылы)
    private val photoLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
            if (bmp != null) {
                savePhotoToInternalStorage(bmp)
            }
            js("onPhoto(${bmp != null})")
        }

    private fun savePhotoToInternalStorage(bmp: Bitmap) {
        try {
            val file = File(filesDir, "quest_photo.jpg")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
        } catch (e: Exception) {
            // Photo storage failed; no sensitive debug log.
        }
    }

    // Хабарландыру рұқсаты — тек квест аяқталар алдында сұралады
    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(this, "Хабарландыру рұқсатсыз өтті — нәтиже экранда көрсетіледі", Toast.LENGTH_LONG).show()
            }
            completeQuest(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quest)
        db = DbHelper(this)
        mode = intent.getStringExtra(EXTRA_MODE) ?: "new"
        web = findViewById(R.id.web)
        sm = getSystemService(SENSOR_SERVICE) as SensorManager
        accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // Күрделендіру: тапсырмалар пакетінің SHA-256 бақылау қосындысы
        if (!verifyQuestPackage()) {
            Toast.makeText(this, "Квест файлы өзгертілген! Іске қосу тоқтатылды.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setupWebView()
        web.loadUrl("file:///android_asset/quest.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                AlertDialog.Builder(this@QuestActivity)
                    .setTitle("Шығу")
                    .setMessage("Квестті тоқтатасыз ба? Прогресс сақталады.")
                    .setPositiveButton("Иә") { _, _ -> finish() }
                    .setNegativeButton("Жоқ", null)
                    .show()
            }
        })
    }

    private fun verifyQuestPackage(): Boolean = try {
        val html = assets.open("quest.html").use { it.readBytes() }
        val expected = assets.open("quest.sha256").bufferedReader().use { it.readText() }.trim().lowercase()
        val actual = MessageDigest.getInstance("SHA-256").digest(html)
            .joinToString("") { "%02x".format(it) }
        actual == expected
    } catch (e: Exception) {
        false
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        web.settings.apply {
            javaScriptEnabled = true          // квест логикасы үшін қажет
            allowFileAccess = false           // file:///android_asset әрқашан жұмыс істейді
            allowContentAccess = false
            domStorageEnabled = false
            setSupportZoom(false)
        }
        web.webViewClient = object : WebViewClient() {
            // Сенімсіз URL-ге өтуге тыйым
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

            // Тек өз assets файлдары жүктеледі, желі сұраулары бұғатталады
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val u = request.url
                val ok = u.scheme == "file" && (u.path ?: "").startsWith("/android_asset/")
                return if (ok) null
                else WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
    }

    /** JS-ке ашылатын шектеулі интерфейс (тек 4 әдіс). */
    inner class Bridge {
        @JavascriptInterface
        fun getStagesToPlay(): String {
            val all = (1..TOTAL_STAGES).toList()
            val list = when (mode) {
                "retry" -> db.wrongStageIds()
                "resume" -> { val done = db.doneStageIds(); all.filter { it !in done } }
                else -> all
            }.ifEmpty { all }
            return list.joinToString(",", "[", "]")
        }

        @JavascriptInterface
        fun saveStage(stageId: Int, correct: Boolean) {
            if (stageId in 1..TOTAL_STAGES) db.saveStage(stageId, correct)
        }

        @JavascriptInterface
        fun takePhoto() {
            runOnUiThread {
                try {
                    photoLauncher.launch(null)
                } catch (e: Exception) {
                    js("onPhoto(false)") // балама сценарий: камера жоқ
                }
            }
        }

        @JavascriptInterface
        fun finishQuest() {
            runOnUiThread { requestNotificationThenFinish() }
        }
    }

    private fun requestNotificationThenFinish() {
        val need = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (need) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else completeQuest(true)
    }

    private fun completeQuest(canNotify: Boolean) {
        val score = db.score()
        db.saveResult(score, TOTAL_STAGES)
        if (canNotify) Notifier.show(this, score, TOTAL_STAGES)
        startActivity(Intent(this, ResultActivity::class.java).putExtra("score", score))
        finish()
    }

    private fun js(code: String) = web.evaluateJavascript(code, null)

    // ---- Акселерометр: сілку = кеңес (жиілігі 1,5 сек-пен шектелген) ----
    override fun onResume() {
        super.onResume()
        accel?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        sm.unregisterListener(this)
    }

    override fun onSensorChanged(e: SensorEvent) {
        val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) /
            SensorManager.GRAVITY_EARTH
        val now = SystemClock.elapsedRealtime()
        if (g > 2.5f && now - lastShake > 1500) {
            lastShake = now
            js("onShake()")
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
