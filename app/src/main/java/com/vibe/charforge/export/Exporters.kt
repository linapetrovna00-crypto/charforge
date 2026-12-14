package com.vibe.charforge.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.vibe.charforge.generator.TextBuilder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object FileName {
    fun sanitize(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(60)
        return cleaned.ifEmpty { "персонаж" }
    }

    fun forExport(name: String, ext: String, createdAt: Long): String {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date(createdAt))
        return "${sanitize(name)}_$date.$ext"
    }
}

object Exporters {

    fun exportTxt(context: Context, name: String, fields: Map<String, String>, extendedPsych: Boolean, createdAt: Long): File {
        val text = TextBuilder.fullText(name, fields, extendedPsych)
        val file = File(exportDir(context), FileName.forExport(name, "txt", createdAt))
        file.writeText(text, Charsets.UTF_8)
        return file
    }

    private fun exportDir(context: Context): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "export")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportPdf(context: Context, name: String, fields: Map<String, String>, extendedPsych: Boolean, createdAt: Long): File {
        val sections = TextBuilder.fieldTexts(fields, extendedPsych)
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val doc = PdfDocument()
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        var canvas = page.canvas
        var y = margin

        val titlePaint = TextPaint().apply {
            color = Color.BLACK; textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val headerPaint = TextPaint().apply {
            color = Color.BLACK; textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.DKGRAY; textSize = 11f; typeface = Typeface.DEFAULT; isAntiAlias = true
        }

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
            canvas = page.canvas
            y = margin
        }

        fun drawBlock(text: String, paint: TextPaint, spacingAfter: Float) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .build()
            if (y + layout.height > pageHeight - margin) newPage()
            canvas.withTranslation(margin, y) { layout.draw(this) }
            y += layout.height + spacingAfter
        }

        drawBlock("Паспорт персонажа: $name", titlePaint, 12f)
        for ((title, lines) in sections) {
            drawBlock(title, headerPaint, 4f)
            for ((label, value) in lines) {
                drawBlock("$label: $value", bodyPaint, 4f)
            }
            y += 6f
        }
        doc.finishPage(page)

        val file = File(exportDir(context), FileName.forExport(name, "pdf", createdAt))
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private inline fun Canvas.withTranslation(x: Float, y: Float, block: Canvas.() -> Unit) {
        val checkpoint = save()
        translate(x, y)
        try { block() } finally { restoreToCount(checkpoint) }
    }

    fun exportDocx(context: Context, name: String, fields: Map<String, String>, extendedPsych: Boolean, createdAt: Long): File {
        val file = File(exportDir(context), FileName.forExport(name, "docx", createdAt))
        val sections = TextBuilder.fieldTexts(fields, extendedPsych)
        val zip = ZipOutputStream(FileOutputStream(file))
        zip.use { z ->
            z.putNextEntry(ZipEntry("[Content_Types].xml"))
            z.write(CONTENT_TYPES.toByteArray(Charsets.UTF_8))
            z.closeEntry()
            z.putNextEntry(ZipEntry("_rels/.rels"))
            z.write(ROOT_RELS.toByteArray(Charsets.UTF_8))
            z.closeEntry()
            z.putNextEntry(ZipEntry("word/document.xml"))
            z.write(buildDocumentXml(name, sections).toByteArray(Charsets.UTF_8))
            z.closeEntry()
        }
        return file
    }

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun paragraph(text: String, bold: Boolean, sizeHalfPoints: Int): String {
        val rPr = "<w:rPr>" +
            (if (bold) "<w:b/>" else "") +
            "<w:sz w:val=\"$sizeHalfPoints\"/><w:szCs w:val=\"$sizeHalfPoints\"/>" +
            "</w:rPr>"
        return "<w:p><w:r>$rPr<w:t xml:space=\"preserve\">${esc(text)}</w:t></w:r></w:p>"
    }

    private fun buildDocumentXml(name: String, sections: List<Pair<String, List<Pair<String, String>>>>): String {
        val body = StringBuilder()
        body.append(paragraph("Паспорт персонажа: $name", true, 36))
        for ((title, lines) in sections) {
            body.append(paragraph(title, true, 28))
            for ((label, value) in lines) {
                body.append(paragraph("$label: $value", false, 22))
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr></w:body></w:document>"""
    }

    private val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    private val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
}

object ImageStore {
    fun imageDir(context: Context): File {
        val dir = File(context.filesDir, "character_images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveFromUri(context: Context, uri: android.net.Uri, characterId: Long): String? {
        return try {
            val resolver = context.contentResolver
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) } ?: return null
            var sample = 1
            val maxDim = 1600
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) sample *= 2
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            val fileName = "char_${characterId}_${System.currentTimeMillis()}.jpg"
            val out = File(imageDir(context), fileName)
            FileOutputStream(out).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            bitmap.recycle()
            fileName
        } catch (e: Exception) {
            null
        }
    }

    fun deleteIn(context: Context, fileName: String?) {
        if (fileName.isNullOrBlank()) return
        File(imageDir(context), fileName).delete()
    }

    fun fileFor(context: Context, fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val f = File(imageDir(context), fileName)
        return if (f.exists()) f else null
    }

    fun renameDraft(context: Context, draftFileName: String?, characterId: Long): String? {
        if (draftFileName.isNullOrBlank()) return null
        val src = File(imageDir(context), draftFileName)
        if (!src.exists()) return null
        val target = File(imageDir(context), "char_${characterId}.jpg")
        if (target.exists() && target.absolutePath != src.absolutePath) target.delete()
        return if (src.renameTo(target)) target.name else draftFileName
    }
}
