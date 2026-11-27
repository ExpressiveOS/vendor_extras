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

package com.android.axion.compose.preferences

import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.android.axion.compose.R
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.theme.EmphasizedTabularStyle
import java.text.NumberFormat
import java.text.ParsePosition
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditableSliderPreference(
    title: String,
    summary: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    displayValue: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customIcon: @Composable (() -> Unit)? = null,
    iconDrawable: Drawable? = null,
    iconTint: Color? = null,
    iconBackgroundColor: Color? = null,
    enabled: Boolean = true,
    position: PreferencePosition = LocalPreferencePosition.current,
    onReset: (() -> Unit)? = null,
    onValueClick: (() -> Unit)? = null,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val haptics = rememberExpressiveHaptics()

    SliderPreference(
        title = title,
        summary = summary,
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        displayValue = displayValue,
        modifier = modifier,
        icon = icon,
        customIcon = customIcon,
        iconDrawable = iconDrawable,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        enabled = enabled,
        position = position,
        onReset = onReset,
        onValueClick = onValueClick ?: { showEditDialog = true },
    )

    if (showEditDialog && enabled && onValueClick == null) {
        val locale = Locale.getDefault()
        val minText = remember(valueRange.start, locale) {
            formatNumericSliderValue(valueRange.start, locale)
        }
        val maxText = remember(valueRange.endInclusive, locale) {
            formatNumericSliderValue(valueRange.endInclusive, locale)
        }
        var inputText by remember(value, showEditDialog) {
            mutableStateOf(formatNumericSliderValue(value, locale))
        }
        var isError by remember(showEditDialog) { mutableStateOf(false) }
        val rangeHint = "$minText – $maxText"
        val invalidErrorText = stringResource(R.string.ax_slider_invalid_value, minText, maxText)

        fun commitInput() {
            val parsed = parseNumericSliderValue(inputText, locale)
            if (parsed == null || parsed < valueRange.start || parsed > valueRange.endInclusive) {
                isError = true
                haptics.performBoundaryBump()
                return
            }
            val resolved = if (steps > 0 && valueRange.endInclusive > valueRange.start) {
                val stepSize = (valueRange.endInclusive - valueRange.start) / (steps + 1)
                val stepIndex = ((parsed - valueRange.start) / stepSize).roundToInt()
                (valueRange.start + stepIndex * stepSize).coerceIn(
                    valueRange.start,
                    valueRange.endInclusive,
                )
            } else {
                parsed
            }
            isError = false
            haptics.performConfirm()
            onValueChange(resolved)
            onValueChangeFinished()
            showEditDialog = false
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            shape = ExpressiveShapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(dialogWidth()),
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = rangeHint,
                        style = EmphasizedTabularStyle(MaterialTheme.typography.labelMedium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            if (isError) isError = false
                        },
                        label = { Text(stringResource(R.string.ax_slider_value_label)) },
                        isError = isError,
                        supportingText = if (isError) {
                            {
                                Text(
                                    text = invalidErrorText,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        textStyle = EmphasizedTabularStyle(MaterialTheme.typography.bodyLarge),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { commitInput() },
                        ),
                        shape = ExpressiveShapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { commitInput() },
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(R.string.ax_dialog_ok),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEditDialog = false },
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(R.string.ax_dialog_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        )
    }
}

private fun formatNumericSliderValue(value: Float, locale: Locale): String {
    val roundedInt = value.roundToInt()
    if (abs(value - roundedInt.toFloat()) < 0.001f) {
        return NumberFormat.getIntegerInstance(locale).apply {
            isGroupingUsed = false
        }.format(roundedInt)
    }
    return NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }.format(value)
}

private fun parseNumericSliderValue(raw: String, locale: Locale): Float? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
    }
    val pos = ParsePosition(0)
    val parsedLocale = formatter.parse(trimmed, pos)?.toFloat()
    if (parsedLocale != null && pos.index == trimmed.length && parsedLocale.isFinite()) {
        return parsedLocale
    }
    val normalized = trimmed.replace(',', '.')
    return normalized.toFloatOrNull()?.takeIf { it.isFinite() }
}
