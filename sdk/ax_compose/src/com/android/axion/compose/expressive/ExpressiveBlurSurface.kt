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

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * WCAG 2.2 AA contrast-safe frosted surface tokens for ExpressiveOS overlays, dialogs, and HUDs.
 */
object ExpressiveBlurDefaults {
    /** Minimum light-theme tonal scrim alpha (`>= 0.80f`) guaranteeing `>= 4.5:1` text contrast. */
    const val LightScrimAlphaFloor: Float = 0.80f

    /** Minimum dark-theme tonal scrim alpha (`>= 0.84f`) guaranteeing `>= 4.5:1` text contrast. */
    const val DarkScrimAlphaFloor: Float = 0.84f

    /** Mandatory opaque fallback alpha when Battery Saver, Reduce Blur, or non-blurred windows are active. */
    const val OpaqueFallbackAlpha: Float = 1.0f

    val DefaultCornerRadius: Dp = 28.dp
    val DefaultWindowBlurRadius: Dp = 32.dp
    const val DefaultWindowBlurRadiusPx: Int = 84
    val HighlightBorderWidth: Dp = 1.dp
}

private const val SETTING_DISABLE_WINDOW_BLURS = "disable_window_blurs"

/**
 * Process-scoped reference-counted observer for cross-window blur availability, Battery Saver,
 * and `disable_window_blurs`. Avoids duplicating system listener/receiver IPC registrations when
 * multiple frosted composables are active on screen simultaneously.
 */
private object ExpressiveBlurEnvironment {
    private val lock = Any()
    private var activeObservers = 0
    private var registeredContext: Context? = null
    private var blurListener: Consumer<Boolean>? = null
    private var powerReceiver: BroadcastReceiver? = null
    private var settingsObserver: ContentObserver? = null

    private val _blurSupported = MutableStateFlow(false)
    val blurSupported: StateFlow<Boolean> = _blurSupported.asStateFlow()

    // Incremented whenever Window.setupExpressiveWindowBlur updates a window's blur flags so
    // hosted ExpressiveBlurSurface composables re-evaluate real window-blur backing immediately.
    private val _windowBlurGeneration = MutableStateFlow(0)
    val windowBlurGeneration: StateFlow<Int> = _windowBlurGeneration.asStateFlow()

    fun notifyWindowBlurUpdated() {
        _windowBlurGeneration.value = _windowBlurGeneration.value + 1
    }

    fun acquire(context: Context) {
        val appContext = context.applicationContext ?: context
        synchronized(lock) {
            _blurSupported.value = isExpressiveWindowBlurSupported(appContext)
            activeObservers++
            if (activeObservers == 1) {
                registerLocked(appContext)
            }
        }
    }

    fun release() {
        synchronized(lock) {
            if (activeObservers <= 0) return
            activeObservers--
            if (activeObservers == 0) {
                unregisterLocked()
            }
        }
    }

    private fun registerLocked(appContext: Context) {
        registeredContext = appContext
        val windowManager = appContext.getSystemService(WindowManager::class.java)
        val resolver = appContext.contentResolver
        val mainExecutor = appContext.mainExecutor

        val refresh = {
            _blurSupported.value = isExpressiveWindowBlurSupported(appContext)
        }

        val listener = Consumer<Boolean> { refresh() }
        blurListener = listener
        try {
            windowManager?.addCrossWindowBlurEnabledListener(mainExecutor, listener)
        } catch (_: RuntimeException) {
            blurListener = null
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        try {
            appContext.registerReceiver(
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            )
            powerReceiver = receiver
        } catch (_: RuntimeException) {
            powerReceiver = null
        }

        val settingsUri = Settings.Global.getUriFor(SETTING_DISABLE_WINDOW_BLURS)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refresh()
            }
        }
        if (settingsUri != null) {
            try {
                resolver.registerContentObserver(settingsUri, false, observer)
                settingsObserver = observer
            } catch (_: RuntimeException) {
                settingsObserver = null
            }
        }

        refresh()
    }

    private fun unregisterLocked() {
        val appContext = registeredContext ?: return
        val windowManager = appContext.getSystemService(WindowManager::class.java)
        blurListener?.let { listener ->
            try {
                windowManager?.removeCrossWindowBlurEnabledListener(listener)
            } catch (_: RuntimeException) {
            }
        }
        powerReceiver?.let { receiver ->
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
        settingsObserver?.let { observer ->
            try {
                appContext.contentResolver.unregisterContentObserver(observer)
            } catch (_: RuntimeException) {
            }
        }
        blurListener = null
        powerReceiver = null
        settingsObserver = null
        registeredContext = null
    }
}

/**
 * Walks the full [ViewParent] chain from this [View] to locate an enclosing [DialogWindowProvider]
 * [Window], supporting Compose views nested inside intermediate Android `ViewGroup` wrappers.
 */
internal fun View.findDialogWindow(): Window? {
    var current: ViewParent? = parent
    while (current != null) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        current = current.parent
    }
    return null
}

private tailrec fun Context.findActivityWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}

