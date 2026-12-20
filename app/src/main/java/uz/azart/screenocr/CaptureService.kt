package uz.azart.screenocr

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CaptureService : Service() {

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var lastScan = 0L

    private lateinit var worker: Handler
    private lateinit var thread: HandlerThread

    private val recognizer by lazy {
        TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )
    }

    override fun onCreate() {
        super.onCreate()
        thread = HandlerThread("OCR-Worker")
        thread.start()
        worker = Handler(thread.looper)
        createChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        startForeground(20, notification())

        val code = intent?.getIntExtra("resultCode", 0) ?: 0

        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            intent?.getParcelableExtra("data")
        }

        if (data == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val manager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE)
                as MediaProjectionManager

        projection = manager.getMediaProjection(code, data)

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    stopSelf()
                }
            },
            worker
        )

        startCapture()

        return START_NOT_STICKY
    }

    private fun startCapture() {

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        reader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        reader?.setOnImageAvailableListener({ source ->

            val now = System.currentTimeMillis()
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener

            if (now - lastScan < 1000L) {
                image.close()
                return@setOnImageAvailableListener
            }

            lastScan = now

            val plane = image.planes[0]
            val buffer = plane.buffer
            val bitmap = Bitmap.createBitmap(
                width,
                height,
                Bitmap.Config.ARGB_8888
            )

            bitmap.copyPixelsFromBuffer(buffer)
            image.close()

            val input = InputImage.fromBitmap(bitmap, 0)

            recognizer.process(input)
                .addOnSuccessListener { result ->
                    if (result.text.isNotBlank()) {
                        saveResult(result.text)
                    }
                }
                .addOnCompleteListener {
                    bitmap.recycle()
                }

        }, worker)

        display = projection?.createVirtualDisplay(
            "CasinoScreenOCR",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface,
            null,
            worker
        )
    }

    
private fun saveResult(text: String) {
    val pattern = Regex(
        """\d+(?:[.,]\d+)?\s*[xх]""",
        RegexOption.IGNORE_CASE
    )

    val first = pattern.find(text)?.value
        ?.replace(" ", "")
        ?.replace("х", "x")
        ?.replace("Х", "x")
        ?: return

    val time = SimpleDateFormat(
        "yyyy-MM-dd HH:mm:ss",
        Locale.US
    ).format(Date())

    val prefs = getSharedPreferences("aviator_ocr", MODE_PRIVATE)
    val previous = prefs.getString("last_result", "")

    if (first == previous) return

    prefs.edit().putString("last_result", first).apply()

    val file = File(filesDir, "ocr_history.csv")
    if (!file.exists()) {
        file.writeText("\"Sana-vaqt\",\"Koeffitsiyent\"\n")
    }

    file.appendText("\"$time\",\"$first\"\n")
}


    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "ocr_capture",
                "Ekran OCR kuzatuvi",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun notification(): Notification {
        val builder =
            if (Build.VERSION.SDK_INT >= 26) {
                Notification.Builder(this, "ocr_capture")
            } else {
                Notification.Builder(this)
            }

        return builder
            .setContentTitle("Casino Screen OCR")
            .setContentText("Ekran kuzatuvi faol")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
    }

    override fun onDestroy() {
        display?.release()
        reader?.close()
        projection?.stop()
        recognizer.close()
        thread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
