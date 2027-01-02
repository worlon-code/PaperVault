package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.MarkupStyle
import com.worloncode.papervault.core.model.engine.PagePicture
import com.worloncode.papervault.core.model.engine.PageNumbers
import com.worloncode.papervault.core.model.engine.PagePoint
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PdfContent
import com.worloncode.papervault.core.model.engine.PdfLinks
import com.worloncode.papervault.core.model.engine.PdfMarks
import com.worloncode.papervault.core.model.engine.TextAlign
import com.worloncode.papervault.core.model.engine.TextBlock
import com.worloncode.papervault.core.model.engine.Watermark
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

private fun rectJson(r: PageRect) = JSONArray(listOf(r.left, r.top, r.right, r.bottom).map { it.toDouble() })

private fun colorText(color: Int) = "#%06X".format(color and 0xFFFFFF)

private fun JSONObject.rect(key: String = "rect"): PageRect = getJSONArray(key).let {
    PageRect(it.getDouble(0).toFloat(), it.getDouble(1).toFloat(), it.getDouble(2).toFloat(), it.getDouble(3).toFloat())
}

/** Marks, page content and links, through [document]'s one way of changing itself. */
internal class RustContent(private val document: RustPdfDocument) : PdfMarks, PdfContent, PdfLinks {
    /** The arguments of a call on [page]; tools count pages from 1. */
    private fun on(page: Int): JSONObject {
        document.size(page) // an IndexOutOfBoundsException for a page that is not there
        return JSONObject().put("page", page + 1)
    }

    private fun picturePath(path: String): String {
        require(File(path).isFile) { "No picture at that path" }
        return File(path).absolutePath
    }

    override suspend fun markText(page: Int, areas: List<PageRect>, style: MarkupStyle, color: Int?) {
        val type = when (style) {
            MarkupStyle.Highlight -> "highlight"
            MarkupStyle.Underline -> "underline"
            MarkupStyle.StrikeOut -> "strikeout"
        }
        require(areas.isNotEmpty()) { "Nothing to mark" }
        // One comment over all the lines: corners top left, top right, bottom left, bottom right.
        val quads = areas.map { r ->
            val corners = listOf(r.left, r.top, r.right, r.top, r.left, r.bottom, r.right, r.bottom)
            JSONArray(corners.map { it.toDouble() })
        }
        val args = on(page).put("type", type).put("quads", JSONArray(quads))
        color?.let { args.put("color", colorText(it)) }
        document.change("comment_add", args)
    }

    override suspend fun draw(page: Int, strokes: List<List<PagePoint>>, color: Int, width: Float) {
        require(strokes.isNotEmpty() && strokes.all { it.isNotEmpty() }) { "Nothing to draw" }
        val lines = JSONArray()
        for (stroke in strokes) {
            lines.put(JSONArray(stroke.map { JSONArray(listOf(it.x.toDouble(), it.y.toDouble())) }))
        }
        val args = on(page).put("type", "ink").put("strokes", lines).put("color", colorText(color))
        document.change("comment_add", args.put("width", width.toDouble()))
    }

    override suspend fun note(page: Int, at: PagePoint, text: String) {
        val args = on(page).put("type", "note").put("contents", text)
        document.change("comment_add", args.put("at", JSONArray(listOf(at.x.toDouble(), at.y.toDouble()))))
    }

    override suspend fun write(page: Int, area: PageRect, text: String, size: Float, color: Int) {
        val args = on(page).put("text", text).put("rect", rectJson(area))
        document.change("page_add_text", args.put("size", size.toDouble()).put("color", colorText(color)))
    }

    override suspend fun picture(page: Int, area: PageRect, path: String) {
        document.change("page_add_image", on(page).put("path", picturePath(path)).put("rect", rectJson(area)))
    }

    override suspend fun removeComment(page: Int, index: Int) {
        // The tool would take a number below the first as the first.
        require(index >= 0) { "No comment $index" }
        document.change("comment_delete", on(page).put("index", index + 1))
    }

    override suspend fun watermark(watermark: Watermark, pages: List<Int>?) {
        val args = JSONObject().put("text", watermark.text).put("color", colorText(watermark.color))
        args.put("opacity", watermark.opacity.toDouble()).put("rotation", watermark.rotation.toDouble())
        args.put("behind", watermark.behind)
        watermark.size?.let { args.put("font_size", it.toDouble()) }
        pages?.let { args.put("pages", document.numbers(it)) }
        document.change("doc_watermark", args)
    }

    override suspend fun pageNumbers(numbers: PageNumbers, pages: List<Int>?) {
        val side = when (numbers.align) {
            TextAlign.Left -> "left"
            TextAlign.Right -> "right"
            TextAlign.Center, TextAlign.Justify -> "center"
        }
        val args = JSONObject().put((if (numbers.top) "header_" else "footer_") + side, numbers.format)
        args.put("start_number", numbers.start).put("font_size", numbers.size.toDouble())
        pages?.let { args.put("pages", document.numbers(it)) }
        document.change("doc_header_footer", args)
    }

    private suspend fun listed(page: Int, tool: String, key: String): List<JSONObject> {
        val args = on(page)
        val list = document.read(tool, args).getJSONArray(key)
        return (0 until list.length()).map { list.getJSONObject(it) }
    }

    override suspend fun blocks(page: Int): List<TextBlock> = listed(page, "text_paragraphs", "paragraphs").map {
        TextBlock(it.getInt("paragraph") - 1, it.getString("edit_text"), it.rect())
    }

    override suspend fun setParagraph(page: Int, index: Int, text: String) {
        document.change("text_edit", on(page).put("paragraph", index + 1).put("text", text))
    }

    // Vector artwork is listed with the pictures by the tool: it is not one.
    override suspend fun pictures(page: Int): List<PagePicture> =
        listed(page, "page_images", "images")
            .filter { it.getString("kind") == "image" }
            .map { PagePicture(it.getInt("image") - 1, it.rect()) }

    private suspend fun editPicture(page: Int, index: Int, action: String, more: JSONObject.() -> Unit = {}) {
        val args = on(page).put("image", index + 1).put("action", action)
        args.more()
        document.change("image_edit", args)
    }

    override suspend fun movePicture(page: Int, index: Int, to: PageRect) =
        editPicture(page, index, "move") { put("rect", rectJson(to)) }

    override suspend fun replacePicture(page: Int, index: Int, path: String) {
        val file = picturePath(path)
        editPicture(page, index, "replace") { put("path", file) }
    }

    override suspend fun removePicture(page: Int, index: Int) = editPicture(page, index, "delete")

    override suspend fun addWeb(page: Int, area: PageRect, address: String) {
        require(address.isNotBlank()) { "No address" }
        document.change("link_add", on(page).put("rect", rectJson(area)).put("url", address))
    }

    override suspend fun addJump(page: Int, area: PageRect, toPage: Int) {
        document.size(toPage)
        document.change("link_add", on(page).put("rect", rectJson(area)).put("to_page", toPage + 1))
    }

    override suspend fun removeLink(page: Int, index: Int) {
        require(index >= 0) { "No link $index" }
        document.change("link_delete", on(page).put("index", index + 1))
    }
}
