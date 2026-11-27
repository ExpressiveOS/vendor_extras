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

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.axion.compose.expressive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.android.axion.compose.R

/**
 * Shared defaults for ExpressiveOS wavy progress bars and morphing polygon loading indicators.
 */
object ExpressiveLoadingDefaults {
    /**
     * Canonical 4-step ExpressiveOS polygon morph sequence:
     * `COOKIE_7 -> SOFT_BURST -> CLOVER -> SQUIRCLE`.
     */
    val MorphSequence: List<RoundedPolygon>
        get() = listOf(
            ExpressiveShapePreset.COOKIE_7.toRoundedPolygon(),
            ExpressiveShapePreset.SOFT_BURST.toRoundedPolygon(),
            ExpressiveShapePreset.CLOVER.toRoundedPolygon(),
            ExpressiveShapePreset.SQUIRCLE.toRoundedPolygon(),
        )
}

/**
 * Material 3 Expressive wavy linear progress indicator supporting both determinate (`0f..1f`)
 * and indeterminate (`progress = null`) modes.
 *
 * Automatically animates wave phase during active progress (`0f < progress < 1f`) and flattens to
 * a crisp straight pill track when `progress <= 0f`, `progress >= 1f`, or system animations are
 * disabled (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`), while preserving
 * [ProgressBarRangeInfo.Indeterminate] semantics for TalkBack on indeterminate indicators.
 */
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    amplitudeDp: Dp = 3.dp,
    wavelengthDp: Dp = WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    strokeWidth: Dp = 4.dp,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    stopSize: Dp = WavyProgressIndicatorDefaults.LinearTrackStopIndicatorSize,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val density = LocalDensity.current
    val loadingDescription = stringResource(R.string.ax_loading)

    val strokePx = with(density) { strokeWidth.toPx() }
    val stroke = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round) }
    val containerHeight = (strokeWidth + amplitudeDp.coerceAtLeast(0.dp) * 2).coerceAtLeast(strokeWidth)
    val maxAmplitudeFraction = if (reducedMotion || amplitudeDp <= 0.dp) {
        0f
    } else {
        (amplitudeDp / 3.dp).coerceIn(0f, 1f)
    }

    if (progress != null) {
        val targetProgress = progress.takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0f
        val animatedProgress by animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                WavyProgressIndicatorDefaults.ProgressAnimationSpec
            },
            label = "ExpressiveWavyLinearProgressValue",
        )
        val shouldFlatten = reducedMotion || targetProgress <= 0f || targetProgress >= 1f
        val waveAmplitudeFactor by animateFloatAsState(
            targetValue = if (shouldFlatten) 0f else maxAmplitudeFraction,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                MaterialTheme.motionScheme.defaultEffectsSpec()
            },
            label = "ExpressiveWavyLinearAmplitude",
        )

        LinearWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = modifier.height(containerHeight),
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            stopSize = stopSize,
            amplitude = { p ->
                if (p <= 0f || p >= 1f) 0f else waveAmplitudeFactor
            },
            wavelength = wavelengthDp,
            waveSpeed = if (reducedMotion || waveAmplitudeFactor == 0f) 0.dp else wavelengthDp,
        )
    } else if (reducedMotion) {
        // Static high-contrast pill segment under reduced motion with authentic indeterminate semantics.
        LinearWavyProgressIndicator(
            progress = { 0.38f },
            modifier = modifier
                .height(containerHeight)
                .clearAndSetSemantics {
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    contentDescription = loadingDescription
                },
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            stopSize = 0.dp,
            amplitude = { 0f },
            wavelength = wavelengthDp,
            waveSpeed = 0.dp,
        )
    } else {
        LinearWavyProgressIndicator(
            modifier = modifier
                .height(containerHeight)
                .semantics { contentDescription = loadingDescription },
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            amplitude = maxAmplitudeFraction,
            wavelength = wavelengthDp,
            waveSpeed = wavelengthDp,
        )
    }
}

/**
 * Material 3 Expressive wavy circular progress indicator supporting both determinate (`0f..1f`)
 * and indeterminate (`progress = null`) modes, flattening cleanly at boundaries and under
 * reduced motion (`ANIMATOR_DURATION_SCALE == 0f`).
 */
