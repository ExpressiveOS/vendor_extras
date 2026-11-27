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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star

/**
 * Canonical Material 3 Expressive polygon presets backed by normalized [RoundedPolygon]s.
 */
enum class ExpressiveShapePreset {
    PILL,
    SQUIRCLE,
    COOKIE_7,
    COOKIE_9,
    SOFT_BURST,
    CLOVER,
}

private fun ExpressiveShapePreset.isCornerMorphPreset(): Boolean =
    this == ExpressiveShapePreset.PILL || this == ExpressiveShapePreset.SQUIRCLE

/**
 * Returns the normalized [RoundedPolygon] corresponding to this [ExpressiveShapePreset].
 */
fun ExpressiveShapePreset.toRoundedPolygon(): RoundedPolygon = when (this) {
    ExpressiveShapePreset.PILL -> MaterialShapes.Pill
    ExpressiveShapePreset.SQUIRCLE -> MaterialShapes.Square
    ExpressiveShapePreset.COOKIE_7 -> MaterialShapes.Cookie7Sided
    ExpressiveShapePreset.COOKIE_9 -> MaterialShapes.Cookie9Sided
    ExpressiveShapePreset.SOFT_BURST -> MaterialShapes.SoftBurst
    ExpressiveShapePreset.CLOVER -> MaterialShapes.Clover4Leaf
}

/**
 * Remembers a Compose [Shape] for this [ExpressiveShapePreset].
 *
 * For [ExpressiveShapePreset.PILL] and [ExpressiveShapePreset.SQUIRCLE], returns crisp geometric
 * rounded shapes so rectangular containers never shear or tilt. Decorative polygon presets remain
 * backed by Material 3 Expressive [RoundedPolygon]s.
 */
@Composable
fun ExpressiveShapePreset.toComposeShape(startAngle: Int = 0): Shape = when {
    this == ExpressiveShapePreset.PILL && startAngle == 0 -> CircleShape
    this == ExpressiveShapePreset.SQUIRCLE && startAngle == 0 -> RoundedCornerShape(16.dp)
    else -> toRoundedPolygon().toShape(startAngle = startAngle)
}

/**
 * Reusable normalized [RoundedPolygon] builders for custom emblems, badges, tiles, and morphs.
 */
object ExpressivePolygons {
    val Pill: RoundedPolygon
        get() = MaterialShapes.Pill

    val Squircle: RoundedPolygon
        get() = MaterialShapes.Square

    val Cookie7: RoundedPolygon
        get() = MaterialShapes.Cookie7Sided

    val Cookie9: RoundedPolygon
        get() = MaterialShapes.Cookie9Sided

    val SoftBurst: RoundedPolygon
        get() = MaterialShapes.SoftBurst

    val Clover: RoundedPolygon
        get() = MaterialShapes.Clover4Leaf

    fun fromPreset(preset: ExpressiveShapePreset): RoundedPolygon = preset.toRoundedPolygon()

    fun squircle(
        cornerRadius: Float = 0.42f,
        smoothing: Float = 0.6f,
    ): RoundedPolygon = RoundedPolygon.rectangle(
        rounding = CornerRounding(
            radius = cornerRadius.coerceIn(0f, 1f),
            smoothing = smoothing.coerceIn(0f, 1f),
        ),
    ).normalized()

    fun pill(
        width: Float = 2f,
        height: Float = 1f,
        smoothing: Float = 0f,
    ): RoundedPolygon = RoundedPolygon.pill(
        width = width,
        height = height,
        smoothing = smoothing.coerceIn(0f, 1f),
    ).normalized()

    fun starBurst(
        numVerticesPerRadius: Int = 8,
        innerRadius: Float = 0.72f,
        cornerRadius: Float = 0.22f,
        smoothing: Float = 0.5f,
    ): RoundedPolygon = RoundedPolygon.star(
        numVerticesPerRadius = numVerticesPerRadius.coerceAtLeast(3),
        innerRadius = innerRadius.coerceIn(0.1f, 0.99f),
        rounding = CornerRounding(
            radius = cornerRadius.coerceIn(0f, 1f),
            smoothing = smoothing.coerceIn(0f, 1f),
        ),
    ).normalized()
}

/**
 * Remembers a [Morph] between two [ExpressiveShapePreset]s.
 */
@Composable
fun rememberExpressiveMorph(
    start: ExpressiveShapePreset,
    end: ExpressiveShapePreset,
): Morph = remember(start, end) {
    Morph(start.toRoundedPolygon(), end.toRoundedPolygon())
}

/**
 * Remembers a [Morph] between two normalized [RoundedPolygon]s.
 */
