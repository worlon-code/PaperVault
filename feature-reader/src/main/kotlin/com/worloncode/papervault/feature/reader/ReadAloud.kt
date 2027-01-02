package com.worloncode.papervault.feature.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.Paragraph
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.TextRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/** How much text is taken to last a second at normal speed: speech cannot be moved by time. */
private const val CHARS_PER_SECOND = 14
private const val SKIP_SECONDS = 15

private class Piece(val paragraph: Paragraph, val range: IntRange) {
    val text get() = paragraph.text.substring(range.first, range.last + 1)
}

/** Reads a document out, sentence by sentence (screen E08). Used from the main thread. */
internal class ReadAloud(
    private val context: Context,
    private val document: PdfDocument,
    private val scope: CoroutineScope,
    private val onPage: (Int) -> Unit,
    /** A string to show when reading cannot go on. */
    private val onProblem: (Int) -> Unit,
) {
    var active by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var speed by mutableStateOf(1f)
        private set
    var language by mutableStateOf<Locale?>(null)
        private set
    var speaking by mutableStateOf<Pair<Int, List<PageRect>>?>(null)
        private set

    private var speech: TextToSpeech? = null
    private var ready = false
    private var page = 0
    private var pieces = emptyList<Piece>()
    private var index = 0
    /** Where in the current piece the voice is. */
    private var offset = 0
    /** Names the latest utterance, so that one that was stopped changes nothing. */
    private var turn = 0
    private var loading: Job? = null

    fun languages(): List<Locale> =
        runCatching { speech?.availableLanguages?.sortedBy { it.displayName } }.getOrNull().orEmpty()

    /** Starts at page [from], at the sentence holding [glyph] if there is one. */
    fun start(from: Int, glyph: Int? = null) {
        active = true
        halt()
        if (ready) return load(from, glyph)
        speech?.shutdown()
        speech = TextToSpeech(context.applicationContext) { status ->
            scope.launch {
                if (status != TextToSpeech.SUCCESS) {
                    onProblem(R.string.reader_no_speech)
                    stop()
                } else if (active) {
                    ready = true
                    language = speech?.voice?.locale
                    speech?.setOnUtteranceProgressListener(progress)
                    load(from, glyph)
                }
            }
        }
    }

    private val progress = object : UtteranceProgressListener() {
        private var base = 0
        override fun onStart(utteranceId: String?) {
            scope.launch { if (utteranceId == turn.toString()) base = offset }
        }

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            scope.launch { if (utteranceId == turn.toString()) offset = base + start }
        }

        override fun onDone(utteranceId: String?) {
            scope.launch { if (utteranceId == turn.toString() && playing) next() }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            scope.launch {
                if (utteranceId == turn.toString()) {
                    onProblem(R.string.reader_no_speech)
                    stop()
                }
            }
        }
    }

    /** Reads page [from], or the first page after it that has text. */
    private fun load(from: Int, glyph: Int? = null) {
        loading?.cancel()
        loading = scope.launch {
            var at = from.coerceAtLeast(0)
            var found = emptyList<Piece>()
            while (at < document.pages) {
                found = piecesOf(at)
                if (found.isNotEmpty()) break
                at++
            }
            if (found.isEmpty()) {
                onProblem(R.string.reader_no_text)
                return@launch stop()
            }
            page = at
            pieces = found
            index = if (glyph == null || at != from) 0 else found.indexOfFirst {
                it.paragraph.glyphOfChar.getOrElse(it.range.last) { 0 } >= glyph
            }.coerceAtLeast(0)
            offset = 0
            onPage(page)
            speak()
        }
    }

    private suspend fun piecesOf(page: Int): List<Piece> = try {
        val max = TextToSpeech.getMaxSpeechInputLength() - 1
        document.text.paragraphs(page).flatMap { paragraph -> sentences(paragraph.text, max).map { Piece(paragraph, it) } }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    private fun speak() {
        val piece = pieces.getOrNull(index) ?: return
        val text = piece.text
        // Never begin in the middle of a word.
        offset = offset.coerceIn(0, text.length - 1)
        if (offset > 0) offset = text.lastIndexOf(' ', offset) + 1
        turn++
        playing = true
        speech?.setSpeechRate(speed)
        speech?.speak(text.substring(offset), TextToSpeech.QUEUE_FLUSH, null, turn.toString())
        highlight(piece)
    }

    private fun highlight(piece: Piece) {
        val glyphs = piece.paragraph.glyphOfChar
        if (piece.range.last >= glyphs.size) return
        val part = glyphs.subList(piece.range.first, piece.range.last + 1)
        val range = TextRange(page, part.min(), part.max() + 1)
        val on = page
        scope.launch {
            val rects = try {
                document.text.rects(range)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            if (active) speaking = on to rects
        }
    }

    private fun next() {
        offset = 0
        index++
        if (index < pieces.size) return speak()
        if (page + 1 < document.pages) load(page + 1) else stop()
    }

    private fun halt() {
        loading?.cancel()
        turn++
        speech?.stop()
        playing = false
    }

    fun pause() = halt()

    fun resume() {
        if (!ready || pieces.isEmpty()) return
        // Paused while the next page was being fetched.
        if (index < pieces.size) speak() else if (page + 1 < document.pages) load(page + 1) else stop()
    }

    /** [direction] is -1 or 1. */
    fun skip(direction: Int) {
        if (pieces.isEmpty()) return
        if (direction < 0 && index == 0 && offset == 0 && page > 0) {
            halt()
            return load(page - 1)
        }
        val to = skipFrom(pieces.map { it.range.count() }, index, offset, (direction * SKIP_SECONDS * CHARS_PER_SECOND * speed).toInt())
        halt()
        if (to == null) {
            if (page + 1 < document.pages) load(page + 1) else stop()
        } else {
            index = to.first
            offset = to.second
            speak()
        }
    }

    fun changeSpeed(to: Float) {
        speed = to
        if (playing) speak()
    }

    fun changeLanguage(to: Locale) {
        language = to
        speech?.setLanguage(to)
        if (playing) speak()
    }

    fun stop() {
        halt()
        active = false
        speaking = null
        pieces = emptyList()
    }

    fun close() {
        stop()
        speech?.shutdown()
        speech = null
        ready = false
    }
}
