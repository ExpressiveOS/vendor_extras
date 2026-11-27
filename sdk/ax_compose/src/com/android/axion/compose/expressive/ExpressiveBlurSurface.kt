/*
 * Copyright (C) 2025-2026 ExpressiveOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.axion.compose.expressive

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer
import kotlin.math.roundToInt

/**
 * WCAG 2.2 AA contrast-safe frosted surface tokens for ExpressiveOS overlays, dialogs, and HUDs.
 */
object ExpressiveBlurDefaults {
    /** Minimum light-theme tonal scrim alpha (`>= 0.80f`) guaranteeing `>= 4.5:1` text contrast. */
    const val LightScrimAlphaFloor: Float = 0.80f

    /** Minimum dark-theme tonal scrim alpha (`>= 0.84f`) guaranteeing `>= 4.5:1` text contrast. */
    const val DarkScrimAlphaFloor: Float = 0.84f

    /** Mandatory opaque fallback alpha when Battery Saver or Reduce Blur is active. */
    const val OpaqueFallbackAlpha: Float = 1.0f

    val DefaultCornerRadius: Dp = 28.dp
    val DefaultWindowBlurRadius: Dp = 32.dp
    const val DefaultWindowBlurRadiusPx: Int = 84
    val HighlightBorderWidth: Dp = 1.dp
}

private const val SETTING_DISABLE_WINDOW_BLURS = "disable_window_blurs"

/**
 * Evaluates whether live window blurs are currently permitted by Battery Saver,
 * [WindowManager.isCrossWindowBlurEnabled], and `Settings.Global.DISABLE_WINDOW_BLURS`.
 */
fun isExpressiveWindowBlurSupported(context: Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java)
    if (powerManager?.isPowerSaveMode == true) {
        return false
    }
    val disableBlurs = Settings.Global.getInt(
        context.contentResolver,
        SETTING_DISABLE_WINDOW_BLURS,
        0,
    ) != 0
    if (disableBlurs) {
        return false
    }
    val windowManager = context.getSystemService(WindowManager::class.java) ?: return false
    return try {
        windowManager.isCrossWindowBlurEnabled
    } catch (_: RuntimeException) {
        false
    }
}

/**
 * Resolves the contrast-safe tonal scrim alpha:
 * - `1.0f` opaque when [blurActive] is `false` (Battery Saver or cross-window blur disabled)
 * - `>= 0.84f` in dark theme, `>= 0.80f` in light theme when [blurActive] is `true`.
 */
fun resolveExpressiveScrimAlpha(
    requestedAlpha: Float,
    darkTheme: Boolean,
    blurActive: Boolean,
): Float {
    if (!blurActive) {
        return ExpressiveBlurDefaults.OpaqueFallbackAlpha
    }
    val floor = if (darkTheme) {
        ExpressiveBlurDefaults.DarkScrimAlphaFloor
    } else {
        ExpressiveBlurDefaults.LightScrimAlphaFloor
    }
    return requestedAlpha.coerceIn(floor, ExpressiveBlurDefaults.OpaqueFallbackAlpha)
}

/**
 * Reactive state tracking whether frosted cross-window blur is currently active, listening to
 * [PowerManager.ACTION_POWER_SAVE_MODE_CHANGED], [WindowManager.addCrossWindowBlurEnabledListener],
 * and [Settings.Global.DISABLE_WINDOW_BLURS].
 */
@Composable
fun rememberExpressiveBlurActive(enabled: Boolean = true): Boolean {
    val context = LocalContext.current
    var systemBlurAvailable by remember(context) {
        mutableStateOf(isExpressiveWindowBlurSupported(context))
    }

    DisposableEffect(context) {
        val windowManager = context.getSystemService(WindowManager::class.java)
        val resolver = context.contentResolver
        val mainExecutor = context.mainExecutor

        val refresh = {
            systemBlurAvailable = isExpressiveWindowBlurSupported(context)
        }

        val blurListener = Consumer<Boolean> { refresh() }
        try {
            windowManager?.addCrossWindowBlurEnabledListener(mainExecutor, blurListener)
        } catch (_: RuntimeException) {
        }

        val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        val powerRegistered = try {
            context.registerReceiver(
                powerReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            )
            true
        } catch (_: RuntimeException) {
            false
        }

        val settingsUri = Settings.Global.getUriFor(SETTING_DISABLE_WINDOW_BLURS)
        val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refresh()
            }
        }
        if (settingsUri != null) {
            resolver.registerContentObserver(settingsUri, false, settingsObserver)
        }

        refresh()

        onDispose {
            try {
                windowManager?.removeCrossWindowBlurEnabledListener(blurListener)
            } catch (_: RuntimeException) {
            }
            if (powerRegistered) {
                try {
                    context.unregisterReceiver(powerReceiver)
                } catch (_: IllegalArgumentException) {
                }
            }
            resolver.unregisterContentObserver(settingsObserver)
        }
    }

    return enabled && systemBlurAvailable
}

/**
 * Applies a WCAG 2.2 AA contrast-safe frosted tonal scrim (`>= 0.80f` alpha in light,
 * `>= 0.84f` in dark, `1.0f` opaque fallback when Battery Saver or Reduce Blur is active)
 * plus a subtle specular top-edge glass highlight rim.
 */
