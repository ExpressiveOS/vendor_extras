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

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.android.axion.compose.R
import com.android.axion.compose.expressive.ExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.preferences.ExpressiveShapes
import com.android.axion.compose.theme.EmphasizedTabularStyle
import java.util.Locale
import kotlin.math.roundToInt

private val DialogMaxWidth = 380.dp
private val PreviewHeight = 80.dp
private val SliderTouchHeight = 48.dp
private val SliderTrackHeight = 32.dp
private val PresetSwatchSize = 24.dp

data class ColorPickerPreset(
    val label: String,
    val color: Color,
)

@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    presets: List<ColorPickerPreset> = emptyList(),
    defaultsLabel: String? = null,
    hueLabel: String? = null,
    saturationLabel: String? = null,
    brightnessLabel: String? = null,
    hexLabel: String? = null,
    cancelLabel: String? = null,
    applyLabel: String? = null,
) {
    val resolvedTitle = title ?: stringResource(R.string.ax_color_picker_title)
    val resolvedDefaultsLabel = defaultsLabel ?: stringResource(R.string.ax_color_picker_defaults)
    val resolvedHueLabel = hueLabel ?: stringResource(R.string.ax_color_picker_hue)
    val resolvedSaturationLabel = saturationLabel
        ?: stringResource(R.string.ax_color_picker_saturation)
    val resolvedBrightnessLabel = brightnessLabel
        ?: stringResource(R.string.ax_color_picker_brightness)
    val resolvedHexLabel = hexLabel ?: stringResource(R.string.ax_color_picker_hex)
    val resolvedCancelLabel = cancelLabel ?: stringResource(R.string.ax_color_picker_cancel)
    val resolvedApplyLabel = applyLabel ?: stringResource(R.string.ax_color_picker_apply)
    val colors = MaterialTheme.colorScheme
    val haptics = rememberExpressiveHaptics()

    var selectedColor by remember { mutableStateOf(initialColor) }
    var hue by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0.5f) }
    var brightness by remember { mutableFloatStateOf(0.5f) }
    var hexField by remember { mutableStateOf(TextFieldValue(initialColor.toHexString())) }

    fun syncFromColor(color: Color, updateHex: Boolean) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        selectedColor = Color.hsv(hue, saturation, brightness)
        if (updateHex) {
            val hex = selectedColor.toHexString()
            hexField = TextFieldValue(hex, TextRange(hex.length))
        }
    }

    fun syncFromHsv() {
        selectedColor = Color.hsv(hue, saturation, brightness)
        val hex = selectedColor.toHexString()
        hexField = TextFieldValue(hex, TextRange(hex.length))
    }

    LaunchedEffect(initialColor) {
        syncFromColor(initialColor, updateHex = true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = DialogMaxWidth),
            shape = ExpressiveShapes.extraLarge,
            color = colors.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = colors.onSurface,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PreviewHeight)
                        .clip(ExpressiveShapes.large)
                        .background(selectedColor)
                        .border(1.dp, colors.outlineVariant, ExpressiveShapes.large)
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHighest.copy(alpha = 0.88f),
                        contentColor = colors.onSurface,
                    ) {
                        Text(
                            text = "#${selectedColor.toHexString()}",
                            style = EmphasizedTabularStyle(MaterialTheme.typography.labelMediumEmphasized),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (presets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = resolvedDefaultsLabel,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(presets) { preset ->
                            val isPresetSelected = preset.color.toArgb() == selectedColor.toArgb()
                            ColorPresetChip(
                                preset = preset,
                                selected = isPresetSelected,
                                onClick = {
                                    if (!isPresetSelected) {
                                        haptics.performToggle(true)
                                        syncFromColor(preset.color, updateHex = true)
                                    }
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val hueText = "${hue.roundToInt()}°"
                ColorSliderLabel(
                    label = resolvedHueLabel,
                    valueText = hueText,
                )
                HuePicker(
                    hue = hue,
                    label = resolvedHueLabel,
                    valueText = hueText,
                    haptics = haptics,
                    onHueChange = { value ->
                        hue = value
                        syncFromHsv()
                    },
                )

                Spacer(modifier = Modifier.height(12.dp))

                val saturationText = "${(saturation * 100f).roundToInt()}%"
                ColorSliderLabel(
                    label = resolvedSaturationLabel,
                    valueText = saturationText,
                )
                ColorComponentSlider(
                    value = saturation,
                    label = resolvedSaturationLabel,
                    valueText = saturationText,
                    haptics = haptics,
                    onValueChange = { value ->
                        saturation = value
                        syncFromHsv()
                    },
                    startColor = Color.hsv(hue, 0f, brightness),
                    endColor = Color.hsv(hue, 1f, brightness),
                )

                Spacer(modifier = Modifier.height(12.dp))

                val brightnessText = "${(brightness * 100f).roundToInt()}%"
                ColorSliderLabel(
                    label = resolvedBrightnessLabel,
                    valueText = brightnessText,
                )
                ColorComponentSlider(
                    value = brightness,
                    label = resolvedBrightnessLabel,
                    valueText = brightnessText,
                    haptics = haptics,
                    onValueChange = { value ->
                        brightness = value
                        syncFromHsv()
                    },
                    startColor = Color.hsv(hue, saturation, 0f),
                    endColor = Color.hsv(hue, saturation, 1f),
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = hexField,
                    onValueChange = { value ->
                        val filtered = value.text.uppercase(Locale.US)
                            .filter { it in "0123456789ABCDEF" }
                            .take(6)
                        hexField = TextFieldValue(
                            filtered,
                            TextRange(filtered.length.coerceAtMost(value.selection.start)),
                        )
                        if (filtered.length == 6) {
                            try {
                                syncFromColor(
                                    Color(AndroidColor.parseColor("#$filtered")),
                                    updateHex = false,
                                )
                            } catch (_: IllegalArgumentException) {
                            }
                        }
                    },
                    label = { Text(resolvedHexLabel) },
                    prefix = { Text("#") },
                    singleLine = true,
                    textStyle = EmphasizedTabularStyle(MaterialTheme.typography.bodyLarge),
                    shape = ExpressiveShapes.medium,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = resolvedCancelLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            haptics.performConfirm()
                            onColorSelected(selectedColor)
                        },
                        shape = CircleShape,
                    ) {
                        Text(
                            text = resolvedApplyLabel,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPresetChip(
    preset: ColorPickerPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant,
        ),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AxColorSwatch(
                color = preset.color,
                selected = false,
                onClick = null,
                size = PresetSwatchSize,
                contentInset = 0.dp,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ColorSliderLabel(label: String, valueText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = valueText,
            style = EmphasizedTabularStyle(MaterialTheme.typography.labelMediumEmphasized),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun HuePicker(
    hue: Float,
    label: String,
    valueText: String,
    haptics: ExpressiveHaptics,
    onHueChange: (Float) -> Unit,
) {
    val selectorColor = MaterialTheme.colorScheme.surface
    val selectorOutlineColor = MaterialTheme.colorScheme.onSurface
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    var lastBucket by remember { mutableIntStateOf((hue / 18f).roundToInt()) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SliderTouchHeight)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = hue.coerceIn(0f, 360f),
                    range = 0f..360f,
                )
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 360f)
                    currentOnHueChange(clamped)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val initial = (down.position.x / width * 360f).coerceIn(0f, 360f)
                    lastBucket = (initial / 18f).roundToInt()
                    haptics.performStepTick()
                    currentOnHueChange(initial)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull { it.pressed }
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        if (change.positionChanged()) {
                            change.consume()
                            val next = (change.position.x / width * 360f).coerceIn(0f, 360f)
                            val bucket = (next / 18f).roundToInt()
                            if (bucket != lastBucket) {
                                lastBucket = bucket
                                if (next <= 0f || next >= 360f) {
                                    haptics.performBoundaryBump()
                                } else {
                                    haptics.performStepTick()
                                }
                            }
                            currentOnHueChange(next)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(SliderTrackHeight)
                .clip(CircleShape),
        ) {
            drawRect(
                Brush.horizontalGradient(
                    listOf(
                        Color.hsv(0f, 1f, 1f),
                        Color.hsv(60f, 1f, 1f),
                        Color.hsv(120f, 1f, 1f),
                        Color.hsv(180f, 1f, 1f),
                        Color.hsv(240f, 1f, 1f),
                        Color.hsv(300f, 1f, 1f),
                        Color.hsv(360f, 1f, 1f),
                    ),
                ),
            )
            drawSliderSelector(
                center = Offset((hue / 360f) * size.width, size.height / 2f),
                fillColor = selectorColor,
                outlineColor = selectorOutlineColor,
            )
        }
    }
}

@Composable
private fun ColorComponentSlider(
    value: Float,
    label: String,
    valueText: String,
    haptics: ExpressiveHaptics,
    onValueChange: (Float) -> Unit,
    startColor: Color,
    endColor: Color,
) {
    val selectorColor = MaterialTheme.colorScheme.surface
    val selectorOutlineColor = MaterialTheme.colorScheme.onSurface
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var lastBucket by remember { mutableIntStateOf((value * 20f).roundToInt()) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SliderTouchHeight)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(0f, 1f),
                    range = 0f..1f,
                )
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    currentOnValueChange(clamped)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val initial = (down.position.x / width).coerceIn(0f, 1f)
                    lastBucket = (initial * 20f).roundToInt()
                    haptics.performStepTick()
                    currentOnValueChange(initial)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull { it.pressed }
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        if (change.positionChanged()) {
                            change.consume()
                            val next = (change.position.x / width).coerceIn(0f, 1f)
                            val bucket = (next * 20f).roundToInt()
                            if (bucket != lastBucket) {
                                lastBucket = bucket
                                if (next <= 0f || next >= 1f) {
                                    haptics.performBoundaryBump()
                                } else {
                                    haptics.performStepTick()
                                }
                            }
                            currentOnValueChange(next)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(SliderTrackHeight)
                .clip(CircleShape),
        ) {
            drawRect(Brush.horizontalGradient(listOf(startColor, endColor)))
            drawSliderSelector(
                center = Offset(value * size.width, size.height / 2f),
                fillColor = selectorColor,
                outlineColor = selectorOutlineColor,
            )
        }
    }
}

private fun DrawScope.drawSliderSelector(
    center: Offset,
    fillColor: Color,
    outlineColor: Color,
) {
    val pillWidth = 8.dp.toPx()
    val pillHeight = size.height - 6.dp.toPx()
    val clampedX = center.x.coerceIn(pillWidth / 2f + 2.dp.toPx(), size.width - pillWidth / 2f - 2.dp.toPx())
    val topLeft = Offset(clampedX - pillWidth / 2f, (size.height - pillHeight) / 2f)
    val pillSize = Size(pillWidth, pillHeight)
    val cornerRadius = CornerRadius(pillWidth / 2f, pillWidth / 2f)

    drawRoundRect(
        color = fillColor,
        topLeft = topLeft,
        size = pillSize,
        cornerRadius = cornerRadius,
    )
    drawRoundRect(
        color = outlineColor,
        topLeft = topLeft,
        size = pillSize,
        cornerRadius = cornerRadius,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun Color.toHexString(): String = String.format(Locale.US, "%06X", 0xFFFFFF and toArgb())
