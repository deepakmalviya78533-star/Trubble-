package com.example.data.provider

import android.content.Context
import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.HeroChartCard
import com.example.data.model.LyricLine
import com.example.data.model.MoodCategory
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.Track
import com.example.util.AppLogger
import java.net.URLEncoder
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class HomeFeedBundle(
    val featuredTrack: Track? = null,
    val heroChartTracks: Map<String, List<Track>> = emptyMap(),
    val newReleases: List<Track> = emptyList(),
    val trendingNow: List<Track> = emptyList(),
    val songMixes: List<Track> = emptyList(),
    val indiasBiggestHits: List<Track> = emptyList(),
    val punjabiHits: List<Track> = emptyList(),
    val globalHits: List<Track> = emptyList(),
    val lateNightVibes: List<Track> = emptyList(),
    val workoutHits: List<Track> = emptyList(),
    val lofiChill: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
) {
    val allHomeTracks: List<Track>
        get() = (
            listOfNotNull(featuredTrack) +
                newReleases +
                trendingNow +
                indiasBiggestHits +
                punjabiHits +
                globalHits +
                songMixes +
                lateNightVibes +
                workoutHits +
                lofiChill +
                heroChartTracks.values.flatten()
            ).distinctBy { it.id }
}

data class OnlineSearchBundle(
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val diagnosticDetail: String? = null
)

data class SearchSuggestionsBundle(
    val songs: List<Track> = emptyList(),
    val artists: List<String> = emptyList()
)

data class SyncedLyricsResult(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val sourceLabel: String
)

data class ResolvedFullAudio(
    val videoId: String?,
    val directAudioUrl: String?,
    val directAudioUrls: List<String> = listOfNotNull(directAudioUrl),
    val candidateVideoIds: List<String> = emptyList(),
    val sourceLabel: String = ""
)

/**
 * Unified Music Catalog, Streaming & Lyrics Repository for Trubble:
 * - Primary Audio & Catalog Engine: YouTube Music InnerTube (`YouTubeMusicRepository`)
 *   with Piped & Invidious direct audio extraction (100% full-length audio, zero previews).
 * - Rich Editorial Metadata: Official Spotify Web API (`SpotifyApiConfig`) for playlists,
 *   new releases, artists, and high-res covers — automatically mapped & cached to YouTube videoIds.
 * - Strict Global Deduplication: Maintains `usedTrackIds` across every Home section so zero
 *   songs ever repeat between Jump Back In, Made For You, Trending, New Releases, and Moods.
 * - Multi-Provider Synced Lyrics: LRCLIB (`https://lrclib.net/api/get` & `/api/search`) primary
 *   with automatic fallback to YouTube Music native lyrics.
 */
class OnlineMusicRepository(context: Context? = null) {

