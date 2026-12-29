package helium314.keyboard.latin.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.define.DebugFlags
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.setFloatingKeyboardEnabled
import helium314.keyboard.latin.settings.setFloatingSize
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

object FloatingKeyboardUtils {
    private val TAG = this::class.java.simpleName
    private val windowFrame = Rect()
    private var extraHeight = 0f

    @JvmStatic
    fun setFloating(view: View?) {
        val lp = view?.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        view.getWindowVisibleDisplayFrame(windowFrame)
        // On Android 15+ (edge-to-edge) getWindowVisibleDisplayFrame includes the area behind the navbar, so we remove it here
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val navBarBottom = ViewCompat.getRootWindowInsets(view)
                ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
            windowFrame.bottom -= navBarBottom
        }
        extraHeight = getSuggestionStripHeight(view.resources) + getFloatingHandleHeight(view.resources)
        val (x, y) = readPosition(
            view.context,
            windowFrame.right - windowFrame.left - Settings.getValues().mFloatingWidth,
            windowFrame.bottom - windowFrame.top - extraHeight.toInt() - Settings.getValues().mFloatingHeight
        )
        if (DebugFlags.DEBUG_ENABLED)
            Log.d(TAG, "place floating view at $x, $y, width ${Settings.getValues().mFloatingWidth}, height ${Settings.getValues().mFloatingHeight}")
        ViewLayoutUtils.placeViewAt(view, x, y, Settings.getValues().mFloatingWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        view.alpha = if (isFaded(view.context)) FADED_ALPHA else 1f
        val handle = view.findViewById<View>(R.id.float_handle_container) ?: return
        if (handle.isVisible)
            return
        handle.isVisible = true
        view.findViewById<View>(R.id.main_keyboard_frame)?.let(::addFrame)
        val drag = DragListener(view)
        val colors = Settings.getValues().mColors
        for (id in listOf(R.id.dock_button, R.id.fade_button, R.id.drag_handle, R.id.resize_handle)) {
            val button = view.findViewById<ImageView>(id)
            colors.setColor(button, ColorType.KEY_ICON)
            if (id != R.id.resize_handle) button.setOnTouchListener(drag)
        }
        view.findViewById<View>(R.id.dock_button).setOnClickListener { dock(view) }
        view.findViewById<View>(R.id.fade_button).setOnClickListener {
            val faded = !isFaded(view.context)
            view.context.prefs().edit { putBoolean(Settings.PREF_FLOATING_FADED, faded) }
            view.alpha = if (faded) FADED_ALPHA else 1f
        }
        view.findViewById<ImageView>(R.id.resize_handle).setResizeListener(lp)
    }

    private fun isFaded(context: Context) =
        context.prefs().getBoolean(Settings.PREF_FLOATING_FADED, Defaults.PREF_FLOATING_FADED)

    /** Rounded corners and a thin line around the keyboard, so it is visible on any background. */
    private fun addFrame(frame: View) {
        val density = frame.resources.displayMetrics.density
        val radius = 16 * density
        frame.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
        frame.clipToOutline = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            frame.foreground = GradientDrawable().apply {
                cornerRadius = radius
                setStroke(density.roundToInt().coerceAtLeast(1), 0x66808080)
            }
    }

    /** Back to the usual keyboard at the bottom of the screen. */
    private fun dock(view: View) {
        setFloatingKeyboardEnabled(view.context, Settings.getValues().mInputAttributes.mTargetApplicationPackageName, false)
        disableFloating(view)
        KeyboardSwitcher.getInstance().reloadKeyboard()
    }

