package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.PageArea
import com.worloncode.papervault.core.model.engine.PageImage
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.engine.core.MobileSession
import com.worloncode.papervault.engine.core.TileRect
import kotlin.math.roundToInt

/** The renderer draws no tile larger than this on a side. */
private const val MAX_TILE = 4096

/** The largest drawing asked for at once, in pixels: 64 MB. */
private const val MAX_PIXELS = 16L * 1024 * 1024

/** A page of [size] drawn [width] pixels wide, or only [area] of that drawing. */
internal suspend fun drawPage(
    session: MobileSession,
    id: ULong,
    size: PageSize,
    page: Int,
    width: Int,
    area: PageArea?,
    onPage: OnPage,
): PageImage {
    require(width in 1..16384) { "width must be from 1 to 16384" }
    val scale = width / size.width
    val part = area ?: PageArea(0, 0, width, (size.height * scale).roundToInt().coerceAtLeast(1))
    require(part.x >= 0 && part.y >= 0 && part.width > 0 && part.height > 0) { "empty area" }
    require(part.width.toLong() * part.height <= MAX_PIXELS) { "area too large: draw it in parts" }
    return onPage(page) {
        val pixels = IntArray(part.width * part.height)
        for (top in 0 until part.height step MAX_TILE) {
            for (left in 0 until part.width step MAX_TILE) {
                val w = minOf(MAX_TILE, part.width - left)
                val h = minOf(MAX_TILE, part.height - top)
                val tile = TileRect((part.x + left).toUInt(), (part.y + top).toUInt(), w.toUInt(), h.toUInt())
                val image = session.renderPage(id, it, scale, tile)
                val drawn = toArgb(image.rgba, image.width.toInt(), image.height.toInt(), w, h)
                for (row in 0 until h) {
                    drawn.copyInto(pixels, (top + row) * part.width + left, row * w, (row + 1) * w)
                }
            }
        }
        PageImage(part.width, part.height, pixels)
    }
}

/** The engine's RGBA rows as [width] x [height] ARGB pixels, white where the image is smaller. */
internal fun toArgb(rgba: ByteArray, imageWidth: Int, imageHeight: Int, width: Int, height: Int): IntArray {
    val out = IntArray(width * height) { -1 }
    for (y in 0 until minOf(height, imageHeight)) {
        for (x in 0 until minOf(width, imageWidth)) {
            val i = (y * imageWidth + x) * 4
            out[y * width + x] = (rgba[i + 3].toInt() and 0xFF shl 24) or
                (rgba[i].toInt() and 0xFF shl 16) or
                (rgba[i + 1].toInt() and 0xFF shl 8) or
                (rgba[i + 2].toInt() and 0xFF)
        }
    }
    return out
}
