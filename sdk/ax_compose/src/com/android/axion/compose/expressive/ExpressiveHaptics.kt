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

package com.android.axion.compose.expressive

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Outcome-gated Material 3 Expressive tactile feedback helper backed strictly by
 * [View.performHapticFeedback] and [HapticFeedbackConstants] so system touch-haptic settings
 * (`HAPTIC_FEEDBACK_ENABLED`) and per-view overrides are honored automatically without raw
 * `VIBRATE` permission requirements.
 */
class ExpressiveHaptics(private val view: View) {

    /** Subtle detent tick for continuous or stepped slider scrubs. */
    fun performStepTick() {
        view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
    }

    /** Crisp discrete segment tick for coarser segmented controls. */
    fun performDiscreteStepTick() {
        view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
    }

    /** Tactile boundary bump when hitting `0%` / `100%` slider or scroll limits. */
    fun performBoundaryBump() {
        view.performHapticFeedback(HapticFeedbackConstants.REJECT)
    }

    /** Directional toggle feedback for switches, morphing tiles, and toggle chips. */
    fun performToggle(checked: Boolean) {
        view.performHapticFeedback(
            if (checked) {
                HapticFeedbackConstants.TOGGLE_ON
            } else {
                HapticFeedbackConstants.TOGGLE_OFF
            },
        )
    }

    /** Primary confirmation feedback for committed actions and dialog/CTA confirmations. */
    fun performConfirm() {
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    /** Crisp anchor snap feedback when a bottom sheet, drawer, or floating HUD settles. */
    fun performSheetSnap() {
        view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
    }

    /** Gesture initiation feedback when picking up a draggable item or floating handle. */
    fun performGestureStart() {
        view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
    }

    /** Standard long-press feedback for reset or secondary actions. */
    fun performLongPress() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
fun rememberExpressiveHaptics(): ExpressiveHaptics {
    val view = LocalView.current
    return remember(view) { ExpressiveHaptics(view) }
}

/**
 * Returns `true` when system animations are disabled (`ANIMATOR_DURATION_SCALE == 0f` or
 * `!ValueAnimator.areAnimatorsEnabled()`), requiring all springs, shape morphs, and waves to
 * settle instantaneously.
 */
fun isExpressiveReducedMotionEnabled(context: Context): Boolean {
    if (!ValueAnimator.areAnimatorsEnabled()) return true
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return scale == 0f
}

/**
 * Reactive reduced-motion state observing [Settings.Global.ANIMATOR_DURATION_SCALE] so live
 * accessibility / developer-option changes immediately disable spring overshoot and wave motion.
 */
@Composable
fun rememberExpressiveReducedMotion(): Boolean {
    val context = LocalContext.current
    var reducedMotion by remember(context) {
        mutableStateOf(isExpressiveReducedMotionEnabled(context))
    }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = isExpressiveReducedMotionEnabled(context)
            }
        }
        reducedMotion = isExpressiveReducedMotionEnabled(context)
        if (uri != null) {
            resolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            resolver.unregisterContentObserver(observer)
        }
    }

    return reducedMotion
}
