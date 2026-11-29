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

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.android.axion.compose.R
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveReducedMotion

@Composable
fun <T> DraggablePreferenceGroup(
    items: List<T>,
    itemKey: (T) -> Any,
    itemTitle: (T) -> String,
    modifier: Modifier = Modifier,
    title: String? = null,
    itemSummary: (T) -> String? = { null },
    deleteContentDescription: String? = null,
    onItemClick: (T) -> Unit,
    onItemDelete: ((T) -> Unit)? = null,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    contentBeforeItems: PreferenceGroupScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val haptics = rememberExpressiveHaptics()
    val fallbackStepPx = remember(density) { with(density) { PreferenceTokens.DraggableStep.toPx() } }
    val itemSpacingPx = remember(density) { with(density) { PreferenceTokens.ItemSpacing.toPx() } }
    val itemHeights = remember { mutableStateMapOf<Any, Int>() }
    var draggedKey by remember { mutableStateOf<Any?>(null) }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items) {
        val activeKeys = items.map(itemKey).toSet()
        itemHeights.keys.retainAll(activeKeys)
    }

    fun measuredStepPx(index: Int): Float {
        if (index !in items.indices) return fallbackStepPx
        val measured = itemHeights[itemKey(items[index])]
        return if (measured != null && measured > 0) {
            measured.toFloat() + itemSpacingPx
        } else {
            fallbackStepPx
        }
    }

    val measuredSteps = List(items.size) { index -> measuredStepPx(index) }
    val targetIndex = dragTargetIndex(draggedIndex, dragOffset, measuredSteps)
    val draggedStepPx = if (draggedIndex in measuredSteps.indices) {
        measuredSteps[draggedIndex]
    } else {
        fallbackStepPx
    }
    val moveUpLabel = stringResource(R.string.ax_move_up)
    val moveDownLabel = stringResource(R.string.ax_move_down)

    LaunchedEffect(targetIndex) {
        if (draggedIndex != -1 && targetIndex != -1) {
            haptics.performStepTick()
        }
    }

    fun startDrag(key: Any, index: Int) {
        draggedKey = key
        draggedIndex = index
        dragOffset = 0f
        haptics.performGestureStart()
    }

    fun updateDragOffset(dragAmount: Float) {
        if (draggedIndex !in items.indices) {
            return
        }
        var minOffset = 0f
        for (i in 0 until draggedIndex) {
            minOffset -= measuredStepPx(i)
        }
        var maxOffset = 0f
        for (i in (draggedIndex + 1) until items.size) {
            maxOffset += measuredStepPx(i)
        }
        dragOffset = (dragOffset + dragAmount).coerceIn(minOffset, maxOffset)
    }

    fun commitDrag() {
        val fromIndex = draggedIndex
        val currentSteps = List(items.size) { index -> measuredStepPx(index) }
        val toIndex = dragTargetIndex(fromIndex, dragOffset, currentSteps)
        draggedKey = null
        draggedIndex = -1
        dragOffset = 0f
        haptics.performSheetSnap()
        if (fromIndex != -1 && fromIndex != toIndex) {
            onMove(fromIndex, toIndex)
        }
    }

    PreferenceGroup(modifier = modifier, title = title) {
        contentBeforeItems()
        items.forEachIndexed { index, value ->
            val key = itemKey(value)
            val summary = itemSummary(value)
            val isDragging = draggedKey == key
            val displacedOffset = displacedOffset(index, draggedIndex, targetIndex, draggedStepPx)
            item {
                key(key) {
                    DraggablePreference(
                        item = value,
                        title = itemTitle(value),
                        summary = summary,
                        deleteContentDescription = deleteContentDescription,
                        moveUpLabel = moveUpLabel,
                        moveDownLabel = moveDownLabel,
                        canMoveUp = index > 0,
                        canMoveDown = index < items.lastIndex,
                        onMoveUp = {
                            haptics.performStepTick()
                            onMove(index, index - 1)
                        },
                        onMoveDown = {
                            haptics.performStepTick()
                            onMove(index, index + 1)
                        },
                        isDragging = isDragging,
                        dragOffset = if (isDragging) dragOffset else 0f,
                        displacedOffset = if (isDragging) 0f else displacedOffset,
                        isAnyDragging = draggedKey != null,
                        dragEnabled = items.size > 1,
                        onHeightMeasured = { heightPx ->
                            if (heightPx > 0 && itemHeights[key] != heightPx) {
                                itemHeights[key] = heightPx
                            }
                        },
                        onDragStart = { startDrag(key, index) },
                        onDrag = ::updateDragOffset,
                        onDragEnd = ::commitDrag,
                        onItemClick = onItemClick,
                        onItemDelete = onItemDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> DraggablePreference(
    item: T,
    title: String,
    summary: String?,
    deleteContentDescription: String?,
    moveUpLabel: String,
    moveDownLabel: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    isDragging: Boolean,
    dragOffset: Float,
    displacedOffset: Float,
    isAnyDragging: Boolean,
    dragEnabled: Boolean,
    onHeightMeasured: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onItemClick: (T) -> Unit,
    onItemDelete: ((T) -> Unit)?,
) {
    val density = LocalDensity.current
    val reducedMotion = rememberExpressiveReducedMotion()
    val position = LocalPreferencePosition.current
    val shape = preferenceShape(position)
    val reorderDesc = stringResource(R.string.ax_drag_to_reorder, title)
    val effectiveDeleteDesc = deleteContentDescription ?: stringResource(R.string.ax_remove_app, title)
    val animatedDisplacement by animateFloatAsState(
        targetValue = displacedOffset,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "draggablePreferenceDisplacement",
    )
    val liftScale by animateFloatAsState(
        targetValue = if (isDragging && !reducedMotion) 1.02f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "draggablePreferenceScale",
    )
    val liftElevation by animateDpAsState(
        targetValue = if (isDragging) 12.dp else 0.dp,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastEffectsSpec()
        },
        label = "draggablePreferenceElevation",
    )
    val liftElevationPx = with(density) { liftElevation.toPx() }

    @Composable
    fun DragHandle() {
        Box(
            modifier = Modifier
                .size(48.dp)
                .then(
                    if (dragEnabled) {
                        Modifier.pointerInput(item) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                down.consume()
                                var pointerId = down.id
                                try {
                                    onDragStart()
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull {
                                            it.id == pointerId
                                        } ?: event.changes.firstOrNull {
                                            it.pressed
                                        } ?: break
                                        if (change.changedToUpIgnoreConsumed()) {
                                            val nextDown = event.changes.firstOrNull {
                                                it.pressed
                                            } ?: break
                                            pointerId = nextDown.id
                                            continue
                                        }
                                        val dragAmount = change.positionChangeIgnoreConsumed().y
                                        if (dragAmount != 0f) {
                                            change.consume()
                                            onDrag(dragAmount)
                                        }
                                    }
                                } finally {
                                    onDragEnd()
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = if (dragEnabled) reorderDesc else null,
                tint = if (isDragging) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp),
            )
        }
    }

    val reorderActions = remember(canMoveUp, canMoveDown, moveUpLabel, moveDownLabel, onMoveUp, onMoveDown) {
        buildList {
            if (canMoveUp) {
                add(
                    CustomAccessibilityAction(label = moveUpLabel) {
                        onMoveUp()
                        true
                    },
                )
            }
            if (canMoveDown) {
                add(
                    CustomAccessibilityAction(label = moveDownLabel) {
                        onMoveDown()
                        true
                    },
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .zIndex(if (isDragging) 1f else 0f)
            .onSizeChanged { size -> onHeightMeasured(size.height) }
            .graphicsLayer {
                translationY = if (isDragging) dragOffset else animatedDisplacement
                scaleX = liftScale
                scaleY = liftScale
                shadowElevation = liftElevationPx
                this.shape = shape
                clip = false
            },
    ) {
        BasePreference(
            title = title,
            summary = summary,
            customIcon = { DragHandle() },
            modifier = Modifier
                .semantics {
                    if (reorderActions.isNotEmpty()) {
                        customActions = reorderActions
                    }
                }
                .clickable(enabled = !isAnyDragging) { onItemClick(item) },
            widget = {
                val deleteAction = onItemDelete
                if (deleteAction != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { deleteAction(item) },
                        modifier = Modifier.semantics { contentDescription = effectiveDeleteDesc },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        )
    }
}

private fun dragTargetIndex(fromIndex: Int, offset: Float, itemSteps: List<Float>): Int {
    if (fromIndex !in itemSteps.indices || itemSteps.size < 2) {
        return fromIndex
    }
    var target = fromIndex
    if (offset > 0f) {
        var accumulated = 0f
        for (i in (fromIndex + 1) until itemSteps.size) {
            val step = itemSteps[i]
            if (offset >= accumulated + step / 2f) {
                target = i
            } else {
                break
            }
            accumulated += step
        }
    } else if (offset < 0f) {
        val absOffset = -offset
        var accumulated = 0f
        for (i in (fromIndex - 1) downTo 0) {
            val step = itemSteps[i]
            if (absOffset >= accumulated + step / 2f) {
                target = i
            } else {
                break
            }
            accumulated += step
        }
    }
    return target.coerceIn(0, itemSteps.lastIndex)
}

private fun displacedOffset(index: Int, fromIndex: Int, targetIndex: Int, draggedStepPx: Float): Float {
    return when {
        fromIndex == -1 || targetIndex == fromIndex -> 0f
        targetIndex > fromIndex && index in (fromIndex + 1)..targetIndex -> -draggedStepPx
        targetIndex < fromIndex && index in targetIndex until fromIndex -> draggedStepPx
        else -> 0f
    }
}
