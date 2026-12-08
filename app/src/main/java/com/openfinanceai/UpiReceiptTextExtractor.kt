package com.openfinanceai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.google.android.gms.tasks.Tasks
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Extracts only receipt content explicitly shared or selected by the user. */
// Image OCR and scanned-PDF OCR are performed locally; source files remain in app cache only.
internal object UpiReceiptTextExtractor {
    suspend fun extract(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        when {
            mime == "application/pdf" || mime.endsWith("+pdf") -> extractPdf(context, uri)
            mime.startsWith("image/") -> extractImage(context, uri)
            else -> {
                // Some share providers omit MIME metadata; try PDF then image safely.
                runCatching { extractPdf(context, uri) }.getOrElse {
                    runCatching { extractImage(context, uri) }.getOrElse {
                        throw IllegalArgumentException("Unsupported receipt format. Share text, an image or a PDF.")
                    }
                }
            }
        }
    }

    private fun extractImage(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            Tasks.await(recognizer.process(image)).text
        } finally {
            recognizer.close()
        }
    }

    private fun extractPdf(context: Context, uri: Uri): String {
        val file = File.createTempFile("moneylog-upi-receipt-", ".pdf", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalArgumentException("Could not read the shared PDF receipt.")
            require(file.length() in 8L..(80L * 1024L * 1024L)) {
                "The shared PDF is empty or exceeds the 80 MB receipt limit."
            }
            PDFBoxResourceLoader.init(context.applicationContext)
            val text = runCatching {
                PDDocument.load(file).use { document ->
                    require(!document.isEncrypted) { "Password-protected PDF receipts are not supported." }
                    PDFTextStripper().getText(document)
                }
            }.getOrDefault("")
            if (text.trim().length >= 12) return text

            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            return descriptor.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    try {
                        buildString {
                            for (pageIndex in 0 until minOf(renderer.pageCount, 5)) {
                                renderer.openPage(pageIndex).use { page ->
                                    val scale = minOf(3, maxOf(1, 1800 / maxOf(page.width, page.height)))
                                    val bitmap = Bitmap.createBitmap(
                                        page.width * scale,
                                        page.height * scale,
                                        Bitmap.Config.ARGB_8888
                                    )
                                    try {
                                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        append(Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0))).text)
                                        append('\n')
                                    } finally {
                                        bitmap.recycle()
                                    }
                                }
                            }
                        }
                    } finally {
                        recognizer.close()
                    }
                }
            }
        } finally {
            file.delete()
        }
    }
}
