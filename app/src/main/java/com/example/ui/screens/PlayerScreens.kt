package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DownloadStatus
import com.example.data.model.EqualizerPreset
import com.example.data.model.PlayerUiState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.model.UserPreferences
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.AnimatedHeartButton
import com.example.ui.components.DynamicAlbumArtBackdrop
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.IsolatedPlaybackSeekbar
import com.example.ui.components.LyricsCardTheme
import com.example.ui.components.LyricsShareCardExporter
import com.example.ui.components.SleekBlueSeekBar
import com.example.ui.components.TrubbleArtwork
import com.example.ui.components.formatDuration
import com.example.ui.components.tactilePressScale
import com.example.ui.components.trubbleTopSafePadding
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CloudBlue
import com.example.ui.theme.CloudBlueBorder
import com.example.ui.theme.CloudBlueBright
import com.example.ui.theme.CloudBlueDeep
import com.example.ui.theme.CloudBlueSoftWash
import com.example.ui.theme.CloudBlueTint
import com.example.ui.theme.CloudGlassSheetBg
import com.example.ui.theme.CloudHairline
import com.example.ui.theme.CloudSurfaceCool
import com.example.ui.theme.CloudWhiteBg
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.EditorialError
import com.example.ui.theme.EditorialErrorTint
import com.example.ui.theme.EditorialSuccess
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.IndigoSoftWash
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDivider
import com.example.ui.theme.PureSnow
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SlateCoolGrey
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftGraphite
import com.example.ui.theme.VividViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    preferences: UserPreferences,
    isLiked: Boolean,
    downloadStatus: DownloadStatus,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadOrRemove: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPlaybackPitch: (Float) -> Unit,
    onResetSpeedAndPitch: () -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onShareTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRetryPlayback: () -> Unit,
    onOpenOptions: (Track) -> Unit
) {
    val track = playerState.currentTrack
    if (track == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            EditorialTopBar(title = "Now Playing", onBack = onBack)
            EditorialEmptyState(
                icon = Icons.Rounded.GraphicEq,
                title = "Nothing playing yet",
                subtitle = "Pick any song from Home or Explore to start listening.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        }
        return
    }

    var swipeDelta by remember { mutableFloatStateOf(0f) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var upNextDragY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val artScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1.0f else 0.92f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "player_art_scale"
    )
    val glowScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1.08f else 0.86f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "player_glow_scale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 0.42f else 0.16f,
        animationSpec = tween(420),
        label = "player_glow_alpha"
    )
    val animatedSwipeOffsetX by animateFloatAsState(
        targetValue = (swipeDelta * 0.38f).coerceIn(-100f, 100f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "player_art_swipe_x"
    )
    val animatedDismissY by animateFloatAsState(
        targetValue = dismissDragY.coerceIn(0f, 420f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
        label = "player_dismiss_y"
    )
    val dismissScale = (1f - (animatedDismissY / 1600f)).coerceIn(0.92f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .graphicsLayer {
                translationY = animatedDismissY
                scaleX = dismissScale
                scaleY = dismissScale
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dismissDragY > 170f) {
                            onBack()
                        }
                        dismissDragY = 0f
                    },
                    onDragCancel = { dismissDragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f || dismissDragY > 0f) {
                            dismissDragY = (dismissDragY + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
            .testTag("full_player_screen")
    ) {
        // Lightweight static Obsidian-to-Indigo backdrop (zero GPU blur, zero infinite loops)
        DynamicAlbumArtBackdrop(
            artworkUrl = track.artworkUrl,
            artworkRes = track.artworkRes,
            isPlaying = playerState.isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .trubbleTopSafePadding(extraTop = 12.dp)
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Spotify Top Header Bar ("PLAYING FROM...")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = CharcoalSlate.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .tactilePressScale(0.92f)
                        .testTag("player_collapse_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse Player",
                            tint = PureSnow,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = CoolZinc
                    )
                    Text(
                        text = playerState.playingFromLabel.ifBlank { "Trubble Radio" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureSnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = { onOpenOptions(track) },
                    shape = CircleShape,
                    color = CharcoalSlate.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .tactilePressScale(0.92f)
                        .testTag("player_options_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = PureSnow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 2. Large Sharp Rounded Square Album Artwork (swipe Next/Prev + double-tap Like burst)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                // Lightweight GPU-only radial indigo glow behind cover art (zero real-time blur)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                            alpha = glowAlpha
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ElectricIndigo.copy(alpha = 0.55f),
                                    VividViolet.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSlate,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                            translationX = animatedSwipeOffsetX
                            rotationZ = (animatedSwipeOffsetX / 36f).coerceIn(-3f, 3f)
                        }
                        .pointerInput(track.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (swipeDelta < -85f) onNext()
                                    else if (swipeDelta > 85f) onPrevious()
                                    swipeDelta = 0f
                                },
                                onDragCancel = { swipeDelta = 0f },
                                onHorizontalDrag = { _, dragAmount -> swipeDelta += dragAmount }
                            )
                        }
                        .pointerInput(track.id, isLiked) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (!isLiked) onToggleLike()
                                    showHeartBurst = true
                                }
                            )
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        TrubbleArtwork(
                            artworkRes = track.artworkRes,
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 18.dp
                        )

                        this@Column.AnimatedVisibility(
                            visible = showHeartBurst,
                            enter = scaleIn(
                                initialScale = 0.45f,
                                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)
                            ) + fadeIn(tween(120)),
                            exit = scaleOut(targetScale = 1.25f, animationSpec = tween(220)) + fadeOut(tween(220))
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ObsidianBg.copy(alpha = 0.72f),
                                border = BorderStroke(1.5.dp, VividViolet.copy(alpha = 0.7f)),
                                modifier = Modifier.size(86.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Liked",
                                        tint = VividViolet,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional clean retry card ONLY if playback failed
            if (!playerState.playbackError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EditorialErrorTint,
                    border = BorderStroke(1.dp, EditorialError.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = playerState.playbackError,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureSnow,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = onRetryPlayback,
                            shape = CircleShape,
                            color = ElectricIndigo
                        ) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureSnow,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 3. Controls Cluster matching image_8.png
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureSnow,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = track.artistName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CoolZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenArtist(track.artistId) }
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onDownloadOrRemove,
                        modifier = Modifier.size(44.dp).testTag("player_download_button")
                    ) {
                        Icon(
                            imageVector = if (downloadStatus == DownloadStatus.COMPLETED) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                            contentDescription = if (downloadStatus == DownloadStatus.COMPLETED) "Downloaded" else "Save Offline",
                            tint = if (downloadStatus == DownloadStatus.COMPLETED) EditorialSuccess else CoolZinc,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    AnimatedHeartButton(
                        isLiked = isLiked,
                        onClick = onToggleLike,
                        iconSize = 25.dp,
                        testTag = "player_like_button"
                    )
                }

                Spacer(Modifier.height(10.dp))

                IsolatedPlaybackSeekbar(
                    positionMsFlow = positionMsFlow,
                    durationMs = playerState.durationMs,
                    onSeek = onSeek
                )

                Spacer(Modifier.height(12.dp))

                // Primary Playback Row (Shuffle, Prev, 68dp Electric Indigo Play/Pause, Next, Repeat)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.size(48.dp).tactilePressScale(0.92f).testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playerState.shuffleEnabled) VividViolet else CoolZinc,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.size(52.dp).tactilePressScale(0.90f).testTag("player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = PureSnow,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Surface(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        color = ElectricIndigo,
                        modifier = Modifier
                            .size(68.dp)
                            .tactilePressScale(0.92f)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = ElectricIndigo.copy(alpha = 0.45f),
                                spotColor = ElectricIndigo.copy(alpha = 0.55f)
                            )
                            .testTag("player_play_pause_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(VividViolet, ElectricIndigo, IndigoDeep)))
                        ) {
                            if (playerState.isBuffering) {
                                CircularProgressIndicator(
                                    color = PureSnow,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                AnimatedContent(
                                    targetState = playerState.isPlaying,
                                    transitionSpec = {
                                        (scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140)))
                                            .togetherWith(scaleOut(tween(110)) + fadeOut(tween(110)))
                                    },
                                    label = "play_pause_morph"
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playing) "Pause" else "Play",
                                        tint = PureSnow,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(52.dp).tactilePressScale(0.90f).testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = PureSnow,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.size(48.dp).tactilePressScale(0.92f).testTag("player_repeat_button")
                    ) {
                        val repeatIcon = if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat",
                            tint = if (playerState.repeatMode != RepeatMode.OFF) VividViolet else CoolZinc,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Prominent Lyrics Pill + Compact Utility Row matching image_8.png
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val speedActive = playerState.slowedReverbEnabled ||
                        kotlin.math.abs(playerState.playbackSpeed - 1.0f) > 0.02f ||
                        kotlin.math.abs(playerState.playbackPitch - 1.0f) > 0.02f
                    PlayerUtilityChip(
                        icon = Icons.Rounded.Speed,
                        label = if (playerState.slowedReverbEnabled) "Slow" else "${"%.2f".format(playerState.playbackSpeed).trimEnd('0').trimEnd('.')}x",
                        active = speedActive,
                        onClick = { showSpeedSheet = true },
                        testTag = "player_speed_button"
                    )

                    val sleepActive = playerState.sleepTimerRemainingMs > 0L || playerState.sleepTimerEndOfTrack
                    PlayerUtilityChip(
                        icon = Icons.Outlined.Bedtime,
                        label = when {
                            playerState.sleepTimerEndOfTrack -> "End"
                            playerState.sleepTimerRemainingMs > 0L -> formatSleepBadge(playerState.sleepTimerRemainingMs)
                            else -> "Sleep"
                        },
                        active = sleepActive,
                        onClick = onOpenSleepTimer,
                        testTag = "player_sleep_button"
                    )

                    // Centerpiece Glowing "Lyrics" Pill matching image_8.png
                    Surface(
                        onClick = onOpenLyrics,
                        shape = CircleShape,
                        color = IndigoGlowTint,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .tactilePressScale(0.94f)
                            .testTag("player_lyrics_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Lyrics",
                                tint = VividViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureSnow
                            )
                        }
                    }

                    PlayerUtilityChip(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        active = false,
                        onClick = { onShareTrack(track) },
                        testTag = "player_share_button"
                    )

                    PlayerUtilityChip(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Queue",
                        active = false,
                        onClick = { showQueueSheet = true },
                        testTag = "player_queue_button"
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Interactive Swipe-Up "Up Next" Handle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showQueueSheet = true }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (upNextDragY < -36f) showQueueSheet = true
                                    upNextDragY = 0f
                                },
                                onVerticalDrag = { _, dragAmount -> upNextDragY += dragAmount }
                            )
                        }
                        .padding(vertical = 6.dp)
                        .testTag("player_up_next_handle"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(ObsidianBorder)
                    )
                    Spacer(Modifier.height(5.dp))
                    val nextTrack = playerState.queue.getOrNull(playerState.currentIndex + 1)
                    Text(
                        text = if (nextTrack != null) "Up Next · ${nextTrack.title}" else "Up Next",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CoolZinc,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 5. Spotify-Style Inline Live Lyrics Card (tapping expands into full-screen LyricsScreen)
                SpotifyInlineLyricsCard(
                    playerState = playerState,
                    positionMsFlow = positionMsFlow,
                    onExpandFullLyrics = onOpenLyrics
                )
            }
        }
    }

    // Enhanced Playback Speed, Pitch & 1-Tap Slowed + Reverb Pure White Modal Sheet
    if (showSpeedSheet) {
        val speedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = speedSheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp)
                    .testTag("speed_pitch_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Speed, Pitch & Vibes",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "Fine-tune tempo, pitch, or 1-tap Slowed + Reverb.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateCoolGrey
                        )
                    }
                    Surface(
                        onClick = { onResetSpeedAndPitch() },
                        shape = CircleShape,
                        color = CloudBlueTint,
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.testTag("reset_speed_pitch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = CloudBlueDeep, modifier = Modifier.size(16.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 1-Tap Slowed + Reverb Card (0.85x speed + 0.88x pitch + Android PresetReverb)
                Surface(
                    onClick = { onToggleSlowedReverb(!playerState.slowedReverbEnabled) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (playerState.slowedReverbEnabled) CloudBlueTint else PureWhiteSurface,
                    border = BorderStroke(1.5.dp, if (playerState.slowedReverbEnabled) CloudBlue else CloudHairline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slowed_reverb_toggle_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (playerState.slowedReverbEnabled) CloudBlue else CloudBlueSoftWash,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (playerState.slowedReverbEnabled) PureSnow else CloudBlueDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Slowed + Reverb",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (playerState.slowedReverbEnabled) CloudBlueDeep else SlateInk
                                )
                                Text(
                                    text = "0.85x tempo · 0.88x warm pitch · Hall reverb",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey
                                )
                            }
                        }
                        Switch(
                            checked = playerState.slowedReverbEnabled,
                            onCheckedChange = onToggleSlowedReverb,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Speed Slider (0.5x - 2.0x)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, CloudHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Playback Speed", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
                                Text("${"%.2f".format(playerState.playbackSpeed)}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                            }
                            Slider(
                                value = playerState.playbackSpeed.coerceIn(0.5f, 2.0f),
                                onValueChange = { newSpeed ->
                                    if (playerState.slowedReverbEnabled) onToggleSlowedReverb(false)
                                    onSetPlaybackSpeed((kotlin.math.round(newSpeed * 20f) / 20f).coerceIn(0.5f, 2.0f))
                                },
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val quickSpeeds = listOf(0.75f, 0.85f, 1.0f, 1.25f, 1.5f, 2.0f)
                                items(quickSpeeds) { sp ->
                                    val selected = kotlin.math.abs(playerState.playbackSpeed - sp) < 0.03f && !playerState.slowedReverbEnabled
                                    Surface(
                                        onClick = {
                                            if (playerState.slowedReverbEnabled) onToggleSlowedReverb(false)
                                            onSetPlaybackSpeed(sp)
                                        },
                                        shape = CircleShape,
                                        color = if (selected) CloudBlueTint else CloudWhiteBg,
                                        border = BorderStroke(1.dp, if (selected) CloudBlueBorder else CloudSurfaceCool)
                                    ) {
                                        Text(
                                            text = "${"%.2f".format(sp).trimEnd('0').trimEnd('.')}x",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                            color = if (selected) CloudBlueDeep else SlateCoolGrey,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = CloudHairline)

                        // Pitch Slider (0.75x - 1.25x)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pitch Shift", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
                                Text("${"%.2f".format(playerState.playbackPitch)}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                            }
                            Slider(
                                value = playerState.playbackPitch.coerceIn(0.75f, 1.25f),
                                onValueChange = { newPitch ->
                                    onSetPlaybackPitch((kotlin.math.round(newPitch * 20f) / 20f).coerceIn(0.75f, 1.25f))
                                },
                                valueRange = 0.75f..1.25f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedButton(
                    onClick = {
                        showSpeedSheet = false
                        onOpenEqualizer()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CloudBlueBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open 16-Mode Equalizer & Bass Boost", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Swipe-Up Pure White Queue Modal Sheet
    if (showQueueSheet) {
        val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = queueSheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Up Next", style = MaterialTheme.typography.headlineSmall, color = SlateInk)
                        Text("${playerState.queue.size} songs in queue", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Auto-Play", style = MaterialTheme.typography.labelLarge, color = SlateCoolGrey)
                        Switch(
                            checked = preferences.autoplayEnabled,
                            onCheckedChange = onToggleAutoplay,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }
                HorizontalDivider(color = CloudHairline)
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(playerState.queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                        val isCurrent = idx == playerState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) CloudBlueSoftWash else Color.Transparent)
                                .clickable { onSkipToQueueIndex(idx) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(44.dp)) {
                                TrubbleArtwork(
                                    artworkRes = item.artworkRes,
                                    artworkUrl = item.artworkUrl,
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 10.dp
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PureWhiteSurface.copy(alpha = 0.80f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedEqualizerBars(isPlaying = playerState.isPlaying, color = CloudBlue)
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) CloudBlueDeep else SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, idx - 1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, idx + 1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isCurrent && playerState.queue.size > 1) {
                                IconButton(
                                    onClick = { onRemoveQueueItem(idx) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerUtilityChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(if (active) CloudBlueTint else Color.Transparent, tween(180), label = "util_bg")
    val tint by animateColorAsState(if (active) CloudBlueDeep else SlateCoolGrey, tween(180), label = "util_tint")
    Column(
        modifier = Modifier
            .tactilePressScale(0.93f)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun SpotifyInlineLyricsCard(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    onExpandFullLyrics: () -> Unit
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val lyrics = playerState.currentTrack?.lyrics.orEmpty()
    val activeIdx = remember(lyrics, positionMs, playerState.lyricsIsSynced) {
        if (lyrics.isEmpty()) -1
        else if (!playerState.lyricsIsSynced) 0
        else lyrics.indexOfLast { it.timestampMs <= positionMs + 180L }.coerceAtLeast(0)
    }

    Surface(
        onClick = onExpandFullLyrics,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, IndigoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(0.98f)
            .testTag("player_inline_lyrics_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ElectricIndigo.copy(alpha = 0.30f),
                            IndigoGlowTint.copy(alpha = 0.72f),
                            CharcoalSlate
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = VividViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Lyrics",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureSnow
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ObsidianBg.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = "Expand",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureSnow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            when {
                playerState.isLoadingLyrics -> {
                    Text(
                        text = "Syncing live lyrics...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PureSnow.copy(alpha = 0.75f)
                    )
                }
                lyrics.isEmpty() -> {
                    Text(
                        text = "Tap to load or search full lyrics for this song.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolZinc
                    )
                }
                else -> {
                    val startIdx = (activeIdx - 1).coerceAtLeast(0)
                    val previewLines = lyrics.subList(startIdx, (startIdx + 5).coerceAtMost(lyrics.size))
                    previewLines.forEachIndexed { offset, line ->
                        val actualIdx = startIdx + offset
                        val isCurrent = actualIdx == activeIdx
                        val isPast = actualIdx < activeIdx
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                                lineHeight = 27.sp
                            ),
                            color = when {
                                isCurrent -> PureSnow
                                isPast -> PureSnow.copy(alpha = 0.48f)
                                else -> PureSnow.copy(alpha = 0.78f)
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val sourceLabel = playerState.currentTrack?.lyricsSource.orEmpty()
            Text(
                text = if (sourceLabel.isNotBlank()) {
                    "$sourceLabel · Tap for full-screen tap-to-seek"
                } else {
                    "Tap for full-screen synced lyrics"
                },
                style = MaterialTheme.typography.labelSmall,
                color = CoolZinc
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    onBack: () -> Unit,
    onSeek: (Long) -> Unit,
    onRefreshLyrics: () -> Unit,
    onShowMessage: (String) -> Unit,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val track = playerState.currentTrack
    val lyrics = track?.lyrics.orEmpty()
    val isSyncedLyrics = remember(lyrics, playerState.lyricsIsSynced) {
        lyrics.isNotEmpty() && (playerState.lyricsIsSynced || lyrics.any { it.timestampMs >= 0L })
    }

    var showShareSheet by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf(LyricsCardTheme.CLOUD_WHITE) }
    val selectedLineIndices = remember(track?.id) { mutableStateListOf<Int>() }
    var latestActiveIndex by remember(track?.id) { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("lyrics_screen")
    ) {
        // Dim static Obsidian-to-Indigo vertical veil (zero GPU blur)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ElectricIndigo.copy(alpha = 0.26f),
                            IndigoGlowTint.copy(alpha = 0.42f),
                            ObsidianBg.copy(alpha = 0.96f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Compact Top Header matching image_8.png (mini artwork, title/artist, refresh, collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .trubbleTopSafePadding(extraTop = 12.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track != null) {
                    TrubbleArtwork(
                        artworkRes = track.artworkRes,
                        artworkUrl = track.artworkUrl,
                        contentDescription = track.title,
                        modifier = Modifier.size(46.dp),
                        cornerRadius = 11.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Lyrics",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureSnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!track?.artistName.isNullOrBlank()) {
                        Text(
                            text = track?.artistName.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolZinc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshLyrics,
                    modifier = Modifier.size(40.dp).testTag("lyrics_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, "Refresh Lyrics", tint = CoolZinc, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp).testTag("lyrics_back_button")
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Collapse Lyrics", tint = PureSnow, modifier = Modifier.size(28.dp))
                }
            }

            when {
                playerState.isLoadingLyrics && lyrics.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ElectricIndigo,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Finding lyrics...",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoolZinc
                            )
                        }
                    }
                }
                lyrics.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EditorialEmptyState(
                            icon = Icons.Outlined.Lyrics,
                            title = "Lyrics not available for this track",
                            subtitle = playerState.lyricsError ?: "We couldn't find lyrics right now. Tap Retry to search again.",
                            actionLabel = "Retry",
                            onAction = onRefreshLyrics
                        )
                    }
                }
                else -> {
                    IsolatedSyncedLyricsList(
                        lyrics = lyrics,
                        isSyncedLyrics = isSyncedLyrics,
                        positionMsFlow = positionMsFlow,
                        onActiveIndexChange = { latestActiveIndex = it },
                        onSeek = onSeek,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom Timeline Scrubber + Playback Controls Bar matching image_8.png
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.85f))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                IsolatedPlaybackSeekbar(
                    positionMsFlow = positionMsFlow,
                    durationMs = playerState.durationMs,
                    onSeek = onSeek,
                    compactLabels = true
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playerState.shuffleEnabled) VividViolet else CoolZinc,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", tint = PureSnow, modifier = Modifier.size(32.dp))
                    }
                    Surface(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        color = ElectricIndigo,
                        modifier = Modifier.size(58.dp).tactilePressScale(0.92f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(VividViolet, ElectricIndigo, IndigoDeep)))
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                tint = PureSnow,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipNext, "Next", tint = PureSnow, modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = {
                            if (lyrics.isNotEmpty()) {
                                if (selectedLineIndices.isEmpty()) {
                                    val start = latestActiveIndex.coerceAtLeast(0)
                                    val end = (start + 2).coerceAtMost(lyrics.lastIndex)
                                    for (i in start..end) selectedLineIndices.add(i)
                                }
                                showShareSheet = true
                            }
                        },
                        enabled = lyrics.isNotEmpty(),
                        modifier = Modifier.size(44.dp).testTag("share_lyrics_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share Lyrics Card",
                            tint = if (lyrics.isNotEmpty()) VividViolet else CoolZinc.copy(alpha = 0.4f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    if (showShareSheet && track != null && lyrics.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            sheetState = sheetState,
            containerColor = CloudGlassSheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            val chosenLines = selectedLineIndices.sorted().mapNotNull { lyrics.getOrNull(it)?.text }
                .ifEmpty { listOf(lyrics.first().text) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text("Create Lyrics Card", style = MaterialTheme.typography.headlineSmall, color = SlateInk)
                Text("Select up to 4 lines and pick a pastel theme.", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                Spacer(Modifier.height(14.dp))

                // Live Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(selectedTheme.previewStart, selectedTheme.previewEnd)))
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PureWhiteSurface,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrubbleArtwork(
                                    artworkRes = track.artworkRes,
                                    artworkUrl = track.artworkUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier.size(44.dp),
                                    cornerRadius = 11.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = SlateInk, maxLines = 1)
                                    Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey, maxLines = 1)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            chosenLines.forEach { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SlateInk,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "TRUBBLE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp
                                ),
                                color = CloudBlueDeep
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Theme Swatches
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LyricsCardTheme.entries) { theme ->
                        val active = theme == selectedTheme
                        Surface(
                            onClick = { selectedTheme = theme },
                            shape = CircleShape,
                            color = if (active) CloudBlueTint else PureWhiteSurface,
                            border = BorderStroke(1.5.dp, if (active) CloudBlue else CloudSurfaceCool)
                        ) {
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) CloudBlueDeep else SlateInk,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Select Lines (${selectedLineIndices.size}/4)", style = MaterialTheme.typography.labelLarge, color = SlateCoolGrey)
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lyrics.take(30).forEachIndexed { idx, line ->
                        val picked = idx in selectedLineIndices
                        Surface(
                            onClick = {
                                if (picked) selectedLineIndices.remove(idx)
                                else if (selectedLineIndices.size < 4) selectedLineIndices.add(idx)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) CloudBlueSoftWash else PureWhiteSurface,
                            border = BorderStroke(1.dp, if (picked) CloudBlueBorder else CloudHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (picked) CloudBlueDeep else SlateInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val ok = LyricsShareCardExporter.exportAndShare(context, track, chosenLines, selectedTheme, saveToPicturesOnly = true)
                                onShowMessage(if (ok) "Lyrics card saved to Pictures" else "Could not save image")
                                showShareSheet = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Save PNG", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = LyricsShareCardExporter.exportAndShare(context, track, chosenLines, selectedTheme, saveToPicturesOnly = false)
                                if (!ok) onShowMessage("Could not share card")
                                showShareSheet = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = PureSnow),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Share Card", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedSyncedLyricsList(
    lyrics: List<com.example.data.model.LyricLine>,
    isSyncedLyrics: Boolean,
    positionMsFlow: StateFlow<Long>,
    onActiveIndexChange: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val activeIndex = remember(lyrics, positionMs, isSyncedLyrics) {
        if (!isSyncedLyrics || lyrics.isEmpty()) -1
        else lyrics.indexOfLast { it.timestampMs in 0L..(positionMs + 280L) }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIndex, isSyncedLyrics) {
        if (isSyncedLyrics && activeIndex >= 0 && lyrics.isNotEmpty()) {
            onActiveIndexChange(activeIndex)
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(if (isSyncedLyrics) 18.dp else 12.dp),
        modifier = modifier
    ) {
        itemsIndexed(lyrics) { idx, line ->
            val isActive = isSyncedLyrics && idx == activeIndex
            val lineColor by animateColorAsState(
                targetValue = when {
                    isActive -> PureSnow
                    !isSyncedLyrics -> PureSnow.copy(alpha = 0.88f)
                    else -> CoolZinc.copy(alpha = 0.52f)
                },
                animationSpec = tween(200),
                label = "lyric_color"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isActive) ElectricIndigo.copy(alpha = 0.22f) else Color.Transparent)
                    .then(
                        if (isSyncedLyrics && line.timestampMs >= 0L) {
                            Modifier.clickable { onSeek(line.timestampMs) }
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = if (isSyncedLyrics) 10.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = line.text,
                    textAlign = TextAlign.Center,
                    style = when {
                        isActive -> MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        !isSyncedLyrics -> MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 30.sp
                        )
                        else -> MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    color = lineColor
                )
            }
        }
    }
}

fun formatSleepCountdown(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}

fun formatSleepBadge(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return if (totalSec >= 3600L) {
        "${totalSec / 3600L}h${(totalSec % 3600L) / 60L}m"
    } else {
        "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    playerState: PlayerUiState,
    onDismiss: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CloudGlassSheetBg,
        contentColor = SlateInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp)
                .testTag("sleep_timer_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Text(
                        text = "Includes a 10-second gentle volume fade-out",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateCoolGrey
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = CloudBlueTint,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Bedtime, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            SleepTimerContent(
                playerState = playerState,
                onSetMinutes = { mins -> onSetMinutes(mins); onDismiss() },
                onSetCustomDurationMs = { ms -> onSetCustomDurationMs(ms); onDismiss() },
                onExtendMinutes = onExtendMinutes,
                onSetEndOfTrack = { onSetEndOfTrack(); onDismiss() },
                onCancel = onCancel
            )
        }
    }
}

@Composable
fun SleepTimerScreen(
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("sleep_timer_screen")
    ) {
        EditorialTopBar(
            title = "Sleep Timer",
            subtitle = "Gently fades out audio over 10 seconds before pausing",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            SleepTimerContent(
                playerState = playerState,
                onSetMinutes = { mins -> onSetMinutes(mins); onBack() },
                onSetCustomDurationMs = { ms -> onSetCustomDurationMs(ms); onBack() },
                onExtendMinutes = onExtendMinutes,
                onSetEndOfTrack = { onSetEndOfTrack(); onBack() },
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun SleepTimerContent(
    playerState: PlayerUiState,
    onSetMinutes: (Int) -> Unit,
    onSetCustomDurationMs: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onCancel: () -> Unit
) {
    val quickPresets = listOf(5, 10, 15, 30, 45, 60)
    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(20) }
    val isActive = playerState.sleepTimerRemainingMs > 0L || playerState.sleepTimerEndOfTrack

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Active Timer Hero Countdown Card
        if (isActive) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CloudBlueTint,
                border = BorderStroke(1.5.dp, CloudBlueBorder),
                modifier = Modifier.fillMaxWidth().testTag("sleep_timer_active_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "TIMER ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = CloudBlueDeep
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (playerState.sleepTimerEndOfTrack) "End of current song"
                                else formatSleepCountdown(playerState.sleepTimerRemainingMs),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = SlateInk
                            )
                            Text(
                                text = "10-second smooth volume fade-out enabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateCoolGrey
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onExtendMinutes(5) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = PureSnow),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("sleep_extend_5m_button")
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+5 min", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CloudBlueBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = PureWhiteSurface),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("sleep_cancel_button")
                        ) {
                            Text("Cancel Timer", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Quick Presets 3x2 Grid
        Text(
            text = "Quick Presets",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = SlateCoolGrey
        )
        quickPresets.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { minutes ->
                    Surface(
                        onClick = { onSetMinutes(minutes) },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, CloudHairline),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .tactilePressScale(0.95f)
                            .testTag("sleep_preset_${minutes}m")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = CloudBlueDeep
                            )
                            Text(
                                text = "minutes",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateCoolGrey
                            )
                        }
                    }
                }
            }
        }

        // End of Current Song Card
        Surface(
            onClick = onSetEndOfTrack,
            shape = RoundedCornerShape(18.dp),
            color = if (playerState.sleepTimerEndOfTrack) CloudBlueSoftWash else PureWhiteSurface,
            border = BorderStroke(1.dp, if (playerState.sleepTimerEndOfTrack) CloudBlueBorder else CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .tactilePressScale(0.98f)
                .testTag("sleep_end_of_song_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CloudBlueTint,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("End of Current Song", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = SlateInk)
                        Text("Stops automatically once this track finishes", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                    }
                }
                if (playerState.sleepTimerEndOfTrack) {
                    Icon(Icons.Rounded.Check, null, tint = CloudBlueDeep, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Custom Time Picker (Hours & Minutes)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureWhiteSurface,
            border = BorderStroke(1.dp, CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Custom Duration",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SleepTimeStepper(
                        label = "Hours",
                        value = customHours,
                        onDecrement = { customHours = (customHours - 1).coerceAtLeast(0) },
                        onIncrement = { customHours = (customHours + 1).coerceAtMost(5) },
                        modifier = Modifier.weight(1f)
                    )
                    SleepTimeStepper(
                        label = "Minutes",
                        value = customMinutes,
                        onDecrement = { customMinutes = (customMinutes - 5).coerceAtLeast(if (customHours == 0) 1 else 0) },
                        onIncrement = { customMinutes = (customMinutes + 5).coerceAtMost(55) },
                        modifier = Modifier.weight(1f)
                    )
                }
                val totalCustomMs = ((customHours * 60L) + customMinutes.toLong()).coerceAtLeast(1L) * 60_000L
                val customSummary = buildString {
                    if (customHours > 0) append("${customHours}h ")
                    if (customMinutes > 0 || customHours == 0) append("${customMinutes}m")
                }.trim()
                Button(
                    onClick = { onSetCustomDurationMs(totalCustomMs) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CloudBlue, contentColor = PureSnow),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sleep_start_custom_button")
                ) {
                    Text("Start Custom Timer ($customSummary)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SleepTimeStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CloudWhiteBg,
        border = BorderStroke(1.dp, CloudHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateCoolGrey)
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = onDecrement,
                    shape = CircleShape,
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, CloudSurfaceCool),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, "Decrease $label", tint = SlateInk, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "%02d".format(value),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = SlateInk
                )
                Surface(
                    onClick = onIncrement,
                    shape = CircleShape,
                    color = CloudBlueTint,
                    border = BorderStroke(1.dp, CloudBlueBorder),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, "Increase $label", tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QueueScreen(
    playerState: PlayerUiState,
    autoplayEnabled: Boolean,
    onBack: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSkipToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("queue_screen")
    ) {
        EditorialTopBar(
            title = "Up Next",
            subtitle = "${playerState.queue.size} songs in queue",
            onBack = onBack
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteSurface,
            border = BorderStroke(1.dp, CloudHairline),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Play Similar Songs", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                    Text("Keep music playing when your queue ends", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                }
                Switch(
                    checked = autoplayEnabled,
                    onCheckedChange = onToggleAutoplay,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureSnow,
                        checkedTrackColor = CloudBlue,
                        uncheckedThumbColor = PureSnow,
                        uncheckedTrackColor = CloudSurfaceCool
                    )
                )
            }
        }

        if (playerState.queue.isEmpty()) {
            EditorialEmptyState(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = "Your queue is empty",
                subtitle = "Play any song to start building your Up Next queue."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(playerState.queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, item ->
                    val isCurrent = idx == playerState.currentIndex
                    Surface(
                        onClick = { onSkipToIndex(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) CloudBlueSoftWash else PureWhiteSurface,
                        border = BorderStroke(1.dp, if (isCurrent) CloudBlueBorder else CloudHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrubbleArtwork(
                                artworkRes = item.artworkRes,
                                artworkUrl = item.artworkUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 11.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) CloudBlueDeep else SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateCoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveItem(idx, idx - 1) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < playerState.queue.lastIndex) {
                                IconButton(onClick = { onMoveItem(idx, idx + 1) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = SlateCoolGrey, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isCurrent && playerState.queue.size > 1) {
                                IconButton(onClick = { onRemoveItem(idx) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EqualizerScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset, List<Int>?) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit,
    onToggleSlowedReverb: (Boolean) -> Unit,
    onSetBassBoost: (Float) -> Unit,
    onSetVirtualizer: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onResetSpeedAndPitch: () -> Unit
) {
    val bandLabels = remember { listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz") }
    val activeBands = remember(preferences.equalizerPreset, preferences.customEqBands) {
        val raw = if (preferences.equalizerPreset == EqualizerPreset.CUSTOM) {
            preferences.customEqBands
        } else {
            preferences.equalizerPreset.bandLevels
        }
        if (raw.size == 5) raw else List(5) { idx -> raw.getOrElse(idx) { 0 } }
    }
    val eqOn = preferences.eqEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudWhiteBg)
            .navigationBarsPadding()
            .testTag("equalizer_screen")
    ) {
        EditorialTopBar(
            title = "Sound & Equalizer",
            subtitle = "Pro 5-band Android AudioFX & 16 studio presets",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Master Studio Equalizer Toggle & Live Frequency Curve
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, if (eqOn) CloudBlueBorder else CloudHairline),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (eqOn) preferences.equalizerPreset.label else "Equalizer Bypassed",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = SlateInk
                            )
                            Text(
                                text = if (eqOn) preferences.equalizerPreset.subtitle else "Turn on to shape frequencies in real time",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateCoolGrey
                            )
                        }
                        Switch(
                            checked = eqOn,
                            onCheckedChange = onToggleEqEnabled,
                            modifier = Modifier.testTag("eq_master_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Live 5-Band Curve Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .alpha(if (eqOn) 1f else 0.35f)
                    ) {
                        val count = activeBands.size.coerceAtLeast(2)
                        val padX = 18.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val stepX = usableW / (count - 1).coerceAtLeast(1)
                        val midY = size.height / 2f

                        // Subtle grid lines (+6dB, 0dB, -6dB)
                        drawLine(CloudSurfaceCool, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
                        drawLine(CloudHairline, Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), strokeWidth = 1f)
                        drawLine(CloudHairline, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.75f), strokeWidth = 1f)

                        val pts = activeBands.mapIndexed { i, db ->
                            val x = padX + i * stepX
                            val norm = (db.coerceIn(-12, 12) / 12f)
                            val y = midY - norm * (size.height * 0.40f)
                            Offset(x, y)
                        }
                        val path = Path().apply {
                            pts.forEachIndexed { i, pt ->
                                if (i == 0) moveTo(pt.x, pt.y) else {
                                    val prev = pts[i - 1]
                                    val midX = (prev.x + pt.x) / 2f
                                    cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                                }
                            }
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(CloudBlueBright, CloudBlue, CloudBlueDeep)),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                        pts.forEach { pt ->
                            drawCircle(color = CloudBlueTint, radius = 12f, center = pt)
                            drawCircle(color = CloudBlueDeep, radius = 6f, center = pt)
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bandLabels.forEachIndexed { idx, freq ->
                            val db = activeBands.getOrElse(idx) { 0 }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (db > 0) "+${db}dB" else "${db}dB",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (eqOn) CloudBlueDeep else SlateMuted
                                )
                                Text(freq, style = MaterialTheme.typography.labelSmall, color = SlateCoolGrey)
                            }
                        }
                    }
                }
            }

            // 2. Manual 5-Band Sliders (Automatically switches to Custom on drag)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().alpha(if (eqOn) 1f else 0.55f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5-Band Fine Tuning",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SlateInk
                        )
                        Text(
                            text = "-12 dB to +12 dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateCoolGrey
                        )
                    }
                    bandLabels.forEachIndexed { idx, freq ->
                        val bandDb = activeBands.getOrElse(idx) { 0 }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SlateInk,
                                modifier = Modifier.width(52.dp)
                            )
                            Slider(
                                value = bandDb.toFloat(),
                                onValueChange = { value ->
                                    if (!eqOn) onToggleEqEnabled(true)
                                    onSetBandLevel(idx, kotlin.math.round(value).toInt())
                                },
                                valueRange = -12f..12f,
                                steps = 23,
                                modifier = Modifier.weight(1f).testTag("eq_band_slider_$idx"),
                                colors = SliderDefaults.colors(
                                    thumbColor = CloudBlue,
                                    activeTrackColor = CloudBlue,
                                    inactiveTrackColor = CloudSurfaceCool
                                )
                            )
                            Text(
                                text = if (bandDb > 0) "+$bandDb" else "$bandDb",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CloudBlueDeep,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(34.dp)
                            )
                        }
                    }
                }
            }

            // 3. Bass Boost & 3D Virtualizer Hardware AudioFX Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Hardware Audio Enhancement",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SlateInk
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Bass Boost", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${(preferences.bassBoostLevel * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.bassBoostLevel,
                            onValueChange = onSetBassBoost,
                            modifier = Modifier.testTag("eq_bass_boost_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    HorizontalDivider(color = CloudHairline)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Virtualizer / 3D Surround", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${(preferences.virtualizerLevel * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.virtualizerLevel,
                            onValueChange = onSetVirtualizer,
                            modifier = Modifier.testTag("eq_virtualizer_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                }
            }

            // 4. All 16 Ready-to-Use Studio Presets + Custom (2-Column Grid)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "16 Studio Presets",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SlateInk
                )
                EqualizerPreset.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val selected = preset == preferences.equalizerPreset && eqOn
                            Surface(
                                onClick = {
                                    if (!eqOn) onToggleEqEnabled(true)
                                    onSelectPreset(preset, null)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) CloudBlueTint else PureWhiteSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CloudBlue else CloudHairline
                                ),
                                shadowElevation = if (selected) 3.dp else 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePressScale(0.96f)
                                    .testTag("eq_preset_${preset.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            ),
                                            color = if (selected) CloudBlueDeep else SlateInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = CloudBlueDeep, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateCoolGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // 5. Creative Audio FX (Slowed + Reverb, Spatial 8D, Speed & Pitch)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, CloudHairline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Slowed + Reverb", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                            Text("0.85x tempo · 0.88x pitch · Hall reverb", style = MaterialTheme.typography.bodySmall, color = SlateCoolGrey)
                        }
                        Switch(
                            checked = preferences.slowedReverbEnabled,
                            onCheckedChange = onToggleSlowedReverb,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureSnow,
                                checkedTrackColor = CloudBlue,
                                uncheckedThumbColor = PureSnow,
                                uncheckedTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    HorizontalDivider(color = CloudHairline)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${"%.2f".format(preferences.playbackSpeed)}x", style = MaterialTheme.typography.labelLarge, color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.playbackSpeed.coerceIn(0.5f, 2.0f),
                            onValueChange = { onSetSpeed((kotlin.math.round(it * 20f) / 20f).coerceIn(0.5f, 2.0f)) },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Playback Pitch", style = MaterialTheme.typography.titleSmall, color = SlateInk)
                            Text("${"%.2f".format(preferences.playbackPitch)}x", style = MaterialTheme.typography.labelLarge, color = CloudBlueDeep)
                        }
                        Slider(
                            value = preferences.playbackPitch.coerceIn(0.75f, 1.25f),
                            onValueChange = { onSetPitch((kotlin.math.round(it * 20f) / 20f).coerceIn(0.75f, 1.25f)) },
                            valueRange = 0.75f..1.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = CloudBlue,
                                activeTrackColor = CloudBlue,
                                inactiveTrackColor = CloudSurfaceCool
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onResetSpeedAndPitch,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CloudBlueBorder),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = CloudBlueDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Speed & Pitch to 1.0x", color = CloudBlueDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
