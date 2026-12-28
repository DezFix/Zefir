// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.displayName
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.previewDark
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.UpdatePreference
import helium314.keyboard.settings.UpdateReminder
import helium314.keyboard.settings.initPreview
import helium314.keyboard.settings.preferences.Preference

@Composable
fun MainSettingsScreen(
    onClickLook: () -> Unit,
    onClickThemes: () -> Unit,
    onClickAbout: () -> Unit,
    onClickTextCorrection: () -> Unit,
    onClickPreferences: () -> Unit,
    onClickToolbar: () -> Unit,
    onClickGestureTyping: () -> Unit,
    onClickVoice: () -> Unit,
    onClickAdvanced: () -> Unit,
    onClickAppearance: () -> Unit,
    onClickLanguage: () -> Unit,
    onClickLayouts: () -> Unit,
    onClickDictionaries: () -> Unit,
    onClickBack: () -> Unit,
) {
    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.ime_settings),
        settings = emptyList(),
    ) {
        var showMore by rememberSaveable { mutableStateOf(false) }
        val ctx = LocalContext.current
        val enabledSubtypes = SubtypeSettings.getEnabledSubtypes(true)
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) { innerPadding ->
            Column(
                Modifier.verticalScroll(rememberScrollState()).then(Modifier.padding(innerPadding))
            ) {
                val isUpdateDue = remember { UpdateReminder.isDue(ctx) }
                LookCard(onClickLook)
                if (isUpdateDue) UpdatePreference(true)
                Preference(
                    name = stringResource(R.string.look_tab_themes),
                    description = stringResource(R.string.look_themes_summary),
                    onClick = onClickThemes,
                    icon = R.drawable.ic_settings_appearance
                ) { NextScreenIcon() }
                Preference(
                    name = stringResource(R.string.language_and_layouts_title),
                    description = enabledSubtypes.joinToString(", ") { it.displayName() },
                    onClick = onClickLanguage,
                    icon = R.drawable.ic_settings_languages
                ) { NextScreenIcon() }
                Preference(
                    name = stringResource(R.string.settings_screen_voice),
                    onClick = onClickVoice,
                    icon = R.drawable.sym_keyboard_voice_rounded
                ) { NextScreenIcon() }
                Preference(
                    name = stringResource(R.string.settings_screen_gesture),
                    onClick = onClickGestureTyping,
                    icon = R.drawable.ic_settings_gesture
                ) { NextScreenIcon() }
                Preference(
                    name = stringResource(R.string.settings_screen_correction),
                    onClick = onClickTextCorrection,
                    icon = R.drawable.ic_settings_correction
                ) { NextScreenIcon() }
                Preference(
                    name = stringResource(R.string.settings_more),
                    onClick = { showMore = !showMore },
                    icon = R.drawable.ic_settings_advanced
                ) { Icon(painterResource(R.drawable.ic_arrow_left), null, Modifier.rotate(if (showMore) 90f else -90f)) }
                AnimatedVisibility(showMore) {
                    Column(Modifier.padding(start = 16.dp)) {
                        Preference(
                            name = stringResource(R.string.settings_screen_preferences),
                            onClick = onClickPreferences,
                            icon = R.drawable.ic_settings_preferences
                        ) { NextScreenIcon() }
                        Preference(
                            name = stringResource(R.string.settings_screen_appearance),
                            onClick = onClickAppearance,
                            icon = R.drawable.ic_settings_appearance
                        ) { NextScreenIcon() }
                        Preference(
                            name = stringResource(R.string.settings_screen_toolbar),
                            onClick = onClickToolbar,
                            icon = R.drawable.ic_settings_toolbar
                        ) { NextScreenIcon() }
                        Preference(
                            name = stringResource(R.string.settings_screen_secondary_layouts),
                            onClick = onClickLayouts,
                            icon = R.drawable.ic_settings_layout
                        ) { NextScreenIcon() }
                        Preference(
                            name = stringResource(R.string.dictionary_settings_category),
                            onClick = onClickDictionaries,
                            icon = R.drawable.ic_dictionary
                        ) { NextScreenIcon() }
                        Preference(
                            name = stringResource(R.string.settings_screen_advanced),
                            onClick = onClickAdvanced,
                            icon = R.drawable.ic_settings_advanced
                        ) { NextScreenIcon() }
                    }
                }
                if (!isUpdateDue) UpdatePreference(false)
                Preference(
                    name = stringResource(R.string.settings_screen_about),
                    onClick = onClickAbout,
                    icon = R.drawable.ic_settings_about
                ) { NextScreenIcon() }
            }
        }
    }
}

/** The first thing on the screen, because the look is what people change most. */
@Composable
private fun LookCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth().padding(12.dp)
    ) {
        Row(
            Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_settings_toolbar), null, Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.look_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.look_summary), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Preview
@Composable
private fun PreviewScreen() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            MainSettingsScreen({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
