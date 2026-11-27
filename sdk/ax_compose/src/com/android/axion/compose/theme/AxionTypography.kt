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
@file:OptIn(ExperimentalTextApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.android.axion.compose.theme

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

const val TABULAR_NUMS_FEATURE: String = "tnum"

private const val GOOGLE_SANS_FLEX_FAMILY = "google-sans-flex"

/**
 * Canonical `google-sans-flex` variable [FontFamily] bound to the system `google-sans-flex`
 * typeface across full Material 3 Expressive weight and italic stops (`W300`..`W800`).
 */
val GoogleSansFlexFontFamily: FontFamily = createNamedDeviceFontFamily(GOOGLE_SANS_FLEX_FAMILY)

/**
 * Returns a copy of this [TextStyle] with OpenType tabular numerals (`tnum`) enabled so live
 * counters, sliders, battery percentages, and timers never jitter horizontally.
 */
fun TextStyle.withTabularNums(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMS_FEATURE)

/**
 * Emphasized Material 3 Expressive tabular numeric [TextStyle] (`fontFeatureSettings = "tnum"`).
 */
@Composable
fun EmphasizedTabularStyle(
    base: TextStyle = MaterialTheme.typography.labelLargeEmphasized,
): TextStyle = base.withTabularNums()

private fun createNamedDeviceFontFamily(familyName: String): FontFamily {
    val name = DeviceFontFamilyName(familyName)
    return FontFamily(
        Font(name, FontWeight.Light, FontStyle.Normal),
        Font(name, FontWeight.Normal, FontStyle.Normal),
        Font(name, FontWeight.Medium, FontStyle.Normal),
        Font(name, FontWeight.SemiBold, FontStyle.Normal),
        Font(name, FontWeight.Bold, FontStyle.Normal),
        Font(name, FontWeight.ExtraBold, FontStyle.Normal),
        Font(name, FontWeight.Normal, FontStyle.Italic),
        Font(name, FontWeight.Medium, FontStyle.Italic),
        Font(name, FontWeight.SemiBold, FontStyle.Italic),
        Font(name, FontWeight.Bold, FontStyle.Italic),
        Font(name, FontWeight.ExtraBold, FontStyle.Italic),
    )
}

private class AxionFontFamily(context: Context) {
    private val brand: FontFamily =
        context.configFontFamily("config_headlineFontFamily", "config_headlineFontFamilyMedium")
            ?: GoogleSansFlexFontFamily
    private val plain: FontFamily =
        context.configFontFamily("config_bodyFontFamily", "config_bodyFontFamilyMedium")
            ?: GoogleSansFlexFontFamily

    fun brand(
        size: TextUnit,
        lineHeight: TextUnit,
        weight: FontWeight = FontWeight.Normal,
        tracking: TextUnit = 0.em,
    ): TextStyle = expressiveStyle(
        fontFamily = brand,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        hyphens = Hyphens.None,
    )

    fun brandEmphasized(
        size: TextUnit,
        lineHeight: TextUnit,
        weight: FontWeight = FontWeight.Bold,
        tracking: TextUnit = (-0.005).em,
    ): TextStyle = expressiveStyle(
        fontFamily = brand,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        hyphens = Hyphens.None,
    )

    fun plain(
        size: TextUnit,
        lineHeight: TextUnit,
        weight: FontWeight = FontWeight.Normal,
        tracking: TextUnit = 0.01.em,
        hyphens: Hyphens = Hyphens.Auto,
    ): TextStyle = expressiveStyle(
        fontFamily = plain,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        hyphens = hyphens,
    )

    fun plainEmphasized(
        size: TextUnit,
        lineHeight: TextUnit,
        weight: FontWeight = FontWeight.SemiBold,
        tracking: TextUnit = 0.005.em,
        hyphens: Hyphens = Hyphens.Auto,
    ): TextStyle = expressiveStyle(
        fontFamily = plain,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = tracking,
        hyphens = hyphens,
    )

    companion object {
        @SuppressLint("DiscouragedApi")
        private fun Context.configFontFamily(normalKey: String, mediumKey: String): FontFamily? {
            val normal = getAndroidConfig(normalKey)
            val medium = getAndroidConfig(mediumKey)
            if (normal.isEmpty() || medium.isEmpty()) return null
            if (normal == "sans-serif" && medium == "sans-serif-medium") {
                return GoogleSansFlexFontFamily
            }
            if (normal == GOOGLE_SANS_FLEX_FAMILY && medium == GOOGLE_SANS_FLEX_FAMILY) {
                return GoogleSansFlexFontFamily
            }
            val normalDevice = DeviceFontFamilyName(normal)
            val mediumDevice = DeviceFontFamilyName(medium)
            return FontFamily(
                Font(normalDevice, FontWeight.Light, FontStyle.Normal),
                Font(normalDevice, FontWeight.Normal, FontStyle.Normal),
                Font(mediumDevice, FontWeight.Medium, FontStyle.Normal),
                Font(mediumDevice, FontWeight.SemiBold, FontStyle.Normal),
                Font(normalDevice, FontWeight.Bold, FontStyle.Normal),
                Font(normalDevice, FontWeight.ExtraBold, FontStyle.Normal),
                Font(normalDevice, FontWeight.Normal, FontStyle.Italic),
                Font(mediumDevice, FontWeight.Medium, FontStyle.Italic),
                Font(mediumDevice, FontWeight.SemiBold, FontStyle.Italic),
                Font(normalDevice, FontWeight.Bold, FontStyle.Italic),
                Font(normalDevice, FontWeight.ExtraBold, FontStyle.Italic),
            )
        }

        @SuppressLint("DiscouragedApi")
        private fun Context.getAndroidConfig(name: String): String {
            val id = resources.getIdentifier(name, "string", "android")
            return if (id != 0) resources.getString(id) else ""
        }
    }
}

private fun expressiveStyle(
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit = 0.em,
    hyphens: Hyphens = Hyphens.None,
): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    fontSize = fontSize,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing,
    hyphens = hyphens,
)

