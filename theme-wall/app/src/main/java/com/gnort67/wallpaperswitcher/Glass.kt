package com.gnort67.wallpaperswitcher

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

// Frosted glass, Android 17 style: translucent chrome over blurred content.
//  - Bars: backdrop blur of the content behind them (Haze, RenderEffect, Android 12+).
//  - Dialogs: platform window blur-behind (Android 12+, only when the system allows cross-window blur).
// Below Android 12 everything falls back to solid surfaces. To remove Haze, make the three
// helpers below no-ops and delete the dependency lines in app/build.gradle.kts.

internal val GlassSupported: Boolean get() = Build.VERSION.SDK_INT >= 31

@Composable
internal fun rememberGlassState(): HazeState = rememberHazeState()

internal fun Modifier.glassSource(state: HazeState, enabled: Boolean): Modifier =
    if (enabled) hazeSource(state) else this

@Composable
internal fun Modifier.glassBar(state: HazeState, enabled: Boolean): Modifier {
    if (!enabled) return this
    val style = remember { HazeBlurStyle { blurRadius(28.dp) } }
    return hazeBlur(input = HazeInput.Sources(state), style = style)
}

/** True when dialogs may use window blur: user setting on, Android 12+, and the system allows it. */
@Composable
internal fun rememberDialogGlass(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Prefs.get(ctx).glass && GlassSupported &&
            ctx.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
    }
}

/** Call from inside a dialog's content: blurs everything behind the dialog window. */
@Composable
internal fun DialogBlurEffect(enabled: Boolean, radiusDp: Int = 24) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    SideEffect {
        if (!enabled || Build.VERSION.SDK_INT < 31) return@SideEffect
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = (radiusDp * density).toInt() }
        window.setDimAmount(0.2f)
    }
}
