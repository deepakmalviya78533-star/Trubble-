package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.PlayerUiState
import com.example.data.model.Track
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.TrackListItem
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.PureSnow
import com.example.viewmodel.TrubbleUiState

@Composable
fun SectionSeeAllScreen(
    sectionKey: String,
    uiState: TrubbleUiState,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onPlayAll: (List<Track>, Boolean, String) -> Unit,
    onTrackOptions: (Track) -> Unit
) {
    val (title, tracks) = remember(sectionKey, uiState) {
        when (sectionKey) {
            "recently_played" -> "Recently Played" to uiState.recentlyPlayed
            "new_releases" -> "New Releases" to uiState.homeFeed.newReleases
            "trending_now" -> "Trending Now" to uiState.homeFeed.trendingNow
            "india_hits" -> "India's Biggest Hits" to uiState.homeFeed.indiasBiggestHits
            "punjabi_hits" -> "Punjabi Hits" to uiState.homeFeed.punjabiHits
            "global_hits" -> "Global Viral" to uiState.homeFeed.globalHits
            "late_night" -> "Late Night Vibes" to uiState.homeFeed.lateNightVibes
            "workout" -> "Workout" to uiState.homeFeed.workoutHits
            "lofi" -> "Lo-Fi" to uiState.homeFeed.lofiChill
            else -> "Discover" to uiState.homeFeed.trendingNow
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item(key = "see_all_top") {
            EditorialTopBar(
                title = title,
                subtitle = "${tracks.size} songs",
                onBack = onBack
            )
        }
        if (tracks.isEmpty()) {
            item(key = "see_all_empty") {
                EditorialEmptyState(
                    icon = Icons.Rounded.MusicNote,
                    title = "Nothing here yet",
                    subtitle = "Explore Discover or Search to find songs."
                )
            }
        } else {
            item(key = "see_all_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(tracks, false, title) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = PureSnow),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play All", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(tracks, true, title) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            itemsIndexed(tracks, key = { _, t -> "see_${sectionKey}_${t.id}" }) { idx, track ->
                StaggeredEntrance(index = idx) {
                    TrackListItem(
                        track = track,
                        isPlayingThis = playerState.currentTrack?.id == track.id,
                        isCurrentlyPlaying = playerState.isPlaying,
                        isLiked = track.id in uiState.likedTrackIds,
                        downloadStatus = uiState.downloads[track.id]?.status ?: DownloadStatus.NOT_DOWNLOADED,
                        indexNumber = idx + 1,
                        onClick = { onPlayTrack(track, tracks, title) },
                        onMoreClick = { onTrackOptions(track) }
                    )
                }
            }
        }
    }
}