@Composable
fun rememberExpressiveMorph(
    start: RoundedPolygon,
    end: RoundedPolygon,
): Morph = remember(start, end) {
    Morph(start, end)
}

/**
 * Geometric [Shape] interpolating smoothly between a rounded squircle (`[squircleCornerDp]`) and
 * a true `50%` stadium pill (`min(width, height) / 2`) so buttons and containers of any aspect
 * ratio maintain perfectly circular end-caps without shearing or diagonal tilt.
 */
private class GeometricPillSquircleShape(
    private val pillFraction: Float,
    private val squircleCornerDp: Dp = 12.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.isEmpty()) {
            return Outline.Rectangle(Rect.Zero)
        }
        val pillRadius = minOf(size.width, size.height) / 2f
        val squircleRadius = with(density) { squircleCornerDp.toPx() }.coerceIn(0f, pillRadius)
        val radius = lerp(squircleRadius, pillRadius, pillFraction).coerceIn(0f, pillRadius)
        return Outline.Rounded(
            RoundRect(
                rect = Rect(Offset.Zero, size),
                cornerRadius = CornerRadius(radius, radius),
            ),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GeometricPillSquircleShape) return false
        return pillFraction == other.pillFraction && squircleCornerDp == other.squircleCornerDp
    }

    override fun hashCode(): Int {
        var result = pillFraction.hashCode()
        result = 31 * result + squircleCornerDp.hashCode()
        return result
    }
}

/**
 * Compose [Shape] wrapper that evaluates a [Morph] at [progress] (`0f..1f`), isotropically scaling
 * to `1:1` (`min(width, height)`) and centering the interpolated cubic contour cleanly within the
 * target layout bounds so decorative polygons (`Cookie7`, `SoftBurst`, `Clover`) never stretch or
 * shear on non-square containers.
 */
class MorphPolygonShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationDegrees: Float = 0f,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.isEmpty()) {
            return Outline.Rectangle(Rect.Zero)
        }

        val clampedProgress = progress.coerceIn(0f, 1f)
        val path = Path()
        var isFirst = true
        morph.forEachCubic(clampedProgress) { cubic ->
            if (isFirst) {
                path.moveTo(cubic.anchor0X, cubic.anchor0Y)
                isFirst = false
            }
            path.cubicTo(
                cubic.control0X,
                cubic.control0Y,
                cubic.control1X,
                cubic.control1Y,
                cubic.anchor1X,
                cubic.anchor1Y,
            )
        }
        path.close()

        val uniformSide = minOf(size.width, size.height)
        val scaleMatrix = Matrix().apply {
            scale(x = uniformSide, y = uniformSide)
        }
        path.transform(scaleMatrix)

        val bounds = path.getBounds()
        path.translate(size.center - bounds.center)

        if (rotationDegrees != 0f) {
            val rotationMatrix = Matrix().apply {
                translate(x = size.center.x, y = size.center.y)
                rotateZ(rotationDegrees)
                translate(x = -size.center.x, y = -size.center.y)
            }
            path.transform(rotationMatrix)
        }

        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorphPolygonShape) return false
        return morph == other.morph &&
            progress == other.progress &&
            rotationDegrees == other.rotationDegrees
    }

    override fun hashCode(): Int {
        var result = morph.hashCode()
        result = 31 * result + progress.hashCode()
        result = 31 * result + rotationDegrees.hashCode()
        return result
    }
}

/**
 * Surface container that smoothly morphs its geometry between [inactivePreset] and [activePreset]
 * on press or [active] state using `MaterialTheme.motionScheme.fastSpatialSpec()`, snapping
 * instantaneously when `ANIMATOR_DURATION_SCALE == 0f`.
 *
 * `PILL <-> SQUIRCLE` containers animate geometric corner radii (`50%` stadium pill <-> `16.dp`
 * squircle) without aspect-ratio distortion, while decorative polygon presets (`COOKIE_7`,
 * `SOFT_BURST`, `CLOVER`) use centered `1:1` [MorphPolygonShape].
 */