    companion object {
        private const val TAG = "OnlineMusicRepo"
        private const val SPOTIFY_ACCOUNTS_TOKEN_URL = "https://accounts.spotify.com/api/token"
        private const val SPOTIFY_API_BASE = "https://api.spotify.com/v1"
        private const val LRCLIB_GET_URL = "https://lrclib.net/api/get"
        private const val LRCLIB_SEARCH_URL = "https://lrclib.net/api/search"

        val homeMoodChips: List<String> = listOf(
            "All",
            "Music",
            "Bollywood",
            "Punjabi",
            "Lo-Fi"
        )

        val heroCharts: List<HeroChartCard> = listOf(
            HeroChartCard(
                id = "chart_daily_mix_1",
                title = "Daily Mix 1",
                subtitle = "Arijit Singh, Pritam, Vishal Mishra",
                eyebrow = "MADE FOR YOU",
                query = "Arijit Singh Pritam Bollywood romantic hits",
                accentHex = 0xFF6366F1L,
                secondaryHex = 0xFF1E1B4BL
            ),
            HeroChartCard(
                id = "chart_top_50_india",
                title = "Top 50 · India",
                subtitle = "Most played hits across India right now",
                eyebrow = "TRENDING",
                query = "Top 50 India trending Bollywood songs 2025",
                accentHex = 0xFF4F46E5L,
                secondaryHex = 0xFF1E1B4BL
            ),
            HeroChartCard(
                id = "chart_punjabi_101",
                title = "Punjabi 101",
                subtitle = "Diljit Dosanjh, Karan Aujla, AP Dhillon",
                eyebrow = "HOT HITS",
                query = "Diljit Dosanjh Karan Aujla AP Dhillon Punjabi hits",
                accentHex = 0xFF7C3AEDL,
                secondaryHex = 0xFF2E1065L
            ),
            HeroChartCard(
                id = "chart_lofi_beats",
                title = "Midnight Lo-Fi",
                subtitle = "Calm beats for late night focus & chill",
                eyebrow = "CHILL",
                query = "Lofi chill Hindi English late night beats",
                accentHex = 0xFF4338CAL,
                secondaryHex = 0xFF121216L
            ),
            HeroChartCard(
                id = "chart_global_hits",
                title = "Global Top Hits",
                subtitle = "The Weeknd, Billie Eilish, Sabrina Carpenter",
                eyebrow = "GLOBAL",
                query = "The Weeknd Billie Eilish Sabrina Carpenter global hits",
                accentHex = 0xFF818CF8L,
                secondaryHex = 0xFF1E1B4BL
            ),
            HeroChartCard(
                id = "chart_workout_hype",
                title = "Beast Mode",
                subtitle = "High-energy hip-hop & workout anthems",
                eyebrow = "WORKOUT",
                query = "Workout gym hip hop phonk energetic songs",
                accentHex = 0xFF5B21B6L,
                secondaryHex = 0xFF0F172AL
            )
        )
    }

    private val ytMusic = YouTubeMusicRepository(context)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val tokenMutex = Mutex()
    @Volatile
    private var spotifyAccessToken: String? = null
    @Volatile
    private var spotifyTokenExpiryMs: Long = 0L

    private val lyricsCache = ConcurrentHashMap<String, SyncedLyricsResult>()

    // =========================================================================
    // 1. Strictly Deduplicated Home Feed (`usedTrackIds` enforced globally)
    // =========================================================================

    suspend fun fetchHomeFeed(shuffleSeed: Long = System.currentTimeMillis()): HomeFeedBundle =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val trendingDef = async {
                    fetchMergedPool(
                        ytQuery = "Top trending songs India global 2025",
                        spotifyQuery = "Top 50 India",
                        browseId = "FEmusic_charts",
                        limit = 18
                    )
                }
                val newReleasesDef = async {
                    fetchMergedPool(
                        ytQuery = "New Hindi English songs released 2025",
                        spotifyQuery = "New Music Friday",
                        limit = 16
                    )
                }
                val bollywoodDef = async {
                    fetchMergedPool(
                        ytQuery = "Arijit Singh Pritam Shreya Ghoshal Bollywood hits",
                        spotifyQuery = "Bollywood hits",
                        limit = 16
                    )
                }
                val punjabiDef = async {
                    fetchMergedPool(
                        ytQuery = "Diljit Dosanjh Karan Aujla AP Dhillon Shubh Punjabi songs",
                        spotifyQuery = "Punjabi hits",
                        limit = 14
                    )
                }
                val globalDef = async {
                    fetchMergedPool(
                        ytQuery = "The Weeknd Billie Eilish Dua Lipa Bruno Mars hits",
                        spotifyQuery = "Today's Top Hits",
                        limit = 14
                    )
                }
                val lofiDef = async {
                    fetchMergedPool(
                        ytQuery = "Lofi chill late night study beats Hindi English",
                        spotifyQuery = "Lofi Beats",
                        limit = 12
                    )
                }
                val workoutDef = async {
                    fetchMergedPool(
                        ytQuery = "Hip hop workout energetic rap anthems",
                        spotifyQuery = "Workout hip hop",
                        limit = 12
                    )
                }
                val mixesDef = async {
                    fetchMergedPool(
                        ytQuery = "Anuv Jain Prateek Kuhad indie chill acoustic songs",
                        spotifyQuery = "Indie chill mix",
                        limit = 14
                    )
                }