    @JvmStatic
    fun disableFloating(view: View?) {
        val lp = view?.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.width == ViewGroup.LayoutParams.MATCH_PARENT) return // not floating
        if (DebugFlags.DEBUG_ENABLED)
            Log.d(TAG, "disable floating view")
        lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        lp.height = ViewGroup.LayoutParams.MATCH_PARENT
        lp.leftMargin = 0
        lp.topMargin = 0
        view.alpha = 1f
        view.findViewById<View>(R.id.float_handle_container)?.isGone = true
        view.findViewById<View>(R.id.main_keyboard_frame)?.let {
            it.clipToOutline = false
            it.outlineProvider = ViewOutlineProvider.BACKGROUND
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) it.foreground = null
        }
        view.requestLayout()
    }

    @JvmStatic
    fun getFloatingHandleHeight(resources: Resources) = resources.getDimension(R.dimen.config_floating_handle_height)

    /** The saved position inside of the available space, at first in the middle of the lower part. */
    private fun readPosition(context: Context, maxX: Int, maxY: Int): Pair<Int, Int> {
        // got a crash report where max was < 0 -> probably some crap like visibleDisplayFrame size 0
        val maxX = maxX.coerceAtLeast(0)
        val maxY = maxY.coerceAtLeast(0)
        val width = context.resources.displayMetrics.widthPixels
        val x = context.prefs().getInt(Settings.PREF_FLOATING_POS_X_PREFIX + width, maxX / 2)
        val y = context.prefs().getInt(Settings.PREF_FLOATING_POS_Y_PREFIX + width, maxY * 4 / 5)
        return x.coerceIn(0, maxX) to y.coerceIn(0, maxY)
    }

    private fun savePosition(context: Context, x: Int, y: Int) {
        val width = context.resources.displayMetrics.widthPixels
        context.prefs().edit {
            putInt(Settings.PREF_FLOATING_POS_X_PREFIX + width, x)
            putInt(Settings.PREF_FLOATING_POS_Y_PREFIX + width, y)
        }
    }

    private fun getSuggestionStripHeight(resources: Resources) =
        if (Settings.getValues().mToolbarMode == ToolbarMode.HIDDEN) 0
        else resources.getDimension(R.dimen.config_suggestions_strip_height).toInt()

    /**
     * Moves the keyboard by any part of the bar below the keys, a tap is a click on the button.
     * Pulling the keyboard over the bottom of the screen docks it.
     */
    private class DragListener(private val keyboard: View) : View.OnTouchListener {
        private val density = keyboard.resources.displayMetrics.density
        private val slop = ViewConfiguration.get(keyboard.context).scaledTouchSlop
        private var startX = 0f
        private var startY = 0f
        private var startLeft = 0
        private var startTop = 0
        private var isDragging = false
        private var willDock = false

        override fun onTouch(handle: View, event: MotionEvent): Boolean {
            val lp = keyboard.layoutParams as ViewGroup.MarginLayoutParams
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startLeft = lp.leftMargin
                    startTop = lp.topMargin
                    isDragging = false
                    willDock = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (!isDragging && hypot(dx, dy) < slop) return true
                    isDragging = true
                    val sv = Settings.getValues()
                    val maxX = (windowFrame.width() - sv.mFloatingWidth).coerceAtLeast(0)
                    val maxY = (windowFrame.height() - extraHeight.toInt() - sv.mFloatingHeight).coerceAtLeast(0)
                    lp.leftMargin = (startLeft + dx).toInt().coerceIn(0, maxX)
                    lp.topMargin = (startTop + dy).toInt().coerceIn(0, maxY)
                    keyboard.layoutParams = lp // to update immediately
                    val overBottom = startTop + dy - maxY > DOCK_DISTANCE * density
                    if (overBottom != willDock) {
                        willDock = overBottom
                        handle.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        keyboard.alpha = if (willDock || isFaded(keyboard.context)) FADED_ALPHA else 1f
                    }
                }
                MotionEvent.ACTION_UP -> when {
                    !isDragging -> handle.performClick()
                    willDock -> {
                        // the next time it should not start at the very bottom
                        savePosition(keyboard.context, startLeft, startTop)
                        dock(keyboard)
                    }
                    else -> savePosition(keyboard.context, lp.leftMargin, lp.topMargin)
                }
                MotionEvent.ACTION_CANCEL -> {
                    keyboard.alpha = if (isFaded(keyboard.context)) FADED_ALPHA else 1f
                    if (isDragging) savePosition(keyboard.context, lp.leftMargin, lp.topMargin)
                }
            }
            return true
        }
    }

    /** The corner follows the finger. */
    @SuppressLint("ClickableViewAccessibility")
    private fun View.setResizeListener(lp: ViewGroup.MarginLayoutParams) {
        var startX = 0f
        var startY = 0f
        var startWidth = 0
        var startHeight = 0
        val density = resources.displayMetrics.density
        setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startWidth = Settings.getValues().mFloatingWidth
                    startHeight = Settings.getValues().mFloatingHeight
                }
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                    // avoid setting window outside windowFrame, view behaves strange otherwise
                    val maxWidth = windowFrame.width() - lp.leftMargin
                    val maxHeight = windowFrame.height() - extraHeight.toInt() - lp.topMargin
                    val newWidth = (startWidth + event.rawX - startX).toInt()
                        .coerceAtLeast((MIN_WIDTH * density).toInt()).coerceAtMost(maxWidth)
                    val newHeight = (startHeight + event.rawY - startY).toInt()
                        .coerceAtLeast((MIN_HEIGHT * density).toInt()).coerceAtMost(maxHeight)
                    val sv = Settings.getValues()
                    val change = maxOf(abs(newWidth - sv.mFloatingWidth), abs(newHeight - sv.mFloatingHeight))
                    // every change builds the keyboard anew
                    if (change >= RESIZE_STEP * density || change > 0 && event.actionMasked == MotionEvent.ACTION_UP) {
                        setFloatingSize(context, newWidth, newHeight)
                        KeyboardSwitcher.getInstance().reloadKeyboard()
                        // updating window is done in updateFloating, called by reloadKeyboard
                    }
                }
            }
            true
        }
    }

    private const val FADED_ALPHA = 0.5f
    // dp
    private const val DOCK_DISTANCE = 24
    private const val MIN_WIDTH = 180
    private const val MIN_HEIGHT = 110
    private const val RESIZE_STEP = 4
}
