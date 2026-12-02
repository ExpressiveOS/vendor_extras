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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.android.axion.compose.R
import com.android.axion.compose.preferences.ExpressiveShapes

/**
 * Canonical Material 3 Expressive alert dialog (`28.dp` container, `surfaceContainerHigh` with
 * optional gated cross-window backdrop blur, pill action CTAs, and outcome-gated haptics).
 */
@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = onDismissRequest,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    frosted: Boolean = true,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val haptics = rememberExpressiveHaptics()
    val colors = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val dialogContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveMorphContainer(
                            active = true,
                            inactivePreset = ExpressiveShapePreset.COOKIE_7,
                            activePreset = ExpressiveShapePreset.COOKIE_7,
                            containerColor = if (destructive) {
                                colors.errorContainer
                            } else {
                                colors.primaryContainer
                            },
                            contentColor = if (destructive) {
                                colors.onErrorContainer
                            } else {
                                colors.onPrimaryContainer
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = colors.onSurface,
                    textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!text.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }

                if (content != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }

                Spacer(modifier = Modifier.height(24.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (dismissText != null && onDismiss != null) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = dismissText,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            haptics.performConfirm()
                            onConfirm()
                        },
                        enabled = confirmEnabled,
                        shape = CircleShape,
                        colors = if (destructive) {
                            ButtonDefaults.buttonColors(
                                containerColor = colors.error,
                                contentColor = colors.onError,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = confirmText,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }

        val frameModifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(max = 400.dp)

        if (frosted) {
            ExpressiveBlurSurface(
                modifier = frameModifier,
                shape = ExpressiveShapes.extraLarge,
                tintColor = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                applyDialogWindowBlur = true,
            ) {
                dialogContent()
            }
        } else {
            Surface(
                modifier = frameModifier,
                shape = ExpressiveShapes.extraLarge,
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
            ) {
                dialogContent()
            }
        }
    }
}

/**
 * Centered Material 3 Expressive empty or error state featuring a `1:1` expressive polygon emblem,
 * clear typographic hierarchy, and an optional primary pill action/retry CTA.
 */
@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isError: Boolean = false,
    emblemPreset: ExpressiveShapePreset = ExpressiveShapePreset.COOKIE_7,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ExpressiveMorphContainer(
            active = true,
            inactivePreset = emblemPreset,
            activePreset = emblemPreset,
            containerColor = if (isError) colors.errorContainer else colors.secondaryContainer,
            contentColor = if (isError) colors.onErrorContainer else colors.onSecondaryContainer,
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )

        if (!description.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            ExpressiveMorphButton(
                onClick = onAction,
                selected = true,
                containerColor = if (isError) colors.error else colors.primary,
                contentColor = if (isError) colors.onError else colors.onPrimary,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

/**
 * High-contrast Material 3 Expressive [SnackbarHost] with tactile action feedback and polite
 * TalkBack live-region announcements.
 */
@Composable
fun ExpressiveSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberExpressiveHaptics()
    val colors = MaterialTheme.colorScheme
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) { data: SnackbarData ->
        Snackbar(
            shape = ExpressiveShapes.large,
            containerColor = colors.inverseSurface,
            contentColor = colors.inverseOnSurface,
            actionContentColor = colors.inversePrimary,
            dismissActionContentColor = colors.inverseOnSurface,
            action = data.visuals.actionLabel?.let { label ->
                {
                    TextButton(
                        onClick = {
                            haptics.performConfirm()
                            data.performAction()
                        },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = colors.inversePrimary,
                        )
                    }
                }
            },
            dismissAction = if (data.visuals.withDismissAction) {
                {
                    IconButton(onClick = { data.dismiss() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.ax_dismiss),
                            tint = colors.inverseOnSurface,
                        )
                    }
                }
            } else {
                null
            },
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * Pill-shaped Material 3 Expressive search bar with `>= 48.dp` height, localized clear button,
 * and `surfaceContainerHigh` fill for consistent adoption across ROM apps.
 */
@Composable
fun ExpressiveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.ax_clear_search),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = CircleShape,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedContainerColor = colors.surfaceContainerHigh,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = Color.Transparent,
        ),
    )
}
