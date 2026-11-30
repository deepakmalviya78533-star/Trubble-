package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioQualityTier
import com.example.data.model.Track
import com.example.integrations.DeviceSyncInfo
import com.example.notifications.TrubbleReminderNotifications
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.components.formatBytes
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialErrorTint
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.EditorialSuccessTint
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.ui.theme.ZincMuted
import com.example.viewmodel.TrubbleUiState

@Composable
fun ListeningStatsScreen(
    uiState: TrubbleUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit
) {
    val stats = uiState.stats
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .testTag("stats_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item(key = "stats_top") {
            EditorialTopBar(
                title = "Listening Stats",
                subtitle = "Your personal music overview",
                onBack = onBack
            )
        }

        item(key = "stats_hero") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, VividViolet.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ElectricIndigo, IndigoDeep, Color(0xFF312E81))))
                        .padding(22.dp)
                ) {
                    Text(
                        text = "TOTAL LISTENING TIME",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                        color = PureSnow.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${stats.totalMinutes} mins",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureSnow
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroMetricItem("Songs Played", stats.totalPlays.toString())
                        HeroMetricItem("Top Genre", stats.topGenre)
                        HeroMetricItem("Liked", stats.likedCount.toString())
                    }
                }
            }
        }

        item(key = "stats_metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatObsidianTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Streak",
                    value = "${stats.streakDays} day${if (stats.streakDays > 1) "s" else ""}",
                    modifier = Modifier.weight(1f)
                )
                StatObsidianTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Peak Time",
                    value = stats.mostActiveTimeOfDay,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (stats.topTracks.isNotEmpty()) {
            item(key = "top_tracks_header") {
                EditorialSectionHeader(title = "Top Songs", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
            }
            itemsIndexed(stats.topTracks, key = { _, pair -> "stat_tr_${pair.first.id}" }) { idx, (track, count) ->
                Surface(
                    onClick = { onPlayTrack(track, stats.topTracks.map { it.first }, "Top Songs") },
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet,
                            modifier = Modifier.width(30.dp)
                        )
                        TrubbleArtwork(
                            artworkRes = track.artworkRes,
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureSnow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = CoolZinc, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(shape = CircleShape, color = IndigoGlowTint) {
                            Text(
                                text = "$count plays",
                                style = MaterialTheme.typography.labelMedium,
                                color = VividViolet,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (stats.topArtists.isNotEmpty()) {
            item(key = "top_artists_header") {
                EditorialSectionHeader(title = "Top Artists", modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            }
            itemsIndexed(stats.topArtists, key = { _, pair -> "stat_art_${pair.first}" }) { idx, (artistName, count) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet,
                            modifier = Modifier.width(32.dp)
                        )
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureSnow,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$count plays",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricItem(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureSnow
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = PureSnow.copy(alpha = 0.82f)
        )
    }
}

@Composable
private fun StatObsidianTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CharcoalSlate,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = IndigoGlowTint,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = VividViolet, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = CoolZinc)
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureSnow)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: TrubbleUiState,
    deviceSyncInfo: DeviceSyncInfo? = null,
    showBackButton: Boolean = false,
    onBack: () -> Unit,
    onSetAudioQuality: (AudioQualityTier) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleAutoLyrics: (Boolean) -> Unit,
    onToggleMusicReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit = {},
    onMarkNotificationPermissionAsked: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onOpenStats: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = uiState.preferences

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMarkNotificationPermissionAsked()
        if (granted) {
            onToggleMusicReminders(true)
        } else {
            onToggleMusicReminders(false)
            onShowMessage("Enable notifications in Android Settings to receive music reminders")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportBackupJson().toByteArray())
                }
                onShowMessage("Library backup exported")
            }.onFailure {
                onShowMessage("Could not export backup")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) onImportBackupJson(text)
            }.onFailure {
                onShowMessage("Could not read backup file")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("settings_screen")
    ) {
        if (showBackButton) {
            EditorialTopBar(title = "Settings", onBack = onBack)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .trubbleTopSafePadding(extraTop = 14.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrubbleLogoMark(size = 34.dp)
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = PureSnow
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Auto Device + IP Cloud Sync Status Card (Zero Login)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSlate,
                border = BorderStroke(1.dp, IndigoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EditorialSuccessTint,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Cloud Sync Active",
                                tint = EditorialSuccess,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instant Cloud Sync Active",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureSnow
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (deviceSyncInfo != null) {
                                "${deviceSyncInfo.deviceModel} · ID ${deviceSyncInfo.deviceId.take(14)}"
                            } else {
                                "Auto-syncing likes, playlists & playback"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            SettingsGroupSection(title = "Playback & Audio") {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(icon = Icons.Rounded.MusicNote)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Audio Quality", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                            Text("Choose streaming clarity", style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioQualityTier.entries.forEach { tier ->
                            val selected = prefs.audioQuality == tier
                            Surface(
                                onClick = { onSetAudioQuality(tier) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ElectricIndigo else SoftGraphite,
                                border = BorderStroke(1.dp, if (selected) VividViolet else ObsidianBorder),
                                modifier = Modifier.weight(1f).height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tier.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) PureSnow else CoolZinc
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = "Auto-Play",
                    subtitle = "Continue playing similar songs when queue ends",
                    checked = prefs.autoplayEnabled,
                    onCheckedChange = onToggleAutoplay
                )

                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Crossfade", style = MaterialTheme.typography.titleMedium, color = PureSnow)
                            Text("Smoothly blend between tracks", style = MaterialTheme.typography.bodySmall, color = CoolZinc)
                        }
                        Text(
                            text = if (prefs.crossfadeSeconds == 0) "Off" else "${prefs.crossfadeSeconds}s",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = VividViolet
                        )
                    }
                    Slider(
                        value = prefs.crossfadeSeconds.toFloat(),
                        onValueChange = { onSetCrossfade(it.toInt()) },
                        valueRange = 0f..12f,
                        steps = 11,
                        modifier = Modifier.testTag("settings_crossfade_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricIndigo,
                            activeTrackColor = ElectricIndigo,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }

                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.AllInclusive,
                    title = "Gapless Playback",
                    subtitle = "Eliminate silence gaps between consecutive tracks",
                    checked = prefs.gaplessPlayback,
                    onCheckedChange = onToggleGapless,
                    switchTestTag = "settings_gapless_switch"
                )

                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))

                val eqSubtitle = if (prefs.eqEnabled) {
                    "${prefs.equalizerPreset.label} · Bass ${(prefs.bassBoostLevel * 100).toInt()}%"
                } else {
                    "Off · 16 studio presets & Bass Boost"
                }
                SettingsNavRow(
                    icon = Icons.Outlined.GraphicEq,
                    title = "Sound & Equalizer",
                    subtitle = eqSubtitle,
                    onClick = onOpenEqualizer
                )
            }

            SettingsGroupSection(title = "Your Music") {
                SettingsNavRow(
                    icon = Icons.Outlined.Download,
                    title = "Offline Downloads",
                    subtitle = "${uiState.stats.offlineCount} songs · ${formatBytes(uiState.downloadBytesUsed)}",
                    onClick = onOpenOfflineDownloads
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.Folder,
                    title = "Local Music",
                    subtitle = "${uiState.localTracks.size} imported files",
                    onClick = onOpenLocalMusic
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.BarChart,
                    title = "Listening Stats",
                    subtitle = "${uiState.stats.totalMinutes} minutes listened",
                    onClick = onOpenStats
                )
            }

            SettingsGroupSection(title = "Notifications") {
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Music Reminders",
                    subtitle = "Friendly song picks and mood prompts every few hours",
                    checked = prefs.musicRemindersEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TrubbleReminderNotifications.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleMusicReminders(true)
                            }
                        } else {
                            onToggleMusicReminders(false)
                        }
                    },
                    switchTestTag = "music_reminders_switch"
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Send Test Notification",
                    subtitle = "Preview a music reminder notification right now",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !TrubbleReminderNotifications.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSendTestReminder()
                        }
                    }
                )
            }

            SettingsGroupSection(title = "Lyrics & Data") {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Lyrics,
                    title = "Auto-Load Lyrics",
                    subtitle = "Automatically fetch synced lyrics while playing",
                    checked = prefs.autoFetchLyrics,
                    onCheckedChange = onToggleAutoLyrics
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.SaveAlt,
                    title = "Export Library Backup",
                    subtitle = "Save playlists and liked songs",
                    onClick = { exportLauncher.launch("trubble_backup.json") }
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.Restore,
                    title = "Import Library Backup",
                    subtitle = "Restore saved playlists and likes",
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                )
                HorizontalDivider(color = ObsidianDivider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsNavRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Clear Offline Storage",
                    subtitle = formatBytes(uiState.downloadBytesUsed),
                    iconTint = EditorialError,
                    badgeBg = EditorialErrorTint,
                    onClick = onClearAllDownloads
                )
            }

            Spacer(Modifier.height(180.dp))
        }
    }
}

@Composable
private fun SettingsGroupSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = CoolZinc,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CharcoalSlate,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    iconTint: Color = VividViolet,
    badgeBg: Color = IndigoGlowTint
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeBg,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = VividViolet,
    badgeBg: Color = IndigoGlowTint,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, iconTint = iconTint, badgeBg = badgeBg)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PureSnow)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = ZincMuted)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PureSnow)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolZinc)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureSnow,
                checkedTrackColor = ElectricIndigo,
                uncheckedThumbColor = PureSnow,
                uncheckedTrackColor = ObsidianBorder
            )
        )
    }
}
