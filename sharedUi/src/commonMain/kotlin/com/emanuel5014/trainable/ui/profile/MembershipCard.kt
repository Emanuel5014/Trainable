package com.emanuel5014.trainable.ui.profile

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AvatarStyle
import com.emanuel5014.trainable.data.model.CardDecoration
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.expired
import com.emanuel5014.trainable.sharedui.resources.gym_membership
import com.emanuel5014.trainable.sharedui.resources.membership_expires_in
import com.emanuel5014.trainable.sharedui.resources.membership_expires_today
import com.emanuel5014.trainable.sharedui.resources.membership_no_expiry
import com.emanuel5014.trainable.sharedui.resources.valid_thru
import com.emanuel5014.trainable.ui.redesign.LOGO_BOX
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.logoPaths
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Tertiary
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/** Up to two letters for the avatar: the first of two words, or the first letter of one. */
fun profileInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    fun first(word: String) = if (word.length > 1 && word[0].isHighSurrogate()) word.take(2) else word.take(1)
    val letters = when {
        words.size > 1 -> first(words[0]) + first(words[1])
        words.size == 1 -> first(words[0])
        else -> "T"
    }
    return letters.uppercaseUi()
}

/**
 * The user's avatar in a circle of [fill]: their photo or their initials in [ink]. The photo style without a photo
 * yet shows the initials. Sizes follow [size], not the font size, so the letters always fit.
 */
@Composable
fun ProfileAvatar(
    look: ProfileLook,
    name: String,
    photo: ImageBitmap?,
    size: Dp,
    fill: Brush,
    ink: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        if (look.avatar == AvatarStyle.Photo && photo != null) {
            Image(bitmap = photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val fontSize = with(LocalDensity.current) { (size * 0.42f).toSp() }
            Text(
                text = profileInitials(name),
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = ink,
                maxLines = 1
            )
        }
    }
}

/** The avatar on the app's own gradient, as in the Dashboard chip, Settings and the Profile page. */
@Composable
fun ProfileAvatar(
    look: ProfileLook,
    name: String,
    photo: ImageBitmap?,
    size: Dp,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    ProfileAvatar(look, name, photo, size, fill = colors.gradient, ink = colors.onGradientStart, modifier = modifier)
}

/** Where the membership stands today. */
@Immutable
internal data class MembershipStatus(val kind: Kind, val daysLeft: Int) {
    enum class Kind { Unset, Active, Expired }

    /** A week or less to go: the card turns to the theme's tertiary colour. */
    val expiringSoon: Boolean get() = kind == Kind.Active && daysLeft <= 7

    companion object {
        /**
         * The expiry is a day stored at its UTC midnight (the date picker and the renewals both store it so): it is
         * over once that moment has passed, as the chip and the reminder count it, and the days left are counted from
         * today on the phone's calendar.
         */
        fun of(expiryMillis: Long?, nowMillis: Long = Clock.System.now().toEpochMilliseconds()): MembershipStatus {
            if (expiryMillis == null) return MembershipStatus(Kind.Unset, 0)
            if (expiryMillis < nowMillis) return MembershipStatus(Kind.Expired, 0)
            val day = Instant.fromEpochMilliseconds(expiryMillis).toLocalDateTime(TimeZone.UTC).date
            val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
            return MembershipStatus(Kind.Active, today.daysUntil(day).coerceAtLeast(0))
        }
    }
}

/** The card's height, as it has always been: it grows with very large fonts rather than clip its text. */
val MembershipCardHeight = 160.dp

/** The text on the card: near black on the theme's colours, white on a photo. */
private val CardInk = Color(0xFF1A1A1A)

/**
 * The membership card ("tessera"), as it has always looked: the theme's colours (tertiary in its last week, red once
 * expired) with two Material shapes turning slowly, the membership and the user's avatar at the top, the nickname and
 * until when it is valid at the bottom, the days left in a pill. The background can be the app's mark or the user's photo
 * instead of the shapes; a photo background without its photo draws the shapes.
 */
@Composable
fun MembershipCard(
    look: ProfileLook,
    name: String,
    expiryMillis: Long?,
    avatarPhoto: ImageBitmap?,
    cardPhoto: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val status = MembershipStatus.of(expiryMillis)
    val decoration = shownDecoration(look.decoration, cardPhoto)
    val ink = if (decoration == CardDecoration.Photo) Color.White else CardInk
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MembershipCardHeight)
            .semantics(mergeDescendants = true) {},
        shape = Shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = MembershipCardHeight)) {
            CardArt(decoration, status, cardPhoto, animate = true, modifier = Modifier.matchParentSize())
            CardFace(look, name, status, expiryMillis, avatarPhoto, ink)
        }
    }
}

