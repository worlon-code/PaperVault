package com.worloncode.papervault.core.design

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

private val LocalWall = compositionLocalOf<Backdrop?> { null }

/** The gradient behind every screen. Glass inside [content] bends and blurs it. */
@Composable
fun Wallpaper(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = Vault.colors
    val backdrop = rememberLayerBackdrop()
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().layerBackdrop(backdrop).background(Brush.verticalGradient(colors.wall)).drawBehind {
                val places = listOf(Offset(0.1f, 0.08f), Offset(0.95f, 0.22f), Offset(0.8f, 0.92f))
                colors.blooms.forEachIndexed { i, (colour, strength) ->
                    val at = places[i % places.size]
                    val centre = Offset(size.width * at.x, size.height * at.y)
                    val radius = size.width * 0.9f
                    drawCircle(Brush.radialGradient(listOf(colour.copy(alpha = strength), Color.Transparent), centre, radius), radius, centre)
                }
            },
        )
        CompositionLocalProvider(LocalWall provides backdrop) { content() }
    }
}

/**
 * A floating surface. Android 12 and later blur what is behind it (13 and later also bend it);
 * older phones get a translucent fill with a rim.
 */
@Composable
fun GlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    fill: Color = Vault.colors.glass,
    blurRadius: Dp = 12.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val wall = LocalWall.current
    val rim = Vault.colors.rim
    val glass = if (wall != null && Build.VERSION.SDK_INT >= 31) {
        Modifier.drawBackdrop(
            backdrop = wall,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                if (Build.VERSION.SDK_INT >= 33) lens(12.dp.toPx(), 24.dp.toPx())
            },
            onDrawSurface = { drawRect(fill) },
        )
    } else {
        Modifier.clip(shape).background(fill)
    }
    Box(modifier.then(glass).border(1.dp, rim, shape), contentAlignment = contentAlignment, content = content)
}
