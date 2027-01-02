package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.exercise_favorite_marker
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.theme.Primary

/** A small filled star that marks a favorite exercise in a row. It is a sign, not a button: the star is changed in the detail. */
@Composable
fun FavoriteMarker(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Rounded.Star,
        contentDescription = stringResource(Res.string.exercise_favorite_marker),
        tint = Primary,
        modifier = modifier.size(16.dp)
    )
}
