package com.emanuel5014.trainable.ui

/**
 * Keeps the app running during a workout ("On-time notification with the phone locked"). iOS runs no code of a
 * suspended app and redraws a Live Activity whose countdown ran out only late; awake, the workout says "rest
 * finished" at that moment and the card's buttons always find it in memory. Swift does it with a HealthKit workout
 * session (iOS 26+) that saves nothing.
 */
interface IosWorkoutKeepAwake {
    fun isSupported(): Boolean
    /** A workout opens: the Health permission is asked now (once), not in the middle of the first rest. */
    fun prepare()
    /**
     * The workout goes on and its card counts down to [untilMillis] (now, for a card with no countdown). Asked again
     * at every change of the card: with nothing new for a while after that moment the app is let go by itself.
     */
    fun keepAwake(untilMillis: Long)
    /** The workout is over, deleted, or the setting went off. */
    fun end()
}

/** Installed by Swift before the Compose root starts, like [IosWorkoutLiveActivityBridge]. */
object IosWorkoutKeepAwakeBridge {
    var service: IosWorkoutKeepAwake? = null
    /** The setting, kept current by [IosNotificationEffects]. */
    internal var enabled: Boolean = true

    val isSupported: Boolean get() = service?.isSupported() == true

    internal fun prepare() {
        if (enabled) service?.takeIf { it.isSupported() }?.prepare()
    }

    internal fun keep(untilMillis: Long) {
        if (enabled) service?.takeIf { it.isSupported() }?.keepAwake(untilMillis)
    }

    internal fun end() { service?.end() }
}
