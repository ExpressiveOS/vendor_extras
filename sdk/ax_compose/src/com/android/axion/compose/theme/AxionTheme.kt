/*
 * Copyright (C) 2025-2026 AxionOS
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
import android.graphics.Color as AndroidColor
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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.android.axion.compose.preferences.ExpressiveShapes

@Composable
fun AxionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (darkTheme) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }

    val view = LocalView.current
    val activity = view.context.findActivity()
    if (applySystemBars && !view.isInEditMode && activity != null) {
        SideEffect {
            val window = activity.window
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
