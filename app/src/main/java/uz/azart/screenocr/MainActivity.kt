package uz.azart.screenocr

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val requestCapture = 4101
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
        }

        status = TextView(this).apply {
            text = "Casino Screen OCR\nHolat: tayyor"
            textSize = 20f
        }

        val start = Button(this).apply {
            text = "KUZATISHNI BOSHLASH"
        }

        val stop = Button(this).apply {
            text = "KUZATISHNI TO‘XTATISH"
        }

        val history = Button(this).apply {
            text = "OCR TARIXI"
        }

        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(history)

        setContentView(layout)

        start.setOnClickListener {
            val manager =
                getSystemService(MEDIA_PROJECTION_SERVICE)
                as MediaProjectionManager

            startActivityForResult(
                manager.createScreenCaptureIntent(),
                requestCapture
            )
        }

        stop.setOnClickListener {
            stopService(Intent(this, CaptureService::class.java))
            status.text = "Holat: to‘xtatildi"
        }

        history.setOnClickListener {
            status.text =
                "OCR tarixi telefon xotirasida saqlanadi."
        }
    }

    @Deprecated("Legacy callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == requestCapture &&
            resultCode == Activity.RESULT_OK &&
            data != null
        ) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }

            startForegroundService(service)
            status.text = "Holat: kuzatuv faol"
        }
    }
}
