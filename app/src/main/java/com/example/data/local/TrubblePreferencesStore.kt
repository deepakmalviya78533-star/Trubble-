package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioQualityTier
import com.example.data.model.EqualizerPreset
import com.example.data.model.UserPreferences
import com.example.data.model.VideoQualityTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trubblePrefsDataStore by preferencesDataStore(name = "trubble_prefs_v3")

class TrubblePreferencesStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_IMMERSIVE_PLAYER = booleanPreferencesKey("dark_immersive_player")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val DEFAULT_SOURCE = stringPreferencesKey("default_source")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_lyrics")
        val AUTO_SLIDE_CHARTS = booleanPreferencesKey("auto_slide_charts")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val CUSTOM_EQ_BANDS = stringPreferencesKey("custom_eq_bands")
        val SLOWED_REVERB = booleanPreferencesKey("slowed_reverb")
        val REVERB_MIX = floatPreferencesKey("reverb_mix")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val VIRTUALIZER = floatPreferencesKey("virtualizer_level")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val GAPLESS = booleanPreferencesKey("gapless")
        val AUTOPLAY = booleanPreferencesKey("autoplay")
        val ALLOW_EXPLICIT = booleanPreferencesKey("allow_explicit")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFY_NEW_RELEASES = booleanPreferencesKey("notify_new_releases")
        val NOTIFY_ARTISTS = booleanPreferencesKey("notify_artists")
        val NOTIFY_PLAYLISTS = booleanPreferencesKey("notify_playlists")
        val MUSIC_REMINDERS_ENABLED = booleanPreferencesKey("music_reminders_enabled")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val PRIVATE_SESSION = booleanPreferencesKey("private_session")
        val PERSONALIZED_ADS = booleanPreferencesKey("personalized_ads")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
    }

    val preferencesFlow: Flow<UserPreferences> = context.trubblePrefsDataStore.data.map { p ->
        val quality = enumValues<AudioQualityTier>().firstOrNull { it.name == p[Keys.AUDIO_QUALITY] }
            ?: AudioQualityTier.HIGH
        val videoQuality = enumValues<VideoQualityTier>().firstOrNull { it.name == p[Keys.VIDEO_QUALITY] }
            ?: VideoQualityTier.AUTO
        val rawPreset = p[Keys.EQ_PRESET]
        val eqPreset = when (rawPreset) {
            "VOCAL" -> EqualizerPreset.VOCAL_BOOST
            "ELECTRONIC" -> EqualizerPreset.ELECTRONIC_EDM
            "NIGHT_MODE" -> EqualizerPreset.LATE_NIGHT
            else -> enumValues<EqualizerPreset>().firstOrNull { it.name == rawPreset } ?: EqualizerPreset.FLAT
        }
        val parsedBands = p[Keys.CUSTOM_EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull()?.coerceIn(-12, 12) }
        val customBands = when {
            parsedBands != null && parsedBands.size == 5 -> parsedBands
            parsedBands != null && parsedBands.size == 10 -> listOf(
                (parsedBands[0] + parsedBands[1]) / 2,
                (parsedBands[2] + parsedBands[3]) / 2,
                (parsedBands[4] + parsedBands[5]) / 2,
                (parsedBands[6] + parsedBands[7]) / 2,
                (parsedBands[8] + parsedBands[9]) / 2
            )
            else -> List(5) { 0 }
        }

        UserPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: true,
            darkImmersivePlayer = p[Keys.DARK_IMMERSIVE_PLAYER] ?: true,
            audioQuality = quality,
            videoQuality = videoQuality,
            defaultSource = p[Keys.DEFAULT_SOURCE] ?: "AUDIO",
            autoFetchLyrics = p[Keys.AUTO_FETCH_LYRICS] ?: true,
            autoSlideCharts = p[Keys.AUTO_SLIDE_CHARTS] ?: true,
            eqEnabled = p[Keys.EQ_ENABLED] ?: true,
            equalizerPreset = eqPreset,
            customEqBands = customBands,
            slowedReverbEnabled = p[Keys.SLOWED_REVERB] ?: false,
            reverbMix = p[Keys.REVERB_MIX] ?: 0.35f,
            bassBoostLevel = p[Keys.BASS_BOOST] ?: 0.25f,
            virtualizerLevel = p[Keys.VIRTUALIZER] ?: 0.0f,
            playbackPitch = p[Keys.PLAYBACK_PITCH] ?: 1.0f,
            crossfadeSeconds = p[Keys.CROSSFADE_SEC] ?: 2,
            gaplessPlayback = p[Keys.GAPLESS] ?: true,
            autoplayEnabled = p[Keys.AUTOPLAY] ?: true,
            allowExplicitContent = p[Keys.ALLOW_EXPLICIT] ?: true,
            playbackSpeed = p[Keys.PLAYBACK_SPEED] ?: 1.0f,
            language = p[Keys.LANGUAGE] ?: "English",
            notifyNewReleases = p[Keys.NOTIFY_NEW_RELEASES] ?: true,
            notifyArtists = p[Keys.NOTIFY_ARTISTS] ?: true,
            notifyPlaylists = p[Keys.NOTIFY_PLAYLISTS] ?: true,
            musicRemindersEnabled = p[Keys.MUSIC_REMINDERS_ENABLED] ?: true,
            notificationPermissionAsked = p[Keys.NOTIFICATION_PERMISSION_ASKED] ?: false,
            privateSession = p[Keys.PRIVATE_SESSION] ?: false,
            personalizedAdsConsent = p[Keys.PERSONALIZED_ADS] ?: false,
            downloadWifiOnly = p[Keys.DOWNLOAD_WIFI_ONLY] ?: true
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setAudioQuality(tier: AudioQualityTier) {
        context.trubblePrefsDataStore.edit { it[Keys.AUDIO_QUALITY] = tier.name }
    }

    suspend fun setVideoQuality(tier: VideoQualityTier) {
        context.trubblePrefsDataStore.edit { it[Keys.VIDEO_QUALITY] = tier.name }
    }

    suspend fun setDefaultSource(source: String) {
        context.trubblePrefsDataStore.edit { it[Keys.DEFAULT_SOURCE] = source }
    }

    suspend fun setAutoFetchLyrics(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTO_FETCH_LYRICS] = enabled }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqualizer(preset: EqualizerPreset, customBands: List<Int>? = null) {
        context.trubblePrefsDataStore.edit {
            it[Keys.EQ_PRESET] = preset.name
            if (customBands != null && customBands.size == 5) {
                it[Keys.CUSTOM_EQ_BANDS] = customBands.map { v -> v.coerceIn(-12, 12) }.joinToString(",")
            }
        }
    }

    suspend fun setAudioFx(
        slowedReverb: Boolean? = null,
        reverbMix: Float? = null,
        bassBoost: Float? = null,
        virtualizer: Float? = null,
        speed: Float? = null,
        pitch: Float? = null
    ) {
        context.trubblePrefsDataStore.edit {
            if (slowedReverb != null) it[Keys.SLOWED_REVERB] = slowedReverb
            if (reverbMix != null) it[Keys.REVERB_MIX] = reverbMix.coerceIn(0f, 1f)
            if (bassBoost != null) it[Keys.BASS_BOOST] = bassBoost.coerceIn(0f, 1f)
            if (virtualizer != null) it[Keys.VIRTUALIZER] = virtualizer.coerceIn(0f, 1f)
            if (speed != null) it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f)
            if (pitch != null) it[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.75f, 1.25f)
        }
    }

    suspend fun setCrossfade(seconds: Int) {
        context.trubblePrefsDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setGapless(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setAutoplay(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.AUTOPLAY] = enabled }
    }

    suspend fun setAllowExplicit(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.ALLOW_EXPLICIT] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.trubblePrefsDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setPlaybackPitch(pitch: Float) {
        context.trubblePrefsDataStore.edit { it[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.75f, 1.25f) }
    }

    suspend fun setLanguage(language: String) {
        context.trubblePrefsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun updateNotifications(newReleases: Boolean?, artists: Boolean?, playlists: Boolean?) {
        context.trubblePrefsDataStore.edit {
            if (newReleases != null) it[Keys.NOTIFY_NEW_RELEASES] = newReleases
            if (artists != null) it[Keys.NOTIFY_ARTISTS] = artists
            if (playlists != null) it[Keys.NOTIFY_PLAYLISTS] = playlists
        }
    }

    suspend fun setMusicRemindersEnabled(enabled: Boolean) {
        context.trubblePrefsDataStore.edit { it[Keys.MUSIC_REMINDERS_ENABLED] = enabled }
    }

    suspend fun markNotificationPermissionAsked() {
        context.trubblePrefsDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_ASKED] = true }
    }

    suspend fun updatePrivacy(privateSession: Boolean?, personalizedAds: Boolean?, wifiOnly: Boolean?) {
        context.trubblePrefsDataStore.edit {
            if (privateSession != null) it[Keys.PRIVATE_SESSION] = privateSession
            if (personalizedAds != null) it[Keys.PERSONALIZED_ADS] = personalizedAds
            if (wifiOnly != null) it[Keys.DOWNLOAD_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun resetAll() {
        context.trubblePrefsDataStore.edit { it.clear() }
    }
}
