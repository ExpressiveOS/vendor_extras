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

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.android.axion.compose.expressive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TonalToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Option descriptor for [ExpressiveSegmentedButtonRow].
 */
data class ExpressiveSegmentOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
)

/**
 * Connected Material 3 Expressive segmented button row where outer corners form a `1000.dp` pill,
 * inner corners rest at a tight squircle (`8.dp`), inactive segments use neutral low-emphasis
 * `surfaceContainerHigh` + `onSurface`, and selected segments morph into a full pill (`CircleShape`)
 * with spring physics and outcome-gated tactile step ticks.
 */
@Composable
fun <T> ExpressiveSegmentedButtonRow(
    options: List<ExpressiveSegmentOption<T>>,
    selectedValue: T,
    onValueSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = true,
    spacing: Dp = ButtonGroupDefaults.ConnectedSpaceBetween,
    hapticFeedback: Boolean = true,
) {
    if (options.isEmpty()) return
    val haptics = rememberExpressiveHaptics()
    val fontScale = LocalDensity.current.fontScale
    val selectedIndex = options.indexOfFirst { it.value == selectedValue }
    val useWrappedLayout = (fontScale > 1.3f && options.size >= 3) ||
        (fontScale > 1.5f && options.size >= 2)
    val segmentPadding = if (fontScale > 1.2f || options.size >= 3) {
        PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    } else {
        ButtonDefaults.ContentPadding
    }

    if (useWrappedLayout) {
        FlowRow(
            modifier = modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                ExpressiveConnectedToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        if (index != selectedIndex) {
                            if (hapticFeedback) {
                                haptics.performStepTick()
                            }
                            onValueSelected(option.value)
                        }
                    },
                    index = 0,
                    count = 1,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .semantics { role = Role.RadioButton },
                    enabled = option.enabled,
                    tonal = tonal,
                    hapticFeedback = false,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    SegmentOptionLabel(option = option, selected = selected)
                }
            }
        }
    } else {
        ExpressiveConnectedButtonGroup(
            modifier = modifier.fillMaxWidth(),
            spacing = spacing,
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                ExpressiveConnectedToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        if (index != selectedIndex) {
                            if (hapticFeedback) {
                                haptics.performStepTick()
                            }
                            onValueSelected(option.value)
                        }
                    },
                    index = index,
                    count = options.size,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .semantics { role = Role.RadioButton },
                    enabled = option.enabled,
                    tonal = tonal,
                    hapticFeedback = false,
                    contentPadding = segmentPadding,
                ) {
                    SegmentOptionLabel(option = option, selected = selected)
                }
            }
        }
    }
}

@Composable
private fun <T> SegmentOptionLabel(
    option: ExpressiveSegmentOption<T>,
    selected: Boolean,
) {
    if (option.icon != null) {
        Icon(
            imageVector = option.icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
        text = option.label,
        style = if (selected) {
            MaterialTheme.typography.labelLargeEmphasized
        } else {
            MaterialTheme.typography.labelLarge
        },
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Connected container row for custom [ExpressiveConnectedToggleButton] children.
 */
@Composable
fun ExpressiveConnectedButtonGroup(
    modifier: Modifier = Modifier,
    spacing: Dp = ButtonGroupDefaults.ConnectedSpaceBetween,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Individual connected M3 Expressive toggle button inside an [ExpressiveConnectedButtonGroup].
 * Resolves leading, middle, or trailing connected shapes automatically from [index] and [count],
 * snapping shapes without spring overshoot when `ANIMATOR_DURATION_SCALE == 0f`.
 */
@Composable
fun ExpressiveConnectedToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = true,
    hapticFeedback: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()

    val baseShapes = when {
        count <= 1 -> ToggleButtonDefaults.shapes(
            shape = CircleShape,
            pressedShape = RoundedCornerShape(14.dp),
            checkedShape = CircleShape,
        )
        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

    val resolvedShapes = if (reducedMotion) {
        val settled = if (checked) baseShapes.checkedShape else baseShapes.shape
        ToggleButtonShapes(
            shape = settled,
            pressedShape = settled,
            checkedShape = baseShapes.checkedShape,
        )
    } else {
        baseShapes
    }

    val handleCheckedChange: (Boolean) -> Unit = { next ->
        if (next != checked) {
            if (hapticFeedback) {
                haptics.performStepTick()
            }
            onCheckedChange(next)
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    if (tonal) {
        TonalToggleButton(
            checked = checked,
            onCheckedChange = handleCheckedChange,
            modifier = modifier,
            enabled = enabled,
            shapes = resolvedShapes,
            colors = ToggleButtonDefaults.tonalToggleButtonColors(
                containerColor = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
                checkedContainerColor = colorScheme.secondaryContainer,
                checkedContentColor = colorScheme.onSecondaryContainer,
                disabledContainerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.38f),
                disabledContentColor = colorScheme.onSurface.copy(alpha = 0.38f),
            ),
            contentPadding = contentPadding,
            content = content,
        )
    } else {
        ToggleButton(
            checked = checked,
            onCheckedChange = handleCheckedChange,
            modifier = modifier,
            enabled = enabled,
            shapes = resolvedShapes,
            colors = ToggleButtonDefaults.toggleButtonColors(
                containerColor = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
                checkedContainerColor = colorScheme.primary,
                checkedContentColor = colorScheme.onPrimary,
                disabledContainerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.38f),
                disabledContentColor = colorScheme.onSurface.copy(alpha = 0.38f),
            ),
            contentPadding = contentPadding,
            content = content,
        )
    }
}
