package io.github.nexalloy.morphe.music.misc.settings

import android.app.Activity
import android.os.Bundle
import app.morphe.extension.music.settings.MusicActivityHook
import app.morphe.extension.music.settings.preference.AskMusicAiPreference
import app.morphe.extension.music.settings.preference.AskMusicStudioPreference
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.Utils
import app.morphe.extension.shared.settings.preference.ImportExportPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.shared.settings.preference.about.MorpheAboutPreference
import app.morphe.extension.shared.theme.ThemeColorPreference
import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.R
import io.github.nexalloy.morphe.shared.misc.settings.preference.BasePreferenceScreen
import io.github.nexalloy.morphe.shared.misc.settings.preference.InputType
import io.github.nexalloy.morphe.shared.misc.settings.preference.ListPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.nexalloy.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.TextPreference
import io.github.nexalloy.morphe.shared.settings.preferences
import io.github.nexalloy.morphe.youtube.misc.settings.PreferenceFragmentCompat_addPreferencesFromResource
import io.github.nexalloy.patch

val SettingsHook = patch(
    description = "Adds settings for Morphe to YouTube Music.",
    settings = {
        // Add an "About" preference to the top.
        preferences += NonInteractivePreference(
            key = "morphe_settings_music_screen_0_about",
            summaryKey = null,
            tag = MorpheAboutPreference::class.java,
            selectable = true,
        )

        PreferenceScreen.GENERAL.addPreferences(
            SwitchPreference("morphe_settings_search_history"),
//        SwitchPreference("morphe_show_menu_icons")
        )

        PreferenceScreen.MISC.addPreferences(
            TextPreference(
                key = null,
                titleKey = "morphe_pref_import_export_title",
                summaryKey = "morphe_pref_import_export_summary",
                inputType = InputType.TEXT_MULTI_LINE,
                tag = ImportExportPreference::class.java,
            )
        )

        // Morphe v2.7.0 / v2.8.0 YouTube Music features.
        PreferenceScreen.NEW_FEATURES.addPreferences(
            PreferenceScreenPreference(
                key = "morphe_new_features_music_player_screen",
                titleKey = "morphe_new_features_music_player_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_music_apple_music_player", summary = true),
                    SwitchPreference("morphe_music_save_start_time", summary = true),
                    SwitchPreference("morphe_music_player_view_count", summary = true),
                    SwitchPreference("morphe_music_manual_replacement", summary = true),
                    SwitchPreference("morphe_music_show_sound_studio_player_button", summary = true),
                    SwitchPreference("morphe_music_miniplayer_glass_normal_in_panels", summary = true),
                )
            ),
            PreferenceScreenPreference(
                key = "morphe_new_features_music_library_screen",
                titleKey = "morphe_new_features_music_library_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_music_hide_library_artists", summary = true),
                    SwitchPreference("morphe_music_hide_library_liked_music", summary = true),
                    SwitchPreference("morphe_music_hide_library_episodes_for_later", summary = true),
                    SwitchPreference("morphe_music_hide_floating_play_button", summary = true),
                    SwitchPreference("morphe_music_restore_navigation_bar_samples_tab", summary = true),
                    SwitchPreference("morphe_music_hide_no_connection_bar", summary = true),
                )
            ),
            PreferenceScreenPreference(
                key = "morphe_new_features_music_appearance_screen",
                titleKey = "morphe_new_features_music_appearance_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    NonInteractivePreference(
                        key = "morphe_theme_colors",
                        summaryKey = "morphe_music_theme_colors_summary",
                        tag = ThemeColorPreference::class.java,
                        selectable = true,
                    ),
                    SwitchPreference("morphe_music_custom_miniplayer_color", summary = true),
                    TextPreference(
                        "morphe_music_custom_miniplayer_color_value",
                        inputType = InputType.TEXT_CAP_CHARACTERS,
                    ),
                    SwitchPreference("morphe_music_sharp_album_art_corners", summary = true),
                    SwitchPreference("morphe_music_fullscreen_exclude_apple_artwork", summary = true),
                )
            ),
            PreferenceScreenPreference(
                key = "morphe_new_features_music_lyrics_screen",
                titleKey = "morphe_new_features_music_lyrics_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_music_lyrics_auto_fetch_downloads", summary = true),
                    SwitchPreference("morphe_music_lyrics_player_live_hide_artist", summary = true),
                    SwitchPreference("morphe_music_lyrics_save_ttml", summary = true),
                    SwitchPreference("morphe_music_lyrics_save_lrc", summary = true),
                    SwitchPreference("morphe_music_lyrics_save_all_formats", summary = true),
                )
            ),
            PreferenceScreenPreference(
                key = "morphe_new_features_music_ask_music_screen",
                titleKey = "morphe_new_features_music_ask_music_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_music_ask_music_enabled", summary = true),
                    NonInteractivePreference(
                        key = "morphe_music_ask_music_open_studio",
                        tag = AskMusicStudioPreference::class.java,
                        selectable = true,
                    ),
                    NonInteractivePreference(
                        key = "morphe_music_ask_music_ai_endpoint",
                        tag = AskMusicAiPreference::class.java,
                        selectable = true,
                    ),
                    NonInteractivePreference(
                        key = "morphe_music_ask_music_track_count",
                        tag = SeekBarPreference::class.java,
                        selectable = true,
                    ),
                    TextPreference("morphe_music_ask_music_youtube_token"),
                    ListPreference("morphe_music_ask_music_youtube_privacy"),
                )
            ),
            PreferenceScreenPreference(
                key = "morphe_new_features_music_misc_screen",
                titleKey = "morphe_new_features_music_misc_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    TextPreference(
                        "morphe_discord_rpc_custom_activity_name",
                        summaryKey = null,
                    ),
                    SwitchPreference("morphe_discord_rpc_animated_artwork", summary = true),
                )
            ),
        )
    },
) {
    val addPreferencesFromResource = ::PreferenceFragmentCompat_addPreferencesFromResource.method

    ::PreferenceFragmentCompat_setPreferencesFromResource.hookMethod {
        before {
            val context = Utils.getContext()
            val preferencesName = context.resources.getResourceName(it.args[0] as Int)
            Logger.printDebug { "setPreferencesFromResource $preferencesName" }
            if (!preferencesName.endsWith("settings_headers")) return@before
            addPreferencesFromResource(it.thisObject, R.xml.yt_morphe_settings_music)
            addPreferencesFromResource(it.thisObject, it.args[0])
            it.result = Unit
        }
    }

    val superOnCreateMethod =
        Activity::class.java.getDeclaredMethod("onCreate", Bundle::class.java)

    val superOnCreate = xposed.getInvoker(superOnCreateMethod)

    ::googleApiActivityFingerprint.hookMethod {
        before { param ->
            val activity = param.thisObject as Activity
            activity.setTheme(ResourceUtils.getStyleIdentifier("@style/Theme.YouTubeMusic"))
            MusicActivityHook.initialize(activity)
            activity.theme.applyStyle(R.style.ListDividerNull, true)
            superOnCreate.invokeSpecial(param.thisObject, *param.args)
            param.result = Unit
        }
    }

    // Remove other methods as they will break as the onCreate method is modified above.
    ::googleApiActivityNOTonCreate.dexMethodList.forEach {
        if (it.returnTypeName == "void") it.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }

    PreferenceScreen.close()
}

object PreferenceScreen : BasePreferenceScreen() {
    val ADS = Screen(
        "morphe_settings_music_screen_1_ads", summaryKey = null
    )
    val GENERAL = Screen(
        "morphe_settings_music_screen_2_general", summaryKey = null
    )
    val PLAYER = Screen(
        "morphe_settings_music_screen_3_player", summaryKey = null
    )
    val MISC = Screen(
        "morphe_settings_music_screen_4_misc", summaryKey = null
    )
    val NEW_FEATURES = Screen(
        key = "morphe_settings_music_screen_5_new_features",
        titleKey = "morphe_settings_screen_13_new_patches_title",
        summaryKey = null,
    )

    override fun commit(screen: PreferenceScreenPreference) {
        preferences += screen
    }
}
