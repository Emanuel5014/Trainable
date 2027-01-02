package com.emanuel5014.trainable.util.backup

import com.emanuel5014.trainable.data.model.WorkoutGlow
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.domain.exercise.ExerciseTypeMemory
import com.emanuel5014.trainable.domain.rpe.RpePreference
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.util.TimerAdjustment

/**
 * The settings in Trainable's existing Android backups. Import merges only the keys in the archive;
 * device secrets (wrapped vault keys, AI keys and Nextcloud credentials) never enter this format.
 * The Android caller supplies its original org.json implementation, including its coercion rules.
 */
object BackupSettingsCodec {
    fun membership(expiry: Long): String = """{"gym_membership_expiry_date":$expiry}"""

    fun membershipExpiry(json: String): Long? =
        """"gym_membership_expiry_date"\s*:\s*(\d+)""".toRegex()
            .find(json)?.groupValues?.get(1)?.toLongOrNull()

    fun appPreferences(prefs: Preferences, json: BackupJsonObject = KotlinxBackupJsonObject()): String {
        json.put("weight_unit", prefs[UserPreferencesRepository.WEIGHT_UNIT] ?: "kg")
        // Only when chosen: backups of everyone still on km keep the legacy byte layout
        prefs[UserPreferencesRepository.DISTANCE_UNIT]?.let { json.put("distance_unit", it) }
        prefs[UserPreferencesRepository.USER_LANGUAGE]?.let { json.put("user_language", it) }
        json.put("swipe_actions_enabled", prefs[UserPreferencesRepository.SWIPE_ACTIONS_ENABLED] ?: true)
        // Only when set: older backups and the legacy byte layout stay unchanged
        prefs[UserPreferencesRepository.ROUTINES_WEEK_COLLAPSED]?.let { json.put("routines_week_collapsed", it) }
        json.put("dynamic_color", prefs[UserPreferencesRepository.DYNAMIC_COLOR] ?: true)
        prefs[UserPreferencesRepository.DYNAMIC_COLOR_SEED]?.let { json.put("dynamic_color_seed", it) }
        json.put("theme_palette", prefs[UserPreferencesRepository.THEME_PALETTE] ?: 0)
        json.put("theme_style", prefs[UserPreferencesRepository.THEME_STYLE] ?: 0)
        // Themes section: only when set, so the backups of everyone who never opened it keep the legacy layout
        prefs[UserPreferencesRepository.THEME_SOURCE]?.let { json.put("theme_source", it) }
        prefs[UserPreferencesRepository.THEME_PHOTO_SEED]?.let { json.put("theme_photo_seed", it) }
        prefs[UserPreferencesRepository.THEME_PHOTO_COLORS]?.let { json.put("theme_photo_colors", it) }
        prefs[UserPreferencesRepository.THEME_CUSTOM_SEED]?.let { json.put("theme_custom_seed", it) }
        prefs[UserPreferencesRepository.THEME_SECONDARY_HUE]?.let { json.put("theme_secondary_hue", it) }
        prefs[UserPreferencesRepository.THEME_TERTIARY_HUE]?.let { json.put("theme_tertiary_hue", it) }
        prefs[UserPreferencesRepository.THEME_NEUTRAL_TINT]?.let { json.put("theme_neutral_tint", it) }
        prefs[UserPreferencesRepository.THEME_CONTRAST]?.let { json.put("theme_contrast", it) }
        prefs[UserPreferencesRepository.THEME_PURE_BLACK]?.let { json.put("theme_pure_black", it) }
        prefs[UserPreferencesRepository.THEME_SAVED]?.let { json.put("theme_saved", it) }
        // Always: a backup without it is from before the two styles
        json.put("app_style", prefs[UserPreferencesRepository.APP_STYLE] ?: AppStyle.Default.id)
        prefs[UserPreferencesRepository.RITMO_PALETTE]?.let { json.put("ritmo_palette", it) }
        prefs[UserPreferencesRepository.RITMO_CUSTOM]?.let { json.put("ritmo_custom", it) }
        prefs[UserPreferencesRepository.RITMO_SAVED]?.let { json.put("ritmo_saved", it) }
        json.put("haptic_enabled", prefs[UserPreferencesRepository.HAPTIC_ENABLED] ?: true)
        json.put("weekly_goal", prefs[UserPreferencesRepository.WEEKLY_GOAL] ?: 3)
        json.put("floating_nav_bar", prefs[UserPreferencesRepository.FLOATING_NAV_BAR] ?: true)
        prefs[UserPreferencesRepository.NAV_BAR_STYLE]?.let { json.put("nav_bar_style", it) }
        prefs[UserPreferencesRepository.LIQUID_GLASS_ENABLED]?.let { json.put("liquid_glass_enabled", it) }
        prefs[UserPreferencesRepository.GLASS_INTENSITY]?.let { json.put("glass_intensity", it.toDouble()) }
        prefs[UserPreferencesRepository.GLASS_BLUR]?.let { json.put("glass_blur", it.toDouble()) }
        prefs[UserPreferencesRepository.GLASS_STRETCH]?.let { json.put("glass_stretch", it) }
        prefs[UserPreferencesRepository.GLASS_JIGGLE]?.let { json.put("glass_jiggle", it) }
        prefs[UserPreferencesRepository.FROSTED_WINDOWS]?.let { json.put("frosted_windows", it) }
        prefs[UserPreferencesRepository.WORKOUT_GLOW]?.let { json.put("workout_glow", it) }
        prefs[UserPreferencesRepository.MUSIC_CONTROLS]?.let { json.put("music_controls", it) }
        prefs[UserPreferencesRepository.SPOTIFY_CLIENT_ID]?.let { json.put("spotify_client_id", it) }
        prefs[UserPreferencesRepository.WORKOUT_GLOW_INTENSITY]?.let { json.put("workout_glow_intensity", it.toDouble()) }
        GlassPart.entries.forEach { part ->
            val key = UserPreferencesRepository.glassPartKey(part)
            prefs[key]?.let { json.put(key.name, it) }
        }
        json.put("theme_mode", prefs[UserPreferencesRepository.THEME_MODE] ?: OriginalLook.MODE)
        json.put("timer_notifications_enabled", prefs[UserPreferencesRepository.TIMER_NOTIFICATIONS_ENABLED] ?: true)
        json.put("warmup_timer_enabled", prefs[UserPreferencesRepository.WARMUP_TIMER_ENABLED] ?: true)
        json.put("gym_membership_expiry_notifications_enabled", prefs[UserPreferencesRepository.GYM_MEMBERSHIP_EXPIRY_NOTIFICATIONS_ENABLED] ?: true)
        json.put("gym_membership_expiry_notification_days_before", prefs[UserPreferencesRepository.GYM_MEMBERSHIP_EXPIRY_NOTIFICATION_DAYS_BEFORE] ?: 14)

        json.put("physical_check_encryption_enabled", prefs[UserPreferencesRepository.PHYSICAL_CHECK_ENCRYPTION_ENABLED] ?: false)
        prefs[UserPreferencesRepository.PHYSICAL_CHECK_ENCRYPTION_SALT]?.let { json.put("physical_check_encryption_salt", it) }
        prefs[UserPreferencesRepository.PHYSICAL_CHECK_VALIDATION_BLOCK]?.let { json.put("physical_check_validation_block", it) }
        prefs[UserPreferencesRepository.PHYSICAL_CHECK_VALIDATION_IV]?.let { json.put("physical_check_validation_iv", it) }

        json.put("editable_preset_exercises", prefs[UserPreferencesRepository.EDITABLE_PRESET_EXERCISES] ?: false)
        json.put("workout_timer_enabled", prefs[UserPreferencesRepository.WORKOUT_TIMER_ENABLED] ?: true)
        json.put("inline_exercise_modifications_enabled", prefs[UserPreferencesRepository.INLINE_EXERCISE_MODIFICATIONS_ENABLED] ?: true)
        json.put("timer_finished_lockscreen_vibration_duration", prefs[UserPreferencesRepository.TIMER_FINISHED_LOCKSCREEN_VIBRATION_DURATION] ?: 30)
        json.put("auto_stop_cardio_at_target", prefs[UserPreferencesRepository.AUTO_STOP_CARDIO_AT_TARGET] ?: true)
        json.put("auto_stop_time_weight_at_target", prefs[UserPreferencesRepository.AUTO_STOP_TIME_WEIGHT_AT_TARGET] ?: true)
        json.put("auto_advance_timed_sets", prefs[UserPreferencesRepository.AUTO_ADVANCE_TIMED_SETS] ?: false)
        json.put("keep_screen_on_cardio_timer", prefs[UserPreferencesRepository.KEEP_SCREEN_ON_CARDIO_TIMER] ?: true)
        json.put("keep_screen_on_set_timer", prefs[UserPreferencesRepository.KEEP_SCREEN_ON_SET_TIMER] ?: true)
        prefs[UserPreferencesRepository.LOAD_ROUNDING_KG]?.let { json.put("load_rounding_kg", it.toDouble()) }
        prefs[UserPreferencesRepository.LOAD_ROUNDING_LB]?.let { json.put("load_rounding_lb", it.toDouble()) }
        json.put("rpe_enabled", prefs[UserPreferencesRepository.RPE_ENABLED] ?: false)
        json.put("rpe_scale", prefs[UserPreferencesRepository.RPE_SCALE] ?: RpeScale.BASIC.id)
        json.put("advanced_programming_enabled", prefs[UserPreferencesRepository.ADVANCED_PROGRAMMING_ENABLED] ?: false)
        json.put("exercise_media_enabled", prefs[UserPreferencesRepository.EXERCISE_MEDIA_ENABLED] ?: false)
        json.put("exercise_media_large", prefs[UserPreferencesRepository.EXERCISE_MEDIA_LARGE] ?: true)
        json.put("exercise_setup_visible", prefs[UserPreferencesRepository.EXERCISE_SETUP_VISIBLE] ?: true)
        json.put("progression_suggestion_enabled", prefs[UserPreferencesRepository.PROGRESSION_SUGGESTION_ENABLED] ?: false)
        json.put("timer_add_seconds", TimerAdjustment.sanitizeAdd(prefs[UserPreferencesRepository.TIMER_ADD_SECONDS]))
        json.put("timer_subtract_seconds", TimerAdjustment.sanitizeSubtract(prefs[UserPreferencesRepository.TIMER_SUBTRACT_SECONDS]))
        json.put("timer_add_enabled", prefs[UserPreferencesRepository.TIMER_ADD_ENABLED] ?: true)
        json.put("timer_subtract_enabled", prefs[UserPreferencesRepository.TIMER_SUBTRACT_ENABLED] ?: true)
        json.put("rest_timer_enabled", prefs[UserPreferencesRepository.REST_TIMER_ENABLED] ?: true)
        prefs[UserPreferencesRepository.LAST_WARMUP_SECONDS]?.let { json.put("last_warmup_seconds", it) }
        prefs[UserPreferencesRepository.LAST_ADDED_EXERCISE_REST_SECONDS]?.let { json.put("last_added_exercise_rest_seconds", it) }
        prefs[UserPreferencesRepository.EXERCISE_TYPES]?.let { json.put("exercise_types", it) }
        json.put("timer_show_time_buttons", prefs[UserPreferencesRepository.TIMER_SHOW_TIME_BUTTONS] ?: true)
        json.put("timer_show_skip_button", prefs[UserPreferencesRepository.TIMER_SHOW_SKIP_BUTTON] ?: true)
        prefs[UserPreferencesRepository.TIMER_SHOW_NEXT_SET_BUTTON]?.let { json.put("timer_show_next_set_button", it) }
        prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD]?.let { json.put("workout_live_card", it) }
        prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD_SET_DONE]?.let { json.put("workout_live_card_set_done", it) }
        prefs[UserPreferencesRepository.WORKOUT_KEEP_AWAKE]?.let { json.put("workout_keep_awake", it) }
        prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD_ALERT]?.let { json.put("workout_live_card_alert", it) }
        prefs[UserPreferencesRepository.DASHBOARD_WORKOUT_MODE]?.let { json.put("dashboard_workout_mode", it) }
        prefs[UserPreferencesRepository.SCREEN_BACKGROUND_STYLE]?.let { json.put("screen_background_style", it) }
        prefs[UserPreferencesRepository.SCREEN_BACKGROUND_INTENSITY]?.let { json.put("screen_background_intensity", it.toDouble()) }
        prefs[UserPreferencesRepository.SCREEN_BACKGROUND_BLUR]?.let { json.put("screen_background_blur", it.toDouble()) }
        prefs[UserPreferencesRepository.HOME_WIDGETS]?.let { json.put("home_widgets", it) }
        prefs[UserPreferencesRepository.PROFILE_AVATAR_STYLE]?.let { json.put("profile_avatar_style", it) }
        prefs[UserPreferencesRepository.MEMBERSHIP_CARD_DECORATION]?.let { json.put("membership_card_decoration", it) }
        json.put("starting_weight_enabled", prefs[UserPreferencesRepository.STARTING_WEIGHT_ENABLED] ?: false)
        json.put("reps_from_last_workout", prefs[UserPreferencesRepository.REPS_FROM_LAST_WORKOUT] ?: true)
        json.put("compare_reps", prefs[UserPreferencesRepository.COMPARE_REPS] ?: false)
        prefs[UserPreferencesRepository.DELOAD_WEIGHT_PERCENT]?.let { json.put("deload_weight_percent", it) }
        json.put("deload_counts_for_goal", prefs[UserPreferencesRepository.DELOAD_COUNTS_FOR_GOAL] ?: true)
        prefs[UserPreferencesRepository.WEEK_START_DAY]?.let { json.put("week_start_day", it) }
        json.put("set_performance_enabled", prefs[UserPreferencesRepository.SET_PERFORMANCE_ENABLED] ?: false)
        json.put("plate_calculator_enabled", prefs[UserPreferencesRepository.PLATE_CALCULATOR_ENABLED] ?: false)
        prefs[UserPreferencesRepository.PLATE_CALCULATOR_PLATES_KG]?.let { json.put("plate_calculator_plates_kg", it) }
        prefs[UserPreferencesRepository.PLATE_CALCULATOR_PLATES_LB]?.let { json.put("plate_calculator_plates_lb", it) }
        json.put("journal_enabled", prefs[UserPreferencesRepository.JOURNAL_ENABLED] ?: false)
        json.put("journal_prompt_at_finish", prefs[UserPreferencesRepository.JOURNAL_PROMPT_AT_FINISH] ?: true)
        json.put("journal_rating_enabled", prefs[UserPreferencesRepository.JOURNAL_RATING_ENABLED] ?: true)

        json.put("ai_scan_enabled", prefs[UserPreferencesRepository.AI_SCAN_ENABLED] ?: false)
        json.put("ai_model_variant", prefs[UserPreferencesRepository.AI_MODEL_VARIANT] ?: "e2b")
        json.put("ai_resource_analytics_enabled", prefs[UserPreferencesRepository.AI_RESOURCE_ANALYTICS_ENABLED] ?: false)

        return json.encode()
    }

    /** Called inside a single DataStore edit, so a malformed value rolls back the entire edit. */
    fun restoreAppPreferences(jsonObject: BackupJsonObject, prefs: MutablePreferences) {
        if (jsonObject.has("weight_unit"))
            prefs[UserPreferencesRepository.WEIGHT_UNIT] = jsonObject.getString("weight_unit")
        if (jsonObject.has("distance_unit"))
            prefs[UserPreferencesRepository.DISTANCE_UNIT] = jsonObject.getString("distance_unit")
        else
            // A backup from before miles, or of someone who never chose: km
            prefs.remove(UserPreferencesRepository.DISTANCE_UNIT)
        if (jsonObject.has("user_language") && !jsonObject.isNull("user_language"))
            prefs[UserPreferencesRepository.USER_LANGUAGE] = jsonObject.getString("user_language")
        if (jsonObject.has("swipe_actions_enabled"))
            prefs[UserPreferencesRepository.SWIPE_ACTIONS_ENABLED] = jsonObject.getBoolean("swipe_actions_enabled")
        if (jsonObject.has("routines_week_collapsed"))
            prefs[UserPreferencesRepository.ROUTINES_WEEK_COLLAPSED] = jsonObject.getBoolean("routines_week_collapsed")
        if (jsonObject.has("dynamic_color"))
            prefs[UserPreferencesRepository.DYNAMIC_COLOR] = jsonObject.getBoolean("dynamic_color")
        if (jsonObject.has("dynamic_color_seed") && !jsonObject.isNull("dynamic_color_seed"))
            prefs[UserPreferencesRepository.DYNAMIC_COLOR_SEED] = jsonObject.getInt("dynamic_color_seed")
        if (jsonObject.has("theme_palette"))
            prefs[UserPreferencesRepository.THEME_PALETTE] = jsonObject.getInt("theme_palette")
        if (jsonObject.has("theme_style"))
            prefs[UserPreferencesRepository.THEME_STYLE] = jsonObject.getInt("theme_style")
        // A backup from before the Themes section has no source: its old keys are the theme again
        if (jsonObject.has("dynamic_color") || jsonObject.has("theme_palette") || jsonObject.has("theme_source"))
            restoreThemeSection(jsonObject, prefs)
        // A backup from before the two styles is of an app in Material's colours: they come back as they were
        if (jsonObject.has("app_style")) prefs[UserPreferencesRepository.APP_STYLE] = jsonObject.getInt("app_style")
        else if (jsonObject.has("dynamic_color")) prefs[UserPreferencesRepository.APP_STYLE] = AppStyle.Material.id
        if (jsonObject.has("ritmo_palette")) prefs[UserPreferencesRepository.RITMO_PALETTE] = jsonObject.getInt("ritmo_palette")
        if (jsonObject.has("ritmo_custom")) prefs[UserPreferencesRepository.RITMO_CUSTOM] = jsonObject.getString("ritmo_custom")
        if (jsonObject.has("ritmo_saved")) prefs[UserPreferencesRepository.RITMO_SAVED] = jsonObject.getString("ritmo_saved")
        if (jsonObject.has("haptic_enabled"))
            prefs[UserPreferencesRepository.HAPTIC_ENABLED] = jsonObject.getBoolean("haptic_enabled")
        if (jsonObject.has("weekly_goal"))
            prefs[UserPreferencesRepository.WEEKLY_GOAL] = jsonObject.getInt("weekly_goal")
        if (jsonObject.has("floating_nav_bar"))
            prefs[UserPreferencesRepository.FLOATING_NAV_BAR] = jsonObject.getBoolean("floating_nav_bar")
        if (jsonObject.has("nav_bar_style"))
            prefs[UserPreferencesRepository.NAV_BAR_STYLE] = jsonObject.getInt("nav_bar_style")
        else if (jsonObject.has("floating_nav_bar"))
            // Backup from before the third style: let the restored switch decide
            prefs.remove(UserPreferencesRepository.NAV_BAR_STYLE)
        if (jsonObject.has("liquid_glass_enabled"))
            prefs[UserPreferencesRepository.LIQUID_GLASS_ENABLED] = jsonObject.getBoolean("liquid_glass_enabled")
        GlassPart.entries.forEach { part ->
            val key = UserPreferencesRepository.glassPartKey(part)
            if (jsonObject.has(key.name)) prefs[key] = jsonObject.getBoolean(key.name)
        }
        if (jsonObject.has("glass_intensity"))
            prefs[UserPreferencesRepository.GLASS_INTENSITY] =
                jsonObject.getDouble("glass_intensity").toFloat().coerceIn(0f, 1f)
        if (jsonObject.has("glass_stretch"))
            prefs[UserPreferencesRepository.GLASS_STRETCH] = jsonObject.getBoolean("glass_stretch")
        if (jsonObject.has("glass_jiggle"))
            prefs[UserPreferencesRepository.GLASS_JIGGLE] = jsonObject.getBoolean("glass_jiggle")
        if (jsonObject.has("frosted_windows"))
            prefs[UserPreferencesRepository.FROSTED_WINDOWS] = jsonObject.getBoolean("frosted_windows")
        if (jsonObject.has("music_controls"))
            prefs[UserPreferencesRepository.MUSIC_CONTROLS] = jsonObject.getBoolean("music_controls")
        if (jsonObject.has("spotify_client_id"))
            prefs[UserPreferencesRepository.SPOTIFY_CLIENT_ID] = jsonObject.getString("spotify_client_id")
        if (jsonObject.has("workout_glow"))
            prefs[UserPreferencesRepository.WORKOUT_GLOW] = jsonObject.getBoolean("workout_glow")
        if (jsonObject.has("workout_glow_intensity"))
            prefs[UserPreferencesRepository.WORKOUT_GLOW_INTENSITY] = WorkoutGlow.intensity(jsonObject.getDouble("workout_glow_intensity").toFloat())
        if (jsonObject.has("glass_blur"))
            prefs[UserPreferencesRepository.GLASS_BLUR] =
                jsonObject.getDouble("glass_blur").toFloat().coerceIn(0f, 1f)
        if (jsonObject.has("theme_mode"))
            prefs[UserPreferencesRepository.THEME_MODE] = jsonObject.getInt("theme_mode")
        if (jsonObject.has("timer_notifications_enabled"))
            prefs[UserPreferencesRepository.TIMER_NOTIFICATIONS_ENABLED] = jsonObject.getBoolean("timer_notifications_enabled")
        if (jsonObject.has("warmup_timer_enabled"))
            prefs[UserPreferencesRepository.WARMUP_TIMER_ENABLED] = jsonObject.getBoolean("warmup_timer_enabled")
        if (jsonObject.has("gym_membership_expiry_notifications_enabled"))
            prefs[UserPreferencesRepository.GYM_MEMBERSHIP_EXPIRY_NOTIFICATIONS_ENABLED] = jsonObject.getBoolean("gym_membership_expiry_notifications_enabled")
        if (jsonObject.has("gym_membership_expiry_notification_days_before"))
            prefs[UserPreferencesRepository.GYM_MEMBERSHIP_EXPIRY_NOTIFICATION_DAYS_BEFORE] = jsonObject.getInt("gym_membership_expiry_notification_days_before")
        if (jsonObject.has("physical_check_encryption_enabled"))
            prefs[UserPreferencesRepository.PHYSICAL_CHECK_ENCRYPTION_ENABLED] = jsonObject.getBoolean("physical_check_encryption_enabled")
        if (jsonObject.has("physical_check_encryption_salt") && !jsonObject.isNull("physical_check_encryption_salt"))
            prefs[UserPreferencesRepository.PHYSICAL_CHECK_ENCRYPTION_SALT] = jsonObject.getString("physical_check_encryption_salt")
        if (jsonObject.has("physical_check_validation_block") && !jsonObject.isNull("physical_check_validation_block"))
            prefs[UserPreferencesRepository.PHYSICAL_CHECK_VALIDATION_BLOCK] = jsonObject.getString("physical_check_validation_block")
        if (jsonObject.has("physical_check_validation_iv") && !jsonObject.isNull("physical_check_validation_iv"))
            prefs[UserPreferencesRepository.PHYSICAL_CHECK_VALIDATION_IV] = jsonObject.getString("physical_check_validation_iv")
        if (jsonObject.has("editable_preset_exercises"))
            prefs[UserPreferencesRepository.EDITABLE_PRESET_EXERCISES] = jsonObject.getBoolean("editable_preset_exercises")
        if (jsonObject.has("auto_stop_cardio_at_target"))
            prefs[UserPreferencesRepository.AUTO_STOP_CARDIO_AT_TARGET] = jsonObject.getBoolean("auto_stop_cardio_at_target")
        if (jsonObject.has("auto_stop_time_weight_at_target"))
            prefs[UserPreferencesRepository.AUTO_STOP_TIME_WEIGHT_AT_TARGET] = jsonObject.getBoolean("auto_stop_time_weight_at_target")
        if (jsonObject.has("auto_advance_timed_sets"))
            prefs[UserPreferencesRepository.AUTO_ADVANCE_TIMED_SETS] = jsonObject.getBoolean("auto_advance_timed_sets")
        if (jsonObject.has("keep_screen_on_cardio_timer"))
            prefs[UserPreferencesRepository.KEEP_SCREEN_ON_CARDIO_TIMER] = jsonObject.getBoolean("keep_screen_on_cardio_timer")
        if (jsonObject.has("keep_screen_on_set_timer"))
            prefs[UserPreferencesRepository.KEEP_SCREEN_ON_SET_TIMER] = jsonObject.getBoolean("keep_screen_on_set_timer")
        if (jsonObject.has("load_rounding_kg"))
            prefs[UserPreferencesRepository.LOAD_ROUNDING_KG] = jsonObject.getDouble("load_rounding_kg").toFloat()
        if (jsonObject.has("load_rounding_lb"))
            prefs[UserPreferencesRepository.LOAD_ROUNDING_LB] = jsonObject.getDouble("load_rounding_lb").toFloat()
        if (jsonObject.has("rpe_enabled")) {
            prefs[UserPreferencesRepository.RPE_ENABLED] = jsonObject.getBoolean("rpe_enabled")
            if (jsonObject.has("rpe_scale"))
                prefs[UserPreferencesRepository.RPE_SCALE] = jsonObject.getInt("rpe_scale")
        } else {
            // A backup from before RPE had a switch of its own
            val rpe = RpePreference.fromLegacy(
                advancedProgramming = jsonObject.optBoolean("advanced_programming_enabled", false),
                legacyInputMode = if (jsonObject.has("rpe_input_mode")) jsonObject.getInt("rpe_input_mode") else null
            )
            prefs[UserPreferencesRepository.RPE_ENABLED] = rpe.enabled
            prefs[UserPreferencesRepository.RPE_SCALE] = rpe.scale.id
        }
        if (jsonObject.has("advanced_programming_enabled"))
            prefs[UserPreferencesRepository.ADVANCED_PROGRAMMING_ENABLED] = jsonObject.getBoolean("advanced_programming_enabled")
        if (jsonObject.has("exercise_media_enabled"))
            prefs[UserPreferencesRepository.EXERCISE_MEDIA_ENABLED] = jsonObject.getBoolean("exercise_media_enabled")
        if (jsonObject.has("exercise_media_large"))
            prefs[UserPreferencesRepository.EXERCISE_MEDIA_LARGE] = jsonObject.getBoolean("exercise_media_large")
        if (jsonObject.has("exercise_setup_visible"))
            prefs[UserPreferencesRepository.EXERCISE_SETUP_VISIBLE] = jsonObject.getBoolean("exercise_setup_visible")
        if (jsonObject.has("progression_suggestion_enabled"))
            prefs[UserPreferencesRepository.PROGRESSION_SUGGESTION_ENABLED] = jsonObject.getBoolean("progression_suggestion_enabled")
        if (jsonObject.has("timer_add_seconds"))
            prefs[UserPreferencesRepository.TIMER_ADD_SECONDS] = TimerAdjustment.sanitizeAdd(jsonObject.getInt("timer_add_seconds"))
        if (jsonObject.has("timer_subtract_seconds"))
            prefs[UserPreferencesRepository.TIMER_SUBTRACT_SECONDS] = TimerAdjustment.sanitizeSubtract(jsonObject.getInt("timer_subtract_seconds"))
        if (jsonObject.has("timer_add_enabled"))
            prefs[UserPreferencesRepository.TIMER_ADD_ENABLED] = jsonObject.getBoolean("timer_add_enabled")
        if (jsonObject.has("timer_subtract_enabled"))
            prefs[UserPreferencesRepository.TIMER_SUBTRACT_ENABLED] = jsonObject.getBoolean("timer_subtract_enabled")
        if (jsonObject.has("rest_timer_enabled"))
            prefs[UserPreferencesRepository.REST_TIMER_ENABLED] = jsonObject.getBoolean("rest_timer_enabled")
        if (jsonObject.has("last_warmup_seconds"))
            prefs[UserPreferencesRepository.LAST_WARMUP_SECONDS] = jsonObject.getInt("last_warmup_seconds")
        if (jsonObject.has("last_added_exercise_rest_seconds"))
            prefs[UserPreferencesRepository.LAST_ADDED_EXERCISE_REST_SECONDS] = jsonObject.getInt("last_added_exercise_rest_seconds")
        if (jsonObject.has("exercise_types")) {
            // Read and written back, so a damaged value comes in as what could be read of it
            val types = ExerciseTypeMemory.decode(jsonObject.optString("exercise_types"))
            prefs[UserPreferencesRepository.EXERCISE_TYPES] = ExerciseTypeMemory.encode(types)
        }
        if (jsonObject.has("timer_show_time_buttons"))
            prefs[UserPreferencesRepository.TIMER_SHOW_TIME_BUTTONS] = jsonObject.getBoolean("timer_show_time_buttons")
        if (jsonObject.has("timer_show_skip_button"))
            prefs[UserPreferencesRepository.TIMER_SHOW_SKIP_BUTTON] = jsonObject.getBoolean("timer_show_skip_button")
        if (jsonObject.has("timer_show_next_set_button"))
            prefs[UserPreferencesRepository.TIMER_SHOW_NEXT_SET_BUTTON] = jsonObject.getBoolean("timer_show_next_set_button")
        if (jsonObject.has("workout_live_card"))
            prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD] = jsonObject.getBoolean("workout_live_card")
        if (jsonObject.has("workout_live_card_set_done"))
            prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD_SET_DONE] = jsonObject.getBoolean("workout_live_card_set_done")
        if (jsonObject.has("workout_keep_awake"))
            prefs[UserPreferencesRepository.WORKOUT_KEEP_AWAKE] = jsonObject.getBoolean("workout_keep_awake")
        if (jsonObject.has("workout_live_card_alert"))
            prefs[UserPreferencesRepository.WORKOUT_LIVE_CARD_ALERT] = jsonObject.getBoolean("workout_live_card_alert")
        if (jsonObject.has("dashboard_workout_mode"))
            prefs[UserPreferencesRepository.DASHBOARD_WORKOUT_MODE] = jsonObject.getBoolean("dashboard_workout_mode")
        if (jsonObject.has("screen_background_style"))
            prefs[UserPreferencesRepository.SCREEN_BACKGROUND_STYLE] = jsonObject.getInt("screen_background_style")
        if (jsonObject.has("screen_background_intensity"))
            prefs[UserPreferencesRepository.SCREEN_BACKGROUND_INTENSITY] =
                jsonObject.getDouble("screen_background_intensity").toFloat().coerceIn(0f, 1f)
        if (jsonObject.has("screen_background_blur"))
            prefs[UserPreferencesRepository.SCREEN_BACKGROUND_BLUR] = jsonObject.getDouble("screen_background_blur").toFloat().coerceIn(0f, 1f)
        if (jsonObject.has("home_widgets"))
            prefs[UserPreferencesRepository.HOME_WIDGETS] = jsonObject.getString("home_widgets")
        // The photos are files of the device, not in the backup: without them the avatar, the card and the background
        // fall back to the initials, the card's shapes and the logo until a photo is picked again
        if (jsonObject.has("profile_avatar_style"))
            prefs[UserPreferencesRepository.PROFILE_AVATAR_STYLE] = jsonObject.getInt("profile_avatar_style")
        if (jsonObject.has("membership_card_decoration"))
            prefs[UserPreferencesRepository.MEMBERSHIP_CARD_DECORATION] = jsonObject.getInt("membership_card_decoration")
        if (jsonObject.has("starting_weight_enabled"))
            prefs[UserPreferencesRepository.STARTING_WEIGHT_ENABLED] = jsonObject.getBoolean("starting_weight_enabled")
        if (jsonObject.has("reps_from_last_workout"))
            prefs[UserPreferencesRepository.REPS_FROM_LAST_WORKOUT] = jsonObject.getBoolean("reps_from_last_workout")
        if (jsonObject.has("compare_reps"))
            prefs[UserPreferencesRepository.COMPARE_REPS] = jsonObject.getBoolean("compare_reps")
        if (jsonObject.has("deload_weight_percent"))
            prefs[UserPreferencesRepository.DELOAD_WEIGHT_PERCENT] = jsonObject.getInt("deload_weight_percent")
        if (jsonObject.has("deload_counts_for_goal"))
            prefs[UserPreferencesRepository.DELOAD_COUNTS_FOR_GOAL] = jsonObject.getBoolean("deload_counts_for_goal")
        if (jsonObject.has("week_start_day")) {
            val day = jsonObject.getInt("week_start_day")
            if (day in 1..7) prefs[UserPreferencesRepository.WEEK_START_DAY] = day else prefs.remove(UserPreferencesRepository.WEEK_START_DAY)
        }
        if (jsonObject.has("set_performance_enabled"))
            prefs[UserPreferencesRepository.SET_PERFORMANCE_ENABLED] = jsonObject.getBoolean("set_performance_enabled")
        if (jsonObject.has("plate_calculator_enabled"))
            prefs[UserPreferencesRepository.PLATE_CALCULATOR_ENABLED] = jsonObject.getBoolean("plate_calculator_enabled")
        if (jsonObject.has("plate_calculator_plates_kg"))
            prefs[UserPreferencesRepository.PLATE_CALCULATOR_PLATES_KG] = jsonObject.getString("plate_calculator_plates_kg")
        if (jsonObject.has("plate_calculator_plates_lb"))
            prefs[UserPreferencesRepository.PLATE_CALCULATOR_PLATES_LB] = jsonObject.getString("plate_calculator_plates_lb")
        if (jsonObject.has("journal_enabled"))
            prefs[UserPreferencesRepository.JOURNAL_ENABLED] = jsonObject.getBoolean("journal_enabled")
        if (jsonObject.has("journal_prompt_at_finish"))
            prefs[UserPreferencesRepository.JOURNAL_PROMPT_AT_FINISH] = jsonObject.getBoolean("journal_prompt_at_finish")
        if (jsonObject.has("journal_rating_enabled"))
            prefs[UserPreferencesRepository.JOURNAL_RATING_ENABLED] = jsonObject.getBoolean("journal_rating_enabled")
    }

    fun analytics(values: BackupAnalyticsSettings, json: BackupJsonObject = KotlinxBackupJsonObject()): String? {
        if (values == BackupAnalyticsSettings()) return null
        values.selectedExerciseIds?.let { json.putStrings("selected_exercise_ids", it) }
        values.widgetOrder?.let { json.put("widget_order", it) }
        values.showProgressCards?.let { json.put("show_progress_cards", it) }
        values.categoryVolumeTimeRange?.let { json.put("category_volume_time_range", it) }
        return json.encode()
    }

    fun readAnalytics(json: BackupJsonObject): BackupAnalyticsSettings = BackupAnalyticsSettings(
        selectedExerciseIds = if (json.has("selected_exercise_ids")) json.getStrings("selected_exercise_ids") else null,
        widgetOrder = if (json.has("widget_order")) json.getString("widget_order") else null,
        showProgressCards = if (json.has("show_progress_cards")) json.getBoolean("show_progress_cards") else null,
        categoryVolumeTimeRange = if (json.has("category_volume_time_range")) json.getString("category_volume_time_range") else null
    )
    private fun restoreThemeSection(jsonObject: BackupJsonObject, prefs: MutablePreferences) {
        fun int(name: String, key: Preferences.Key<Int>) {
            if (jsonObject.has(name) && !jsonObject.isNull(name)) prefs[key] = jsonObject.getInt(name) else prefs.remove(key)
        }
        fun string(name: String, key: Preferences.Key<String>) {
            if (jsonObject.has(name) && !jsonObject.isNull(name)) prefs[key] = jsonObject.getString(name) else prefs.remove(key)
        }
        int("theme_source", UserPreferencesRepository.THEME_SOURCE)
        int("theme_photo_seed", UserPreferencesRepository.THEME_PHOTO_SEED)
        string("theme_photo_colors", UserPreferencesRepository.THEME_PHOTO_COLORS)
        int("theme_custom_seed", UserPreferencesRepository.THEME_CUSTOM_SEED)
        int("theme_secondary_hue", UserPreferencesRepository.THEME_SECONDARY_HUE)
        int("theme_tertiary_hue", UserPreferencesRepository.THEME_TERTIARY_HUE)
        int("theme_neutral_tint", UserPreferencesRepository.THEME_NEUTRAL_TINT)
        int("theme_contrast", UserPreferencesRepository.THEME_CONTRAST)
        string("theme_saved", UserPreferencesRepository.THEME_SAVED)
        if (jsonObject.has("theme_pure_black") && !jsonObject.isNull("theme_pure_black"))
            prefs[UserPreferencesRepository.THEME_PURE_BLACK] = jsonObject.getBoolean("theme_pure_black")
        else prefs.remove(UserPreferencesRepository.THEME_PURE_BLACK)
    }
}

/** Null means absent, while false and the empty set are present values in an archive. */
data class BackupAnalyticsSettings(
    val selectedExerciseIds: Set<String>? = null,
    val widgetOrder: String? = null,
    val showProgressCards: Boolean? = null,
    val categoryVolumeTimeRange: String? = null
)
