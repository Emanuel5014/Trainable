package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

/** Settings › Profile on Android: the shared [ProfileSettingsContent] on the settings state. */
@Composable
fun ProfileSettingsScreen(onNavigateBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    ProfileSettingsContent(onNavigateBack = onNavigateBack, state = viewModel.state)
}
