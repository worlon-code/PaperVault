package com.worloncode.papervault.feature.reader

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.Conflict
import com.worloncode.papervault.core.model.ReadingPlace
import com.worloncode.papervault.core.model.RecentItem
import com.worloncode.papervault.core.model.SaveTarget
import com.worloncode.papervault.core.model.engine.OutlineEntry
import com.worloncode.papervault.core.model.engine.PageLink
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfAttachment
import com.worloncode.papervault.core.model.engine.PdfComment
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.TextHit
import com.worloncode.papervault.core.model.engine.TextRange
import com.worloncode.papervault.core.ui.SaveChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal sealed interface ReaderState {
    data object Loading : ReaderState
    data object Locked : ReaderState
    data class Failed(val why: Failure) : ReaderState
    data class Ready(val document: PdfDocument, val sizes: List<PageSize>) : ReaderState
}

/** A wish to show a page, [top] points down it. [turn] makes two wishes for one place differ. */
internal data class Jump(val page: Int, val top: Float, val turn: Int)

/** Where saved text or an attachment comes from. */
internal sealed interface Saving {
    data object Copy : Saving
    data class Attachment(val index: Int) : Saving
    data object AllAttachments : Saving
    data class Highlights(val markdown: Boolean) : Saving
}

private data class Drawn(val page: Int, val width: Int)

/**
 * One open document. [external] is Quick Preview: the saved passwords are tried here instead of on
 * track 04's screen. Nothing is kept about a file unless [keeps], which is false for a copy of
 * another app's file.
 */
