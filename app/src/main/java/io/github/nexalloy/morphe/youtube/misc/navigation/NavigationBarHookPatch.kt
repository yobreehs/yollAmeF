package io.github.nexalloy.morphe.youtube.misc.navigation

import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import app.morphe.extension.shared.ResourceType
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.Utils
import app.morphe.extension.youtube.patches.VersionCheckPatch
import app.morphe.extension.youtube.shared.NavigationBar
import io.github.nexalloy.createProxy
import io.github.nexalloy.enumValueOf
import io.github.nexalloy.morphe.youtube.shared.mainActivityOnBackPressedFingerprint
import io.github.nexalloy.patch
import io.github.nexalloy.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

fun onNavigationTabCreated(button: NavigationBar.NavigationButton, tabView: View) {
    hookNavigationButtonCreated.forEach { it(button, tabView) }
}

/**
 * The patcher injects a call to the extension callback into [NavigationBar.navigationTabLoaded],
 * but this module runs the extension without the patcher. After the app has registered the
 * created tab in [NavigationBar], ask it which button the view belongs to and run the same
 * callbacks the patched callback would have run.
 */
private fun notifyNavigationTabCreated(tabView: View) {
    NavigationBar.getNavigationButtonForView(tabView)?.let { button ->
        onNavigationTabCreated(button, tabView)
    }
}

val hookNavigationButtonCreated: MutableList<(NavigationBar.NavigationButton, View) -> Unit> =
    mutableListOf()

val NavigationBarHook = patch(
    description = "Hooks the active navigation or search bar.",
) {

    // Hook the current navigation bar enum value. Note, the 'You' tab does not have an enum value.
    ::initializeButtonsFingerprint.hookMethod(scopedHook(::getNavigationEnumMethod.member) {
        after { NavigationBar.setLastAppNavigationEnum(it.result as Enum<*>) }
    })

    // Hook the creation of navigation tab views. 21.43 merged the drawable tab method into
    // the resource-styled one, so the two hooks below would be installed twice.
    //
    // The resource-styled method is also used for the 'You' (library) tab, which has no
    // navigation enum. NavigationBar.navigationImageResourceTabLoaded() falls back to the
    // library button when no enum was set, so that tab is registered as well. Using
    // navigationTabLoaded() here left the 'You' tab unmapped, which produced the
    // "Unknown tab: null" toast and broke the selected-tab tracking of the glass bar.
    val resourceStyledCreateMember = PivotBarButtonsCreateResourceStyledViewFingerprint.member
    val drawableCreateMember = ::pivotBarButtonsCreateDrawableViewFingerprint.member
    if (drawableCreateMember != resourceStyledCreateMember) {
        ::initializeButtonsFingerprint.hookMethod(scopedHook(drawableCreateMember) {
            after {
                val tabView = it.result as View
                NavigationBar.navigationTabLoaded(tabView)
                notifyNavigationTabCreated(tabView)
            }
        })
    }

//    if (!is_20_28_or_greater) {
//        // TODO
//    }

    ::initializeButtonsFingerprint.hookMethod(
        scopedHook(
            PivotBarButtonsCreateResourceStyledViewFingerprint.member
        ) {
            after {
                val tabView = it.result as View
                NavigationBar.navigationImageResourceTabLoaded(tabView)
                notifyNavigationTabCreated(tabView)
            }
        })

    val selectedTab = ThreadLocal<View>()
    ::pivotBarButtonsViewSetSelectedFingerprint.hookMethod {
        before { selectedTab.remove() }
        after { selectedTab.get()?.let { NavigationBar.navigationTabSelected(it, true) } }
    }

    ::pivotBarButtonsViewSetSelectedFingerprint.hookMethod(scopedHook(::pivotBarButtonsViewSetSelectedSubFingerprint.member) {
        after {
            // `setSelect` dispatch to subviews, we need to wait for the root view.
            val isSelected = it.args[0] as Boolean
            if (isSelected) {
                selectedTab.set(it.thisObject as View)
            }
        }
    })

    // Hook onto back button pressed.  Needed to fix race problem with
    // Litho filtering based on navigation tab before the tab is updated.
    ::mainActivityOnBackPressedFingerprint.hookMethod {
        before { NavigationBar.onBackPressed() }
    }

    // Predictive back gesture (Android 13+), which does not call onBackPressed().
    // Needed so the search-bar closing state is updated on devices using predictive back,
    // otherwise Shorts are no longer hidden on the home feed after returning from a search.
    if (PredictiveGesturesOnBackInvokedFingerprint.memberOrNull != null) {
        PredictiveGesturesOnBackInvokedFingerprint.hookMethod {
            before { NavigationBar.onBackInvoked() }
        }
    }

    // Hook navigation bar touches, so a tap on an already selected tab
    // (which closes an on-screen search) is detected.
    PivotBarDispatchTouchEventFingerprint.hookMethod {
        before { NavigationBar.navigationBarTouched(it.thisObject as View, it.args[0] as MotionEvent) }
    }

    // Hook the search bar.
    DexMethod("Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;)Landroid/view/View;").hookMethod {
        after {
            val layout = Utils.getContext().resources.getResourceName(it.args[0] as Int)
            if (layout.contains("/action_bar_search_results_view_")) {
                NavigationBar.searchBarResultsViewLoaded(it.result as View)
            }
        }
    }

    // Hook the back button visibility.
    ToolbarLayoutFingerprint.hookMethod(scopedHook(DexMethod("Landroid/view/ViewGroup;->findViewById(I)Landroid/view/View;").toMember()) {
        val appCompatToolbarClass =
            classLoader.loadClass(AppCompatToolbarBackButtonFingerprint.dexMethod.className)
        val getNavigationIcon = AppCompatToolbarBackButtonFingerprint.method
        val toolbarContainerId = toolbarContainerId
        after {
            if (it.args[0] != toolbarContainerId) return@after
            val layout = it.result as FrameLayout
            val toolbar = Utils.getChildView<View>(
                layout, false
            ) { it: View -> appCompatToolbarClass.isAssignableFrom(it.javaClass) }
            NavigationBar.setToolbar(toolbar.createProxy { impl ->
                NavigationBar.AppCompatToolbarPatchInterface {
                    getNavigationIcon(impl.get()) as Drawable?
                }
            })
        }
    })

    // Fix YT bug of notification tab missing the filled icon.
    val tabActivityCairo = ::navigationEnumClass.clazz.enumValueOf("TAB_ACTIVITY_CAIRO")
    if (tabActivityCairo != null) {
        ::getNavIconResIdFingerprint.dexMethodList.forEach { dexMethod ->
            // 21.43 adds an abstract interface declaration for this method alongside the
            // concrete implementations. Hooking the abstract one throws and used to fail the
            // whole Navigation bar patch, taking dependent patches down with it.
            val method = runCatching { dexMethod.toMethod() }.getOrNull()
            if (method == null || method.declaringClass.isInterface ||
                java.lang.reflect.Modifier.isAbstract(method.modifiers)
            ) {
                return@forEach
            }
            dexMethod.hookMethod {
                val fillBellCairoBlack = ResourceUtils.getIdentifier(
                    ResourceType.DRAWABLE,
                    if (VersionCheckPatch.IS_20_31_OR_GREATER)
                        "yt_fill_experimental_bell_vd_theme_24"
                    else
                        "morphe_fill_bell_cairo_black_24"
                )
                after {
                    val navEnum = it.args[0] as Enum<*>
                    val selected = it.args[1] as Boolean
                    if (navEnum == tabActivityCairo && selected)
                        it.result = fillBellCairoBlack
                }
            }
        }
    }
}