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

package com.android.axion.compose.sheet

import android.content.res.Configuration
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.android.axion.compose.R
import com.android.axion.compose.expressive.findDialogWindow
import com.android.axion.compose.expressive.rememberExpressiveBlurActive
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveReducedMotion
import com.android.axion.compose.expressive.setupExpressiveWindowBlur
import com.android.axion.compose.preferences.PreferenceTokens
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val SheetShape = RoundedCornerShape(
    topStart = PreferenceTokens.CornerRadiusSheet,
    topEnd = PreferenceTokens.CornerRadiusSheet,
)
private const val SCRIM_ALPHA = 0.36f

private enum class SheetAnchor { EXPANDED, DISMISSED }

@Composable
fun BottomSheetDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    heightFraction: Float = 0f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dismissLabel = stringResource(R.string.ax_dismiss)

    val enterSpec: AnimationSpec<Float> = if (reducedMotion) {
        snap()
    } else {
        MaterialTheme.motionScheme.defaultSpatialSpec()
    }
    val dismissSpec: AnimationSpec<Float> = if (reducedMotion) {
        snap()
    } else {
        MaterialTheme.motionScheme.defaultEffectsSpec()
    }

    val draggableState = remember {
        AnchoredDraggableState(initialValue = SheetAnchor.EXPANDED)
    }
    val enterOffset = remember { Animatable(if (reducedMotion) 0f else 1f) }
    var anchorsInitialized by remember { mutableStateOf(false) }

    val animatedDismiss: () -> Unit = remember(draggableState, reducedMotion, dismissSpec) {
        {
            if (!anchorsInitialized) {
                currentOnDismiss()
            } else {
                scope.launch {
                    if (reducedMotion) {
                        draggableState.snapTo(SheetAnchor.DISMISSED)
                    } else {
                        draggableState.animateTo(SheetAnchor.DISMISSED, dismissSpec)
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = animatedDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        val blurActive = rememberExpressiveBlurActive()
        val dialogWindow = view.findDialogWindow()

        SideEffect {
            dialogWindow?.apply {
                setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                setDimAmount(SCRIM_ALPHA)
                setWindowAnimations(0)
                addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                attributes = attributes.also { it.fitInsetsSides = 0 }
                @Suppress("DEPRECATION")
                statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                navigationBarColor = Color.Transparent.toArgb()
                isNavigationBarContrastEnforced = false
                val insetsController = WindowCompat.getInsetsController(this, view)
                insetsController.isAppearanceLightStatusBars = !isDarkTheme
                insetsController.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }

        LaunchedEffect(dialogWindow, blurActive) {
            dialogWindow?.setupExpressiveWindowBlur(enabled = blurActive)
        }

        val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
            state = draggableState,
            positionalThreshold = { with(density) { 56.dp.toPx() } },
            animationSpec = dismissSpec,
        )

        val nestedScrollConnection = remember(draggableState, flingBehavior) {
            SheetNestedScrollConnection(draggableState, flingBehavior)
        }

        LaunchedEffect(draggableState) {
            snapshotFlow { draggableState.currentValue }
                .filter { it == SheetAnchor.DISMISSED }
                .collect {
                    haptics.performSheetSnap()
                    currentOnDismiss()
                }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = dismissLabel }
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClickLabel = dismissLabel,
                        onClick = animatedDismiss,
                    ),
            )

            val maxHeightMod = if (heightFraction > 0f) {
                Modifier.heightIn(max = maxHeight * heightFraction)
            } else {
                Modifier
            }

            Surface(
                modifier = modifier
                    .bottomSheetPaddings()
                    .widthIn(max = MaxSheetWidth)
                    .fillMaxWidth()
                    .then(maxHeightMod)
                    .alpha(if (anchorsInitialized) 1f else 0f)
                    .onSizeChanged { size ->
                        draggableState.updateAnchors(
                            DraggableAnchors {
                                SheetAnchor.EXPANDED at 0f
                                SheetAnchor.DISMISSED at size.height.toFloat()
                            },
                        )
                        if (!anchorsInitialized) {
                            anchorsInitialized = true
                            scope.launch {
                                if (reducedMotion) {
                                    enterOffset.snapTo(0f)
                                } else {
                                    enterOffset.animateTo(0f, enterSpec)
                                }
                            }
                        }
                    }
                    .offset {
                        val dragOffset = runCatching { draggableState.requireOffset() }
                            .getOrDefault(0f)
                        val dismissed = draggableState.anchors
                            .positionOf(SheetAnchor.DISMISSED)
                        val enterPx = if (!dismissed.isNaN()) {
                            (enterOffset.value * dismissed).roundToInt()
                        } else {
                            0
                        }
                        IntOffset(0, (dragOffset.roundToInt() + enterPx).coerceAtLeast(0))
                    }
                    .anchoredDraggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        flingBehavior = flingBehavior,
                    )
                    .nestedScroll(nestedScrollConnection),
                color = containerColor,
                shape = SheetShape,
            ) {
                Box(
                    Modifier.padding(
                        bottom = with(density) {
                            WindowInsets.safeDrawing.getBottom(this).toDp()
                        },
                    ),
                ) {
                    Column(
                        Modifier.wrapContentWidth(Alignment.CenterHorizontally),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DragHandle(
                            dismissLabel = dismissLabel,
                            onDismiss = animatedDismiss,
                        )
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun DragHandle(
    dismissLabel: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = dismissLabel }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = dismissLabel,
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            shape = CircleShape,
        ) {
            Box(Modifier.size(width = 36.dp, height = 4.dp))
        }
    }
}

@Composable
private fun Modifier.bottomSheetPaddings(): Modifier {
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val density = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val horizontalPadding = if (isPortrait) 0.dp else 48.dp
    return with(density) {
        padding(
            start = insets.getLeft(this, layoutDir).toDp() + horizontalPadding,
            top = insets.getTop(this).toDp(),
            end = insets.getRight(this, layoutDir).toDp() + horizontalPadding,
        )
    }
}

private val MaxSheetWidth = 640.dp

private class SheetNestedScrollConnection(
    private val draggableState: AnchoredDraggableState<SheetAnchor>,
    private val flingBehavior: FlingBehavior,
) : NestedScrollConnection {
    private var sheetConsumedDelta = 0f
    private var childConsumedAny = false
    private var acceptFling = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val offset = when {
            isSheetMoving() -> Offset(0f, draggableState.dispatchRawDelta(available.y))
            else -> Offset.Zero
        }
        sheetConsumedDelta = offset.y
        return offset
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        childConsumedAny = sheetConsumedDelta != consumed.y
        return when {
            !childConsumedAny && source == NestedScrollSource.UserInput ->
                Offset(0f, draggableState.dispatchRawDelta(available.y))
            else -> Offset.Zero
        }
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        acceptFling = sheetConsumedDelta != 0f
        return when {
            acceptFling -> {
                performFling(available.y)
                Velocity(0f, available.y)
            }
            else -> Velocity.Zero
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        reset()
        if (acceptFling) {
            acceptFling = false
            performFling(available.y)
            return Velocity(0f, available.y)
        }
        return Velocity.Zero
    }

    private fun reset() {
        childConsumedAny = false
        sheetConsumedDelta = 0f
    }

    private suspend fun performFling(velocity: Float) {
        draggableState.anchoredDrag {
            val scope = object : ScrollScope {
                override fun scrollBy(pixels: Float): Float {
                    dragTo(draggableState.offset + pixels)
                    return pixels
                }
            }
            with(flingBehavior) { scope.performFling(velocity) }
        }
    }

    private fun isSheetMoving() =
        runCatching { draggableState.requireOffset() != 0f }.getOrDefault(false)
}
