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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pill-shaped (`CircleShape` / `28.dp`) Material 3 Expressive floating action toolbar built on
 * `surfaceContainerHigh` with optional contrast-safe frosted glass backing ([frosted]).
 *
 * Supports both standalone pill action bars and FAB-docked floating toolbars, respecting
 * reduced motion (`ANIMATOR_DURATION_SCALE == 0f`) for instant expansion/collapse.
 */
@Composable
fun ExpressiveFloatingToolbar(
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    frosted: Boolean = true,
    shape: Shape = CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = 6.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val reducedMotion = rememberExpressiveReducedMotion()

    if (floatingActionButton != null) {
        val view = LocalView.current
        val blurActive = rememberExpressiveBlurActive(enabled = frosted)
        val hasWindowBlur = view.hasRealWindowBlurBacking(applyDialogWindowBlur = false)
        val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val effectiveContainerColor = if (frosted && blurActive && hasWindowBlur) {
            val alpha = resolveExpressiveScrimAlpha(
                requestedAlpha = if (darkTheme) {
                    ExpressiveBlurDefaults.DarkScrimAlphaFloor
                } else {
                    ExpressiveBlurDefaults.LightScrimAlphaFloor
                },
                darkTheme = darkTheme,
                blurActive = true,
            )
            containerColor.copy(alpha = alpha)
        } else {
            containerColor
        }
        val colors: FloatingToolbarColors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = effectiveContainerColor,
            toolbarContentColor = contentColor,
        )
        HorizontalFloatingToolbar(
            expanded = expanded,
            floatingActionButton = floatingActionButton,
            modifier = modifier,
            colors = colors,
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            shape = shape,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                MaterialTheme.motionScheme.fastSpatialSpec()
            },
            expandedShadowElevation = elevation,
            collapsedShadowElevation = elevation,
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            content()
            if (trailingContent != null) {
                trailingContent()
            }
        }
    } else if (frosted) {
        ExpressiveBlurSurface(
            modifier = modifier.shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.18f),
                spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.24f),
            ),
            shape = shape,
            tintColor = containerColor,
            contentColor = contentColor,
            contentAlignment = Alignment.Center,
        ) {
            ExpressiveToolbarRow(
                expanded = expanded,
                reducedMotion = reducedMotion,
                contentPadding = contentPadding,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = elevation,
        ) {
            ExpressiveToolbarRow(
                expanded = expanded,
                reducedMotion = reducedMotion,
                contentPadding = contentPadding,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                content = content,
            )
        }
    }
}

@Composable
private fun ExpressiveToolbarRow(
    expanded: Boolean,
    reducedMotion: Boolean,
    contentPadding: PaddingValues,
    leadingContent: (@Composable RowScope.() -> Unit)?,
    trailingContent: (@Composable RowScope.() -> Unit)?,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 64.dp)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
        }
        if (reducedMotion) {
            if (expanded) {
                content()
            }
        } else {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

/**
 * Icon action inside an [ExpressiveFloatingToolbar] that morphs between pill and squircle on
 * press/selection with tactile haptic feedback and TalkBack selected semantics.
 */
@Composable
fun ExpressiveToolbarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    ExpressiveMorphContainer(
        active = selected,
        inactivePreset = ExpressiveShapePreset.PILL,
        activePreset = ExpressiveShapePreset.SQUIRCLE,
        containerColor = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        enabled = enabled,
        onClick = onClick,
        selected = selected,
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * High-emphasis primary pill CTA action inside an [ExpressiveFloatingToolbar] (e.g. *Check for
 * updates*, *Install now*, *Apply*).
 */
@Composable
fun ExpressiveToolbarPrimaryPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    ExpressiveMorphButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        selected = true,
        restingPreset = ExpressiveShapePreset.PILL,
        pressedPreset = ExpressiveShapePreset.SQUIRCLE,
        selectedPreset = ExpressiveShapePreset.PILL,
        containerColor = containerColor,
        contentColor = contentColor,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            null
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLargeEmphasized,
        )
    }
}
