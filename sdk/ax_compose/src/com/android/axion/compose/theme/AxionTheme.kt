/*
 * Copyright (C) 2025-2026 AxionOS
 * Copyright (C) 2026 The ExpressiveOS Project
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
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.axion.compose.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.database.ContentObserver
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.android.axion.compose.preferences.ExpressiveShapes

val LocalPureBlackEnabled = compositionLocalOf { false }

private fun readPureBlackSetting(context: Context): Boolean {
    return try {
        val cr = context.contentResolver
        val eos = Settings.Secure.getInt(cr, "eos_black_theme", -1)
        if (eos != -1) {
            eos == 1
        } else {
            Settings.Secure.getInt(cr, "berry_black_theme", 0) == 1
        }
    } catch (_: SecurityException) {
        false
    }
}

@Composable
fun rememberPureBlackEnabled(): Boolean {
    val view = LocalView.current
    if (view.isInEditMode) return false
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(readPureBlackSetting(context)) }
    DisposableEffect(context) {
        val cr = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = readPureBlackSetting(context)
            }
        }
        val registered = try {
            cr.registerContentObserver(
                Settings.Secure.getUriFor("eos_black_theme"),
                false,
                observer,
            )
            cr.registerContentObserver(
                Settings.Secure.getUriFor("berry_black_theme"),
                false,
                observer,
            )
            true
        } catch (_: SecurityException) {
            false
        }
        enabled = readPureBlackSetting(context)
        onDispose {
            if (registered) {
                try {
                    cr.unregisterContentObserver(observer)
                } catch (_: IllegalArgumentException) {
                }
            }
        }
    }
    return enabled
}

@Composable
fun AxionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val pureBlack = rememberPureBlackEnabled()
    val isPureBlackDark = darkTheme && pureBlack

    val colorScheme = remember(context, darkTheme, isPureBlackDark, configuration) {
        val base = if (darkTheme) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
        if (isPureBlackDark) {
            base.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceDim = Color(0xFF000000),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF101012),
                surfaceContainer = Color(0xFF141416),
                surfaceContainerHigh = Color(0xFF18181B),
                surfaceContainerHighest = Color(0xFF1C1C1F),
                surfaceBright = Color(0xFF222226),
                surfaceVariant = Color(0xFF18181B),
                surfaceTint = Color.Transparent,
                outline = Color(0xFF8E9099),
                outlineVariant = Color(0xFF34343A),
            )
        } else {
            base
        }
    }

    val view = LocalView.current
    val activity = view.context.findActivity()
    if (applySystemBars && !view.isInEditMode && activity != null) {
        val windowSurfaceArgb = colorScheme.surface.toArgb()
        SideEffect {
            val window = activity.window
            val tv = TypedValue()
            val isTranslucent = activity.theme.resolveAttribute(
                android.R.attr.windowIsTranslucent,
                tv,
                true,
            ) && tv.data != 0
            if (!isTranslucent) {
                window.setBackgroundDrawable(ColorDrawable(windowSurfaceArgb))
            }
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT
            window.isNavigationBarContrastEnforced = false
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val typography = rememberAxionTypography()

    CompositionLocalProvider(LocalPureBlackEnabled provides isPureBlackDark) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            shapes = ExpressiveShapes,
            typography = typography,
            motionScheme = MotionScheme.expressive(),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                content = content,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

object AxionColors {
    val gradientStart: Color
        @Composable get() = MaterialTheme.colorScheme.primaryContainer

    val gradientEnd: Color
        @Composable get() = MaterialTheme.colorScheme.tertiaryContainer

    val surfaceLowest: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLowest

    val surfaceLow: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow

    val surfaceContainer: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer

    val surfaceHigh: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

    val surfaceHighest: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest

    val cardBackground: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow

    val cardBackgroundHigher: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

    val glassSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

    val accentGlow: Color
        @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
}
