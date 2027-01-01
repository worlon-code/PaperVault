package com.worloncode.papervault.core.design

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role

// Values from Artefact's Motion.kt; the names are those of docs/design/MOTION.md.

/** Screens, sheets and fades. */
object Fluid {
    val Ease = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    fun <T> push() = tween<T>(420, easing = Ease)
    fun <T> pop() = tween<T>(360, easing = Ease)
    fun <T> rise() = tween<T>(400, easing = Ease)
    fun <T> dismiss() = tween<T>(260, easing = Ease)
    fun <T> fade() = tween<T>(200, easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f))
    const val PressedScale = 0.97f
}

/** Glass controls: menus, dialogs, toasts, thumbs. Never put overshoot on transparency. */
object GlassMotion {
    fun <T> unfold() = spring<T>(0.68f, 420f)
    fun <T> morph() = spring<T>(0.58f, 420f)
    fun <T> pop() = spring<T>(0.45f, 500f)
    fun <T> fold() = spring<T>(1f, 900f)
}

enum class Feel { Tap, Tick, ToggleOn, ToggleOff, Press, Confirm, Reject }

/** Plays a haptic that follows the phone's own setting. */
@Composable
fun rememberFeel(): (Feel) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { feel ->
            view.performHapticFeedback(
                when (feel) {
                    Feel.Tap -> HapticFeedbackConstants.VIRTUAL_KEY
                    Feel.Tick, Feel.ToggleOn, Feel.ToggleOff -> HapticFeedbackConstants.CLOCK_TICK
                    Feel.Press -> HapticFeedbackConstants.LONG_PRESS
                    Feel.Confirm -> HapticFeedbackConstants.CONTEXT_CLICK
                    Feel.Reject -> HapticFeedbackConstants.LONG_PRESS
                },
            )
        }
    }
}

/** A tap that sinks under the finger. Use it for anything tappable that is not a glass control. */
fun Modifier.pressable(enabled: Boolean = true, pressed: Float = Fluid.PressedScale, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) pressed else 1f, spring(1f, if (down) 1800f else 420f), label = "press")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
}
