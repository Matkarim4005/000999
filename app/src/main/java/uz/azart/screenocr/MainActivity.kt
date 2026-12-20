
package uz.azart.screenocr

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MainActivity : AppCompatActivity() {

    private val requestCapture = 4101
    private val requestExcel = 4102
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 40, 32, 32)
        }

        status = TextView(this).apply {
            text = "AVIATOR OCR\nHolat: tayyor"
            textSize = 20f
        }

        val start = Button(this).apply {
            text = "KUZATISHNI BOSHLASH"
        }

        val stop = Button(this).apply {
            text = "KUZATISHNI TO‘XTATISH"
        }

        val excel = Button(this).apply {
            text = "EXCEL TARIXINI SAQLASH"
        }

        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(excel)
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

        excel.setOnClickListener {
            val file = java.io.File(filesDir, "ocr_history.csv")

            if (!file.exists() || file.length() == 0L) {
                Toast.makeText(
                    this,
                    "Hozircha OCR tarixi yo‘q",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_TITLE, "Aviator_Tarix.xlsx")
            }

            startActivityForResult(intent, requestExcel)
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

        if (requestCode == requestExcel &&
            resultCode == Activity.RESULT_OK &&
            data?.data != null
        ) {
            try {
                val csv = java.io.File(filesDir, "ocr_history.csv")
                val rows = csv.readLines()

                contentResolver.openOutputStream(data.data!!)?.use { output ->
                    ZipOutputStream(output).use { zip ->

                        fun add(name: String, content: String) {
                            zip.putNextEntry(ZipEntry(name))
                            zip.write(content.toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }

                        add(
                            "[Content_Types].xml",
                            """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
                        )

                        add(
                            "_rels/.rels",
                            """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
                        )

                        add(
                            "xl/workbook.xml",
                            """<?xml version="1.0" encoding="UTF-8"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="Aviator Tarix" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""
                        )

                        add(
                            "xl/_rels/workbook.xml.rels",
                            """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
                        )

                        fun cell(ref: String, value: String): String {
                            val safe = value
                                .replace("&", "&amp;")
                                .replace("<", "&lt;")
                                .replace(">", "&gt;")
                                .replace("\"", "&quot;")
                            return """<c r="$ref" t="inlineStr"><is><t>$safe</t></is></c>"""
                        }

                        val sheet = StringBuilder()
                        sheet.append(
                            """<?xml version="1.0" encoding="UTF-8"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>"""
                        )

                        sheet.append("<row r=\"1\">")
                        sheet.append(cell("A1", "Sana va vaqt"))
                        sheet.append(cell("B1", "OCR natijasi"))
                        sheet.append("</row>")

                        var rowNumber = 2

                        for (line in rows) {
                            val parts = line.split("\",\"")
                            if (parts.size >= 2) {
                                val time = parts[0].removePrefix("\"")
                                val result = parts[1].removeSuffix("\"")

                                sheet.append("<row r=\"$rowNumber\">")
                                sheet.append(cell("A$rowNumber", time))
                                sheet.append(cell("B$rowNumber", result))
                                sheet.append("</row>")
                                rowNumber++
                            }
                        }

                        sheet.append("</sheetData></worksheet>")
                        add("xl/worksheets/sheet1.xml", sheet.toString())
                    }
                }

                Toast.makeText(
                    this,
                    "Excel fayli saqlandi",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Xatolik: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