@Composable
fun Modifier.expressiveFrostedSurface(
    shape: Shape = RoundedCornerShape(ExpressiveBlurDefaults.DefaultCornerRadius),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    scrimAlpha: Float = if (isSystemInDarkTheme()) {
        ExpressiveBlurDefaults.DarkScrimAlphaFloor
    } else {
        ExpressiveBlurDefaults.LightScrimAlphaFloor
    },
    enabled: Boolean = true,
    showHighlightRim: Boolean = true,
    highlightWidth: Dp = ExpressiveBlurDefaults.HighlightBorderWidth,
): Modifier {
    val darkTheme = isSystemInDarkTheme()
    val blurActive = rememberExpressiveBlurActive(enabled = enabled)
    val effectiveAlpha = resolveExpressiveScrimAlpha(
        requestedAlpha = scrimAlpha,
        darkTheme = darkTheme,
        blurActive = blurActive,
    )
    val fallbackOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    return this
        .clip(shape)
        .drawWithCache {
            val outline: Outline = shape.createOutline(size, layoutDirection, this)
            val strokePx = highlightWidth.toPx()
            val rimBrush = if (blurActive) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (darkTheme) 0.20f else 0.65f),
                        Color.White.copy(alpha = if (darkTheme) 0.04f else 0.14f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(fallbackOutlineColor, fallbackOutlineColor),
                )
            }

            onDrawBehind {
                drawOutline(
                    outline = outline,
                    color = tintColor.copy(alpha = effectiveAlpha),
                )
                if (showHighlightRim && strokePx > 0f) {
                    drawOutline(
                        outline = outline,
                        brush = rimBrush,
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }
}

/**
 * Frosted Material 3 Expressive surface composable with WCAG 2.2 AA contrast-safe tonal scrim
 * floor (`>= 0.80f` light / `>= 0.84f` dark) and automatic `1.0f` opaque fallback under
 * `PowerManager.isPowerSaveMode` or disabled cross-window blurs.
 *
 * When [applyDialogWindowBlur] is `true` inside a Compose `Dialog` / `BottomSheetDialog`, this
 * composable also configures [Window.setupExpressiveWindowBlur] on the host dialog window.
 */
@Composable
fun ExpressiveBlurSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(ExpressiveBlurDefaults.DefaultCornerRadius),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = contentColorFor(tintColor),
    scrimAlpha: Float = if (isSystemInDarkTheme()) {
        ExpressiveBlurDefaults.DarkScrimAlphaFloor
    } else {
        ExpressiveBlurDefaults.LightScrimAlphaFloor
    },
    enabled: Boolean = true,
    applyDialogWindowBlur: Boolean = false,
    windowBlurRadius: Dp = ExpressiveBlurDefaults.DefaultWindowBlurRadius,
    showHighlightRim: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val blurActive = rememberExpressiveBlurActive(enabled = enabled)
    val density = LocalDensity.current
    val view = LocalView.current

    if (applyDialogWindowBlur && !view.isInEditMode) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val radiusPx = with(density) { windowBlurRadius.roundToPx() }
        LaunchedEffect(dialogWindow, blurActive, radiusPx) {
            dialogWindow?.setupExpressiveWindowBlur(
                blurRadiusPx = radiusPx,
                enabled = blurActive,
            )
        }
    }

    Box(
        modifier = modifier.expressiveFrostedSurface(
            shape = shape,
            tintColor = tintColor,
            scrimAlpha = scrimAlpha,
            enabled = enabled,
            showHighlightRim = showHighlightRim,
        ),
        contentAlignment = contentAlignment,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Configures Kawase background and blur-behind radii on a dialog, sheet, or `TYPE_APPLICATION_OVERLAY`
 * [Window], automatically falling back to `0` blur radius when [PowerManager.isPowerSaveMode] is
 * active or [WindowManager.isCrossWindowBlurEnabled] is `false`.
 *
 * @return `true` if live window blur was applied, `false` if opaque fallback is active.
 */
fun Window.setupExpressiveWindowBlur(
    blurRadiusPx: Int = ExpressiveBlurDefaults.DefaultWindowBlurRadiusPx,
    blurBehindRadiusPx: Int = (blurRadiusPx * 0.6f).roundToInt(),
    enabled: Boolean = true,
): Boolean {
    val canBlur = enabled &&
        blurRadiusPx > 0 &&
        isExpressiveWindowBlurSupported(context)

    val effectiveBgRadius = if (canBlur) blurRadiusPx.coerceAtLeast(0) else 0
    val effectiveBehindRadius = if (canBlur) blurBehindRadiusPx.coerceAtLeast(0) else 0

    val decor = peekDecorView()
    if (decor != null) {
        if (decor.isAttachedToWindow) {
            setBackgroundBlurRadius(effectiveBgRadius)
        } else {
            decor.addOnAttachStateChangeListener(
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) {
                        v.removeOnAttachStateChangeListener(this)
                        setBackgroundBlurRadius(effectiveBgRadius)
                    }

                    override fun onViewDetachedFromWindow(v: View) = Unit
                },
            )
        }
    }

    val params = attributes
    params.setBlurBehindRadius(effectiveBehindRadius)
    params.flags = if (effectiveBehindRadius > 0) {
        params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
    } else {
        params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
    }
    attributes = params

    return canBlur
}
