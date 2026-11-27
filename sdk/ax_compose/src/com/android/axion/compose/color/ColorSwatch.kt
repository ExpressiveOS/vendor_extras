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

package com.android.axion.compose.color

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.android.axion.compose.R
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveReducedMotion
import java.util.Locale

@Composable
fun AxSplitColorSwatch(
    label: String,
    lightColor: Color,
    darkColor: Color,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentInset: Dp = 4.dp,
) {
    AxColorSwatchFrame(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        size = size,
        contentDescription = label,
    ) {
        val contentSize = (size - contentInset * 2).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier
                .size(contentSize)
                .clip(CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .size(width = contentSize / 2, height = contentSize)
                    .background(lightColor),
            )
            Box(
                modifier = Modifier
                    .size(width = contentSize / 2, height = contentSize)
                    .background(darkColor),
            )
        }
    }
}

@Composable
fun AxColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentInset: Dp = 4.dp,
    contentDescription: String? = if (onClick != null) {
        stringResource(
            R.string.ax_color_swatch_color,
            String.format(Locale.US, "#%06X", 0xFFFFFF and color.toArgb()),
        )
    } else {
        null
    },
) {
    AxColorSwatchFrame(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        size = size,
        contentDescription = contentDescription,
    ) {
        val contentSize = (size - contentInset * 2).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .size(contentSize)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
fun AxCustomColorSwatch(
    color: Color?,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentInset: Dp = 4.dp,
    contentDescription: String? = if (onClick != null) {
        if (color != null) {
            stringResource(
                R.string.ax_color_swatch_color,
                String.format(Locale.US, "#%06X", 0xFFFFFF and color.toArgb()),
            )
        } else {
            stringResource(R.string.ax_color_swatch_custom)
        }
    } else {
        null
    },
) {
    AxColorSwatchFrame(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        size = size,
        contentDescription = contentDescription,
    ) {
        val contentSize = (size - contentInset * 2).coerceAtLeast(0.dp)
        if (color != null) {
            Box(
                modifier = Modifier
                    .size(contentSize)
                    .clip(CircleShape)
                    .background(color),
            )
        } else {
            AxRainbowSwatch(size = contentSize)
        }
    }
}

@Composable
fun AxRainbowSwatch(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val colors = listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
        )
        val sweep = 360f / colors.size
        colors.forEachIndexed { index, color ->
            drawArc(
                color = color,
                startAngle = index * sweep - 90f,
                sweepAngle = sweep + 1f,
                useCenter = true,
            )
        }
    }
}

@Composable
private fun AxColorSwatchFrame(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    size: Dp,
    contentDescription: String?,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) size * 0.32f else size * 0.5f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "AxColorSwatchCorner",
    )
    val frameShape = RoundedCornerShape(cornerRadius)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val touchModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val touchSize = size.coerceAtLeast(48.dp)
        modifier
            .defaultMinSize(minWidth = touchSize, minHeight = touchSize)
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = touchSize / 2),
                role = Role.RadioButton,
                onClick = {
                    if (!selected) {
                        haptics.performToggle(true)
                    }
                    onClick()
                },
            )
    } else {
        modifier.then(
            if (contentDescription != null) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            },
        )
    }

    Box(
        modifier = touchModifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(frameShape)
                .border(if (selected) 3.dp else 1.dp, borderColor, frameShape),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