@Composable
private fun CardFace(
    look: ProfileLook,
    name: String,
    status: MembershipStatus,
    expiryMillis: Long?,
    avatarPhoto: ImageBitmap?,
    ink: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = MembershipCardHeight).padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // The membership at the top, the avatar in the corner like the photo on a real card
        Row(verticalAlignment = Alignment.Top) {
            Row(Modifier.weight(1f).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = ink, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                // On a narrow card (or a wider font, as on iPhone) the title shrinks a little next to the avatar
                // instead of being cut; the spacing is in em so it shrinks with it (2sp at the full 14sp)
                val titleStyle = MaterialTheme.typography.labelLarge
                Text(
                    text = stringResource(Res.string.gym_membership).uppercaseUi(),
                    style = titleStyle,
                    color = ink.copy(alpha = 0.9f),
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.14.em,
                    maxLines = 1,
                    softWrap = false,
                    // No ellipsis: an ellipsized title counts as fitting, so it would never shrink
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = titleStyle.fontSize, stepSize = 0.5.sp)
                )
            }
            Spacer(Modifier.width(8.dp))
            ProfileAvatar(
                look = look,
                name = name,
                photo = avatarPhoto,
                size = 40.dp,
                fill = SolidColor(Color.White.copy(alpha = 0.2f)),
                ink = ink
            )
        }
        // The nickname and until when, with the days left (or the warning) in a pill, as the card has always had
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = name.uppercaseUi(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (expiryMillis != null) {
                        "${stringResource(Res.string.valid_thru)} ${DateFormatter.format(expiryMillis)}"
                    } else {
                        stringResource(Res.string.membership_no_expiry)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (status.kind != MembershipStatus.Kind.Unset) {
                Spacer(Modifier.width(8.dp))
                Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (status.kind == MembershipStatus.Kind.Expired) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                status.kind == MembershipStatus.Kind.Expired -> stringResource(Res.string.expired)
                                status.daysLeft == 0 -> stringResource(Res.string.membership_expires_today)
                                else -> pluralStringResource(Res.plurals.membership_expires_in, status.daysLeft, status.daysLeft)
                            }.replaceFirstChar { it.titlecase() },
                            style = MaterialTheme.typography.labelMedium,
                            color = ink,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** A photo background without its photo yet (or its file missing) shows the shapes. */
private fun shownDecoration(decoration: CardDecoration, photo: ImageBitmap?): CardDecoration =
    if (decoration == CardDecoration.Photo && photo == null) CardDecoration.Shapes else decoration

/**
 * The card's background alone, still, as the small previews in Settings › Profile show it: [expiryMillis] picks the
 * colours the card has today.
 */
@Composable
fun MembershipCardArt(decoration: CardDecoration, expiryMillis: Long?, photo: ImageBitmap?, modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        CardArt(shownDecoration(decoration, photo), MembershipStatus.of(expiryMillis), photo, animate = false, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun CardArt(decoration: CardDecoration, status: MembershipStatus, photo: ImageBitmap?, animate: Boolean, modifier: Modifier) {
    val dark = with(MaterialTheme.colorScheme.surface) { red + green + blue < 1.5f }
    val tint = when {
        status.kind == MembershipStatus.Kind.Expired -> Error
        status.expiringSoon -> Tertiary
        else -> Primary
    }
    // The strength the card has always had: deep on a dark theme, a light wash on a light one
    val (from, to) = when {
        !dark -> if (tint == Primary) 0.22f to 0.1f else 0.25f to 0.12f
        tint == Error -> 0.8f to 0.5f
        else -> 0.9f to 0.6f
    }
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.linearGradient(listOf(tint.copy(alpha = from), tint.copy(alpha = to))))
        }
        when (decoration) {
            CardDecoration.Shapes -> CardShapes(animate)
            CardDecoration.Logo -> Canvas(Modifier.matchParentSize()) {
                drawCardLogo(if (dark) Color.White.copy(alpha = 0.16f) else CardInk.copy(alpha = 0.06f))
            }
            CardDecoration.Photo -> if (photo != null) {
                Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                // Darker towards the bottom, where the text is
                Canvas(Modifier.matchParentSize()) {
                    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.6f))))
                }
            }
        }
    }
}

/** The gem in the top right corner and the sunny shape in the bottom left, turning slowly when [animate]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardShapes(animate: Boolean) {
    val gemPath = MaterialShapes.Gem.toPath()
    val sunnyPath = MaterialShapes.Sunny.toPath()
    val gemTurn: Float
    val sunnyTurn: Float
    if (animate) {
        val turning = rememberInfiniteTransition(label = "card shapes")
        val gem by turning.animateFloat(0f, 360f, infiniteRepeatable(tween(15_000, easing = LinearEasing), RepeatMode.Restart), label = "gem")
        val sunny by turning.animateFloat(0f, 360f, infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart), label = "sunny")
        gemTurn = gem
        sunnyTurn = sunny
    } else {
        gemTurn = 0f
        sunnyTurn = 0f
    }
    Canvas(Modifier.fillMaxSize()) {
        drawPath(
            placeShape(gemPath, scale = size.width * 0.6f, turn = gemTurn, center = Offset(size.width, 0f)),
            color = Color.White.copy(alpha = 0.1f)
        )
        drawPath(
            placeShape(sunnyPath, scale = size.width * 0.5f, turn = sunnyTurn, center = Offset(size.width * 0.06f, size.height * 0.88f)),
            color = Color.Black.copy(alpha = 0.05f)
        )
    }
}

/** [shape] (drawn in a unit box) blown up by [scale], turned [turn] degrees about its middle and centred on [center]. */
private fun placeShape(shape: Path, scale: Float, turn: Float, center: Offset): Path = Path().apply {
    addPath(shape)
    transform(Matrix().apply { scale(scale, scale) })
    val c = getBounds().center
    transform(Matrix().apply {
        translate(c.x, c.y)
        rotateZ(turn)
        translate(-c.x, -c.y)
    })
    // Turned about its middle, the middle stays put: it goes where the shape belongs
    translate(center - c)
}

/** The design's card is 342 wide: the mark is drawn in that frame, scaled to the card's width. */
private const val CARD_W = 342f

/** The mark, big and faint, coming in from the bottom right. */
private fun DrawScope.drawCardLogo(color: Color) {
    val unit = size.width / CARD_W
    val box = 230f * unit
    val k = box / LOGO_BOX
    translate(left = size.width + 40f * unit - box, top = size.height + 60f * unit - box) {
        scale(k, k, pivot = Offset.Zero) {
            logoPaths.forEach { drawPath(it, color) }
        }
    }
}
