package io.github.nexalloy.morphe.youtube.misc.newfeatures

import android.app.Activity
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.view.KeyEvent
import app.morphe.extension.shared.settings.autoexport.AutoExportPreference
import app.morphe.extension.shared.settings.preference.AiSListAttributionPreference
import app.morphe.extension.shared.settings.preference.BulletPointPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.DisableDoubleTapActionsPatch
import app.morphe.extension.youtube.patches.ForceFullscreenLandscapePatch
import app.morphe.extension.youtube.patches.RestoreOldYouTubeFontPatch
import app.morphe.extension.youtube.patches.keyboard.KeyboardShortcutsPatch
import app.morphe.extension.youtube.settings.preference.AiSListStatsPreferenceCategory
import app.morphe.extension.youtube.settings.preference.GlassTintPreference
import app.morphe.extension.youtube.settings.preference.LiquidGlassPreference
import app.morphe.extension.youtube.settings.preference.MusicPlaylistsPreference
import app.morphe.extension.youtube.settings.preference.ShortsLikePhotoPreference
import app.morphe.extension.youtube.settings.preference.ShortsSeekbarPositionPreference
import app.morphe.extension.youtube.settings.preference.WatchPageLightSwitchPreference
import app.morphe.extension.youtube.shared.PlayerType
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.hookMethod
import io.github.nexalloy.morphe.shared.misc.settings.preference.InputType
import io.github.nexalloy.morphe.shared.misc.settings.preference.ListPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.nexalloy.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.nexalloy.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.nexalloy.morphe.shared.misc.settings.preference.TextPreference
import io.github.nexalloy.morphe.youtube.insertLiteralOverride
import io.github.nexalloy.morphe.youtube.misc.settings.PreferenceScreen
import io.github.nexalloy.morphe.youtube.shared.mainActivityClass
import io.github.nexalloy.patch

/**
 * "New features" screen. New patches added by FemAlloy register their preferences here,
 * grouped by the part of the app they affect.
 *
 * The old fork-specific settings that used to live on this screen have been moved to their
 * natural sections (General, Feed, Player, Video) so this screen only contains genuinely new
 * functionality.
 */