@Composable
fun ExpressiveMorphContainer(
    active: Boolean = false,
    modifier: Modifier = Modifier,
    inactivePreset: ExpressiveShapePreset = ExpressiveShapePreset.SQUIRCLE,
    activePreset: ExpressiveShapePreset = ExpressiveShapePreset.PILL,
    rotationDegrees: Float = 0f,
    containerColor: Color = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    },
    contentColor: Color = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    },
    border: BorderStroke? = null,
    enabled: Boolean = true,
    hapticOnClick: Boolean = true,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    contentAlignment: Alignment = Alignment.Center,
    role: Role? = if (onClick != null) Role.Button else null,
    selected: Boolean? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    val isPressed by interactionSource.collectIsPressedAsState()
    val useGeometricCornerMorph =
        inactivePreset.isCornerMorphPreset() && activePreset.isCornerMorphPreset()

    val targetProgress = when {
        active && isPressed -> 0.72f
        active || isPressed -> 1f
        else -> 0f
    }

    val spatialSpec = if (reducedMotion) {
        snap()
    } else {
        MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    }

    val morphProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spatialSpec,
        label = "ExpressiveMorphContainerProgress",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = spatialSpec,
        label = "ExpressiveMorphContainerScale",
    )

    val shape: Shape = if (useGeometricCornerMorph) {
        val startPill = if (inactivePreset == ExpressiveShapePreset.PILL) 1f else 0f
        val endPill = if (activePreset == ExpressiveShapePreset.PILL) 1f else 0f
        val pillFraction = lerp(startPill, endPill, morphProgress)
        remember(pillFraction) {
            GeometricPillSquircleShape(
                pillFraction = pillFraction,
                squircleCornerDp = 16.dp,
            )
        }
    } else {
        val morph = rememberExpressiveMorph(inactivePreset, activePreset)
        remember(morph, morphProgress, rotationDegrees) {
            MorphPolygonShape(
                morph = morph,
                progress = morphProgress,
                rotationDegrees = rotationDegrees,
            )
        }
    }

    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                } else {
                    Modifier
                },
            )
            .then(
                if (selected != null) {
                    Modifier.semantics { this.semanticSelected = selected }
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .then(
                if (border != null) {
                    Modifier.border(border, shape)
                } else {
                    Modifier
                },
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        enabled = enabled,
                        role = role,
                        onClick = {
                            if (hapticOnClick) {
                                haptics.performConfirm()
                            }
                            onClick()
                        },
                    )
                } else {
                    Modifier
                },
            )
            .alpha(if (enabled) 1f else 0.38f),
        contentAlignment = contentAlignment,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Interactive Material 3 Expressive button that morphs its shape between [restingPreset]
 * (or [selectedPreset] when [selected]) and [pressedPreset] on touch with spring physics and
 * tactile confirmation feedback.
 *
 * Uses symmetric geometric corner-radius morphing (`50%` full pill resting <-> `12.dp` pressed)
 * for `PILL`/`SQUIRCLE` buttons so CTAs of any width retain crisp circular end-caps.
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    restingPreset: ExpressiveShapePreset = ExpressiveShapePreset.PILL,
    pressedPreset: ExpressiveShapePreset = ExpressiveShapePreset.SQUIRCLE,
    selectedPreset: ExpressiveShapePreset = ExpressiveShapePreset.PILL,
    containerColor: Color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    },
    contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    },
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    hapticOnClick: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    leadingIcon: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    val isPressed by interactionSource.collectIsPressedAsState()

    val basePreset = if (selected) selectedPreset else restingPreset
    val useGeometricCornerMorph =
        basePreset.isCornerMorphPreset() && pressedPreset.isCornerMorphPreset()
    val spatialSpec = if (reducedMotion) {
        snap()
    } else {
        MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    }

    val morphProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spatialSpec,
        label = "ExpressiveMorphButtonProgress",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.97f else 1f,
        animationSpec = spatialSpec,
        label = "ExpressiveMorphButtonScale",
    )

    val shape: Shape = if (useGeometricCornerMorph) {
        val startPill = if (basePreset == ExpressiveShapePreset.PILL) 1f else 0f
        val endPill = if (pressedPreset == ExpressiveShapePreset.PILL) 1f else 0f
        val pillFraction = lerp(startPill, endPill, morphProgress)
        remember(pillFraction) {
            GeometricPillSquircleShape(
                pillFraction = pillFraction,
                squircleCornerDp = 12.dp,
            )
        }
    } else {
        val morph = rememberExpressiveMorph(basePreset, pressedPreset)
        remember(morph, morphProgress) {
            MorphPolygonShape(morph = morph, progress = morphProgress)
        }
    }

    Row(
        modifier = modifier
            .semantics { role = Role.Button }
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (enabled) {
                    containerColor
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                },
            )
            .then(
                if (border != null) {
                    Modifier.border(border, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (hapticOnClick) {
                        haptics.performConfirm()
                    }
                    onClick()
                },
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val resolvedContentColor = if (enabled) {
            contentColor
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLargeEmphasized) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                content()
            }
        }
    }
}
