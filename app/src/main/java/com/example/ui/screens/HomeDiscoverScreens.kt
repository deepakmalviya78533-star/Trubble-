package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArtistProfile
import com.example.data.model.HeroChartCard
import com.example.data.model.PlayerUiState
import com.example.data.model.Track
import com.example.data.provider.OnlineMusicRepository
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.ShimmerTrackRow
import com.example.ui.components.TrackListItem
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import com.example.viewmodel.TrubbleUiState
import java.util.Calendar

/**
 * 1:1 Spotify-Layout Home Screen styled in Trubble's Obsidian AMOLED (#09090B)
 * + Charcoal Slate (#121216) + Electric Indigo (#6366F1) & Vivid Violet (#818CF8) palette.
 *
 * - Dynamic greeting ("Good Morning / Good Afternoon / Good Evening") + Notification bell + Settings gear
 * - Spotify horizontal filter chips: All, Music, Bollywood, Punjabi, Lo-Fi
 * - 2-Column "Jump Back In" Quick Grid (6 compact horizontal cards for instant 1-tap playback)
 * - Strictly Deduplicated Carousels (global `usedTrackIds` enforced so ZERO tracks repeat across sections):
 *   1. Made For You (Daily Mixes)
 *   2. Trending Right Now
 *   3. Popular Artists (circular avatars)
 *   4. New Releases
 *   5. Moods & Vibes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    isRefreshing: Boolean,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayHeroChart: (HeroChartCard) -> Unit,
    onSelectMoodChip: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenSeeAll: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshCatalogue: () -> Unit,
    onPullToRefresh: () -> Unit,
    onTrackOptions: (Track) -> Unit,
    onTriggerNotification: () -> Unit = {}
) {
    val home = uiState.homeFeed
    val selectedChip = uiState.selectedHomeMood
    val greeting = remember { resolveTimeGreeting() }

    // Global strict deduplication ledger across every section on Home
    val deduplicatedSections = remember(
        uiState.recentlyPlayed,
        home.trendingNow,
        home.songMixes,
        home.newReleases,
        home.indiasBiggestHits,
        home.punjabiHits,
        home.globalHits,
        home.lofiChill,
        home.lateNightVibes,
        home.workoutHits
    ) {
        val usedTrackIds = LinkedHashSet<String>()
        val usedKeys = LinkedHashSet<String>()

        fun claim(source: List<Track>, max: Int): List<Track> {
            val out = mutableListOf<Track>()
            for (t in source) {
                val normKey = "${t.title.lowercase().trim()}|${t.artistName.substringBefore(",").lowercase().trim()}"
                if (usedTrackIds.add(t.id) && usedKeys.add(normKey)) {
                    out.add(t)
                    if (out.size >= max) break
                }
            }
            return out
        }

        // 1) 6-card Jump Back In Quick Grid (recently played prioritized, filled from top mixes/hits)
        val jumpBackIn = claim(
            uiState.recentlyPlayed + home.indiasBiggestHits + home.trendingNow + home.newReleases,
            6
        )
        // 2) Made For You (Daily Mixes)
        val madeForYou = claim(
            home.songMixes + home.indiasBiggestHits + home.globalHits,
            8
        )
        // 3) Trending Right Now
        val trendingNow = claim(
            home.trendingNow + home.punjabiHits + home.globalHits,
            10
        )
        // 4) New Releases
        val newReleases = claim(
            home.newReleases + home.globalHits + home.indiasBiggestHits,
            10
        )
        // 5) Moods & Vibes (Lo-Fi, Late Night, Workout)
        val moodsAndVibes = claim(
            home.lofiChill + home.lateNightVibes + home.workoutHits + home.punjabiHits,
            10
        )

        DeduplicatedHomeSections(
            jumpBackIn = jumpBackIn,
            madeForYou = madeForYou,
            trendingNow = trendingNow,
            newReleases = newReleases,
            moodsAndVibes = moodsAndVibes
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullToRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 176.dp)
        ) {
            // 1. Spotify Top Header: Greeting + Trubble Mark + Notification Bell + Settings Gear
            item(key = "home_top_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ElectricIndigo.copy(alpha = 0.22f),
                                    IndigoGlowTint.copy(alpha = 0.12f),
                                    ObsidianBg
                                )
                            )
                        )
                        .trubbleTopSafePadding(extraTop = 12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TrubbleLogoMark(size = 34.dp)
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    color = PureSnow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onTriggerNotification,
                                    shape = CircleShape,
                                    color = CharcoalSlate.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .tactilePressScale(0.92f)
                                        .testTag("home_notifications_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Notifications,
                                            contentDescription = "Notifications",
                                            tint = PureSnow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onOpenSettings,
                                    shape = CircleShape,
                                    color = CharcoalSlate.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .tactilePressScale(0.92f)
                                        .testTag("home_settings_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Settings",
                                            tint = PureSnow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Spotify Filter Chips: All, Music, Bollywood, Punjabi, Lo-Fi
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(OnlineMusicRepository.homeMoodChips, key = { it }) { chip ->
                                val isSelected = chip == selectedChip
                                Surface(
                                    onClick = { onSelectMoodChip(chip) },
                                    shape = CircleShape,
                                    color = if (isSelected) ElectricIndigo else SoftGraphite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) VividViolet.copy(alpha = 0.65f) else ObsidianBorder
                                    ),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .tactilePressScale(0.94f)
                                        .testTag("home_chip_${chip.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = chip,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) PureSnow else PureSnow.copy(alpha = 0.86f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Filter Chip Feed (when Bollywood / Punjabi / Lo-Fi / Music is tapped)
            if (selectedChip != "All") {
                val filtered = uiState.moodTracksCache[selectedChip].orEmpty()
                val isLoadingChip = uiState.loadingMood == selectedChip

                item(key = "chip_header_$selectedChip") {
                    EditorialSectionHeader(
                        title = "$selectedChip Picks",
                        actionLabel = "Clear",
                        onActionClick = { onSelectMoodChip("All") }
                    )
                }

                if (isLoadingChip && filtered.isEmpty()) {
                    item(key = "chip_shimmer") {
                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                            repeat(6) { ShimmerTrackRow() }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item(key = "chip_empty") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Loading $selectedChip tracks",
                            subtitle = "Pull down or tap retry to refresh.",
                            actionLabel = "Retry",
                            onAction = { onSelectMoodChip(selectedChip) }
                        )
                    }
                } else {
                    items(filtered, key = { "chip_${selectedChip}_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isPlayingThis = playerState.currentTrack?.id == track.id,
                            isCurrentlyPlaying = playerState.isPlaying,
                            isLiked = uiState.likedTrackIds.contains(track.id),
                            onClick = { onPlayTrack(track, filtered, "$selectedChip · Trubble") },
                            onMoreClick = { onTrackOptions(track) }
                        )
                    }
                }
            } else {
                // Loading Skeletons on cold start
                if (home.isLoading && deduplicatedSections.jumpBackIn.isEmpty()) {
                    item(key = "home_loading_grid") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            repeat(3) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CharcoalSlate)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "home_loading_row_1") {
                        Spacer(Modifier.height(14.dp))
                        SpotifyShimmerCardRow()
                    }
                    item(key = "home_loading_row_2") {
                        Spacer(Modifier.height(18.dp))
                        SpotifyShimmerCardRow()
                    }
                } else if (deduplicatedSections.jumpBackIn.isEmpty() && !home.errorMessage.isNullOrBlank()) {
                    item(key = "home_error_state") {
                        EditorialEmptyState(
                            icon = Icons.Rounded.WifiOff,
                            title = "Unable to load music feed",
                            subtitle = home.errorMessage ?: "Check your internet connection and retry.",
                            actionLabel = "Retry Now",
                            onAction = onRefreshCatalogue
                        )
                    }
                } else {
                    // 3. Spotify 2-Column "Jump Back In" 6-Card Quick Grid
                    if (deduplicatedSections.jumpBackIn.isNotEmpty()) {
                        item(key = "jump_back_in_grid") {
                            Spacer(Modifier.height(6.dp))
                            SpotifyJumpBackInGrid(
                                tracks = deduplicatedSections.jumpBackIn,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                onPlay = { track ->
                                    onPlayTrack(track, deduplicatedSections.jumpBackIn, "Jump Back In")
                                }
                            )
                        }
                    }

                    // 4. Carousel 1: Made For You (Daily Mixes)
                    item(key = "section_made_for_you") {
                        Spacer(Modifier.height(22.dp))
                        EditorialSectionHeader(
                            title = "Made For You",
                            actionLabel = "Refresh",
                            onActionClick = onRefreshCatalogue
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(OnlineMusicRepository.heroCharts, key = { it.id }) { chart ->
                                val previewArt = home.heroChartTracks[chart.id]?.firstOrNull()?.artworkUrl
                                    ?: deduplicatedSections.madeForYou.getOrNull(
                                        OnlineMusicRepository.heroCharts.indexOf(chart)
                                    )?.artworkUrl
                                SpotifyDailyMixCard(
                                    chart = chart,
                                    artworkUrl = previewArt,
                                    onClick = { onPlayHeroChart(chart) }
                                )
                            }
                            items(deduplicatedSections.madeForYou, key = { "mfy_${it.id}" }) { track ->
                                SpotifySquareTrackCard(
                                    track = track,
                                    isCurrent = playerState.currentTrack?.id == track.id,
                                    isPlaying = playerState.isPlaying,
                                    onClick = {
                                        onPlayTrack(track, deduplicatedSections.madeForYou, "Made For You")
                                    }
                                )
                            }
                        }
                    }

                    // 5. Carousel 2: Trending Right Now
                    if (deduplicatedSections.trendingNow.isNotEmpty()) {
                        item(key = "section_trending_now") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "Trending Right Now",
                                actionLabel = "See all",
                                onActionClick = { onOpenSeeAll("trending") }
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(deduplicatedSections.trendingNow, key = { "tr_${it.id}" }) { track ->
                                    SpotifySquareTrackCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        isPlaying = playerState.isPlaying,
                                        onClick = {
                                            onPlayTrack(
                                                track,
                                                deduplicatedSections.trendingNow,
                                                "Trending Right Now"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 6. Carousel 3: Popular Artists (Spotify Circular Avatars)
                    if (uiState.artists.isNotEmpty()) {
                        item(key = "section_popular_artists") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "Popular Artists"
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(uiState.artists.take(12), key = { "pop_art_${it.id}" }) { artist ->
                                    SpotifyCircularArtistCard(
                                        artist = artist,
                                        onClick = { onOpenArtist(artist.id) }
                                    )
                                }
                            }
                        }
                    }

                    // 7. Carousel 4: New Releases
                    if (deduplicatedSections.newReleases.isNotEmpty()) {
                        item(key = "section_new_releases") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "New Releases",
                                actionLabel = "See all",
                                onActionClick = { onOpenSeeAll("new_releases") }
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(deduplicatedSections.newReleases, key = { "new_${it.id}" }) { track ->
                                    SpotifySquareTrackCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        isPlaying = playerState.isPlaying,
                                        onClick = {
                                            onPlayTrack(
                                                track,
                                                deduplicatedSections.newReleases,
                                                "New Releases"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 8. Carousel 5: Moods & Vibes
                    if (deduplicatedSections.moodsAndVibes.isNotEmpty()) {
                        item(key = "section_moods_vibes") {
                            Spacer(Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "Moods & Vibes",
                                actionLabel = "Explore",
                                onActionClick = onOpenSearch
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(deduplicatedSections.moodsAndVibes, key = { "mood_${it.id}" }) { track ->
                                    SpotifySquareTrackCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        isPlaying = playerState.isPlaying,
                                        onClick = {
                                            onPlayTrack(
                                                track,
                                                deduplicatedSections.moodsAndVibes,
                                                "Moods & Vibes"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Pull-to-refresh subtle footer hint
                    item(key = "home_footer_refresh") {
                        Spacer(Modifier.height(22.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onRefreshCatalogue)
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = CoolZinc,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Pull down to refresh your mixes",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoolZinc
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class DeduplicatedHomeSections(
    val jumpBackIn: List<Track>,
    val madeForYou: List<Track>,
    val trendingNow: List<Track>,
    val newReleases: List<Track>,
    val moodsAndVibes: List<Track>
)

private fun resolveTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

/**
 * Exact Spotify 2-Column x 3-Row "Jump Back In" Quick Grid.
 * Compact horizontal cards with square left thumbnail and bold title for instant 1-tap play.
 */
