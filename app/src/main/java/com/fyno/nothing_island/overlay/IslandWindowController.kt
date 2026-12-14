package com.fyno.nothing_island.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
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
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.island.IslandState
import com.fyno.nothing_island.island.IslandStateManager
import com.fyno.nothing_island.overlay.ui.IslandOverlayContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Manages mounting and completely unmounting the Compose overlay view in [WindowManager].
 *
 * When [IslandState.isVisible] is false, the view is removed from WindowManager and its
 * Compose lifecycle is destroyed so idle battery consumption stays at zero.
 */
class IslandWindowController(
    private val context: Context,
    private val stateManager: IslandStateManager
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val settingsFlow = MutableStateFlow(IslandSettings())

    private var composeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var currentParams: WindowManager.LayoutParams? = null

    val isAttached: Boolean
        get() = composeView != null

    fun updateSettings(settings: IslandSettings) {
        val previous = settingsFlow.value
        settingsFlow.value = settings

        val view = composeView ?: return
        val params = currentParams ?: return
        if (previous.offsetXdp != settings.offsetXdp ||
            previous.offsetYdp != settings.offsetYdp ||
            previous.cutoutAlignment != settings.cutoutAlignment
        ) {
            applyPosition(params, settings)
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    fun onStateChanged(state: IslandState) {
        if (state.isVisible) {
            attachIfNeeded()
        } else {
            detach()
        }
    }

    private fun attachIfNeeded() {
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

        val params = createLayoutParams(settingsFlow.value)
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
        val view = composeView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        lifecycleOwner?.onDetach()
        composeView = null
        lifecycleOwner = null
        currentParams = null
    }

    private fun createLayoutParams(settings: IslandSettings): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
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

    private fun dpToPx(dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        context.resources.displayMetrics
    ).roundToInt()
}
