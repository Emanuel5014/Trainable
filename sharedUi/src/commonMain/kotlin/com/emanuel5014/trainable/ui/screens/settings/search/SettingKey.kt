package com.emanuel5014.trainable.ui.screens.settings.search

/**
 * Every setting the search can show. A row takes its key with `Modifier.settingsTarget(key)`; where it is and what it
 * is called is in [SettingsIndex], what else people call it in [searchWords].
 */
enum class SettingKey {
    // The pages, from their row on the Settings home
    ProfilePage, WorkoutPage, ExercisesPage, AiPage, AppearancePage, NotificationsPage,

    // The home: preferences, guide, data, about
    WeightUnit, DistanceUnit, WeeklyGoal, WeekStart, Haptics, Language, SwipeActions,
    GuideTips, GuideFirstSteps, GuideRestart,
    AutoBackup, BackupFolder, Nextcloud, NextcloudAuto, NextcloudFolder, NextcloudNow, NextcloudRestore,
    ExportDatabase, ImportDatabase, ExportCsv, ImportCsv, ResetApp,
    WebDashboard,
    CheckUpdates, BetaUpdates, WhatsNew, GitHub, Coffee, Donors,

    // Profile
    ProfilePhoto, Nickname, CardBackground, ProfileReset,

    // Workout
    WorkoutTimer, MusicControls, Spotify, InlineChanges, MachineSetup, SetDetails, Rpe, PlateCalculator, GymPlates,
    RestTimer, TimerButtons, TimerAdd, TimerSubtract, SetDoneButton, CardioAutoStop, CardioScreenOn, TimedAutoStop, TimedAutoAdvance, TimedScreenOn,
    StartingWeight, StartingReps, CompareReps, HeavierSuggestion, AdvancedProgramming, OneRepMaxes, LoadRounding,
    DeloadWeight, DeloadGoal,
    Journal, JournalAtFinish, JournalRating, JournalTags, HeartRate, MaxHeartRate,

    // Exercises
    ExerciseMedia, LargePreview, EditablePresets, ResetExerciseNames, CustomCategories,

    // AI
    AiScan, AiProviders, AiModel, AiAnalytics,

    // Appearance
    OriginalLook, Style, Color, Scheme, Contrast, AdvancedColors, SavedThemes, Mode, PureBlack,
    Background, BackgroundIntensity, BackgroundBlur, WorkoutGlow, GlowIntensity,
    NavBar,
    FrostedPanels, LiquidGlass, GlassIntensity, GlassBlur, GlassStretch, GlassCards, GlassHeaderButtons, GlassSearchBars, GlassNavBar, GlassActionButtons,
    GlassJiggle, GlassWorkoutPanel, GlassWorkoutNav, GlassSwitches, GlassSliders, GlassOverlays,

    // Notifications
    TimerNotifications, LockVibration, LiveCard, LiveCardSetDone, LiveCardAlert, KeepAwake, WarmupTimer, MembershipAlerts, MembershipLeadTime
}

/** What has to be on, or on this phone, for a row outside the home to be there. The home's own rows say it by being there. */
enum class SettingNeed {
    // Known here, from what is switched on
    Music, Spotify, Plates, TimedStop, Advanced, Journal, HealthStore, HeartRate, ExerciseMedia, EditablePresets, AiScan,
    Material, Contrast, CustomColor, SavedThemes, WorkoutGlow, Glass, GlassOverlays, Timers, LiveCard, LiveCardAlert, Membership,

    // Said by the platform
    /** The model can run on this phone. */
    LocalModel,
    /** The system shares the colours of the wallpaper. */
    SystemColors,
    CustomVibration, KeepAwake
}
