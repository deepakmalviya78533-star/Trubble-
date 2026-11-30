package com.example.data.model

import androidx.annotation.DrawableRes

enum class MoodCategory(val displayName: String, val subtitle: String) {
    HAPPY("Happy", "Bright rhythms and uplifting pop melodies"),
    SAD("Sad Vibes", "Soulful ballads and reflective late-night songs"),
    CHILL("Lo-Fi & Chill", "Unwind with calm acoustic and lo-fi beats"),
    ROMANTIC("Romantic", "Warm melodies for quiet evenings"),
    FOCUS("Focus", "Minimal instrumental textures for deep concentration"),
    WORKOUT("Workout", "Driven percussive momentum for training"),
    SLEEP("Late Night Drive", "Atmospheric synthwave and smooth nocturnal grooves"),
    PARTY("Party", "High-energy dance and club-ready anthems"),
    RELAX("Relax", "Easy listening grooves to decompress")
}

enum class AudioQualityTier(val label: String, val detail: String, val badge: String) {
    LOW("Low", "Data saver", "Low"),
    STANDARD("Medium", "Balanced", "Medium"),
    HIGH("High", "Best quality", "High")
}

enum class VideoQualityTier(val label: String, val detail: String) {
    AUTO("Auto", "Adapts to your connection"),
    HD("High", "Sharper video playback"),
    DATA_SAVER("Low", "Uses less mobile data")
}

/**
 * 5-Band Pro Parametric Equalizer (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz) mapped dynamically onto
 * Android's hardware Equalizer bands, featuring 16 studio-tuned presets + Custom mode.
 */