                // Global deduplication ledger: NO track ID or normalized title+artist repeats across sections
                val usedTrackKeys = Collections.synchronizedSet(LinkedHashSet<String>())

                fun claimUnique(raw: List<Track>, maxCount: Int): List<Track> {
                    val out = mutableListOf<Track>()
                    for (t in raw) {
                        val dedupKey = normalizeTrackKey(t)
                        if (usedTrackKeys.add(dedupKey)) {
                            out.add(t)
                            if (out.size >= maxCount) break
                        }
                    }
                    return out
                }

                val rawTrending = trendingDef.await()
                val rawNew = newReleasesDef.await()
                val rawBollywood = bollywoodDef.await()
                val rawPunjabi = punjabiDef.await()
                val rawGlobal = globalDef.await()
                val rawLofi = lofiDef.await()
                val rawWorkout = workoutDef.await()
                val rawMixes = mixesDef.await()

                val trending = claimUnique(rawTrending, 12)
                val madeForYouMixes = claimUnique(rawMixes + rawBollywood, 10)
                val newReleases = claimUnique(rawNew, 12)
                val indiasBiggest = claimUnique(rawBollywood, 10)
                val punjabi = claimUnique(rawPunjabi, 10)
                val global = claimUnique(rawGlobal, 10)
                val lofi = claimUnique(rawLofi, 10)
                val workout = claimUnique(rawWorkout, 8)
                val lateNight = claimUnique(rawLofi + rawMixes, 8)

                val allTracks = (trending + madeForYouMixes + newReleases + indiasBiggest + punjabi + global + lofi + workout + lateNight)
                    .distinctBy { it.id }

                val artists = buildArtistProfiles(allTracks)
                val albums = buildAlbumRecords(allTracks)

                val heroMap = linkedMapOf<String, List<Track>>()
                if (indiasBiggest.isNotEmpty()) heroMap["chart_daily_mix_1"] = indiasBiggest
                if (trending.isNotEmpty()) heroMap["chart_top_50_india"] = trending
                if (punjabi.isNotEmpty()) heroMap["chart_punjabi_101"] = punjabi
                if (lofi.isNotEmpty()) heroMap["chart_lofi_beats"] = lofi
                if (global.isNotEmpty()) heroMap["chart_global_hits"] = global
                if (workout.isNotEmpty()) heroMap["chart_workout_hype"] = workout

                val err = if (allTracks.isEmpty()) {
                    "Couldn't reach YouTube Music right now. Check your connection and tap Retry."
                } else null

