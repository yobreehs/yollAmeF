package io.github.nexalloy.morphe.youtube.layout.buttons.navigation

import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageView
import android.widget.TextView
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.Utils
import app.morphe.extension.youtube.patches.ClassicSubscriptionsLayoutPatch
import app.morphe.extension.youtube.patches.YouTubeGlassNavigationBar
import app.morphe.extension.youtube.settings.Settings
import app.morphe.extension.youtube.shared.NavigationBar as ExtensionNavigationBar
import java.lang.reflect.Constructor
import java.util.ArrayDeque
import java.util.Collections
import java.util.WeakHashMap

/**
 * Adds the missing label of an icon-only navigation tab.
 *
 * YouTube 21.49 sends the 'You' tab as an icon-only item without a navigation command. Rebuilding
 * it as a labelled item drops the command and breaks the tab, so it is left as sent by the app.
 * The app then draws no label for it, while the other tabs are converted to labelled items.
 * This fallback copies the layout of a sibling label, so the bar looks the same with and without
 * the glass navigation bar.
 */
private val labelsAdded = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
private val layoutRetryInstalled = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
private val retryInstalled = Collections.newSetFromMap(WeakHashMap<ViewGroup, Boolean>())
private val alignedTabs = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
private val alignmentListenerInstalled = Collections.newSetFromMap(WeakHashMap<View, Boolean>())

fun ensureNavigationButtonLabel(tabView: View) {
    if (!Settings.DISABLE_ICON_ONLY_NAVIGATION_BUTTONS.get()) return

    val tab = tabView as? ViewGroup ?: return
    val button = ExtensionNavigationBar.getNavigationButtonForView(tab)
    val hideLabels = Settings.HIDE_NAVIGATION_BUTTON_LABELS.get()
    if (hideLabels) {
        // The labels are hidden, but the You avatar must still be on the same line as the
        // Home icon. The label is not added, so only the icon geometry is aligned.
        if (button == ExtensionNavigationBar.NavigationButton.LIBRARY) {
            alignIconWithHome(tab)
        }
        return
    }

    val labelId = YouTubeGlassNavigationBar.BUTTON_LABEL
    if (labelId == 0) return
    val existingLabel = tab.findViewById<TextView>(labelId)
    if (existingLabel != null && !TextUtils.isEmpty(existingLabel.text)) return

    val tabs = tab.parent as? ViewGroup
    if (tabs == null) {
        // PivotBar calls the create method before it puts the returned view in the tabs
        // container. Wait for the first layout instead of dropping the label.
        if (layoutRetryInstalled.add(tab)) {
            tab.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                override fun onLayoutChange(
                    view: View,
                    left: Int,
                    top: Int,
                    right: Int,
                    bottom: Int,
                    oldLeft: Int,
                    oldTop: Int,
                    oldRight: Int,
                    oldBottom: Int,
                ) {
                    view.removeOnLayoutChangeListener(this)
                    ensureNavigationButtonLabel(view)
                }
            })
        }
        return
    }

    if (labelsAdded.contains(tab)) return

    // The icon-only library renderer has no navigation command, so it is not rebuilt as a
    // labelled tab. Its accessibility label is read from the renderer instead of from the
    // tab view, whose contentDescription is empty on 21.49.
    val text = if (button == ExtensionNavigationBar.NavigationButton.LIBRARY) {
        ClassicSubscriptionsLayoutPatch.getIconOnlyLibraryLabel().ifEmpty {
            findContentDescription(tab) ?: tab.contentDescription
        }
    } else {
        tab.contentDescription
    }
    if (TextUtils.isEmpty(text)) {
        // The accessibility label can be set after the view is created.
        scheduleLabelRetry(tabs)
        return
    }

    if (existingLabel != null && existingLabel.layoutParams?.height != 0) {
        // The icon-only layout still contains the label view, but it has no text. Reuse it so
        // its constraints and the glass capsule match the other tabs exactly.
        existingLabel.text = text
        existingLabel.visibility = View.VISIBLE
        labelsAdded.add(tab)
        alignIconWithHome(tab)
        Logger.printDebug { "Navigation bar existing label filled: $text" }
        return
    }

    val label = TextView(tab.context).apply {
        setText(text)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        gravity = Gravity.CENTER
        isSingleLine = true
        ellipsize = TextUtils.TruncateAt.END
        includeFontPadding = false
        setTextColor(if (Utils.isDarkModeEnabled()) 0xFFB0B0B0.toInt() else 0xFF606060.toInt())
        id = labelId
        isClickable = false
        isFocusable = false
    }

    val params = createLabelParams(tabs, tab)
    if (params == null) {
        // The app creates the labels of the other tabs a frame later. Nothing is allocated
        // until another tab can give this label its layout.
        scheduleLabelRetry(tabs)
        return
    }

    try {
        tab.addView(label, params)
        labelsAdded.add(tab)
        alignIconWithHome(tab)
        Logger.printDebug { "Navigation bar label added: $text" }
    } catch (ex: Throwable) {
        Logger.printDebug { "Navigation bar label failure: $ex" }
    }
}

private fun findContentDescription(view: View): CharSequence? {
    view.contentDescription?.takeIf { !TextUtils.isEmpty(it) }?.let { return it }
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            findContentDescription(view.getChildAt(i))?.let { return it }
        }
    }
    return null
}