enum class EqualizerPreset(
    val label: String,
    val subtitle: String,
    val bandLevels: List<Int>
) {
    FLAT("Flat / Normal", "Natural balanced response", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", "Warm punchy low-end", listOf(7, 5, 1, 0, 1)),
    EXTREME_BASS("Extreme Bass", "Sub-bass club thump", listOf(11, 8, 2, -1, 1)),
    TREBLE_BOOST("Treble Boost", "Crisp airy sparkle", listOf(-1, 0, 2, 6, 8)),
    VOCAL_BOOST("Vocal Boost", "Clear forward voices", listOf(-2, 1, 5, 4, 0)),
    POP("Pop", "Bright radio polish", listOf(2, 4, 3, 2, 3)),
    ROCK("Rock", "Driving guitars & drums", listOf(5, 2, -1, 3, 5)),
    HIP_HOP("Hip-Hop", "Deep 808s & crisp hi-hats", listOf(7, 5, 0, 2, 4)),
    LOFI_CHILL("Lo-Fi / Chill", "Warm soft mellow tone", listOf(4, 3, 1, -2, -4)),
    ELECTRONIC_EDM("Electronic / EDM", "Festival punch & sheen", listOf(6, 4, 0, 4, 6)),
    ACOUSTIC("Acoustic", "Organic wooden resonance", listOf(3, 2, 2, 3, 2)),
    CLASSICAL("Classical", "Wide dynamic clarity", listOf(2, 1, 0, 3, 4)),
    JAZZ("Jazz", "Smooth brass & upright bass", listOf(3, 2, 3, 2, 3)),
    LATE_NIGHT("Late Night", "Soft gentle dynamics", listOf(2, 1, -1, -2, -4)),
    CAR_AUDIO("Car Audio", "Cuts road noise cleanly", listOf(6, 3, 1, 3, 5)),
    HEADPHONES_STUDIO("Headphones / Studio", "Reference stereo detail", listOf(2, 1, 2, 3, 3)),
    CUSTOM("Custom", "Your personal curve", listOf(0, 0, 0, 0, 0))
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class DownloadStatus(val label: String) {
    NOT_DOWNLOADED("Not downloaded"),
    DOWNLOADING("Downloading..."),
    PAUSED("Paused"),
    COMPLETED("Downloaded"),
    FAILED("Failed")
}

enum class StreamingRightsStatus(val label: String) {
    AUTHORIZED_DEMO("Local"),
    APPROVED_INDEPENDENT("Device"),
    LICENSED_PROVIDER("Music")
}

enum class SubscriptionVerificationStatus(val label: String) {
    FREE("Standard"),
    PENDING_SERVER_VERIFICATION("Pending"),
    VERIFIED_PLUS("Plus"),
    BILLING_UNAVAILABLE("Unavailable")
}

enum class NotificationCategory(val label: String) {
    RELEASES("Releases"),
    PLAYLISTS("Playlists"),
    RECOMMENDATIONS("For You"),
    ACCOUNT("Account"),
    SUBSCRIPTION("Updates")
}

data class AppNotificationRecord(
    val id: String,
    val title: String,
    val body: String,
    val category: NotificationCategory,
    val isRead: Boolean = false,
    val deepLinkType: String? = null,
    val deepLinkId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class HeroChartCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val eyebrow: String,
    val query: String,
    val accentHex: Long,
    val secondaryHex: Long
)

data class Track(
    val id: String,
    val providerTrackId: String,
    val providerId: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val genre: String,
    val language: String,
    val mood: MoodCategory,
    val durationMs: Long,
    val releaseDate: String,
    val bpm: Int,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUrl: String? = null,
    @androidx.annotation.RawRes val rawAudioRes: Int? = null,
    val streamUrl: String? = null,
    val videoUrl: String? = null,
    val youtubeVideoId: String? = null,
    val isVideoTrack: Boolean = false,
    val isLocalFile: Boolean = false,
    val qualityBadge: String = "",
    val isExplicit: Boolean = false,
    val isAvailable: Boolean = true,
    val description: String = "",
    val rightsStatus: StreamingRightsStatus = StreamingRightsStatus.LICENSED_PROVIDER,
    val isNewRelease: Boolean = false,
    val isTrending: Boolean = false,
    val chartRank: Int? = null,
    val lyrics: List<LyricLine> = emptyList(),
    val lyricsSource: String = ""
)

data class ArtistProfile(
    val id: String,
    val name: String,
    val primaryGenre: String,
    val region: String,
    val biography: String,
    @DrawableRes val portraitRes: Int,
    val portraitUrl: String? = null,
    val isVerifiedIndependent: Boolean = true,
    val relatedArtistIds: List<String> = emptyList()
)

data class AlbumRecord(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val releaseDate: String,
    val genre: String,
    val isSingle: Boolean = false,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUrl: String? = null
)

data class PlaylistRecord(
    val id: String,
    val title: String,
    val description: String,
    val ownerName: String,
    val isPublic: Boolean = true,
    val isEditorial: Boolean = false,
    @DrawableRes val artworkRes: Int? = null,
    val artworkUri: String? = null,
    val trackIds: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class DownloadRecord(
    val trackId: String,
    val localPath: String,
    val status: DownloadStatus,
    val progress: Float = 0f,
    val bytesSize: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUri: String? = null,
    val accountMode: String = "Firebase",
    val favoriteGenres: List<String> = listOf("Bollywood", "Punjabi", "Pop", "Lo-Fi"),
    val createdAt: Long = System.currentTimeMillis()
)

data class UserPreferences(
    val onboardingCompleted: Boolean = true,
    val darkImmersivePlayer: Boolean = true,
    val audioQuality: AudioQualityTier = AudioQualityTier.HIGH,
    val videoQuality: VideoQualityTier = VideoQualityTier.AUTO,
    val defaultSource: String = "AUDIO",
    val autoFetchLyrics: Boolean = true,
    val autoSlideCharts: Boolean = true,
    val eqEnabled: Boolean = true,
    val equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val customEqBands: List<Int> = List(5) { 0 },
    val slowedReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.35f,
    val bassBoostLevel: Float = 0.25f,
    val virtualizerLevel: Float = 0.0f,
    val playbackPitch: Float = 1.0f,
    val crossfadeSeconds: Int = 2,
    val gaplessPlayback: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val allowExplicitContent: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val language: String = "English",
    val notifyNewReleases: Boolean = true,
    val notifyArtists: Boolean = true,
    val notifyPlaylists: Boolean = true,
    val musicRemindersEnabled: Boolean = true,
    val notificationPermissionAsked: Boolean = false,
    val privateSession: Boolean = false,
    val personalizedAdsConsent: Boolean = false,
    val downloadWifiOnly: Boolean = true
)

data class PlayerUiState(
    val currentTrack: Track? = null,
    val playingFromLabel: String = "Trubble Discover",
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val eqEnabled: Boolean = true,
    val slowedReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.35f,
    val bassBoostLevel: Float = 0.25f,
    val virtualizerLevel: Float = 0.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepTimerEndOfTrack: Boolean = false,
    val isLoadingLyrics: Boolean = false,
    val lyricsIsSynced: Boolean = false,
    val lyricsError: String? = null,
    val isVideoMode: Boolean = false,
    val isLoadingVideo: Boolean = false,
    val activeVideoUrl: String? = null,
    val activeYoutubeVideoId: String? = null,
    val playbackError: String? = null
)

data class SavedPlaybackState(
    val currentTrack: Track,
    val queue: List<Track>,
    val currentIndex: Int,
    val playingFromLabel: String,
    val positionMs: Long,
    val durationMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class PlusPlan(
    val productId: String,
    val title: String,
    val billingPeriodLabel: String,
    val fallbackPriceLabel: String,
    val savingsNote: String? = null,
    val livePlayStorePrice: String? = null,
    val isAvailableInPlayConsole: Boolean = false
)

data class SubscriptionState(
    val isVerifiedPlus: Boolean = false,
    val status: SubscriptionVerificationStatus = SubscriptionVerificationStatus.FREE,
    val activeProductId: String? = null,
    val renewalInfo: String = "Free Forever · Zero Login",
    val isBillingConnected: Boolean = false,
    val statusMessage: String = "Trubble runs completely keyless and login-free.",
    val rewardedAdFreeUntilMs: Long = 0L
) {
    val isAdFreeSession: Boolean
        get() = true
}

data class ListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val topGenre: String = "—",
    val topArtistName: String = "—",
    val topTracks: List<Pair<Track, Int>> = emptyList(),
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val genreBreakdown: List<Pair<String, Int>> = emptyList(),
    val likedCount: Int = 0,
    val playlistCount: Int = 0,
    val offlineCount: Int = 0,
    val videosWatchedCount: Int = 0,
    val discoveredArtistsCount: Int = 0,
    val streakDays: Int = 1,
    val mostActiveTimeOfDay: String = "Late Night"
)