@Composable
private fun SpotifyJumpBackInGrid(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlay: (Track) -> Unit
) {
    val rows = remember(tracks) { tracks.take(6).chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { track ->
                    val isActive = track.id == currentTrackId
                    Surface(
                        onClick = { onPlay(track) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) IndigoGlowTint else CharcoalSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) IndigoBorder else ObsidianBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .tactilePressScale(0.96f)
                            .testTag("jump_back_card_${track.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = track.artworkRes,
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(58.dp)
                                    .fillMaxHeight(),
                                cornerRadius = 0.dp
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 16.sp
                                ),
                                color = if (isActive) VividViolet else PureSnow,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            )
                            if (isActive && isPlaying) {
                                Box(modifier = Modifier.padding(end = 8.dp)) {
                                    AnimatedEqualizerBars(isPlaying = true, color = VividViolet)
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Spotify Daily Mix Card styled in Electric Indigo & Vivid Violet accent gradient.
 */
@Composable
private fun SpotifyDailyMixCard(
    chart: HeroChartCard,
    artworkUrl: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(152.dp)
            .tactilePressScale(0.96f)
            .clickable(onClick = onClick)
            .testTag("daily_mix_${chart.id}")
    ) {
        Box(
            modifier = Modifier
                .size(152.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ElectricIndigo.copy(alpha = 0.78f),
                            IndigoDeep.copy(alpha = 0.92f),
                            CharcoalSlate
                        )
                    )
                )
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                TrubbleArtwork(
                    artworkRes = com.example.R.drawable.img_trubble_editorial_vinyl,
                    artworkUrl = artworkUrl,
                    contentDescription = chart.title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 10.dp
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            }

            // Spotify-style top-left badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ElectricIndigo,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = chart.eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        letterSpacing = 0.7.sp
                    ),
                    color = PureSnow,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            // Bottom title + play circle
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = chart.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureSnow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = ElectricIndigo,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${chart.title}",
                            tint = PureSnow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Electric Indigo bottom accent stripe (Spotify Daily Mix signature bar)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(ElectricIndigo, VividViolet)))
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = chart.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = CoolZinc,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean Spotify Square Track Card (sharp 8dp corners, crisp title & artist subtext).
 */
@Composable
private fun SpotifySquareTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .tactilePressScale(0.96f)
            .clickable(onClick = onClick)
            .testTag("home_track_card_${track.id}")
    ) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CharcoalSlate)
        ) {
            TrubbleArtwork(
                artworkRes = track.artworkRes,
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 10.dp
            )
            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = ElectricIndigo,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPlaying) {
                            AnimatedEqualizerBars(isPlaying = true, color = PureSnow)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Resume",
                                tint = PureSnow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isCurrent) VividViolet else PureSnow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track.artistName,
            style = MaterialTheme.typography.bodySmall,
            color = CoolZinc,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Spotify Circular Artist Avatar Card.
 */
@Composable
private fun SpotifyCircularArtistCard(
    artist: ArtistProfile,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(124.dp)
            .tactilePressScale(0.95f)
            .clickable(onClick = onClick)
            .testTag("home_artist_${artist.id}")
    ) {
        Surface(
            shape = CircleShape,
            color = CharcoalSlate,
            border = BorderStroke(1.5.dp, ObsidianBorder),
            modifier = Modifier.size(120.dp)
        ) {
            TrubbleArtwork(
                artworkRes = artist.portraitRes,
                artworkUrl = artist.portraitUrl,
                contentDescription = artist.name,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 60.dp
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = PureSnow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Artist",
            style = MaterialTheme.typography.labelSmall,
            color = CoolZinc,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SpotifyShimmerCardRow() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(4) {
            Column(modifier = Modifier.width(148.dp)) {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CharcoalSlate)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SoftGraphite)
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CharcoalSlate)
                )
            }
        }
    }
}
