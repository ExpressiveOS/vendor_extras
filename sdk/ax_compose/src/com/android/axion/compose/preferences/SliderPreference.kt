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

@file:OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.android.axion.compose.preferences

import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.android.axion.compose.R
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.theme.EmphasizedTabularStyle
import kotlin.math.roundToInt

@Composable
fun SliderPreference(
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
    val interactionSource = remember { MutableInteractionSource() }
    val shape = preferenceShape(position)
    val haptics = rememberExpressiveHaptics()
    val contentAlpha = if (enabled) 1f else 0.38f
    val hasSummary = summary.isNotEmpty()
    val resolvedIconTint = iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant

    val rangeStart = valueRange.start
    val rangeEnd = valueRange.endInclusive
    val rangeSpan = (rangeEnd - rangeStart).takeIf { it > 0f } ?: 1f

    fun computeBucket(v: Float): Int {
        val fraction = ((v - rangeStart) / rangeSpan).coerceIn(0f, 1f)
        val bucketCount = if (steps > 0) steps + 1 else 20
        return (fraction * bucketCount).roundToInt()
    }

    var lastDetentBucket by remember(rangeStart, rangeEnd, steps) {
        mutableIntStateOf(computeBucket(value))
    }
    var wasAtBoundary by remember(rangeStart, rangeEnd) {
        mutableStateOf(value <= rangeStart || value >= rangeEnd)
    }

    LaunchedEffect(value) {
        lastDetentBucket = computeBucket(value)
        wasAtBoundary = value <= rangeStart || value >= rangeEnd
    }

    val sliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        activeTickColor = MaterialTheme.colorScheme.onPrimary,
        inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
        inactiveTickColor = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledActiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PreferenceTokens.MinHeight)
                .alpha(contentAlpha)
                .padding(
                    start = PreferenceTokens.PaddingHorizontal,
                    end = PreferenceTokens.PaddingHorizontal,
                    top = PreferenceTokens.PaddingVertical,
                    bottom = if (hasSummary) 4.dp else 6.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (customIcon != null) {
                Box(
                    modifier = Modifier
                        .size(PreferenceTokens.IconFrameSize)
                        .alpha(contentAlpha),
                    contentAlignment = Alignment.Center,
                ) {
                    customIcon()
                }
                Spacer(modifier = Modifier.width(PreferenceTokens.IconSpacing))
            } else if (iconDrawable != null) {
                Box(
                    modifier = Modifier
                        .size(PreferenceTokens.IconFrameSize)
                        .clip(CircleShape)
                        .then(
                            if (iconBackgroundColor != null) {
                                Modifier.background(iconBackgroundColor)
                            } else {
                                Modifier
                            },
                        )
                        .alpha(contentAlpha),
                    contentAlignment = Alignment.Center,
                ) {
                    val bitmap = remember(iconDrawable) {
                        val width = if (iconDrawable.intrinsicWidth > 0) iconDrawable.intrinsicWidth else 48
                        val height = if (iconDrawable.intrinsicHeight > 0) iconDrawable.intrinsicHeight else 48
                        iconDrawable.toBitmap(width, height).asImageBitmap()
                    }
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier.size(PreferenceTokens.IconSize),
                    )
                }
                Spacer(modifier = Modifier.width(PreferenceTokens.IconSpacing))
            } else if (icon != null) {
                PreferenceIcon(
                    icon = icon,
                    tint = resolvedIconTint,
                    backgroundColor = iconBackgroundColor,
                    contentAlpha = contentAlpha,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasSummary) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                val badgeInteractive = onValueClick != null && enabled
                val badgeContainer = if (badgeInteractive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
                val badgeContent = if (badgeInteractive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }

                if (badgeInteractive) {
                    val editValueDesc = stringResource(R.string.ax_slider_edit_value)
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "$editValueDesc: $displayValue"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 24.dp),
                                role = Role.Button,
                                onClickLabel = editValueDesc,
                                onClick = {
                                    haptics.performConfirm()
                                    onValueClick?.invoke()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .widthIn(min = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = displayValue,
                                style = EmphasizedTabularStyle(MaterialTheme.typography.labelLargeEmphasized),
                                color = badgeContent,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .widthIn(min = 44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = displayValue,
                            style = EmphasizedTabularStyle(MaterialTheme.typography.labelLargeEmphasized),
                            color = badgeContent,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }

                if (onReset != null && enabled) {
                    val resetHint = stringResource(R.string.long_press_to_reset)
                    val toastContext = LocalContext.current
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 24.dp),
                                role = Role.Button,
                                onClickLabel = resetHint,
                                onLongClickLabel = resetHint,
                                onClick = {
                                    Toast.makeText(toastContext, resetHint, Toast.LENGTH_SHORT).show()
                                },
                                onLongClick = {
                                    haptics.performLongPress()
                                    onReset()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = resetHint,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Slider(
            value = value,
            onValueChange = { nextValue ->
                val clamped = nextValue.coerceIn(rangeStart, rangeEnd)
                val atEdge = clamped <= rangeStart || clamped >= rangeEnd
                val nextBucket = computeBucket(clamped)
                if (atEdge && !wasAtBoundary) {
                    wasAtBoundary = true
                    lastDetentBucket = nextBucket
                    haptics.performBoundaryBump()
                } else if (!atEdge) {
                    wasAtBoundary = false
                    if (nextBucket != lastDetentBucket) {
                        lastDetentBucket = nextBucket
                        haptics.performStepTick()
                    }
                }
                onValueChange(clamped)
            },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            interactionSource = interactionSource,
            colors = sliderColors,
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    colors = sliderColors,
                    enabled = enabled,
                    thumbSize = DpSize(
                        PreferenceTokens.SliderThumbWidth,
                        PreferenceTokens.SliderThumbHeight,
                    ),
                )
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    trackCornerSize = PreferenceTokens.SliderTrackHeight / 2,
                    modifier = Modifier.height(PreferenceTokens.SliderTrackHeight),
                    enabled = enabled,
                    colors = sliderColors,
                    thumbTrackGapSize = PreferenceTokens.SliderThumbTrackGap,
                    trackInsideCornerSize = PreferenceTokens.SliderTrackInsideCorner,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PreferenceTokens.SliderHorizontalPadding)
                .alpha(contentAlpha),
        )

        Spacer(modifier = Modifier.height(PreferenceTokens.SliderBottomSpacing))
    }
}

@Composable
fun SecureSettingSlider(
    settingKey: String,
    title: String,
    summary: String,
    min: Int = 0,
    max: Int,
    interval: Int = 1,
    unit: String = "",
    defaultValue: Int = min,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customIcon: @Composable (() -> Unit)? = null,
    iconDrawable: Drawable? = null,
    iconTint: Color? = null,
    iconBackgroundColor: Color? = null,
    enabled: Boolean = true,
    position: PreferencePosition = LocalPreferencePosition.current,
    formatValue: ((Int) -> String)? = null
) {
    SettingsSliderBase(
        settingsType = SettingsType.SECURE,
        settingKey = settingKey,
        title = title,
        summary = summary,
        min = min,
        max = max,
        interval = interval,
        unit = unit,
        defaultValue = defaultValue,
        modifier = modifier,
        icon = icon,
        customIcon = customIcon,
        iconDrawable = iconDrawable,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        enabled = enabled,
        position = position,
        formatValue = formatValue,
    )
}

@Composable
fun SystemSettingSlider(
    settingKey: String,
    title: String,
    summary: String,
    min: Int = 0,
    max: Int,
    interval: Int = 1,
    unit: String = "",
    defaultValue: Int = min,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customIcon: @Composable (() -> Unit)? = null,
    iconDrawable: Drawable? = null,
    iconTint: Color? = null,
    iconBackgroundColor: Color? = null,
    enabled: Boolean = true,
    position: PreferencePosition = LocalPreferencePosition.current,
    formatValue: ((Int) -> String)? = null
) {
    SettingsSliderBase(
        settingsType = SettingsType.SYSTEM,
        settingKey = settingKey,
        title = title,
        summary = summary,
        min = min,
        max = max,
        interval = interval,
        unit = unit,
        defaultValue = defaultValue,
        modifier = modifier,
        icon = icon,
        customIcon = customIcon,
        iconDrawable = iconDrawable,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        enabled = enabled,
        position = position,
        formatValue = formatValue,
    )
}

@Composable
fun SettingsSliderBase(
    settingsType: SettingsType,
    settingKey: String,
    title: String,
    summary: String,
    min: Int = 0,
    max: Int,
    interval: Int = 1,
    unit: String = "",
    defaultValue: Int = min,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customIcon: @Composable (() -> Unit)? = null,
    iconDrawable: Drawable? = null,
    iconTint: Color? = null,
    iconBackgroundColor: Color? = null,
    enabled: Boolean = true,
    position: PreferencePosition = LocalPreferencePosition.current,
    formatValue: ((Int) -> String)? = null
) {
    val flow = rememberSettingsFlow(settingsType)
    val observed by rememberSettingInt(settingKey, settingsType, defaultValue)
    var currentValue by remember {
        mutableFloatStateOf(flow.getInt(settingKey, defaultValue).toFloat())
    }

    LaunchedEffect(observed) {
        currentValue = observed.toFloat()
    }

    val safeInterval = interval.coerceAtLeast(1)
    val rawSteps = ((max - min) / safeInterval) - 1
    // Avoid clamping rawSteps > 24 to 24 (which made intermediate values unreachable on Material3 Slider);
    // instead use continuous slider (steps = 0) when rawSteps > 24 and quantize every interval in onValueChange.
    val discreteStepCount = if (rawSteps in 1..24) rawSteps else 0

    val displayValue = formatValue?.invoke(currentValue.roundToInt()) ?: run {
        val intValue = currentValue.roundToInt()
        when {
            unit.equals("MHz", ignoreCase = true) -> "${intValue / 1000} MHz"
            unit.equals("Level", ignoreCase = true) -> "Level $intValue"
            unit.isNotEmpty() -> "$intValue $unit"
            else -> intValue.toString()
        }
    }

    SliderPreference(
        title = title,
        summary = summary,
        value = currentValue,
        onValueChange = { newValue ->
            val steppedValue = ((newValue - min) / safeInterval).roundToInt() * safeInterval + min
            currentValue = steppedValue.coerceIn(min, max).toFloat()
        },
        onValueChangeFinished = {
            flow.putInt(settingKey, currentValue.roundToInt())
        },
        onReset = {
            flow.putInt(settingKey, defaultValue)
            currentValue = defaultValue.toFloat()
        },
        valueRange = min.toFloat()..max.toFloat(),
        steps = discreteStepCount,
        displayValue = displayValue,
        modifier = modifier,
        icon = icon,
        customIcon = customIcon,
        iconDrawable = iconDrawable,
        iconTint = iconTint,
        iconBackgroundColor = iconBackgroundColor,
        enabled = enabled,
        position = position,
    )
}
