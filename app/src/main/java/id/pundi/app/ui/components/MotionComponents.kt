package id.pundi.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object PundiMotion {
    val PageEnterTween = tween<IntOffset>(durationMillis = 200, easing = FastOutSlowInEasing)
    val PageExitTween = tween<IntOffset>(durationMillis = 180, easing = FastOutSlowInEasing)
    val PageFadeIn = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
    val PageFadeOut = tween<Float>(durationMillis = 120, easing = FastOutSlowInEasing)
}
