@file:Suppress("DEPRECATION", "DiscouragedApi")

package io.github.nexalloy.morphe.shared.misc.settings.preference

import android.content.Context
import android.preference.Preference
import android.preference.PreferenceManager
import app.morphe.extension.shared.settings.BooleanSetting
import app.morphe.extension.shared.settings.Setting
import app.morphe.extension.shared.settings.preference.BooleanSettingPreference

@Suppress("MemberVisibilityCanBePrivate")
class SwitchPreference(
    key: String? = null,
    titleKey: String = "${key}_title",
    summary: Boolean = false,
    tag: Class<out Preference> = BooleanSettingPreference::class.java,
    icon: String? = null,
    iconBold: String? = null,
    layout: String? = null,
) : BasePreference(key, titleKey, if (summary) "${key}_summary" else null, icon, iconBold, layout, tag) {

    /**
     * A plain switch only writes SharedPreferences. The extension [BooleanSetting] keeps its
     * value in memory, so the switch would not change the setting until the app was restarted.
     * Use the extension preference when the key has a BooleanSetting, and keep the plain switch
     * for fork-only keys that have no matching extension setting.
     */
    override fun build(ctx: Context, prefMgr: PreferenceManager): Preference {
        if (tag != BooleanSettingPreference::class.java) {
            return super.build(ctx, prefMgr)
        }

        val preference = if (key != null && Setting.getSettingFromPath(key) is BooleanSetting) {
            BooleanSettingPreference(ctx)
        } else {
            android.preference.SwitchPreference(ctx)
        }
        return preference.apply { applyBaseAttrs(this) }
    }
}