/**
 * Puts the avatar or icon of the You tab on exactly the same vertical line as the Home icon.
 * The You tab is the only tab that is not rebuilt as a labelled item; its original layout
 * centres the avatar in the whole tab, while a labelled tab puts the icon in the upper part.
 */
private fun alignIconWithHome(tab: ViewGroup) {
    if (alignedTabs.add(tab)) {
        tab.post { alignIcons(tab) }
    }
    if (!alignmentListenerInstalled.add(tab)) return
    // Re-align after glass applies, after a layout change and after the labels are hidden.
    tab.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
        override fun onLayoutChange(
            view: View, left: Int, top: Int, right: Int, bottom: Int,
            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int,
        ) {
            alignIcons(tab)
        }
    })
}

private fun alignIcons(tab: ViewGroup) {
    val tabs = tab.parent as? ViewGroup ?: return
    val home = (0 until tabs.childCount)
        .map { tabs.getChildAt(it) }
        .firstOrNull { ExtensionNavigationBar.getNavigationButtonForView(it) == ExtensionNavigationBar.NavigationButton.HOME }
        as? ViewGroup ?: return
    val homeIcon = findIconView(home) ?: return
    val youIcon = findIconView(tab) ?: return
    if (homeIcon === home || youIcon === tab) return

    val homeLocation = IntArray(2).also(homeIcon::getLocationInWindow)
    val youLocation = IntArray(2).also(youIcon::getLocationInWindow)
    val homeCenter = homeLocation[1] + homeIcon.height / 2f
    val youCenter = youLocation[1] + youIcon.height / 2f
    val delta = homeCenter - youCenter
    if (kotlin.math.abs(delta) >= 0.5f) {
        youIcon.translationY += delta
        Logger.printDebug { "Navigation bar You icon aligned by ${delta}px" }
    }
}

private fun findIconView(tab: ViewGroup): View? {
    val labelId = YouTubeGlassNavigationBar.BUTTON_LABEL
    val queue = ArrayDeque<View>()
    for (i in 0 until tab.childCount) queue.add(tab.getChildAt(i))

    var bestImage: View? = null
    var bestImageArea = 0
    var bestHost: View? = null
    var bestHostArea = 0
    while (queue.isNotEmpty()) {
        val view = queue.removeFirst()
        if (view.id == labelId) continue
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) queue.add(view.getChildAt(i))
        }
        if (view === tab || view is TextView) continue
        val area = view.width * view.height
        if (view is ImageView && area > bestImageArea) {
            bestImageArea = area
            bestImage = view
        } else if (view.javaClass.name.contains("ComponentHost") && area > bestHostArea) {
            bestHostArea = area
            bestHost = view
        }
    }
    if (bestImage != null) return bestImage
    if (bestHost != null) return bestHost

    // Some layouts wrap the avatar in a plain ViewGroup.
    var best: View? = null
    var bestArea = 0
    for (i in 0 until tab.childCount) {
        val child = tab.getChildAt(i)
        if (child.id == labelId || child is TextView) continue
        val area = child.width * child.height
        if (area > bestArea) {
            bestArea = area
            best = child
        }
    }
    return best
}

private fun scheduleLabelRetry(tabs: ViewGroup) {
    if (!retryInstalled.add(tabs)) return

    tabs.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            for (i in 0 until tabs.childCount) {
                ensureNavigationButtonLabel(tabs.getChildAt(i))
            }
            return true
        }
    })
}

/**
 * Copies the layout params of a label that the app already created, so the constraints of the
 * bar place the new label below the icon like the other labels.
 */
private fun createLabelParams(tabs: ViewGroup, tab: ViewGroup): ViewGroup.LayoutParams? {
    val labelId = YouTubeGlassNavigationBar.BUTTON_LABEL
    for (i in 0 until tabs.childCount) {
        val sibling = tabs.getChildAt(i)
        if (sibling === tab || sibling !is ViewGroup) continue

        val label = sibling.findViewById<View>(labelId) ?: continue
        val source = label.layoutParams ?: continue
        val params = copyLayoutParams(tab, source) ?: continue
        params.width = ViewGroup.LayoutParams.WRAP_CONTENT
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        return params
    }
    return null
}

/**
 * The bar can use a repackaged constraint layout, so the class of the layout params is not
 * known by name. Ask the parent to generate its params, and fall back to the copy constructor
 * of the source params when the parent returns the same instance.
 */
private fun copyLayoutParams(parent: ViewGroup, source: ViewGroup.LayoutParams): ViewGroup.LayoutParams? {
    try {
        val method = ViewGroup::class.java.getDeclaredMethod(
            "generateLayoutParams", ViewGroup.LayoutParams::class.java
        )
        method.isAccessible = true
        val generated = method.invoke(parent, source) as? ViewGroup.LayoutParams
        if (generated != null && generated !== source) return generated
    } catch (_: Throwable) {
        // Fall through to the copy constructor.
    }

    return try {
        val constructor: Constructor<*> = source.javaClass.getConstructor(source.javaClass)
        constructor.newInstance(source) as? ViewGroup.LayoutParams
    } catch (_: Throwable) {
        null
    }
}
