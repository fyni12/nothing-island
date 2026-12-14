package com.fyno.nothing_island.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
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
 * Flicker-free & battery guarantees:
 * - When [IslandState.isVisible] is false, the view is removed from WindowManager and its
 *   Compose lifecycle is destroyed so idle battery consumption stays at zero.
 * - Uses FIXED target window dimensions (both width AND height) during expand/collapse animations
 *   so Android never issues per-frame `WindowManager.relayoutWindow()` calls (zero flicker).
 * - Shrinks back to tight compact bounds after the collapse animation settles so touches outside
 *   the pill always pass through to underlying apps.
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
        val compactHeightChanged = previous.pillHeightDp != settings.pillHeightDp &&
            lastDisplayMode == IslandDisplayMode.COMPACT
        val peekHeightChanged = previous.expandedTopPaddingDp != settings.expandedTopPaddingDp &&
            lastDisplayMode == IslandDisplayMode.PEEK
        val blurChanged = (previous.themeMode == AppThemeMode.LIQUID_GLASS) !=
            (settings.themeMode == AppThemeMode.LIQUID_GLASS)
        val outsideTouchChanged = previous.collapseOnOutsideTouch != settings.collapseOnOutsideTouch

        if (positionChanged || compactHeightChanged || peekHeightChanged || blurChanged || outsideTouchChanged) {
            val isExpanded = lastDisplayMode == IslandDisplayMode.EXPANDED
            val isElevated = isExpanded || lastDisplayMode == IslandDisplayMode.PEEK
            applyPosition(params, settings)
            applyGlassBlur(params, settings, expanded = isElevated)
            applyOutsideTouchFlag(params, settings, expanded = isExpanded)
            if (lastDisplayMode == IslandDisplayMode.COMPACT && pendingShrinkRunnable == null) {
                params.height = compactWindowHeightPx(settings)
            } else if (lastDisplayMode == IslandDisplayMode.PEEK && pendingShrinkRunnable == null) {
                params.height = peekWindowHeightPx(settings)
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
        attachIfNeeded(initialMode = state.displayMode)

        val previousMode = lastDisplayMode
        lastDisplayMode = state.displayMode

        if (wasAttached && previousMode != state.displayMode) {
            syncWindowBoundsForMode(state.displayMode)
        }
    }

    private fun syncWindowBoundsForMode(mode: IslandDisplayMode) {
        val view = composeView ?: return
        val params = currentParams ?: return
        cancelPendingShrink()

        when (mode) {
            IslandDisplayMode.EXPANDED -> {
                val targetHeight = expandedWindowHeightPx()
                val settings = settingsFlow.value
                applyGlassBlur(params, settings, expanded = true)
                applyOutsideTouchFlag(params, settings, expanded = true)
                params.height = targetHeight
                runCatching { windowManager.updateViewLayout(view, params) }
            }
            IslandDisplayMode.PEEK -> {
                val settings = settingsFlow.value
                applyGlassBlur(params, settings, expanded = true)
                // Peek must never intercept or collapse on outside touches so the user can keep
                // typing or scrolling undisturbed.
                applyOutsideTouchFlag(params, settings, expanded = false)
                params.height = peekWindowHeightPx(settings)
                runCatching { windowManager.updateViewLayout(view, params) }
            }
            IslandDisplayMode.COMPACT -> {
                // Immediately disable outside-touch watching when collapsing.
                applyOutsideTouchFlag(params, settingsFlow.value, expanded = false)
                runCatching { windowManager.updateViewLayout(view, params) }
                // Keep window width constant (zero horizontal jump/pop) and only shrink
                // window height after Compose finishes collapsing so touches below pass through.
                val runnable = Runnable {
                    pendingShrinkRunnable = null
                    val currentView = composeView ?: return@Runnable
                    val layoutParams = currentParams ?: return@Runnable
                    if (lastDisplayMode != IslandDisplayMode.COMPACT) return@Runnable
                    applyGlassBlur(layoutParams, settingsFlow.value, expanded = false)
                    val targetHeight = compactWindowHeightPx(settingsFlow.value)
                    if (layoutParams.height != targetHeight) {
                        layoutParams.height = targetHeight
                        runCatching { windowManager.updateViewLayout(currentView, layoutParams) }
                    }
                }
                pendingShrinkRunnable = runnable
                mainHandler.postDelayed(runnable, SHRINK_SETTLE_DELAY_MS)
            }
            IslandDisplayMode.HIDDEN -> Unit
        }
    }

    private fun attachIfNeeded(initialMode: IslandDisplayMode) {
        if (composeView != null) return

        val owner = OverlayLifecycleOwner()
        owner.onAttach()

        val stateFlow: StateFlow<IslandState> = stateManager.state
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setOnTouchListener { _, motionEvent ->
                if (motionEvent.action == MotionEvent.ACTION_OUTSIDE &&
                    settingsFlow.value.collapseOnOutsideTouch &&
                    lastDisplayMode == IslandDisplayMode.EXPANDED
                ) {
                    stateManager.collapse()
                }
                false
            }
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

        val params = createLayoutParams(settingsFlow.value, initialMode)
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
        mode: IslandDisplayMode
    ): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

        val isExpanded = mode == IslandDisplayMode.EXPANDED
        val isElevated = isExpanded || mode == IslandDisplayMode.PEEK

        // Keep window width fixed at expanded bounds so the pill's horizontal origin never
        // shifts during expand/collapse (eliminates SurfaceFlinger left/right pop artifacts).
        val fixedWidth = expandedWindowWidthPx()
        val initialHeight = when (mode) {
            IslandDisplayMode.EXPANDED -> expandedWindowHeightPx()
            IslandDisplayMode.PEEK -> peekWindowHeightPx(settings)
            IslandDisplayMode.COMPACT,
            IslandDisplayMode.HIDDEN -> compactWindowHeightPx(settings)
        }

        return WindowManager.LayoutParams(
            fixedWidth,
            initialHeight,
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
            applyGlassBlur(this, settings, expanded = isElevated)
            applyOutsideTouchFlag(this, settings, expanded = isExpanded)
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

    private fun applyGlassBlur(
        params: WindowManager.LayoutParams,
        settings: IslandSettings,
        expanded: Boolean
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (settings.themeMode == AppThemeMode.LIQUID_GLASS && expanded) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            params.blurBehindRadius = LIQUID_GLASS_BLUR_RADIUS_PX
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            params.blurBehindRadius = 0
        }
    }

    private fun applyOutsideTouchFlag(
        params: WindowManager.LayoutParams,
        settings: IslandSettings,
        expanded: Boolean
    ) {
        if (expanded && settings.collapseOnOutsideTouch) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        }
    }

    private fun compactWindowHeightPx(settings: IslandSettings): Int {
        val compactDp = settings.pillHeightDp.coerceIn(24, 56) + 8
        return dpToPx(compactDp)
    }

    private fun peekWindowHeightPx(settings: IslandSettings): Int {
        val peekDp = settings.expandedTopPaddingDp.coerceIn(12, 56) + 86
        return dpToPx(peekDp)
    }

    private fun expandedWindowWidthPx(): Int {
        val maxScreenWidth = (context.resources.displayMetrics.widthPixels - dpToPx(16)).coerceAtLeast(dpToPx(300))
        return dpToPx(EXPANDED_WINDOW_WIDTH_DP).coerceAtMost(maxScreenWidth)
    }

    private fun expandedWindowHeightPx(): Int = dpToPx(EXPANDED_WINDOW_HEIGHT_DP)

    private fun dpToPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        context.resources.displayMetrics
    ).roundToInt()

    companion object {
        private const val EXPANDED_WINDOW_WIDTH_DP = 376
        private const val EXPANDED_WINDOW_HEIGHT_DP = 228
        private const val SHRINK_SETTLE_DELAY_MS = 420L
        private const val LIQUID_GLASS_BLUR_RADIUS_PX = 36
    }
}
