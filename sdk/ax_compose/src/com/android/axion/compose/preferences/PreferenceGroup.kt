/*
 * Copyright (C) 2025-2026 AxionOS Project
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

package com.android.axion.compose.preferences

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.axion.compose.R
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveReducedMotion

interface PreferenceGroupScope {
    fun item(content: @Composable () -> Unit)
}

class PreferenceGroupScopeImpl : PreferenceGroupScope {
    private val items = mutableListOf<@Composable () -> Unit>()

    override fun item(content: @Composable () -> Unit) {
        items.add(content)
    }

    fun getItems(): List<@Composable () -> Unit> = items
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PreferenceGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    spacing: Dp = PreferenceTokens.ItemSpacing,
    content: PreferenceGroupScope.() -> Unit
) {
    val scope = PreferenceGroupScopeImpl()
    scope.content()
    val items: List<@Composable () -> Unit> = scope.getItems()

    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "chevron",
    )

    Column(modifier = modifier) {
        if (title != null) {
            if (collapsible) {
                val toggleLabel = if (expanded) {
                    stringResource(R.string.ax_collapse)
                } else {
                    stringResource(R.string.ax_expand)
                }
                val expandedStateDesc = if (expanded) {
                    stringResource(R.string.ax_expanded)
                } else {
                    stringResource(R.string.ax_collapsed)
                }
                val titleShape = if (expanded && items.isNotEmpty()) {
                    RoundedCornerShape(
                        topStart = PreferenceTokens.CornerRadiusOuter,
                        topEnd = PreferenceTokens.CornerRadiusOuter,
                        bottomStart = PreferenceTokens.CornerRadiusInner,
                        bottomEnd = PreferenceTokens.CornerRadiusInner,
                    )
                } else {
                    RoundedCornerShape(PreferenceTokens.CornerRadiusOuter)
                }
                Row(
                    modifier = Modifier
                        .padding(bottom = if (expanded && items.isNotEmpty()) spacing else 0.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(titleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .semantics(mergeDescendants = true) {
                            heading()
                            stateDescription = expandedStateDesc
                        }
                        .clickable(
                            role = Role.Button,
                            onClickLabel = toggleLabel,
                        ) {
                            val next = !expanded
                            haptics.performToggle(next)
                            expanded = next
                        }
                        .padding(
                            start = PreferenceTokens.PaddingHorizontal,
                            end = PreferenceTokens.PaddingHorizontal,
                            top = 14.dp,
                            bottom = 14.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = toggleLabel,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() }
                        .padding(
                            start = PreferenceTokens.CategoryPaddingStart,
                            bottom = PreferenceTokens.CategoryPaddingBottom,
                            top = PreferenceTokens.CategoryPaddingTop,
                        ),
                )
            }
        }

        if (collapsible) {
            if (reducedMotion) {
                if (expanded) {
                    PreferenceGroupContent(
                        items = items,
                        collapsible = true,
                        hasTitle = title != null,
                        spacing = spacing,
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
                ) {
                    PreferenceGroupContent(
                        items = items,
                        collapsible = true,
                        hasTitle = title != null,
                        spacing = spacing,
                    )
                }
            }
        } else {
            PreferenceGroupContent(
                items = items,
                collapsible = false,
                hasTitle = title != null,
                spacing = spacing,
            )
        }
    }
}

@Composable
private fun PreferenceGroupContent(
    items: List<@Composable () -> Unit>,
    collapsible: Boolean,
    hasTitle: Boolean,
    spacing: Dp,
) {
    if (items.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        items.forEachIndexed { index, composable ->
            val position = preferencePosition(
                index = index,
                count = items.size,
                firstIsMiddle = collapsible && hasTitle,
            )
            CompositionLocalProvider(LocalPreferencePosition provides position) {
                composable()
            }
        }
    }
}