                HomeFeedBundle(
                    featuredTrack = trending.firstOrNull() ?: newReleases.firstOrNull(),
                    heroChartTracks = heroMap,
                    newReleases = newReleases,
                    trendingNow = trending,
                    songMixes = madeForYouMixes,
                    indiasBiggestHits = indiasBiggest,
                    punjabiHits = punjabi,
                    globalHits = global,
                    lateNightVibes = lateNight,
                    workoutHits = workout,
                    lofiChill = lofi,
                    artists = artists,
                    albums = albums,
                    errorMessage = err
                )
            }
        }

    suspend fun fetchTracksForMoodChip(chip: String): List<Track> = withContext(Dispatchers.IO) {
        val query = when (chip.lowercase()) {
            "music" -> "Top trending songs 2025"
            "bollywood" -> "Latest Bollywood hits Arijit Singh Pritam"
            "punjabi" -> "Top Punjabi hits Diljit Dosanjh Karan Aujla AP Dhillon"
            "lo-fi", "lofi" -> "Lofi chill study beats aesthetic"
            "hip-hop" -> "Trending Hip Hop Rap hits"
            "workout" -> "High energy workout gym motivation music"
            "chill" -> "Chill acoustic indie vibes"
            "indie" -> "Indie pop acoustic songs"
            "pop" -> "Global Pop hits 2025"
            else -> "$chip music hits"
        }
        fetchMergedPool(ytQuery = query, spotifyQuery = query, limit = 18)
    }

    suspend fun fetchTracksForChart(query: String, title: String): List<Track> = withContext(Dispatchers.IO) {
        fetchMergedPool(ytQuery = query, spotifyQuery = title, limit = 20)
    }

    // =========================================================================
    // 2. Live Search (YouTube Music InnerTube + Spotify Enrichment)
    // =========================================================================

    suspend fun fetchSearchSuggestions(query: String): SearchSuggestionsBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext SearchSuggestionsBundle()
        coroutineScope {
            val songsDef = async { ytMusic.searchSongs(clean, limit = 6) }
            val textDef = async { ytMusic.fetchSearchSuggestions(clean) }
            val songs = songsDef.await()
            val textHints = textDef.await()
            val artists = (songs.map { it.artistName } + textHints).distinct().take(6)
            SearchSuggestionsBundle(songs = songs, artists = artists)
        }
    }

    suspend fun searchSpotifyCatalog(
        query: String,
        page: Int = 1,
        limit: Int = 25
    ): OnlineSearchBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext OnlineSearchBundle()

        coroutineScope {
            val ytDef = async { ytMusic.searchCatalog(clean, limit = limit) }
            val spDef = async {
                if (SpotifyApiConfig.hasConfiguredCredentials) {
                    searchSpotifyWebApi(clean, offset = (page - 1) * limit, limit = limit.coerceAtMost(20))
                } else {
                    OnlineSearchBundle()
                }
            }

            val yt = ytDef.await()
            val sp = spDef.await()

            // Merge Spotify metadata (crisp artwork) + YouTube Music playable results (deduplicated)
            val seen = LinkedHashSet<String>()
            val mergedSongs = mutableListOf<Track>()
            (yt.songs + sp.songs).forEach { tr ->
                val key = normalizeTrackKey(tr)
                if (seen.add(key)) mergedSongs.add(tr)
            }

            val mergedArtists = (sp.artists + yt.artists)
                .distinctBy { it.name.trim().lowercase() }
                .take(15)
            val mergedAlbums = (sp.albums + yt.albums)
                .distinctBy { it.title.trim().lowercase() }
                .take(15)

            val error = if (mergedSongs.isEmpty()) {
                "No songs found for \"$clean\". Try another song, artist, or mood."
            } else null

            OnlineSearchBundle(
                songs = mergedSongs.take(limit),
                artists = mergedArtists,
                albums = mergedAlbums,
                page = page,
                hasMore = page < 3 && mergedSongs.size >= 15,
                errorMessage = error
            )
        }
    }

    // =========================================================================
    // 3. Song Radio / Up Next (YouTube Music `RDAMVM{videoId}`)
    // =========================================================================

    suspend fun fetchRelatedRadioTracks(seed: Track, limit: Int = 18): List<Track> =
        withContext(Dispatchers.IO) {
            ytMusic.fetchSongRadio(seed, limit)
        }

    // =========================================================================
    // 4. Direct Full-Length Audio Stream Resolution (YouTube Music + Piped/Invidious)
    // =========================================================================

    suspend fun resolveFullLengthAudio(
        title: String,
        artistName: String,
        failedUrl: String? = null,
        forceRefresh: Boolean = false,
        videoIdHint: String? = null,
        trackIdHint: String? = null
    ): ResolvedFullAudio = withContext(Dispatchers.IO) {
        ytMusic.resolveAudioForTrack(
            title = title,
            artistName = artistName,
            spotifyOrTrackId = trackIdHint,
            videoIdHint = videoIdHint,
            failedUrl = failedUrl,
            forceRefresh = forceRefresh
        )
    }

    // =========================================================================
    // 5. Multi-Provider Synced Lyrics: LRCLIB Primary -> YouTube Music Native Fallback
    // =========================================================================

    suspend fun fetchSyncedLyrics(
        trackName: String,
        artistName: String,
        videoIdHint: String? = null,
        forceRefresh: Boolean = false
    ): SyncedLyricsResult = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitleForLyrics(trackName)
        val cleanArtist = artistName.substringBefore(",").substringBefore("&").trim()
        val cacheKey = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}"

        if (!forceRefresh) {
            lyricsCache[cacheKey]?.let { return@withContext it }
        }

        // 1) Primary: LRCLIB exact `/api/get`
        fetchFromLrclibExact(cleanTitle, cleanArtist)?.let { hit ->
            lyricsCache[cacheKey] = hit
            return@withContext hit
        }

        // 2) Secondary: LRCLIB fuzzy `/api/search`
        fetchFromLrclibSearch(cleanTitle, cleanArtist)?.let { hit ->
            lyricsCache[cacheKey] = hit
            return@withContext hit
        }

        // 3) Tertiary: YouTube Music Native Lyrics (`/next` -> `/browse`)
        ytMusic.fetchNativeLyrics(cleanTitle, cleanArtist, videoIdHint)?.let { hit ->
            lyricsCache[cacheKey] = hit
            return@withContext hit
        }

        SyncedLyricsResult(
            lines = emptyList(),
            isSynced = false,
            sourceLabel = "Unavailable"
        )
    }

    // =========================================================================
    // Spotify Web API Helper (Client Credentials / Proxy — Seamless YT Audio Mapping)
    // =========================================================================

    private suspend fun fetchMergedPool(
        ytQuery: String,
        spotifyQuery: String,
        browseId: String? = null,
        limit: Int = 16
    ): List<Track> = coroutineScope {
        val ytSearchDef = async { ytMusic.searchSongs(ytQuery, limit = limit) }
        val ytBrowseDef = async {
            if (browseId != null) ytMusic.fetchBrowseTracks(browseId, limit = limit) else emptyList()
        }
        val spDef = async {
            if (SpotifyApiConfig.hasConfiguredCredentials) {
                searchSpotifyWebApi(spotifyQuery, offset = 0, limit = (limit / 2).coerceAtLeast(6)).songs
            } else {
                emptyList()
            }
        }
        val combined = ytBrowseDef.await() + ytSearchDef.await() + spDef.await()
        val seen = LinkedHashSet<String>()
        combined.filter { seen.add(normalizeTrackKey(it)) }.take(limit)
    }

    private suspend fun getSpotifyAccessToken(): String? {
        if (SpotifyApiConfig.clientId.isBlank() || SpotifyApiConfig.clientSecret.isBlank()) return null
        val now = System.currentTimeMillis()
        spotifyAccessToken?.let { token ->
            if (now < spotifyTokenExpiryMs - 30_000L) return token
        }
        return tokenMutex.withLock {
            val recheckNow = System.currentTimeMillis()
            spotifyAccessToken?.let { token ->
                if (recheckNow < spotifyTokenExpiryMs - 30_000L) return@withLock token
            }
            val creds = "${SpotifyApiConfig.clientId}:${SpotifyApiConfig.clientSecret}"
            val basic = android.util.Base64.encodeToString(creds.toByteArray(), android.util.Base64.NO_WRAP)
            val body = FormBody.Builder().add("grant_type", "client_credentials").build()
            val req = Request.Builder()
                .url(SPOTIFY_ACCOUNTS_TOKEN_URL)
                .post(body)
                .header("Authorization", "Basic $basic")
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val tok = json.optString("access_token").takeIf { it.isNotBlank() } ?: return@use null
                    val expiresSec = json.optLong("expires_in", 3600L)
                    spotifyAccessToken = tok
                    spotifyTokenExpiryMs = System.currentTimeMillis() + expiresSec * 1000L
                    tok
                }
            }.getOrNull()
        }
    }

    private suspend fun searchSpotifyWebApi(
        query: String,
        offset: Int = 0,
        limit: Int = 15
    ): OnlineSearchBundle {
        val token = getSpotifyAccessToken() ?: return OnlineSearchBundle()
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$SPOTIFY_API_BASE/search?q=$encoded&type=track,artist,album&limit=$limit&offset=$offset&market=IN"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .build()

        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use OnlineSearchBundle()
                val root = JSONObject(resp.body?.string().orEmpty())
                val songs = mutableListOf<Track>()
                val trackItems = root.optJSONObject("tracks")?.optJSONArray("items") ?: JSONArray()
                for (i in 0 until trackItems.length()) {
                    val item = trackItems.optJSONObject(i) ?: continue
                    val spId = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = item.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val artistsArr = item.optJSONArray("artists")
                    val primaryArtistObj = artistsArr?.optJSONObject(0)
                    val artistNames = buildList {
                        if (artistsArr != null) {
                            for (a in 0 until artistsArr.length()) {
                                artistsArr.optJSONObject(a)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }.joinToString(", ").ifBlank { "Artist" }
                    val albumObj = item.optJSONObject("album")
                    val albumId = albumObj?.optString("id")?.takeIf { it.isNotBlank() } ?: "sp_alb_$spId"
                    val albumTitle = albumObj?.optString("name")?.takeIf { it.isNotBlank() } ?: title
                    val artUrl = albumObj?.optJSONArray("images")?.optJSONObject(0)?.optString("url")
                    val year = albumObj?.optString("release_date")?.take(4)?.toIntOrNull() ?: 2025
                    val durationMs = item.optLong("duration_ms", 200_000L).coerceAtLeast(30_000L)
                    val cachedYtId = ytMusic.getCachedYoutubeIdForSpotify("sp_$spId")

                    songs.add(
                        Track(
                            id = "sp_$spId",
                            providerTrackId = spId,
                            providerId = "spotify",
                            title = title,
                            artistId = "sp_art_${primaryArtistObj?.optString("id").orEmpty().ifBlank { spId }}",
                            artistName = artistNames,
                            albumId = "sp_alb_$albumId",
                            albumTitle = albumTitle,
                            genre = "Pop",
                            language = "English",
                            mood = MoodCategory.HAPPY,
                            durationMs = durationMs,
                            releaseDate = year.toString(),
                            bpm = 120,
                            artworkRes = R.drawable.img_trubble_editorial_vinyl,
                            artworkUrl = artUrl,
                            streamUrl = null, // Always plays full length via YouTubeMusicRepository
                            youtubeVideoId = cachedYtId,
                            rightsStatus = StreamingRightsStatus.LICENSED_PROVIDER
                        )
                    )
                }

                val artists = mutableListOf<ArtistProfile>()
                val artistItems = root.optJSONObject("artists")?.optJSONArray("items") ?: JSONArray()
                for (i in 0 until artistItems.length()) {
                    val a = artistItems.optJSONObject(i) ?: continue
                    val id = a.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = a.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val artUrl = a.optJSONArray("images")?.optJSONObject(0)?.optString("url")
                    artists.add(
                        ArtistProfile(
                            id = "sp_art_$id",
                            name = name,
                            primaryGenre = "Pop",
                            region = "Global",
                            biography = "Popular artist on Trubble",
                            portraitRes = R.drawable.img_trubble_artist_portrait,
                            portraitUrl = artUrl,
                            isVerifiedIndependent = true
                        )
                    )
                }

                val albums = mutableListOf<AlbumRecord>()
                val albumItems = root.optJSONObject("albums")?.optJSONArray("items") ?: JSONArray()
                for (i in 0 until albumItems.length()) {
                    val alb = albumItems.optJSONObject(i) ?: continue
                    val id = alb.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = alb.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val firstArt = alb.optJSONArray("artists")?.optJSONObject(0)
                    val artUrl = alb.optJSONArray("images")?.optJSONObject(0)?.optString("url")
                    val year = alb.optString("release_date").take(4).ifBlank { "2025" }
                    albums.add(
                        AlbumRecord(
                            id = "sp_alb_$id",
                            title = title,
                            artistId = "sp_art_${firstArt?.optString("id").orEmpty().ifBlank { id }}",
                            artistName = firstArt?.optString("name").orEmpty().ifBlank { "Artist" },
                            releaseDate = year,
                            genre = "Pop",
                            artworkRes = R.drawable.img_trubble_ambient_architecture,
                            artworkUrl = artUrl
                        )
                    )
                }

                OnlineSearchBundle(songs = songs, artists = artists, albums = albums)
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "Spotify Web API search fallback skipped: ${err.message}")
        }.getOrDefault(OnlineSearchBundle())
    }

    // =========================================================================
    // LRCLIB Helpers
    // =========================================================================

    private fun fetchFromLrclibExact(title: String, artist: String): SyncedLyricsResult? {
        val url = "$LRCLIB_GET_URL?track_name=${URLEncoder.encode(title, "UTF-8")}&artist_name=${URLEncoder.encode(artist, "UTF-8")}"
        val body = getJson(url) ?: return null
        return runCatching { parseLrclibObject(JSONObject(body)) }.getOrNull()
    }

    private fun fetchFromLrclibSearch(title: String, artist: String): SyncedLyricsResult? {
        val q = URLEncoder.encode("$title $artist", "UTF-8")
        val body = getJson("$LRCLIB_SEARCH_URL?q=$q") ?: return null
        return runCatching {
            val arr = JSONArray(body)
            var plainFallback: SyncedLyricsResult? = null
            for (i in 0 until arr.length().coerceAtMost(8)) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseLrclibObject(obj) ?: continue
                if (parsed.isSynced) return@runCatching parsed
                if (plainFallback == null) plainFallback = parsed
            }
            plainFallback
        }.getOrNull()
    }

    private fun parseLrclibObject(obj: JSONObject): SyncedLyricsResult? {
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (syncedRaw != null) {
            val parsed = parseLrcLines(syncedRaw)
            if (parsed.isNotEmpty()) {
                return SyncedLyricsResult(
                    lines = parsed,
                    isSynced = true,
                    sourceLabel = "Synced Lyrics · LRCLIB"
                )
            }
        }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (plainRaw != null) {
            val lines = plainRaw.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapIndexed { idx, line -> LyricLine(timestampMs = idx * 3_200L, text = line) }
            if (lines.isNotEmpty()) {
                return SyncedLyricsResult(
                    lines = lines,
                    isSynced = false,
                    sourceLabel = "Lyrics · LRCLIB"
                )
            }
        }
        return null
    }

    private fun parseLrcLines(raw: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val result = mutableListOf<LyricLine>()
        raw.lines().forEach { line ->
            val matches = regex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(regex, "").trim()
            if (text.isBlank()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val totalMs = min * 60_000L + sec * 1_000L + ms
                result.add(LyricLine(timestampMs = totalMs, text = text))
            }
        }
        return result.sortedBy { it.timestampMs }
    }

    private fun cleanTrackTitleForLyrics(raw: String): String {
        return raw
            .replace(Regex("""\s*\((?:feat\.|ft\.|official|lyric|audio|video|from|slowed|reverb)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[(?:official|lyric|audio|video|4k|hd)[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:Official|Lyric|Full\s+Song).*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun getJson(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TrubbleMusic/1.0 (Android)")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun normalizeTrackKey(track: Track): String {
        val cleanTitle = track.title.lowercase()
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        val cleanArtist = track.artistName.lowercase()
            .substringBefore(",")
            .substringBefore("&")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        return "$cleanTitle|$cleanArtist"
    }

    private fun buildArtistProfiles(tracks: List<Track>): List<ArtistProfile> {
        return tracks
            .groupBy { it.artistName.substringBefore(",").trim() }
            .entries
            .filter { it.key.isNotBlank() && !it.key.equals("Music Artist", true) }
            .take(14)
            .map { (name, items) ->
                val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "artist" }
                ArtistProfile(
                    id = "art_$slug",
                    name = name,
                    primaryGenre = items.first().genre,
                    region = "Global",
                    biography = "Popular artist on Trubble",
                    portraitRes = R.drawable.img_trubble_artist_portrait,
                    portraitUrl = items.firstOrNull()?.artworkUrl,
                    isVerifiedIndependent = true
                )
            }
    }

    private fun buildAlbumRecords(tracks: List<Track>): List<AlbumRecord> {
        return tracks
            .groupBy { it.albumId }
            .values
            .take(12)
            .map { group ->
                val lead = group.first()
                AlbumRecord(
                    id = lead.albumId,
                    title = lead.albumTitle,
                    artistId = lead.artistId,
                    artistName = lead.artistName,
                    releaseDate = lead.releaseDate,
                    genre = lead.genre,
                    artworkRes = R.drawable.img_trubble_ambient_architecture,
                    artworkUrl = lead.artworkUrl
                )
            }
    }
}