@Composable
fun ExpressiveWavyCircularProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    size: Dp = WavyProgressIndicatorDefaults.CircularContainerSize,
    amplitudeDp: Dp = 2.dp,
    wavelengthDp: Dp = WavyProgressIndicatorDefaults.CircularWavelength,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    strokeWidth: Dp = 4.dp,
    gapSize: Dp = WavyProgressIndicatorDefaults.CircularIndicatorTrackGapSize,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val density = LocalDensity.current
    val loadingDescription = stringResource(R.string.ax_loading)
    val strokePx = with(density) { strokeWidth.toPx() }
    val stroke = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round) }
    val maxAmplitudeFraction = if (reducedMotion || amplitudeDp <= 0.dp) {
        0f
    } else {
        (amplitudeDp / 2.dp).coerceIn(0f, 1f)
    }

    if (progress != null) {
        val targetProgress = progress.takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0f
        val animatedProgress by animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                WavyProgressIndicatorDefaults.ProgressAnimationSpec
            },
            label = "ExpressiveWavyCircularProgressValue",
        )
        val shouldFlatten = reducedMotion || targetProgress <= 0f || targetProgress >= 1f
        val waveAmplitudeFactor by animateFloatAsState(
            targetValue = if (shouldFlatten) 0f else maxAmplitudeFraction,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                MaterialTheme.motionScheme.defaultEffectsSpec()
            },
            label = "ExpressiveWavyCircularAmplitude",
        )

        CircularWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = modifier.size(size),
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            amplitude = { p ->
                if (p <= 0f || p >= 1f) 0f else waveAmplitudeFactor
            },
            wavelength = wavelengthDp,
            waveSpeed = if (reducedMotion || waveAmplitudeFactor == 0f) 0.dp else wavelengthDp,
        )
    } else if (reducedMotion) {
        CircularWavyProgressIndicator(
            progress = { 0.65f },
            modifier = modifier
                .size(size)
                .clearAndSetSemantics {
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    contentDescription = loadingDescription
                },
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            amplitude = { 0f },
            wavelength = wavelengthDp,
            waveSpeed = 0.dp,
        )
    } else {
        CircularWavyProgressIndicator(
            modifier = modifier
                .size(size)
                .semantics { contentDescription = loadingDescription },
            color = color,
            trackColor = trackColor,
            stroke = stroke,
            trackStroke = stroke,
            gapSize = gapSize,
            amplitude = maxAmplitudeFraction,
            wavelength = wavelengthDp,
            waveSpeed = wavelengthDp,
        )
    }
}

/**
 * Material 3 Expressive morphing polygon spinner cycling through
 * `COOKIE_7 -> SOFT_BURST -> CLOVER -> SQUIRCLE` with dynamic `primaryContainer` or
 * `tertiaryContainer` backing (when [useTertiaryContainer] is `true`).
 */
@Composable
fun ExpressiveMorphLoadingIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    contained: Boolean = true,
    useTertiaryContainer: Boolean = false,
    size: Dp = 48.dp,
    containerColor: Color = if (useTertiaryContainer) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    },
    indicatorColor: Color = when {
        contained && useTertiaryContainer -> MaterialTheme.colorScheme.onTertiaryContainer
        contained -> MaterialTheme.colorScheme.onPrimaryContainer
        useTertiaryContainer -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    },
    containerShape: Shape = CircleShape,
    polygons: List<RoundedPolygon> = ExpressiveLoadingDefaults.MorphSequence,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val loadingDescription = stringResource(R.string.ax_loading)
    val sizedModifier = modifier.size(size)

    if (progress != null) {
        val resolvedProgress = progress.takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0f
        if (contained) {
            ContainedLoadingIndicator(
                progress = { resolvedProgress },
                modifier = sizedModifier,
                containerColor = containerColor,
                indicatorColor = indicatorColor,
                containerShape = containerShape,
                polygons = polygons,
            )
        } else {
            LoadingIndicator(
                progress = { resolvedProgress },
                modifier = sizedModifier,
                color = indicatorColor,
                polygons = polygons,
            )
        }
    } else if (reducedMotion) {
        val indeterminateModifier = sizedModifier.clearAndSetSemantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            contentDescription = loadingDescription
        }
        if (contained) {
            ContainedLoadingIndicator(
                progress = { 0.33f },
                modifier = indeterminateModifier,
                containerColor = containerColor,
                indicatorColor = indicatorColor,
                containerShape = containerShape,
                polygons = polygons,
            )
        } else {
            LoadingIndicator(
                progress = { 0.33f },
                modifier = indeterminateModifier,
                color = indicatorColor,
                polygons = polygons,
            )
        }
    } else {
        val indeterminateModifier = sizedModifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            contentDescription = loadingDescription
        }
        if (contained) {
            ContainedLoadingIndicator(
                modifier = indeterminateModifier,
                containerColor = containerColor,
                indicatorColor = indicatorColor,
                containerShape = containerShape,
                polygons = polygons,
            )
        } else {
            LoadingIndicator(
                modifier = indeterminateModifier,
                color = indicatorColor,
                polygons = polygons,
            )
        }
    }
}