private fun buildExpressiveTypography(context: Context): Typography {
    val f = AxionFontFamily(context)
    return Typography(
        displayLarge = f.brand(57.sp, 64.sp, FontWeight.Normal, (-0.01).em),
        displayLargeEmphasized = f.brandEmphasized(57.sp, 64.sp, FontWeight.Bold, (-0.015).em),
        displayMedium = f.brand(45.sp, 52.sp, FontWeight.Normal, (-0.005).em),
        displayMediumEmphasized = f.brandEmphasized(45.sp, 52.sp, FontWeight.Bold, (-0.01).em),
        displaySmall = f.brand(36.sp, 44.sp, FontWeight.Normal, 0.em),
        displaySmallEmphasized = f.brandEmphasized(36.sp, 44.sp, FontWeight.SemiBold, (-0.005).em),

        headlineLarge = f.brand(32.sp, 40.sp, FontWeight.Normal, 0.em),
        headlineLargeEmphasized = f.brandEmphasized(32.sp, 40.sp, FontWeight.Bold, (-0.005).em),
        headlineMedium = f.brand(28.sp, 36.sp, FontWeight.Normal, 0.em),
        headlineMediumEmphasized = f.brandEmphasized(28.sp, 36.sp, FontWeight.SemiBold, 0.em),
        headlineSmall = f.brand(24.sp, 32.sp, FontWeight.Normal, 0.em),
        headlineSmallEmphasized = f.brandEmphasized(24.sp, 32.sp, FontWeight.SemiBold, 0.em),

        titleLarge = f.brand(22.sp, 28.sp, FontWeight.Medium, 0.em),
        titleLargeEmphasized = f.brandEmphasized(22.sp, 28.sp, FontWeight.Bold, 0.em),
        titleMedium = f.brand(16.sp, 24.sp, FontWeight.Medium, 0.005.em),
        titleMediumEmphasized = f.brandEmphasized(16.sp, 24.sp, FontWeight.SemiBold, 0.005.em),
        titleSmall = f.brand(14.sp, 20.sp, FontWeight.Medium, 0.005.em),
        titleSmallEmphasized = f.brandEmphasized(14.sp, 20.sp, FontWeight.SemiBold, 0.005.em),

        bodyLarge = f.plain(16.sp, 24.sp, FontWeight.Normal, 0.01.em, Hyphens.Auto),
        bodyLargeEmphasized = f.plainEmphasized(16.sp, 24.sp, FontWeight.Medium, 0.01.em, Hyphens.Auto),
        bodyMedium = f.plain(14.sp, 20.sp, FontWeight.Normal, 0.015.em, Hyphens.Auto),
        bodyMediumEmphasized = f.plainEmphasized(14.sp, 20.sp, FontWeight.Medium, 0.015.em, Hyphens.Auto),
        bodySmall = f.plain(12.sp, 16.sp, FontWeight.Normal, 0.02.em, Hyphens.Auto),
        bodySmallEmphasized = f.plainEmphasized(12.sp, 16.sp, FontWeight.Medium, 0.02.em, Hyphens.Auto),

        labelLarge = f.plain(14.sp, 20.sp, FontWeight.Medium, 0.005.em, Hyphens.None),
        labelLargeEmphasized = f.plainEmphasized(14.sp, 20.sp, FontWeight.SemiBold, 0.005.em, Hyphens.None),
        labelMedium = f.plain(12.sp, 16.sp, FontWeight.Medium, 0.015.em, Hyphens.None),
        labelMediumEmphasized = f.plainEmphasized(12.sp, 16.sp, FontWeight.SemiBold, 0.015.em, Hyphens.None),
        labelSmall = f.plain(11.sp, 16.sp, FontWeight.Medium, 0.02.em, Hyphens.None),
        labelSmallEmphasized = f.plainEmphasized(11.sp, 16.sp, FontWeight.SemiBold, 0.02.em, Hyphens.None),
    )
}

@Composable
fun rememberAxionTypography(): Typography {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) { buildExpressiveTypography(context) }
}
