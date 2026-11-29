package com.android.axion.sandbox.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.axion.sandbox.security.SandboxSecurityManager.BiometricType
import com.android.axion.sandbox.security.SandboxSecurityManager.BiometricType.FACE
import com.android.axion.sandbox.security.SandboxSecurityManager.BiometricType.NONE
import com.android.axion.sandbox.shared.R
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PatternScreen(
    isSetup: Boolean = false,
    promptText: String? = null,
    onUnlock: () -> Unit,
    onPatternEntered: (List<Int>) -> Boolean,
    confirmPattern: List<Int>? = null,
    onBack: (() -> Unit)? = null,
    biometricType: BiometricType = NONE,
    onBiometricClick: () -> Unit = {},
    onForgotPassword: (() -> Unit)? = null,
    isExiting: Boolean = false
) {
    val selectedDots = remember { mutableStateOf<List<Int>>(emptyList()) }
    val currentTouchPosition = remember { mutableStateOf<Offset?>(null) }
    val isError = remember { mutableStateOf(false) }
    val isVerifying = remember { mutableStateOf(false) }
    val errorMessage = remember { mutableStateOf("") }
    val dotPositions = remember { mutableStateOf<Map<Int, Offset>>(emptyMap()) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val errorMismatch = stringResource(R.string.pattern_error_mismatch)
    val errorIncorrect = stringResource(R.string.pattern_error_incorrect)
    val errorTooShort = stringResource(R.string.pattern_error_too_short)
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()

    val dotScalingAnimatables = remember { List(9) { Animatable(1f) } }
    val dotAppearFadeAnimatables = remember { List(9) { Animatable(if (animatorsEnabled) 0f else 1f) } }
    val dotAppearOffsetAnimatables = remember { List(9) { Animatable(if (animatorsEnabled) 0f else 1f) } }

    LaunchedEffect(Unit) {
        if (ValueAnimator.areAnimatorsEnabled()) {
            showPatternEntryAnimation(dotAppearFadeAnimatables, dotAppearOffsetAnimatables)
        } else {
            dotAppearFadeAnimatables.forEach { it.snapTo(1f) }
            dotAppearOffsetAnimatables.forEach { it.snapTo(1f) }
        }
    }

    LaunchedEffect(confirmPattern) {
        selectedDots.value = emptyList()
        isError.value = false
    }

    LaunchedEffect(isError.value) {
        if (isError.value) {
            if (ValueAnimator.areAnimatorsEnabled()) {
                showPatternFailureAnimation(dotScalingAnimatables)
            } else {
                delay(650)
            }
            isError.value = false
            selectedDots.value = emptyList()
            errorMessage.value = ""
        }
    }

    val shakeOffset = animateFloatAsState(
        targetValue = if (isError.value && animatorsEnabled) 1f else 0f,
        animationSpec = if (animatorsEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioHighBouncy,
                stiffness = Spring.StiffnessHigh
            )
        } else {
            snap()
        },
        label = "shake"
    ).value

    val shakeTranslation = if (isError.value && animatorsEnabled) {
        sin(shakeOffset * 4 * PI.toFloat()) * 16f
    } else {
        0f
    }

    fun submitPattern() {
        val currentSelected = selectedDots.value
        if (currentSelected.isEmpty() || isVerifying.value) return
        if (currentSelected.size < 4) {
            errorMessage.value = errorTooShort
            isError.value = true
            return
        }
        isVerifying.value = true
        scope.launch {
            try {
                val accepted = withContext(Dispatchers.Default) {
                    onPatternEntered(currentSelected)
                }
                if (accepted) {
                    onUnlock()
                    return@launch
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                errorMessage.value = getPatternErrorMessage(
                    isSetup,
                    confirmPattern != null,
                    errorMismatch,
                    errorIncorrect
                )
                isError.value = true
            } finally {
                isVerifying.value = false
            }
        }
    }

    val density = LocalDensity.current
    val dotRadius = with(density) { 12.dp.toPx() }
    val touchRadius = with(density) { 40.dp.toPx() }

    val errorColor = MaterialTheme.colorScheme.error
    val lineColor = if (isError.value) errorColor else MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.primary
    val dotInactiveColor = MaterialTheme.colorScheme.outlineVariant

    val titleText = when {
        !isSetup -> stringResource(R.string.pattern_title_enter)
        confirmPattern == null -> stringResource(R.string.pattern_title_create)
        else -> stringResource(R.string.pattern_title_confirm)
    }

    val promptSubtitle = when {
        isError.value -> errorMessage.value
        promptText != null -> promptText
        !isSetup -> stringResource(R.string.pattern_prompt_unlock)
        confirmPattern == null -> stringResource(R.string.pattern_prompt_create)
        else -> stringResource(R.string.pattern_prompt_confirm)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ZoomFadeContainer(
            isExiting = isExiting,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                BouncerPrompt(
                    title = titleText,
                    subtitle = promptSubtitle,
                    isError = isError.value,
                    modifier = Modifier.graphicsLayer { translationX = shakeTranslation }
                )

                Spacer(modifier = Modifier.height(36.dp))

                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .graphicsLayer { translationX = shakeTranslation }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (isVerifying.value) return@detectDragGestures
                                    isError.value = false
                                    errorMessage.value = ""
                                    selectedDots.value = emptyList()
                                    currentTouchPosition.value = offset

                                    val hitDot = findHitDot(offset, dotPositions.value, touchRadius)
                                    if (hitDot != null && !selectedDots.value.contains(hitDot)) {
                                        selectedDots.value = listOf(hitDot)
                                        if (ValueAnimator.areAnimatorsEnabled()) {
                                            animateDotSelection(hitDot, dotScalingAnimatables, scope)
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDrag = { change, _ ->
                                    if (isVerifying.value) return@detectDragGestures
                                    currentTouchPosition.value = change.position

                                    val hitDot = findHitDot(change.position, dotPositions.value, touchRadius)
                                    if (hitDot != null && !selectedDots.value.contains(hitDot)) {
                                        val prev = selectedDots.value.lastOrNull()
                                        val mid = if (prev != null) findMidpointDot(prev, hitDot) else null
                                        val toAdd = buildList {
                                            if (mid != null && !selectedDots.value.contains(mid)) {
                                                add(mid)
                                            }
                                            add(hitDot)
                                        }
                                        selectedDots.value = selectedDots.value + toAdd
                                        if (ValueAnimator.areAnimatorsEnabled()) {
                                            toAdd.forEach { dot ->
                                                animateDotSelection(dot, dotScalingAnimatables, scope)
                                            }
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    currentTouchPosition.value = null
                                    submitPattern()
                                },
                                onDragCancel = {
                                    currentTouchPosition.value = null
                                    selectedDots.value = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridSize = 3
                        val cellSize = size.width / gridSize

                        val positions = mutableMapOf<Int, Offset>()
                        for (row in 0 until gridSize) {
                            for (col in 0 until gridSize) {
                                val dotIndex = row * gridSize + col
                                val center = Offset(
                                    x = col * cellSize + cellSize / 2,
                                    y = row * cellSize + cellSize / 2
                                )
                                positions[dotIndex] = center
                            }
                        }
                        dotPositions.value = positions

                        val currentSelectedDots = selectedDots.value
                        if (currentSelectedDots.size > 1) {
                            for (i in 0 until currentSelectedDots.size - 1) {
                                val from = positions[currentSelectedDots[i]]
                                val to = positions[currentSelectedDots[i + 1]]
                                if (from != null && to != null) {
                                    drawLine(
                                        color = lineColor,
                                        start = from,
                                        end = to,
                                        strokeWidth = 8.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        val touchPos = currentTouchPosition.value
                        if (currentSelectedDots.isNotEmpty() && touchPos != null) {
                            val lastDot = positions[currentSelectedDots.last()]
                            if (lastDot != null) {
                                drawLine(
                                    color = lineColor.copy(alpha = 0.5f),
                                    start = lastDot,
                                    end = touchPos,
                                    strokeWidth = 8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        for ((index, dotCenter) in positions) {
                            val isSelected = currentSelectedDots.contains(index)
                            val color = when {
                                isError.value -> errorColor
                                isSelected -> dotColor
                                else -> dotInactiveColor
                            }

                            val dotScale = dotScalingAnimatables[index].value
                            val appearAlpha = dotAppearFadeAnimatables[index].value
                            val appearOffsetY = (1f - dotAppearOffsetAnimatables[index].value) * 30f
                            val animatedCenter = Offset(dotCenter.x, dotCenter.y + appearOffsetY)

                            drawCircle(
                                color = color.copy(alpha = (if (isSelected) 0.3f else 0.2f) * appearAlpha),
                                radius = dotRadius * 2.5f * dotScale,
                                center = animatedCenter
                            )

                            drawCircle(
                                color = color.copy(alpha = appearAlpha),
                                radius = (if (isSelected) dotRadius * 1.3f else dotRadius) * dotScale,
                                center = animatedCenter
                            )
                        }
                    }
                }

                if (!isSetup && biometricType != NONE) {
                    BiometricButton(
                        biometricType = biometricType,
                        onClick = onBiometricClick
                    )
                }

                if (!isSetup && onForgotPassword != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButton(onClick = onForgotPassword) {
                        Text(
                            text = stringResource(R.string.action_forgot_password),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun findMidpointDot(from: Int, to: Int): Int? {
    val fromRow = from / 3
    val fromCol = from % 3
    val toRow = to / 3
    val toCol = to % 3
    val rowDiff = toRow - fromRow
    val colDiff = toCol - fromCol
    return if (rowDiff % 2 == 0 && colDiff % 2 == 0) {
        val midRow = (fromRow + toRow) / 2
        val midCol = (fromCol + toCol) / 2
        midRow * 3 + midCol
    } else {
        null
    }
}

private fun animateDotSelection(
    dotIndex: Int,
    animatables: List<Animatable<Float, AnimationVector1D>>,
    scope: CoroutineScope
) {
    scope.launch {
        animatables[dotIndex].animateTo(
            targetValue = 1.5f,
            animationSpec = tween(durationMillis = 83, easing = LinearEasing)
        )
        animatables[dotIndex].animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
    }
}

private suspend fun showPatternEntryAnimation(
    fadeAnimatables: List<Animatable<Float, AnimationVector1D>>,
    offsetAnimatables: List<Animatable<Float, AnimationVector1D>>
) {
    coroutineScope {
        fadeAnimatables.forEachIndexed { index, animatable ->
            val rowIndex = index / 3
            launch {
                animatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 450,
                        delayMillis = rowIndex * 33,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
        offsetAnimatables.forEachIndexed { index, animatable ->
            val rowIndex = index / 3
            launch {
                animatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 450 + (rowIndex * 33),
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }
}

private suspend fun showPatternFailureAnimation(
    animatables: List<Animatable<Float, AnimationVector1D>>
) {
    coroutineScope {
        animatables.forEachIndexed { index, animatable ->
            val rowIndex = index / 3
            launch {
                animatable.animateTo(
                    targetValue = 0.81f,
                    animationSpec = tween(
                        durationMillis = 50,
                        delayMillis = rowIndex * 33,
                        easing = LinearEasing
                    )
                )
                animatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 617,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }
}

private fun getPatternErrorMessage(
    isSetup: Boolean,
    hasConfirmPattern: Boolean,
    mismatch: String,
    incorrect: String
): String {
    if (isSetup && hasConfirmPattern) return mismatch
    return incorrect
}

private fun findHitDot(
    position: Offset,
    dotPositions: Map<Int, Offset>,
    touchRadius: Float
): Int? {
    for ((index, center) in dotPositions) {
        val distance = sqrt(
            (position.x - center.x).pow(2) + (position.y - center.y).pow(2)
        )
        if (distance <= touchRadius) {
            return index
        }
    }
    return null
}

@Composable
private fun BiometricButton(
    biometricType: BiometricType,
    onClick: () -> Unit
) {
    Spacer(modifier = Modifier.height(24.dp))
    val icons = Icons.Filled
    val icon = if (biometricType == FACE) icons.Face else icons.Fingerprint
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.action_biometric_unlock),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp)
        )
    }
}
