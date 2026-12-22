package com.paylog.app.ocr

import android.content.Context
import android.graphics.Rect
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max

/**
 * Reads the text in an image on the phone itself (ML Kit's bundled model, no network).
 * The image is only decoded for recognition. It is never copied or stored.
 */
object ScreenshotReader {
    private class Piece(val text: String, val box: Rect)

    /** Returns one string per visual row, top to bottom, with pieces on the same row joined by a space. */
    suspend fun readRows(context: Context, uri: Uri): List<String> {
        val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, uri) }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = suspendCancellableCoroutine<Text> { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
            return toRows(text)
        } finally {
            recognizer.close()
        }
    }

    private fun toRows(text: Text): List<String> {
        val pieces = text.textBlocks
            .flatMap { it.lines }
            .mapNotNull { line -> line.boundingBox?.let { Piece(line.text, it) } }
            .sortedBy { it.box.centerY() }

        val rows = mutableListOf<MutableList<Piece>>()
        for (piece in pieces) {
            val current = rows.lastOrNull()
            val reference = current?.first()
            val sameRow = reference != null &&
                abs(piece.box.centerY() - reference.box.centerY()) <
                0.6f * max(piece.box.height(), reference.box.height())
            if (sameRow) current.add(piece) else rows.add(mutableListOf(piece))
        }
        return rows.map { row -> row.sortedBy { it.box.left }.joinToString(" ") { it.text } }
    }
}