internal class ReaderModel(
    val path: String,
    private val services: AppServices,
    val external: Boolean,
    private val keeps: Boolean = !external,
) : ViewModel() {
    var state by mutableStateOf<ReaderState>(ReaderState.Loading)
        private set

    /** The unlock screen has been asked for once by itself. */
    var asked = false

    /** A typed password (B48) did not open the file. */
    var wrongPassword by mutableStateOf(false)
        private set

    val name: String = File(path).name
    var page by mutableStateOf(0)
        private set
    var place by mutableStateOf(ReadingPlace())
        private set
    /** Set to the page the document was reopened at (E09), until dismissed. */
    var continuedAt by mutableStateOf<Int?>(null)
    var jump by mutableStateOf<Jump?>(null)
        private set
    private var turns = 0
    /** The last [Jump] a page view has acted on. */
    var shownJump = 0

    private var document: PdfDocument? = null
    private var closed = false

    private val drawn = object : LruCache<Drawn, Bitmap>((Runtime.getRuntime().maxMemory() / 6).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) {
        override fun sizeOf(key: Drawn, value: Bitmap) = value.byteCount
    }
    private val links = mutableStateMapOf<Int, List<PageLink>>()

    var comments by mutableStateOf<List<PdfComment>>(emptyList())
        private set
    var outline by mutableStateOf<List<OutlineEntry>>(emptyList())
        private set
    var attachments by mutableStateOf<List<PdfAttachment>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            show(if (external) openWithSaved(services.pdf, services.passwords, path) else openAt(services.pdf, path))
        }
    }

    /** A password from the unlock screen, which has already remembered it, or typed into Quick Preview. */
    fun unlock(password: String) {
        if (document != null) return
        wrongPassword = false
        state = ReaderState.Loading
        viewModelScope.launch {
            val result = openAt(services.pdf, path, password)
            if (result == Opened.Locked) wrongPassword = true
            // Quick Preview has no unlock screen to remember it.
            if (external && result is Opened.Document) remembering(result, services.passwords, path, password)
            show(result)
        }
    }

    private suspend fun show(result: Opened) {
        // A second answer, from a double tap or a restored screen, must not replace an open document.
        if (document != null) {
            (result as? Opened.Document)?.document?.close()
            return
        }
        when (result) {
            Opened.Locked -> state = ReaderState.Locked
            is Opened.Refused -> state = ReaderState.Failed(result.why)
            is Opened.Document -> {
                val doc = result.document
                if (closed) return doc.close()
                document = doc
                val sizes = (0 until doc.pages).map { doc.size(it) }
                if (keeps) {
                    place = quietly { services.places.get(path) } ?: ReadingPlace()
                    page = resumePage(place, doc.pages)
                    if (page > 0) {
                        continuedAt = page
                        goTo(page)
                    }
                    services.settings.putString(TABS_KEY, encodeTabs(withTab(decodeTabs(services.settings.getString(TABS_KEY)), path)))
                }
                state = ReaderState.Ready(doc, sizes)
                if (keeps) quietly { services.library.opened(RecentItem(path, name, File(path).length(), System.currentTimeMillis())) }
                comments = quietly { doc.comments() }.orEmpty()
                outline = quietly { doc.outline() }.orEmpty()
                attachments = quietly { doc.attachments() }.orEmpty()
            }
        }
    }

    /** For things that may fail without the screen failing. */
    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    fun goTo(page: Int, top: Float = 0f) {
        jump = Jump(page, top, ++turns)
    }

    /** The page now on screen. */
    fun at(now: Int) {
        if (now == page) return
        page = now
        keep(place.copy(page = now))
    }

    fun toggleBookmark() = keep(place.copy(page = page).bookmarked(page))

    private fun keep(to: ReadingPlace) {
        place = to
        if (keeps) viewModelScope.launch { quietly { services.places.set(path, to) } }
    }

    fun cached(page: Int, width: Int): ImageBitmap? = drawn.get(Drawn(page, width))?.asImageBitmap()

    /** Null when the page cannot be drawn. */
    suspend fun render(page: Int, width: Int): ImageBitmap? {
        cached(page, width)?.let { return it }
        val doc = document ?: return null
        return try {
            val image = doc.render(page, width)
            val bitmap = withContext(Dispatchers.Default) {
                Bitmap.createBitmap(image.pixels, image.width, image.height, Bitmap.Config.ARGB_8888)
            }
            drawn.put(Drawn(page, width), bitmap)
            bitmap.asImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            drawn.evictAll()
            null
        }
    }

    fun linksOf(page: Int): List<PageLink> = links[page].orEmpty()

    suspend fun loadLinks(page: Int) {
        if (page in links) return
        val doc = document ?: return
        links[page] = quietly { doc.links(page) }.orEmpty()
    }

    // Find (E03).

    var finding by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
        private set
    val hits = mutableStateListOf<TextHit>()
    var hit by mutableStateOf(-1)
        private set
    var searching by mutableStateOf(false)
        private set
    private var search: Job? = null

    fun startFind() {
        finding = true
    }

    fun endFind() {
        search?.cancel()
        finding = false
        searching = false
        query = ""
        hits.clear()
        hit = -1
    }

    fun find(text: String) {
        query = text
        search?.cancel()
        hits.clear()
        hit = -1
        val doc = document
        searching = doc != null && text.isNotBlank()
        if (doc == null || text.isBlank()) return
        val from = page
        search = viewModelScope.launch {
            for (p in 0 until doc.pages) {
                val found = quietly { doc.text.find(p, text) }.orEmpty()
                hits.addAll(found)
                if (hit < 0 && p >= from && found.isNotEmpty()) select(hits.size - found.size)
            }
            if (hit < 0 && hits.isNotEmpty()) select(0)
            searching = false
        }
    }

    fun step(by: Int) = select(stepHit(hit, hits.size, by))

    private fun select(index: Int) {
        hit = index
        hits.getOrNull(index)?.let { goTo(it.range.page, it.rects.firstOrNull()?.top ?: 0f) }
    }

    // Selected text (E17).

    var selection by mutableStateOf<TextRange?>(null)
        private set
    var selectionRects by mutableStateOf<List<PageRect>>(emptyList())
        private set
    private var selecting: Job? = null

    fun selectWord(page: Int, x: Float, y: Float) {
        val doc = document ?: return
        selecting?.cancel()
        selecting = viewModelScope.launch { setSelection(quietly { doc.text.wordAt(page, x, y, slop = 6f) }) }
    }

    /** Moves the start or the end of the selection to a place on its page. */
    fun dragSelection(start: Boolean, x: Float, y: Float) {
        val doc = document ?: return
        val now = selection ?: return
        selecting?.cancel()
        selecting = viewModelScope.launch {
            val glyph = quietly { doc.text.nearestGlyph(now.page, x, y) } ?: return@launch
            setSelection(
                if (start) now.copy(start = glyph.coerceAtMost(now.end - 1))
                else now.copy(end = (glyph + 1).coerceAtLeast(now.start + 1)),
            )
        }
    }

    private suspend fun setSelection(range: TextRange?) {
        val doc = document ?: return
        val rects = if (range == null) emptyList() else quietly { doc.text.rects(range) }.orEmpty()
        selection = range
        selectionRects = rects
    }

    fun clearSelection() {
        selecting?.cancel()
        selection = null
        selectionRects = emptyList()
    }

    suspend fun selectedText(): String? {
        val doc = document ?: return null
        val range = selection ?: return null
        return quietly { doc.text.textOf(range) }
    }

    // Saving. The open file is never changed: its own bytes are copied.

    /** What waits for the "where to save" screen. */
    var saving: Saving? = null
    private var copy: SaveChoice? = null

    /** True once a copy has been saved: "Save" then updates it. */
    val hasCopy get() = copy != null

    private suspend fun saveCopy(choice: SaveChoice? = copy): Boolean {
        val to = choice ?: return false
        val conflict = if (choice === copy) Conflict.Replace else Conflict.KeepBoth
        val wanted = safeName(to.name, name)
        val saved = quietly {
            services.saver.save(wanted, to.target, conflict) { out ->
                withContext(Dispatchers.IO) { File(path).inputStream().use { it.copyTo(out) } }
            }
        } ?: return false
        copy = SaveChoice(File(saved).name, to.target)
        return true
    }

    /** Writes [copy] again, after a first save. */
    fun saveAgain(done: (Boolean) -> Unit) {
        viewModelScope.launch { done(saveCopy()) }
    }

    /** What the "where to save" screen answered. */
    fun finishSave(choice: SaveChoice, done: (Boolean) -> Unit) {
        val what = saving
        saving = null
        viewModelScope.launch {
            done(
                when (what) {
                    // The app was restarted while the person was choosing.
                    null -> false
                    Saving.Copy -> saveCopy(choice)
                    is Saving.Attachment, Saving.AllAttachments -> saveAttachments(what, choice)
                    is Saving.Highlights -> saveHighlights(what.markdown, choice.target, choice.name)
                },
            )
        }
    }

    /** A plain file of attachment [index] in [folder], to hand to another app. */
    suspend fun copyAttachment(index: Int, folder: File): File? {
        val doc = document ?: return null
        val attachment = attachments.getOrNull(index) ?: return null
        val own = newFolder(folder)
        val file = File(own, safeName(attachment.name, "file", null))
        var done = false
        return try {
            quietly {
                withContext(Dispatchers.IO) {
                    own.mkdirs()
                    file.outputStream().use { doc.saveAttachment(index, it) }
                }
                done = true
                file
            }
        } finally {
            if (!done) own.deleteRecursively()
        }
    }

    private suspend fun saveAttachments(which: Saving, choice: SaveChoice): Boolean {
        val doc = document ?: return false
        val wanted = when (which) {
            is Saving.Attachment -> listOf(which.index to safeName(choice.name, "file", null))
            else -> attachments.mapIndexed { i, it -> i to safeName(it.name, "file", null) }
        }
        var all = true
        for ((index, fileName) in wanted) {
            val saved = quietly { services.saver.save(fileName, choice.target) { doc.saveAttachment(index, it) } }
            if (saved == null) all = false
        }
        return all
    }

    private suspend fun saveHighlights(markdown: Boolean, target: SaveTarget, fileName: String): Boolean {
        val doc = document ?: return false
        val marks = comments.filter { it.type == "Highlight" }.map { Marked(it.page, textUnder(doc, it), it.contents) }
        val text = exportHighlights(name, marks, markdown)
        val wanted = safeName(fileName, "Highlights", if (markdown) "md" else "txt")
        return quietly { services.saver.save(wanted, target) { out -> out.write(text.toByteArray()) } } != null
    }

    private suspend fun textUnder(doc: PdfDocument, comment: PdfComment): String = quietly {
        val r = comment.rect
        val line = (r.bottom - r.top).coerceAtMost(12f) / 2
        val first = doc.text.nearestGlyph(comment.page, r.left + 1, r.top + line)
        val last = doc.text.nearestGlyph(comment.page, r.right - 1, r.bottom - line)
        if (first == null || last == null || last < first) "" else doc.text.textOf(TextRange(comment.page, first, last + 1))
    }.orEmpty()

    override fun onCleared() {
        closed = true
        document?.close()
        document = null
        drawn.evictAll()
    }

    companion object {
        const val TABS_KEY = "reader.tabs"
    }
}