internal fun View.hasRealWindowBlurBacking(applyDialogWindowBlur: Boolean): Boolean {
    if (isInEditMode) return applyDialogWindowBlur
    val dialogWindow = findDialogWindow()
    if (dialogWindow != null) {
        if (applyDialogWindowBlur) return true
        val attrs = dialogWindow.attributes
        if ((attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) != 0 ||
            attrs.blurBehindRadius > 0
        ) {
            return true
        }
    }
    val rootParams = rootView?.layoutParams as? WindowManager.LayoutParams
    if (rootParams != null) {
        if (rootParams.type >= WindowManager.LayoutParams.FIRST_SYSTEM_WINDOW) {
            return true
        }
        if ((rootParams.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) != 0 ||
            rootParams.blurBehindRadius > 0
        ) {
            return true
        }
    }
    val activityWindow = context.findActivityWindow()
    if (activityWindow != null) {
        val attrs = activityWindow.attributes
        if ((attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) != 0 ||
            attrs.blurBehindRadius > 0
        ) {
            return true
        }
    }
    return false
}

@Composable
private fun isDarkMaterialTheme(): Boolean =
    MaterialTheme.colorScheme.surface.luminance() < 0.5f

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
 * - `1.0f` opaque when [blurActive] is `false` (Battery Saver, cross-window blur disabled, or
 *   non-blurred Activity window)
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
 * Reactive state tracking whether frosted cross-window blur is currently active, backed by a
 * process-scoped reference-counted observer for [PowerManager.ACTION_POWER_SAVE_MODE_CHANGED],
 * [WindowManager.addCrossWindowBlurEnabledListener], and `Settings.Global.DISABLE_WINDOW_BLURS`.
 */
@Composable
fun rememberExpressiveBlurActive(enabled: Boolean = true): Boolean {
    val context = LocalContext.current
    val view = LocalView.current
    if (view.isInEditMode) {
        return enabled
    }

    DisposableEffect(context.applicationContext) {
        ExpressiveBlurEnvironment.acquire(context)
        onDispose {
            ExpressiveBlurEnvironment.release()
        }
    }

    val systemBlurAvailable by ExpressiveBlurEnvironment.blurSupported.collectAsState()
    return enabled && systemBlurAvailable
}

/**
 * Applies a WCAG 2.2 AA contrast-safe frosted tonal scrim (`>= 0.80f` alpha in light,
 * `>= 0.84f` in dark, `1.0f` opaque fallback when Battery Saver, Reduce Blur, or a non-blurred
 * Activity window is active) plus a subtle specular top-edge glass highlight rim.
 */
@Composable
fun Modifier.expressiveFrostedSurface(
    shape: Shape = RoundedCornerShape(ExpressiveBlurDefaults.DefaultCornerRadius),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    scrimAlpha: Float = if (isDarkMaterialTheme()) {
        ExpressiveBlurDefaults.DarkScrimAlphaFloor
    } else {
        ExpressiveBlurDefaults.LightScrimAlphaFloor
    },
    enabled: Boolean = true,
    showHighlightRim: Boolean = true,
    highlightWidth: Dp = ExpressiveBlurDefaults.HighlightBorderWidth,
    hasWindowBlur: Boolean = true,
): Modifier {
    val darkTheme = isDarkMaterialTheme()
    val systemBlurActive = rememberExpressiveBlurActive(enabled = enabled)
    val effectiveBlurActive = systemBlurActive && hasWindowBlur
    val effectiveAlpha = resolveExpressiveScrimAlpha(
        requestedAlpha = scrimAlpha,
        darkTheme = darkTheme,
        blurActive = effectiveBlurActive,
    )
    val fallbackOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    return this
        .clip(shape)
        .drawWithCache {
            val outline: Outline = shape.createOutline(size, layoutDirection, this)
            val strokePx = highlightWidth.toPx()
            val rimBrush = if (effectiveBlurActive) {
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
 * `PowerManager.isPowerSaveMode`, disabled cross-window blurs, or non-Dialog Activity windows
 * lacking real cross-window backdrop blur (preventing scrolled content from bleeding through
 * floating bars).
 *
 * When [applyDialogWindowBlur] is `true` inside a Compose `Dialog` / `BottomSheetDialog`, this
 * composable also walks the full [ViewParent] chain and configures
 * [Window.setupExpressiveWindowBlur] on the host dialog window.
 */
@Composable
fun ExpressiveBlurSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(ExpressiveBlurDefaults.DefaultCornerRadius),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = contentColorFor(tintColor),
    scrimAlpha: Float = if (isDarkMaterialTheme()) {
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
    val windowBlurGeneration by ExpressiveBlurEnvironment.windowBlurGeneration.collectAsState()
    val density = LocalDensity.current
    val view = LocalView.current

    if (applyDialogWindowBlur && !view.isInEditMode) {
        val dialogWindow = view.findDialogWindow()
        val radiusPx = with(density) { windowBlurRadius.roundToPx() }
        LaunchedEffect(dialogWindow, blurActive, radiusPx) {
            dialogWindow?.setupExpressiveWindowBlur(
                blurRadiusPx = radiusPx,
                enabled = blurActive,
            )
        }
    }

    // Re-evaluate whenever any window toggles blur flags via setupExpressiveWindowBlur.
    val hasWindowBlur = windowBlurGeneration >= 0 &&
        view.hasRealWindowBlurBacking(applyDialogWindowBlur = applyDialogWindowBlur)

    Box(
        modifier = modifier.expressiveFrostedSurface(
            shape = shape,
            tintColor = tintColor,
            scrimAlpha = scrimAlpha,
            enabled = enabled,
            showHighlightRim = showHighlightRim,
            hasWindowBlur = hasWindowBlur,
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
    ExpressiveBlurEnvironment.notifyWindowBlurUpdated()

    return canBlur
}
