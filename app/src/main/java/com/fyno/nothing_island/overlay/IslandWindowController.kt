package com.fyno.nothing_island.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.island.IslandDisplayMode
import com.fyno.nothing_island.island.IslandState
import com.fyno.nothing_island.island.IslandStateManager
import com.fyno.nothing_island.overlay.ui.IslandOverlayContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Manages mounting and completely unmounting the Compose overlay view in [WindowManager].
 *
 * Performance & battery guarantees:
 * - When [IslandState.isVisible] is false, the view is removed from WindowManager and its
 *   Compose lifecycle is destroyed so idle battery consumption stays at zero.
 * - Uses fixed target window widths on expand/collapse transitions (avoiding per-frame
 *   `WindowManager.relayoutWindow()` thrashing during Compose width animations) so animations
 *   stay smooth at 60/120fps without stutter or jumps.
 */
class IslandWindowController(
    private val context: Context,
    private val stateManager: IslandStateManager
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val settingsFlow = MutableStateFlow(IslandSettings())

    private var composeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var currentParams: WindowManager.LayoutParams? = null
    private var lastDisplayMode: IslandDisplayMode = IslandDisplayMode.HIDDEN
    private var pendingShrinkRunnable: Runnable? = null

    val isAttached: Boolean
        get() = composeView != null

    fun updateSettings(settings: IslandSettings) {
        val previous = settingsFlow.value
        settingsFlow.value = settings

        val view = composeView ?: return
        val params = currentParams ?: return
        val positionChanged = previous.offsetXdp != settings.offsetXdp ||
            previous.offsetYdp != settings.offsetYdp ||
            previous.cutoutAlignment != settings.cutoutAlignment
        val compactSizeChanged = previous.pillWidthDp != settings.pillWidthDp &&
            lastDisplayMode == IslandDisplayMode.COMPACT
        val blurChanged = (previous.themeMode == AppThemeMode.LIQUID_GLASS) !=
            (settings.themeMode == AppThemeMode.LIQUID_GLASS)

        if (positionChanged || compactSizeChanged || blurChanged) {
            applyPosition(params, settings)
            applyGlassBlur(params, settings)
            if (lastDisplayMode == IslandDisplayMode.COMPACT && pendingShrinkRunnable == null) {
                params.width = compactWindowWidthPx(settings)
            }
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    fun onStateChanged(state: IslandState) {
        if (!state.isVisible) {
            lastDisplayMode = IslandDisplayMode.HIDDEN
            detach()
            return
        }

        val wasAttached = composeView != null
        attachIfNeeded(initialExpanded = state.displayMode == IslandDisplayMode.EXPANDED)

        val previousMode = lastDisplayMode
        lastDisplayMode = state.displayMode

        if (wasAttached && previousMode != state.displayMode) {
            syncWindowWidthForMode(state.displayMode)
        }
    }

    private fun syncWindowWidthForMode(mode: IslandDisplayMode) {
        val view = composeView ?: return
        val params = currentParams ?: return
        cancelPendingShrink()

        when (mode) {
            IslandDisplayMode.EXPANDED -> {
                val targetWidth = expandedWindowWidthPx()
                if (params.width != targetWidth) {
                    params.width = targetWidth
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
            }
            IslandDisplayMode.COMPACT -> {
                // Keep the expanded window container stable while Compose animates back to compact,
                // then shrink once settled so outside touches pass through cleanly.
                val runnable = Runnable {
                    pendingShrinkRunnable = null
                    val currentView = composeView ?: return@Runnable
                    val layoutParams = currentParams ?: return@Runnable
                    if (lastDisplayMode != IslandDisplayMode.COMPACT) return@Runnable
                    val targetWidth = compactWindowWidthPx(settingsFlow.value)
                    if (layoutParams.width != targetWidth) {
                        layoutParams.width = targetWidth
                        runCatching { windowManager.updateViewLayout(currentView, layoutParams) }
                    }
                }
                pendingShrinkRunnable = runnable
                mainHandler.postDelayed(runnable, SHRINK_SETTLE_DELAY_MS)
            }
            IslandDisplayMode.HIDDEN -> Unit
        }
    }

    private fun attachIfNeeded(initialExpanded: Boolean) {
        if (composeView != null) return

        val owner = OverlayLifecycleOwner()
        owner.onAttach()

        val stateFlow: StateFlow<IslandState> = stateManager.state
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val islandState by stateFlow.collectAsStateWithLifecycle()
                val settings by settingsFlow.collectAsStateWithLifecycle()
                IslandOverlayContent(
                    state = islandState,
                    settings = settings,
                    onToggleExpand = stateManager::toggleExpand,
                    onCollapse = stateManager::collapse,
                    onCycleNext = stateManager::cycleNext,
                    onCyclePrevious = stateManager::cyclePrevious,
                    onDismiss = stateManager::dismissCurrent
                )
            }
        }

        val params = createLayoutParams(settingsFlow.value, initialExpanded)
        val attached = runCatching {
            windowManager.addView(view, params)
            true
        }.getOrDefault(false)

        if (attached) {
            lifecycleOwner = owner
            composeView = view
            currentParams = params
        } else {
            owner.onDetach()
        }
    }

    fun detach() {
        cancelPendingShrink()
        val view = composeView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        lifecycleOwner?.onDetach()
        composeView = null
        lifecycleOwner = null
        currentParams = null
    }

    private fun cancelPendingShrink() {
        pendingShrinkRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingShrinkRunnable = null
    }

    private fun createLayoutParams(
        settings: IslandSettings,
        expanded: Boolean
    ): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

        val initialWidth = if (expanded) {
            expandedWindowWidthPx()
        } else {
            compactWindowWidthPx(settings)
        }

        return WindowManager.LayoutParams(
            initialWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            applyPosition(this, settings)
            applyGlassBlur(this, settings)
        }
    }

    private fun applyGlassBlur(params: WindowManager.LayoutParams, settings: IslandSettings) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (settings.themeMode == AppThemeMode.LIQUID_GLASS) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            params.blurBehindRadius = LIQUID_GLASS_BLUR_RADIUS_PX
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            params.blurBehindRadius = 0
        }
    }

    private fun applyPosition(params: WindowManager.LayoutParams, settings: IslandSettings) {
        val horizontalGravity = when (settings.cutoutAlignment) {
            CutoutAlignment.LEFT -> Gravity.START
            CutoutAlignment.CENTER -> Gravity.CENTER_HORIZONTAL
            CutoutAlignment.RIGHT -> Gravity.END
        }
        params.gravity = Gravity.TOP or horizontalGravity
        params.x = dpToPx(settings.offsetXdp)
        params.y = dpToPx(settings.offsetYdp)
    }

    private fun compactWindowWidthPx(settings: IslandSettings): Int {
        val compactDp = settings.pillWidthDp.coerceIn(88, 260) + 16
        return dpToPx(compactDp)
    }

    private fun expandedWindowWidthPx(): Int {
        val maxScreenWidth = (context.resources.displayMetrics.widthPixels - dpToPx(16)).coerceAtLeast(dpToPx(300))
        return dpToPx(EXPANDED_WINDOW_WIDTH_DP).coerceAtMost(maxScreenWidth)
    }

    private fun dpToPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        context.resources.displayMetrics
    ).roundToInt()

    companion object {
        private const val EXPANDED_WINDOW_WIDTH_DP = 352
        private const val SHRINK_SETTLE_DELAY_MS = 320L
        private const val LIQUID_GLASS_BLUR_RADIUS_PX = 36
    }
}