val NewFeatures = patch(
    name = "<NewFeatures>",
    settings = {
        PreferenceScreen.NEW_PATCHES.addPreferences(
            PreferenceScreenPreference(
                key = "morphe_hide_aislist_screen",
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    PreferenceCategory(
                        key = "morphe_hide_aislist_blocklist_category",
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference(
                                key = "morphe_hide_aislist_blocklist_home",
                                titleKey = "morphe_hide_aislist_hide_home_title"
                            ),
                            SwitchPreference(
                                key = "morphe_hide_aislist_blocklist_search",
                                titleKey = "morphe_hide_aislist_hide_search_title"
                            )

                        )
                    ),
                    PreferenceCategory(
                        key = "morphe_hide_aislist_warnlist_category",
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference(
                                key = "morphe_hide_aislist_warnlist_home",
                                titleKey = "morphe_hide_aislist_hide_home_title"
                            ),
                            SwitchPreference(
                                key = "morphe_hide_aislist_warnlist_search",
                                titleKey = "morphe_hide_aislist_hide_search_title"
                            )
                        )
                    ),
                    PreferenceCategory(
                        key = "morphe_hide_aislist_stats_category",
                        titleKey = "morphe_hide_stats_category_title",
                        sorting = Sorting.UNSORTED,
                        preferences = emptySet(),
                        tag = AiSListStatsPreferenceCategory::class.java
                    ),
                    PreferenceCategory(
                        key = "morphe_aislist_submit_category",
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference("morphe_aislist_submit_flyout_menu", summary = true),
                            TextPreference(
                                key = "morphe_aislist_submit_username",
                                inputType = InputType.TEXT
                            )
                        )
                    ),
                    PreferenceCategory(
                        key = "morphe_hide_aislist_about_category",
                        titleKey = "morphe_hide_about_category_title",
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            NonInteractivePreference(
                                key = "morphe_hide_aislist_about",
                                titleKey = null,
                                summaryKey = "morphe_hide_aislist_about_summary",
                                tag = BulletPointPreference::class.java
                            ),
                            NonInteractivePreference(
                                key = "morphe_hide_aislist_attribution",
                                titleKey = null,
                                tag = AiSListAttributionPreference::class.java,
                                selectable = true
                            )
                        )
                    )
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Captions rework ----
            PreferenceScreenPreference(
                key = "morphe_new_features_captions_screen",
                titleKey = "morphe_new_features_captions_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_captions_enabled", summary = true),
                    SwitchPreference("morphe_use_android_caption_style", summary = true),
                    SwitchPreference("morphe_override_publisher_caption_styles", summary = true),
                    SwitchPreference("morphe_transcript_search", summary = true),
                    SwitchPreference("morphe_transcript_search_flyout", summary = true),
                    SwitchPreference("morphe_captions_in_miniplayer"),
                    SwitchPreference("morphe_hide_captions_on_fullscreen_drag", summary = true),
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Player ----
            PreferenceScreenPreference(
                key = "morphe_new_features_player_screen",
                titleKey = "morphe_new_features_player_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference(
                        "morphe_watch_page_ambient_colors",
                        summary = true,
                        tag = WatchPageLightSwitchPreference::class.java,
                    ),
                    SwitchPreference("morphe_disable_double_tap_seek_pill", summary = true),
                    SwitchPreference("morphe_restore_old_youtube_font", summary = true),
                    SwitchPreference("morphe_keep_playlist_panel_position", summary = true),
                    SwitchPreference("morphe_player_top_buttons_background", summary = true),
                    SwitchPreference("morphe_replay_video_swipe", summary = true),
                    NonInteractivePreference(
                        key = "morphe_replay_video_slow_seconds",
                        tag = SeekBarPreference::class.java,
                        selectable = true,
                    ),
                    SwitchPreference("morphe_disable_tv_autoconnect", summary = true),
                    SwitchPreference("morphe_hide_like_count", summary = true),
                    NonInteractivePreference(
                        key = "morphe_liquid_glass_settings",
                        tag = LiquidGlassPreference::class.java,
                        selectable = true,
                    ),
                    PreferenceScreenPreference(
                        key = "morphe_new_features_glass_screen",
                        titleKey = "morphe_new_features_glass_title",
                        summaryKey = null,
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference("morphe_glass_player_control_buttons", summary = true),
                            SwitchPreference("morphe_glass_player_control_buttons_edge", summary = true),
                            ListPreference(
                                "morphe_glass_player_control_buttons_tint",
                                tag = GlassTintPreference::class.java,
                            ),
                            TextPreference(
                                "morphe_glass_player_control_buttons_tint_custom_color",
                                summaryKey = null,
                                inputType = InputType.TEXT_CAP_CHARACTERS,
                            ),
                            NonInteractivePreference(
                                key = "morphe_glass_player_control_buttons_tint_intensity",
                                tag = SeekBarPreference::class.java,
                                selectable = true,
                            ),
                        )
                    ),
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Feed ----
            PreferenceScreenPreference(
                key = "morphe_new_features_feed_screen",
                titleKey = "morphe_new_features_feed_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_show_full_feed_titles", summary = true),
                    SwitchPreference("morphe_hide_course_cards"),
                    SwitchPreference("morphe_hide_playlist_cards"),
                    SwitchPreference("morphe_hide_podcast_cards"),
                    ListPreference("morphe_feed_card_layout"),
                    ListPreference("morphe_header_logo"),
                    SwitchPreference("morphe_restore_home_feed", summary = true),
                    SwitchPreference("morphe_restore_home_feed_redo", summary = true),
                    SwitchPreference("morphe_hide_music_playlists", summary = true),
                    TextPreference("morphe_music_playlist_words", inputType = InputType.TEXT_MULTI_LINE),
                    NonInteractivePreference(
                        key = "morphe_music_playlists_select",
                        tag = MusicPlaylistsPreference::class.java,
                        selectable = true,
                    ),
                    SwitchPreference("morphe_save_to_playlist_search", summary = true),
                    SwitchPreference("morphe_save_to_watch_later_flyout_button", summary = true),
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Navigation bar ----
            PreferenceScreenPreference(
                key = "morphe_new_features_navigation_screen",
                titleKey = "morphe_new_features_navigation_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_move_you_button_to_toolbar", summary = true),
                    SwitchPreference("morphe_show_downloads_button"),
                    SwitchPreference("morphe_show_history_button"),
                    SwitchPreference("morphe_clear_search_on_open", summary = true),
                    SwitchPreference("morphe_hide_toolbar_settings_button", summary = true),
                    SwitchPreference("morphe_hide_account_picture", summary = true),
                    SwitchPreference("morphe_hide_account_picture_as_library", summary = true),
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Shorts ----
            PreferenceScreenPreference(
                key = "morphe_new_features_shorts_screen",
                titleKey = "morphe_new_features_shorts_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_hide_shorts_header", summary = true),
                    SwitchPreference("morphe_shorts_copy_link_flyout_button", summary = true),
                    SwitchPreference("morphe_shorts_view_count", summary = true),
                    NonInteractivePreference(
                        key = "morphe_shorts_seekbar_position",
                        tag = ShortsSeekbarPositionPreference::class.java,
                        selectable = true,
                    ),
                    NonInteractivePreference(
                        key = "morphe_shorts_like_photo",
                        tag = ShortsLikePhotoPreference::class.java,
                        selectable = true,
                    ),
                )
            ),

            // ---- Morphe v2.7.0 / v2.8.0: Miscellaneous ----
            PreferenceScreenPreference(
                key = "morphe_new_features_misc_screen",
                titleKey = "morphe_new_features_misc_title",
                summaryKey = null,
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_dearrow_anonymize", summary = true),
                    ListPreference("morphe_dearrow_icon"),
                    TextPreference(
                        "morphe_discord_rpc_custom_activity_name",
                        summaryKey = null,
                    ),
                    SwitchPreference("morphe_discord_rpc_animated_artwork", summary = true),
                    SwitchPreference("morphe_microg_remote_auth", summary = true),
                    ListPreference("morphe_microg_stream_spoofing"),
                    ListPreference("morphe_force_animations"),
                    NonInteractivePreference(
                        key = "morphe_auto_export",
                        titleKey = "morphe_auto_export_title",
                        summaryKey = null,
                        tag = AutoExportPreference::class.java,
                        selectable = true,
                    ),
                    PreferenceScreenPreference(
                        key = "morphe_keyboard_shortcuts_screen",
                        titleKey = "morphe_keyboard_shortcuts_screen_title",
                        summaryKey = null,
                        sorting = Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference("morphe_keyboard_shortcuts", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_play_pause"),
                            SwitchPreference("morphe_keyboard_shortcut_hold_speed", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_seek"),
                            ListPreference("morphe_keyboard_shortcut_seek_length"),
                            SwitchPreference("morphe_keyboard_shortcut_speed", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_step", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_start_end"),
                            SwitchPreference("morphe_keyboard_shortcut_percentage", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_volume", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_mute", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_fullscreen"),
                            SwitchPreference("morphe_keyboard_shortcut_miniplayer", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_next_previous", summary = true),
                            SwitchPreference("morphe_keyboard_shortcut_search"),
                            SwitchPreference("morphe_keyboard_shortcut_refresh", summary = true),
                            SwitchPreference("morphe_keyboard_shortcuts_show_list", summary = true),
                            SwitchPreference("morphe_keyboard_shortcuts_hide_controls", summary = true),
                        )
                    ),
                )
            ),
        )

    },
) {

    // Force fullscreen landscape only applies on tablets/large screens (checked inside the
    // extension), so hooking the player type change is harmless on phones.
    PlayerType.getOnChange().addObserver { type ->
        ForceFullscreenLandscapePatch.onPlayerTypeChanged(type)
    }

    // Morphe v2.7: Hardware keyboard shortcuts. The extension checks the setting on every key,
    // so the lightweight hook can stay installed while the setting is off.
    runCatching {
        val activityClass = ::mainActivityClass.clazz
        activityClass.getDeclaredMethod("dispatchKeyEvent", KeyEvent::class.java).hookMethod {
            before {
                val event = it.args.firstOrNull() as? KeyEvent ?: return@before
                if (KeyboardShortcutsPatch.handleKeyEvent(it.thisObject as Activity, event)) {
                    it.result = true
                }
            }
        }
    }.onFailure { XposedBridge.log(it) }

    runCatching {
        MediaSession::class.java.getMethod("setMetadata", MediaMetadata::class.java).hookMethod {
            before {
                val session = it.thisObject as? MediaSession ?: return@before
                val metadata = it.args.firstOrNull() as? MediaMetadata
                KeyboardShortcutsPatch.onSetMetadata(session, metadata)
            }
        }
    }.onFailure { XposedBridge.log(it) }

    // Morphe v2.8: Restore old YouTube font. Feature flag accessors go through FeatureOverride.
    longArrayOf(45819518L, 45820017L, 45830793L, 45837796L, 45837797L, 45857745L).forEach { id ->
        insertLiteralOverride(id) { original -> RestoreOldYouTubeFontPatch.useNewFont(original) }
    }

    // Morphe v2.8: Disable double-tap seek pill feature flag.
    insertLiteralOverride(45768382L) { original ->
        DisableDoubleTapActionsPatch.disableDoubleTapSeekPill(original)
    }
}
