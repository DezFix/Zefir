// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.Links
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.preferences.Preference
import java.util.concurrent.TimeUnit

/** Zefir has no internet permission and can't know about new versions, it only knows how old this one is. */
object UpdateReminder {
    private val interval = TimeUnit.DAYS.toMillis(30)

    fun isDue(installed: Long, checked: Long, now: Long) = now - maxOf(installed, checked) > interval

    fun isDue(context: Context): Boolean {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        return isDue(installed, context.prefs().getLong(Settings.PREF_UPDATE_CHECK_TIME, 0), System.currentTimeMillis())
    }

    /** The browser opens the page, the keyboard itself sends nothing. */
    fun openReleasePage(context: Context) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Links.LATEST_RELEASE.toUri()))
            context.prefs().edit { putLong(Settings.PREF_UPDATE_CHECK_TIME, System.currentTimeMillis()) }
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, Links.LATEST_RELEASE, Toast.LENGTH_LONG).show()
        }
    }
}

/** One line in the settings, highlighted when the version is old. */
@Composable
fun UpdatePreference(isDue: Boolean = UpdateReminder.isDue(LocalContext.current)) {
    val ctx = LocalContext.current
    var highlighted by remember { mutableStateOf(isDue) }
    Preference(
        name = stringResource(R.string.check_updates),
        description = if (highlighted) stringResource(R.string.check_updates_old, BuildConfig.VERSION_NAME)
            else stringResource(R.string.version_text, BuildConfig.VERSION_NAME),
        onClick = {
            UpdateReminder.openReleasePage(ctx)
            highlighted = false
        },
        modifier = if (!highlighted) Modifier
            else Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
        icon = R.drawable.ic_settings_about_version
    ) { NextScreenIcon() }
}
