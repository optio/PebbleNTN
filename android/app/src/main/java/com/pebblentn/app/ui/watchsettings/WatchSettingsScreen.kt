package com.pebblentn.app.ui.watchsettings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pebblentn.app.R
import com.pebblentn.app.core.WatchSetting
import com.pebblentn.app.core.WatchSettingsModel
import com.pebblentn.app.core.WatchSettingsSyncState

/** Test tags of the Watch settings rows and the value list's explanation (#139). */
object WatchSettingsTags {
    const val DETAILS = "watch-settings-option-details"

    /** The row of [setting] on the Watch settings screen. */
    fun row(setting: WatchSetting): String = "watch-settings-row-${setting.name.lowercase()}"

    /** The short help line under [setting]'s value. */
    fun help(setting: WatchSetting): String = "watch-settings-help-${setting.name.lowercase()}"
}

/**
 * The watchapp's own settings, shown and changed on the phone (REQ-ANDROID-021, #102). The groups
 * mirror the watch's menu, and only what the watch reported it can do is offered. Each row shows a
 * short help line under its value (#139 FR1) and opens [OptionListScreen]. Before a watchapp sent its settings the screen says to open it; with a
 * watchapp too old to send them it says to update it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchSettingsScreen(
    state: WatchSettingsSyncState,
    watchappOpen: Boolean,
    onOpenSetting: (WatchSetting) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Change a setting edited in place, as the When driving section does (#132). */
    onChangeSetting: (WatchSetting, Int) -> Unit = { _, _ -> },
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.watch_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val mirror = state.mirror
            when (WatchSettingsUi.status(state)) {
                WatchSettingsStatus.WAITING -> NoticeCard(stringResource(R.string.watch_settings_waiting))
                WatchSettingsStatus.OUTDATED -> NoticeCard(stringResource(R.string.watch_settings_outdated))
                WatchSettingsStatus.READY -> if (mirror != null) {
                    Text(
                        text = stringResource(R.string.watch_settings_explanation),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    if (WatchSettingsUi.showsQueuedNotice(state, watchappOpen)) {
                        NoticeCard(stringResource(R.string.watch_settings_queued))
                    }
                    for (section in WatchSettingsUi.sections(mirror)) {
                        if (section.settings.isEmpty()) continue
                        SettingsSection(stringResource(section.title), section.note?.let { stringResource(it) }) {
                            section.settings.forEachIndexed { index, setting ->
                                if (index > 0) HorizontalDivider()
                                SettingRow(setting, mirror, onClick = { onOpenSetting(setting) })
                            }
                        }
                    }
                    // Edited in place, with no option list or preview (#132 FR3, FR4).
                    if (WatchSettingsUi.showsDrivingSection(state)) {
                        DrivingSection(mirror, onChangeSetting)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
    }
}

/**
 * A titled group, in the dashboard's style, with an optional explanation under it. No group has a
 * note since the Directions one became row help (#139 FR4.1); the slot stays for a future one.
 */
@Composable
private fun SettingsSection(title: String, note: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column { content() }
        }
        note?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

/**
 * A setting, its current value and its short help line (#139 FR1); the whole row opens the option
 * list. One clickable item, so TalkBack reads title, value and help together (NFR1); no line limit,
 * so the help wraps at a large font instead of being cut off (NFR2).
 */
@Composable
private fun SettingRow(setting: WatchSetting, model: WatchSettingsModel, onClick: () -> Unit) {
    val title = stringResource(WatchSettingsUi.title(setting))
    ListItem(
        modifier = Modifier
            .testTag(WatchSettingsTags.row(setting))
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_watch_setting_change, title),
                onClick = onClick,
            ),
        headlineContent = { Text(title) },
        supportingContent = {
            Column {
                Text(valueLabel(setting, model[setting], model), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(WatchSettingsUi.help(setting)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(WatchSettingsTags.help(setting)),
                )
            }
        },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

/** The label of [value] of [setting], as the watch's menu spells it. */
@Composable
internal fun valueLabel(setting: WatchSetting, value: Int, model: WatchSettingsModel): String {
    val labels = stringArrayResource(WatchSettingsUi.valueLabels(setting, imperial = model.units == 1))
    return labels.getOrElse(value) { value.toString() }
}
