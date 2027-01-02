package com.worloncode.papervault.feature.reader

import androidx.compose.runtime.key
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.Candy
import com.worloncode.papervault.core.design.Feel
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.rememberFeel
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PageSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_ZOOM = 5f

private val Inverted = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/** What a page view shows on top of the pages and who hears of taps. */
internal class PageLook(
    val dark: Boolean,
    /** What read aloud is speaking: the page and its rectangles. */
    val speaking: Pair<Int, List<PageRect>>?,
    /** A tap at a place on a page, in points. */
    val onTap: (page: Int, x: Float, y: Float) -> Unit,
)

/** The pages of a document, scrolled or turned, with pinch and double tap zoom. */
@Composable
internal fun Pages(model: ReaderModel, sizes: List<PageSize>, mode: ViewMode, look: PageLook, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val viewport = constraints.maxWidth
        var zoom by rememberSaveable { mutableFloatStateOf(1f) }
        // Pages are drawn again only once the zoom rests.
        var settled by remember { mutableFloatStateOf(zoom) }
        LaunchedEffect(zoom) {
            delay(200)
            settled = zoom
        }
        if (mode == ViewMode.Continuous) {
            val list = rememberLazyListState(initialFirstVisibleItemIndex = model.page)
            val across = rememberScrollState()
            val scope = rememberCoroutineScope()
            val width = (viewport * zoom).toInt()
            fun zoomTo(next: Float, focus: Offset) {
                val to = next.coerceIn(1f, MAX_ZOOM)
                val by = to / zoom
                if (by == 1f) return
                val x = (across.value + focus.x) * (by - 1f)
                val y = (list.firstVisibleItemScrollOffset + focus.y) * (by - 1f)
                zoom = to
                scope.launch {
                    withFrameNanos { }
                    across.scrollBy(x)
                    list.scrollBy(y)
                }
            }
            val shown by remember {
                derivedStateOf {
                    val info = list.layoutInfo
                    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
                    info.visibleItemsInfo.lastOrNull { it.offset <= middle }?.index ?: list.firstVisibleItemIndex
                }
            }
            LaunchedEffect(list) { snapshotFlow { shown }.collect { model.at(it) } }
            val jump = model.jump
            LaunchedEffect(jump) {
                if (jump == null || jump.turn == model.shownJump || jump.page !in sizes.indices) return@LaunchedEffect
                model.shownJump = jump.turn
                val scale = width / sizes[jump.page].width.coerceAtLeast(1f)
                list.scrollToItem(jump.page, (jump.top * scale - 160).toInt().coerceAtLeast(0))
            }
            Box(Modifier.fillMaxSize().pinch { factor, focus -> zoomTo(zoom * factor, focus) }) {
                val widthDp = with(LocalDensity.current) { width.toDp() }
                LazyColumn(
                    Modifier.fillMaxHeight().horizontalScroll(across).width(widthDp),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sizes.size) { i ->
                        PageView(model, i, sizes[i], width, (viewport * settled).toInt(), look) {
                            zoomTo(if (zoom > 1f) 1f else 2f, Offset(viewport / 2f, 0f))
                        }
                    }
                }
            }
        } else {
            val per = if (mode == ViewMode.Two) 2 else 1
            key(per) {
                val pager = rememberPagerState(initialPage = model.page / per) { (sizes.size + per - 1) / per }
                LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { model.at(it * per) } }
                val jump = model.jump
                LaunchedEffect(jump) {
                    if (jump == null || jump.turn == model.shownJump || jump.page !in sizes.indices) return@LaunchedEffect
                    model.shownJump = jump.turn
                    pager.scrollToPage(jump.page / per)
                }
                HorizontalPager(pager, Modifier.fillMaxSize().pinch { factor, _ -> zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM) }) { at ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (i in at * per until minOf(at * per + per, sizes.size)) {
                                PageView(model, i, sizes[i], (viewport * zoom / per).toInt(), (viewport * settled / per).toInt(), look) {
                                    zoom = if (zoom > 1f) 1f else 2f
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Two fingers zoom; one finger is left to scrolling. */
@Composable
private fun Modifier.pinch(onZoom: (factor: Float, focus: Offset) -> Unit): Modifier {
    val zoom by rememberUpdatedState(onZoom)
    return pointerInput(Unit) { pinches { factor, focus -> zoom(factor, focus) } }
}

private suspend fun PointerInputScope.pinches(onZoom: (Float, Offset) -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val factor = event.calculateZoom()
                if (factor != 1f) onZoom(factor, event.calculateCentroid(useCurrent = false))
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
private fun PageView(
    model: ReaderModel,
    index: Int,
    size: PageSize,
    widthPx: Int,
    drawPx: Int,
    look: PageLook,
    onDoubleTap: () -> Unit,
) {
    val density = LocalDensity.current
    val scale = widthPx / size.width.coerceAtLeast(1f)
    val width = with(density) { widthPx.toDp() }
    val height = with(density) { (widthPx * ratioOf(size)).toDp() }
    val target = renderWidth(drawPx, size)
    var bitmap by remember(index) { mutableStateOf(model.cached(index, target)) }
    var failed by remember(index) { mutableStateOf(false) }
    LaunchedEffect(index, target) {
        val got = model.render(index, target)
        if (got != null) bitmap = got
        failed = got == null && bitmap == null
    }
    LaunchedEffect(index) { model.loadLinks(index) }

    val feel = rememberFeel()
    val scaleNow by rememberUpdatedState(scale)
    val tap by rememberUpdatedState(look.onTap)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    Box(
        Modifier.size(width, height).background(if (look.dark) Color.Black else Color.White).pointerInput(index) {
            detectTapGestures(
                onDoubleTap = { doubleTap() },
                onLongPress = {
                    feel(Feel.Press)
                    model.selectWord(index, it.x / scaleNow, it.y / scaleNow)
                },
                onTap = { tap(index, it.x / scaleNow, it.y / scaleNow) },
            )
        },
    ) {
        bitmap?.let {
            Image(
                it,
                stringResource(R.string.reader_page, index + 1),
                Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
                colorFilter = if (look.dark) Inverted else null,
            )
        }
        if (failed) {
            Text(stringResource(R.string.reader_page_failed), Modifier.align(Alignment.Center), style = Vault.type.body, color = if (look.dark) Color.White else Color.Black)
        }
        val accent = Vault.colors.accent
        Canvas(Modifier.fillMaxSize()) {
            fun mark(rects: List<PageRect>, color: Color) = rects.forEach {
                drawRect(color, Offset(it.left * scale, it.top * scale), Size((it.right - it.left) * scale, (it.bottom - it.top) * scale))
            }
            val current = model.hits.getOrNull(model.hit)
            model.hits.forEach {
                if (it.range.page == index) mark(it.rects, Candy.Lemon.copy(alpha = if (it === current) 0.65f else 0.3f))
            }
            if (model.selection?.page == index) mark(model.selectionRects, accent.copy(alpha = 0.3f))
            if (look.speaking?.first == index) mark(look.speaking.second, Candy.Lemon.copy(alpha = 0.45f))
            // The engine does not draw sticky notes.
            model.comments.forEach {
                if (it.page == index && it.type == "Text") {
                    drawCircle(Candy.Tangerine, 7.dp.toPx(), Offset(it.rect.left * scale + 7.dp.toPx(), it.rect.top * scale + 7.dp.toPx()))
                }
            }
        }
        val rects = model.selectionRects
        if (model.selection?.page == index && rects.isNotEmpty()) {
            val first = rects.first()
            val last = rects.last()
            Handle(Offset(first.left * scale, first.bottom * scale)) {
                model.dragSelection(true, it.x / scale, it.y / scale - (first.bottom - first.top) / 2)
            }
            Handle(Offset(last.right * scale, last.bottom * scale)) {
                model.dragSelection(false, it.x / scale, it.y / scale - (last.bottom - last.top) / 2)
            }
        }
    }
}

/** A round grip under one end of the selection. */
@Composable
private fun Handle(at: Offset, onMove: (Offset) -> Unit) {
    val now by rememberUpdatedState(at)
    val move by rememberUpdatedState(onMove)
    val half = with(LocalDensity.current) { 22.dp.toPx() }
    Box(
        Modifier.offset { IntOffset((now.x - half).toInt(), now.y.toInt()) }.size(44.dp).pointerInput(Unit) {
            var finger = Offset.Zero
            detectDragGestures(onDragStart = { finger = now }) { change, by ->
                change.consume()
                finger += by
                move(finger)
            }
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.size(16.dp).background(Vault.colors.accent, CircleShape))
    }
}
