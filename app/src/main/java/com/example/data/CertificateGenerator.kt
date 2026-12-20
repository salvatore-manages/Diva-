package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CertificateGenerator {
    fun renderCertificateBitmap(
        context: Context,
        appName: String,
        recipientName: String,
        milestone: CertificateMilestone
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val pixelTypeface = ResourcesCompat.getFont(context, R.font.press_start_2p) ?: Typeface.MONOSPACE
        val displayTypeface = ResourcesCompat.getFont(context, R.font.silkscreen) ?: Typeface.MONOSPACE
        val bodyTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

        // 1. Electric blue grainy gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#2B2FE0"), Color.parseColor("#191BA8"), Color.parseColor("#3B3FF5")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle risograph dots / grain
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        }
        for (y in 28 until height step 36) {
            for (x in 28 until width step 36) {
                canvas.drawCircle(x.toFloat(), y.toFloat(), 1.8f, dotPaint)
            }
        }

        // 2. Decorative sparkles in lime, hot pink, tulip red
        drawSparkle(canvas, 130f, 125f, 34f, Color.parseColor("#DCFF4D"))
        drawSparkle(canvas, 955f, 145f, 38f, Color.parseColor("#FF4D94"))
        drawSparkle(canvas, 120f, 1205f, 30f, Color.parseColor("#E63946"))
        drawSparkle(canvas, 960f, 1185f, 40f, Color.parseColor("#DCFF4D"))
        drawSparkle(canvas, 220f, 210f, 18f, Color.parseColor("#FFFFFF"))
        drawSparkle(canvas, 860f, 1080f, 20f, Color.parseColor("#FF4D94"))

        // 3. Outer Win95 bevelled cream window card
        val cardRect = RectF(72f, 180f, width - 72f, height - 180f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 8, 10, 54)
        }
        canvas.drawRoundRect(
            RectF(cardRect.left + 14f, cardRect.top + 16f, cardRect.right + 14f, cardRect.bottom + 16f),
            24f, 24f, shadowPaint
        )

        val creamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBF8F1")
        }
        canvas.drawRoundRect(cardRect, 24f, 24f, creamPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#101222")
        }
        canvas.drawRoundRect(cardRect, 24f, 24f, borderPaint)

        // Title bar strip
        val barRect = RectF(cardRect.left + 10f, cardRect.top + 10f, cardRect.right - 10f, cardRect.top + 96f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                barRect.left, barRect.top, barRect.right, barRect.top,
                Color.parseColor("#0A0D7A"), Color.parseColor("#2B2FE0"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(barRect, 16f, 16f, barPaint)

        val barTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = displayTypeface
            textSize = 30f
        }
        canvas.drawText("${appName.uppercase(Locale.US)}.EXE // CERT", barRect.left + 32f, barRect.centerY() + 11f, barTextPaint)

        // Fake Win95 buttons _ □ X
        val winBtnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C8C9D1") }
        val winBtnText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101222")
            typeface = pixelTypeface
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        listOf("_", "□", "X").forEachIndexed { i, sym ->
            val bx = barRect.right - 168f + (i * 52f)
            val r = RectF(bx, barRect.centerY() - 22f, bx + 42f, barRect.centerY() + 22f)
            canvas.drawRect(r, winBtnPaint)
            canvas.drawRect(r, Paint().apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.BLACK })
            canvas.drawText(sym, r.centerX(), r.centerY() + 8f, winBtnText)
        }

        // Inner dashed accent border
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#2B2FE0")
        }
        canvas.drawRoundRect(
            RectF(cardRect.left + 36f, barRect.bottom + 36f, cardRect.right - 36f, cardRect.bottom - 36f),
            18f, 18f, innerBorder
        )

        // Header badge
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DCFF4D") }
        val pillRect = RectF(width / 2f - 230f, barRect.bottom + 72f, width / 2f + 230f, barRect.bottom + 132f)
        canvas.drawRoundRect(pillRect, 30f, 30f, pillPaint)
        canvas.drawRoundRect(pillRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#101222")
        })
        canvas.drawText(
            "OFFICIAL SLAY CERT",
            width / 2f,
            pillRect.centerY() + 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#101222")
                typeface = displayTypeface
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
        )

        // Certified text
        canvas.drawText(
            "CERTIFIES THAT",
            width / 2f,
            barRect.bottom + 215f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4E526B")
                typeface = displayTypeface
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
        )

        // Recipient name
        val cleanName = recipientName.ifBlank { "ICONIC BESTIE" }.uppercase(Locale.US)
        canvas.drawText(
            cleanName,
            width / 2f,
            barRect.bottom + 310f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B2FE0")
                typeface = pixelTypeface
                textSize = if (cleanName.length > 12) 40f else 52f
                textAlign = Paint.Align.CENTER
            }
        )

        // Underline accent
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF4D94")
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(200f, barRect.bottom + 340f, width - 200f, barRect.bottom + 340f, linePaint)

        // Milestone block
        canvas.drawText(
            milestone.title.uppercase(Locale.US),
            width / 2f,
            barRect.bottom + 430f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#101222")
                typeface = displayTypeface
                textSize = 40f
                textAlign = Paint.Align.CENTER
            }
        )

        canvas.drawText(
            milestone.subtitle,
            width / 2f,
            barRect.bottom + 490f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4E526B")
                typeface = bodyTypeface
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
        )

        // Row of 5 pixel hearts
        val heartStartX = width / 2f - (5 * 62f) / 2f
        for (i in 0 until 5) {
            drawPixelHeart(
                canvas,
                heartStartX + i * 62f + 4f,
                barRect.bottom + 545f,
                52f,
                if (milestone.unlocked || i < 3) Color.parseColor("#E63946") else Color.parseColor("#D9DCE6")
            )
        }

        // Date & stamp
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase(Locale.US)
        canvas.drawText(
            "ISSUED $dateStr",
            width / 2f,
            barRect.bottom + 670f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4E526B")
                typeface = displayTypeface
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
        )

        canvas.drawText(
            "VERIFIED BY ${appName.uppercase(Locale.US)} ★ STAY UNHINGED",
            width / 2f,
            barRect.bottom + 725f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B2FE0")
                typeface = bodyTypeface
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
        )

        return bitmap
    }

    private fun drawSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawPixelHeart(canvas: Canvas, x: Float, y: Float, size: Float, fillColor: Int) {
        val px = size / 7f
        val outline = Paint().apply { color = Color.parseColor("#101222") }
        val fill = Paint().apply { color = fillColor }
        val rows = listOf(
            "0110110",
            "1111111",
            "1111111",
            "0111110",
            "0011100",
            "0001000"
        )
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                if (ch == '1') {
                    canvas.drawRect(
                        x + c * px - 1f,
                        y + r * px - 1f,
                        x + (c + 1) * px + 1f,
                        y + (r + 1) * px + 1f,
                        outline
                    )
                    canvas.drawRect(
                        x + c * px + 1f,
                        y + r * px + 1f,
                        x + (c + 1) * px - 1f,
                        y + (r + 1) * px - 1f,
                        fill
                    )
                }
            }
        }
    }

    fun saveAndShareCertificate(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Result<Uri> {
        return try {
            val cleanFile = "${fileName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.png"
            val savedUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, cleanFile)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BLUE")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("Could not create MediaStore entry"))
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "BLUE").apply { mkdirs() }
                val file = File(dir, cleanFile)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Uri.fromFile(file)
            }

            // Launch share sheet for instant flexing
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, savedUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Flex your certificate")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            Result.success(savedUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
