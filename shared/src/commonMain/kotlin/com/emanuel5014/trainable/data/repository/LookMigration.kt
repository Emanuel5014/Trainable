package com.emanuel5014.trainable.data.repository

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.RitmoPalette

/**
 * Before the two styles the app had Material's colours only, and followed the phone's light or dark unless told otherwise.
 * Whoever comes from there keeps the look they had, down to the defaults they never touched; a new install gets the
 * original look ([com.emanuel5014.trainable.data.model.OriginalLook]). Looked at once, the first time the app runs with
 * the styles: later on an unset style means the original look. They are told about the new style once, see
 * [UserPreferencesRepository.newLookNotice], and Ritmo is shown to them in blue ([UPGRADE_PALETTE]), not in the black and
 * white of a new install: so are those who updated to 4.0.0-beta1, which did not do it, and have still to answer.
 */
class LookMigration : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        UserPreferencesRepository.LOOK_CHECKED !in currentData || currentData.toldWithoutPalette

    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
        if (UserPreferencesRepository.LOOK_CHECKED !in currentData) {
            this[UserPreferencesRepository.LOOK_CHECKED] = true
            val fromBefore = currentData[UserPreferencesRepository.HAS_COMPLETED_ONBOARDING] == true && UserPreferencesRepository.APP_STYLE !in currentData
            if (fromBefore) {
                this[UserPreferencesRepository.APP_STYLE] = AppStyle.Material.id
                this[UserPreferencesRepository.NEW_LOOK_NOTICE] = true
                if (UserPreferencesRepository.THEME_MODE !in currentData) this[UserPreferencesRepository.THEME_MODE] = MODE_OF_THE_PHONE
            }
        }
        if (toldWithoutPalette) this[UserPreferencesRepository.RITMO_PALETTE] = UPGRADE_PALETTE.id
    }

    override suspend fun cleanUp() = Unit

    /** Still to be told of the new style, with no palette of Ritmo chosen. */
    private val Preferences.toldWithoutPalette: Boolean
        get() = this[UserPreferencesRepository.NEW_LOOK_NOTICE] == true && UserPreferencesRepository.RITMO_PALETTE !in this

    companion object {
        private const val MODE_OF_THE_PHONE = 0

        /** The colours of Ritmo for whoever comes from before it: blue, as the app was. */
        val UPGRADE_PALETTE = RitmoPalette.Ocean
    }
}
