package com.tokoberas.app.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File

/** Pembuatan file PDF/CSV dan pembagiannya lewat Share Sheet Android (COM-01). */
object Exporter {
    fun dir(ctx: Context): File = File(ctx.cacheDir, "exports").apply { mkdirs() }

    fun safeName(s: String): String = s.replace(Regex("[^A-Za-z0-9_.-]"), "_")

    /** PDF teks monospasi. [receipt] = true menghasilkan satu halaman sempit (struk). */
    fun writePdf(file: File, lines: List<String>, receipt: Boolean) {
        val doc = PdfDocument()
        val pageW = if (receipt) 300 else 595
        val margin = if (receipt) 16f else 36f
        val lineH = 13.5f
        val pageH = if (receipt) maxOf(200, (lines.size * lineH + 2 * margin + 10).toInt()) else 842
        val paint = Paint().apply {
            typeface = Typeface.MONOSPACE
            textSize = 9f
            isAntiAlias = true
            color = Color.BLACK
        }
        val perPage = ((pageH - 2 * margin) / lineH).toInt().coerceAtLeast(1)
        val chunks = lines.chunked(perPage).ifEmpty { listOf(emptyList()) }
        chunks.forEachIndexed { i, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
            var y = margin + lineH
            chunk.forEach { page.canvas.drawText(it, margin, y, paint); y += lineH }
            doc.finishPage(page)
        }
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    /** CSV UTF-8 (dengan BOM agar terbaca benar di spreadsheet). */
    fun writeCsv(file: File, rows: List<List<String>>) {
        fun esc(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        file.writeText("\uFEFF" + rows.joinToString("\r\n") { r -> r.joinToString(",") { esc(it) } }, Charsets.UTF_8)
    }

    fun share(ctx: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Bagikan")
        if (ctx !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    }
}
