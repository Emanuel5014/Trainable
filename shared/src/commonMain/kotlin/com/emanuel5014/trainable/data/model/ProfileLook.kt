package com.emanuel5014.trainable.data.model

import androidx.compose.runtime.Immutable

/** What stands for the user in the avatar: the initials of the nickname, or their own photo. */
enum class AvatarStyle(val id: Int) {
    Initials(0),
    Photo(1);

    companion object {
        val Default = Initials
        fun fromId(id: Int?): AvatarStyle = entries.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * The background of the membership card, always on the theme's colours: the Material shapes turning slowly (the
 * card as it has always been), the app's mark, or the user's own photo.
 */
enum class CardDecoration(val id: Int) {
    Shapes(0),
    Logo(1),
    Photo(2);

    companion object {
        val Default = Shapes
        fun fromId(id: Int?): CardDecoration = entries.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * How the user shows up on the membership card, in the Dashboard chip and in Settings. The photos are files kept by
 * the app; [avatarPhoto] and [cardPhoto] only change when one is replaced (0 = none yet), so the screens know to read
 * it again.
 */
@Immutable
data class ProfileLook(
    val avatar: AvatarStyle = AvatarStyle.Default,
    val decoration: CardDecoration = CardDecoration.Default,
    val avatarPhoto: Long = 0L,
    val cardPhoto: Long = 0L
)
