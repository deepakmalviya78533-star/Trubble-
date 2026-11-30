package com.example.data.provider

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.data.model.AlbumRecord
import com.example.data.model.ArtistProfile
import com.example.data.model.LyricLine
import com.example.data.model.MoodCategory
import com.example.data.model.StreamingRightsStatus
import com.example.data.model.Track
import com.example.util.AppLogger
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class YtmSearchResult(
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistProfile> = emptyList(),
    val albums: List<AlbumRecord> = emptyList()
)

data class YtmStreamResolution(
    val videoId: String,
    val directAudioUrls: List<String>,
    val sourceLabel: String
)

/**
 * Production YouTube Music InnerTube + Piped / Invidious Direct Audio Engine.
 *
 * - Uses `https://music.youtube.com/youtubei/v1/` with `WEB_REMIX` context for:
 *   - `/search` (songs, artists, albums, playlists)
 *   - `/browse` (`FEmusic_home`, `FEmusic_charts`, native lyrics tabs)
 *   - `/next` (`RDAMVM{videoId}` Song Radio / Up Next + Lyrics browseId discovery)
 * - Extracts direct playable audio streams (`audio/mp4` m4a / `audio/webm` opus) for ExoPlayer
 *   using `ANDROID_MUSIC` & `IOS` InnerTube `/player` endpoints, with resilient automatic fallback
 *   to public Piped (`/streams/{videoId}`) and Invidious (`/api/v1/videos/{videoId}`) instances.
 * - Maintains an in-memory + persistent SharedPreferences cache mapping `spotifyId -> youtubeVideoId`
 *   and `query -> youtubeVideoId` so Spotify catalog tracks play instantaneously on repeat taps.
 */
class YouTubeMusicRepository(context: Context? = null) {

    companion object {
        private const val TAG = "YouTubeMusicRepo"
        private const val INNERTUBE_BASE = "https://music.youtube.com/youtubei/v1"
        private const val YOUTUBE_INNERTUBE_BASE = "https://www.youtube.com/youtubei/v1"
        private const val WEB_REMIX_VERSION = "1.20250210.01.00"
        private const val ANDROID_MUSIC_VERSION = "7.27.52"
        private const val IOS_CLIENT_VERSION = "19.45.4"
        private const val SONGS_SEARCH_PARAMS = "EgWKAQIIAWoMEAMQBBAJEAoQBRAV"
        private const val ARTISTS_SEARCH_PARAMS = "EgWKAQIgAWoMEAMQBBAJEAoQBRAV"
        private const val ALBUMS_SEARCH_PARAMS = "EgWKAQIYAWoMEAMQBBAJEAoQBRAV"
        private const val CACHE_PREFS_NAME = "trubble_ytm_spotify_map_v1"
        private const val STREAM_TTL_MS = 25 * 60 * 1000L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val prefs: SharedPreferences? = context?.applicationContext
        ?.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)

    private val spotifyToYoutubeCache = ConcurrentHashMap<String, String>()
    private val streamCache = ConcurrentHashMap<String, Pair<Long, YtmStreamResolution>>()
    private val videoIdQueryCache = ConcurrentHashMap<String, List<String>>()

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee",
        "https://pipedapi.in.projectsegfau.lt"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://yewtu.be",
        "https://iv.ggtyler.dev",
        "https://invidious.nerdvpn.de"
    )

    @Volatile
    private var fastestPiped: String? = null

    @Volatile
    private var fastestInvidious: String? = null

    // =========================================================================
    // Spotify ID <-> YouTube Video ID Persistent Cache
    // =========================================================================

    fun getCachedYoutubeIdForSpotify(spotifyId: String): String? {
        val key = spotifyId.trim()
        if (key.isBlank()) return null
        spotifyToYoutubeCache[key]?.let { return it }
        val stored = prefs?.getString("sp_$key", null)?.takeIf { isValidVideoId(it) }
        if (stored != null) {
            spotifyToYoutubeCache[key] = stored
        }
        return stored
    }

    fun cacheSpotifyToYoutubeId(spotifyId: String, videoId: String) {
        val key = spotifyId.trim()
        if (key.isBlank() || !isValidVideoId(videoId)) return
        spotifyToYoutubeCache[key] = videoId
        prefs?.edit()?.putString("sp_$key", videoId)?.apply()
    }

    // =========================================================================
    // 1. InnerTube WEB_REMIX Search (Songs, Artists, Albums, General)
    // =========================================================================

    suspend fun searchSongs(query: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        val payload = JSONObject().apply {
            put("context", webRemixContext())
            put("query", clean)
            put("params", SONGS_SEARCH_PARAMS)
        }
        val body = postInnerTube("$INNERTUBE_BASE/search?prettyPrint=false", payload)
        val parsed = if (body != null) parseSongsFromInnerTubeJson(body, limit) else emptyList()
        if (parsed.isNotEmpty()) return@withContext parsed

        // Retry unfiltered search (covers regional / remix / podcast queries)
        val fallbackPayload = JSONObject().apply {
            put("context", webRemixContext())
            put("query", clean)
        }
        val fallbackBody = postInnerTube("$INNERTUBE_BASE/search?prettyPrint=false", fallbackPayload)
        if (fallbackBody != null) {
            val unfiltered = parseSongsFromInnerTubeJson(fallbackBody, limit)
            if (unfiltered.isNotEmpty()) return@withContext unfiltered
        }

        // Last-resort Piped music_songs search if InnerTube is geo-throttled
        searchSongsViaPiped(clean, limit)
    }

    suspend fun searchCatalog(query: String, limit: Int = 25): YtmSearchResult = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext YtmSearchResult()

        val songsPayload = JSONObject().apply {
            put("context", webRemixContext())
            put("query", clean)
            put("params", SONGS_SEARCH_PARAMS)
        }
        val generalPayload = JSONObject().apply {
            put("context", webRemixContext())
            put("query", clean)
        }

        val songsBody = postInnerTube("$INNERTUBE_BASE/search?prettyPrint=false", songsPayload)
        val generalBody = postInnerTube("$INNERTUBE_BASE/search?prettyPrint=false", generalPayload)

        val primarySongs = songsBody?.let { parseSongsFromInnerTubeJson(it, limit) }.orEmpty()
        val extraSongs = generalBody?.let { parseSongsFromInnerTubeJson(it, limit) }.orEmpty()
        val mergedSongs = (primarySongs + extraSongs)
            .distinctBy { it.youtubeVideoId ?: it.id }
            .take(limit)
            .ifEmpty { searchSongsViaPiped(clean, limit) }

        val artists = deriveArtistsFromTracks(mergedSongs)
        val albums = deriveAlbumsFromTracks(mergedSongs)

        YtmSearchResult(
            songs = mergedSongs,
            artists = artists,
            albums = albums
        )
    }

    suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val payload = JSONObject().apply {
            put("context", webRemixContext())
            put("input", clean)
        }
        val body = postInnerTube("$INNERTUBE_BASE/music/get_search_suggestions?prettyPrint=false", payload)
            ?: return@withContext emptyList()
        runCatching {
            val root = JSONObject(body)
            val results = mutableListOf<String>()
            collectSuggestionStrings(root, results)
            results.distinct().take(8)
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // 2. InnerTube WEB_REMIX Browse (Home / Charts)
    // =========================================================================

    suspend fun fetchBrowseTracks(browseId: String = "FEmusic_charts", limit: Int = 20): List<Track> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("context", webRemixContext())
                put("browseId", browseId)
            }
            val body = postInnerTube("$INNERTUBE_BASE/browse?prettyPrint=false", payload)
                ?: return@withContext emptyList()
            parseSongsFromInnerTubeJson(body, limit)
        }

    // =========================================================================
    // 3. InnerTube WEB_REMIX Song Radio / Up Next (`RDAMVM{videoId}`)
    // =========================================================================

    suspend fun fetchSongRadio(seedTrack: Track, limit: Int = 18): List<Track> = withContext(Dispatchers.IO) {
        val videoId = resolveVideoIdForTrack(seedTrack) ?: return@withContext emptyList()
        val payload = JSONObject().apply {
            put("context", webRemixContext())
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
        }
        val body = postInnerTube("$INNERTUBE_BASE/next?prettyPrint=false", payload)
            ?: return@withContext emptyList()

        val radioTracks = parseWatchNextQueue(body, limit)
            .filter { it.youtubeVideoId != videoId && !it.title.equals(seedTrack.title, ignoreCase = true) }
        if (radioTracks.isNotEmpty()) {
            return@withContext radioTracks
        }
        // Fallback: search artist & mood on YouTube Music
        searchSongs("${seedTrack.artistName} songs", limit)
            .filter { it.youtubeVideoId != videoId }
    }

    // =========================================================================
    // 4. Direct Audio Stream Extraction (ANDROID_MUSIC / IOS -> Piped -> Invidious)
    // =========================================================================

    suspend fun resolveAudioForTrack(
        title: String,
        artistName: String,
        spotifyOrTrackId: String? = null,
        videoIdHint: String? = null,
        failedUrl: String? = null,
        forceRefresh: Boolean = false
    ): ResolvedFullAudio = withContext(Dispatchers.IO) {
        val candidateIds = LinkedHashSet<String>()
        if (isValidVideoId(videoIdHint)) {
            candidateIds.add(videoIdHint!!)
        }
        if (!spotifyOrTrackId.isNullOrBlank()) {
            getCachedYoutubeIdForSpotify(spotifyOrTrackId)?.let { candidateIds.add(it) }
        }

        val queryKey = "${title.trim().lowercase()}|${artistName.trim().lowercase()}"
        if (!forceRefresh) {
            videoIdQueryCache[queryKey]?.forEach { candidateIds.add(it) }
        }

        if (candidateIds.isEmpty() || forceRefresh) {
            val foundTracks = searchSongs("$title $artistName audio", limit = 6)
                .ifEmpty { searchSongs("$title $artistName", limit = 6) }
            val foundIds = foundTracks.mapNotNull { it.youtubeVideoId }.filter { isValidVideoId(it) }
            if (foundIds.isNotEmpty()) {
                videoIdQueryCache[queryKey] = foundIds
                foundIds.forEach { candidateIds.add(it) }
                if (!spotifyOrTrackId.isNullOrBlank()) {
                    cacheSpotifyToYoutubeId(spotifyOrTrackId, foundIds.first())
                }
            }
        }

        val orderedIds = candidateIds.toList()
        if (orderedIds.isEmpty()) {
            return@withContext ResolvedFullAudio(
                videoId = null,
                directAudioUrl = null,
                directAudioUrls = emptyList(),
                candidateVideoIds = emptyList(),
                sourceLabel = "ytm_not_found"
            )
        }

        for (vid in orderedIds.take(3)) {
            val resolved = resolveDirectStreamsForVideoId(
                videoId = vid,
                failedUrl = failedUrl,
                forceRefresh = forceRefresh
            )
            if (resolved != null && resolved.directAudioUrls.isNotEmpty()) {
                if (!spotifyOrTrackId.isNullOrBlank()) {
                    cacheSpotifyToYoutubeId(spotifyOrTrackId, vid)
                }
                return@withContext ResolvedFullAudio(
                    videoId = vid,
                    directAudioUrl = resolved.directAudioUrls.first(),
                    directAudioUrls = resolved.directAudioUrls,
                    candidateVideoIds = orderedIds,
                    sourceLabel = resolved.sourceLabel
                )
            }
        }

        // Return videoId candidates even if direct extraction momentarily failed so IFrame bridge can backstop
        ResolvedFullAudio(
            videoId = orderedIds.first(),
            directAudioUrl = null,
            directAudioUrls = emptyList(),
            candidateVideoIds = orderedIds,
            sourceLabel = "ytm_video_id_only"
        )
    }

    suspend fun resolveDirectStreamsForVideoId(
        videoId: String,
        failedUrl: String? = null,
        forceRefresh: Boolean = false
    ): YtmStreamResolution? = withContext(Dispatchers.IO) {
        if (!isValidVideoId(videoId)) return@withContext null

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = streamCache[videoId]
            if (cached != null && now - cached.first < STREAM_TTL_MS) {
                val filtered = cached.second.directAudioUrls.filter { it != failedUrl }
                if (filtered.isNotEmpty()) {
                    return@withContext cached.second.copy(directAudioUrls = filtered)
                }
            }
        }

        val collectedUrls = LinkedHashSet<String>()
        var winnerSource = "ytm_innertube"

        // Tier 1: InnerTube ANDROID_MUSIC /player
        val androidMusicUrls = extractStreamsFromInnerTubePlayer(
            videoId = videoId,
            endpoint = "$INNERTUBE_BASE/player?prettyPrint=false",
            contextJson = androidMusicContext(),
            userAgent = "com.google.android.apps.youtube.music/$ANDROID_MUSIC_VERSION (Linux; U; Android 14; en_US; Pixel 8 Build/UQ1A.240205.004) gzip"
        )
        androidMusicUrls.filter { it != failedUrl }.forEach { collectedUrls.add(it) }

        // Tier 2: InnerTube IOS /player (often provides clean direct m4a/aac streams without cipher)
        if (collectedUrls.isEmpty()) {
            val iosUrls = extractStreamsFromInnerTubePlayer(
                videoId = videoId,
                endpoint = "$YOUTUBE_INNERTUBE_BASE/player?prettyPrint=false",
                contextJson = iosClientContext(),
                userAgent = "com.google.ios.youtube/$IOS_CLIENT_VERSION (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"
            )
            if (iosUrls.isNotEmpty()) {
                winnerSource = "ytm_ios_player"
                iosUrls.filter { it != failedUrl }.forEach { collectedUrls.add(it) }
            }
        }

        // Tier 3: Public Piped API fallback (`/streams/{videoId}`)
        if (collectedUrls.isEmpty()) {
            val pipedUrls = extractStreamsFromPiped(videoId)
            if (pipedUrls.isNotEmpty()) {
                winnerSource = "piped_audio"
                pipedUrls.filter { it != failedUrl }.forEach { collectedUrls.add(it) }
            }
        }

        // Tier 4: Public Invidious API fallback (`/api/v1/videos/{videoId}`)
        if (collectedUrls.isEmpty()) {
            val invUrls = extractStreamsFromInvidious(videoId)
            if (invUrls.isNotEmpty()) {
                winnerSource = "invidious_audio"
                invUrls.filter { it != failedUrl }.forEach { collectedUrls.add(it) }
            }
        }

        if (collectedUrls.isEmpty()) return@withContext null

        val result = YtmStreamResolution(
            videoId = videoId,
            directAudioUrls = collectedUrls.toList(),
            sourceLabel = winnerSource
        )
        streamCache[videoId] = now to result
        AppLogger.i(TAG, "Resolved ${result.directAudioUrls.size} stream(s) for $videoId via $winnerSource")
        result
    }

    // =========================================================================
    // 5. YouTube Music Native Lyrics Fallback (`/next` -> Lyrics `/browse`)
    // =========================================================================

    suspend fun fetchNativeLyrics(
        title: String,
        artistName: String,
        videoIdHint: String? = null
    ): SyncedLyricsResult? = withContext(Dispatchers.IO) {
        val videoId = if (isValidVideoId(videoIdHint)) {
            videoIdHint!!
        } else {
            searchSongs("$title $artistName", limit = 3).firstOrNull()?.youtubeVideoId
        } ?: return@withContext null

        val nextPayload = JSONObject().apply {
            put("context", webRemixContext())
            put("videoId", videoId)
            put("isAudioOnly", true)
        }
        val nextBody = postInnerTube("$INNERTUBE_BASE/next?prettyPrint=false", nextPayload)
            ?: return@withContext null

        val lyricsBrowseId = findLyricsBrowseId(nextBody) ?: return@withContext null
        val browsePayload = JSONObject().apply {
            put("context", webRemixContext())
            put("browseId", lyricsBrowseId)
        }
        val browseBody = postInnerTube("$INNERTUBE_BASE/browse?prettyPrint=false", browsePayload)
            ?: return@withContext null

        val rawLyricsText = extractLyricsTextFromBrowse(browseBody) ?: return@withContext null
        val lines = rawLyricsText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { idx, line -> LyricLine(timestampMs = idx * 3_500L, text = line) }

        if (lines.isEmpty()) return@withContext null
        SyncedLyricsResult(
            lines = lines,
            isSynced = false,
            sourceLabel = "YouTube Music Lyrics"
        )
    }

    // =========================================================================
    // Private InnerTube / Piped / Invidious Helpers
    // =========================================================================

    private suspend fun resolveVideoIdForTrack(track: Track): String? {
        if (isValidVideoId(track.youtubeVideoId)) return track.youtubeVideoId
        getCachedYoutubeIdForSpotify(track.id)?.let { return it }
        getCachedYoutubeIdForSpotify(track.providerTrackId)?.let { return it }
        val found = searchSongs("${track.title} ${track.artistName}", limit = 3)
            .firstOrNull()?.youtubeVideoId
        if (isValidVideoId(found)) {
            cacheSpotifyToYoutubeId(track.id, found!!)
            return found
        }
        return null
    }

    private fun webRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", WEB_REMIX_VERSION)
            put("hl", "en")
            put("gl", "IN")
            put("platform", "DESKTOP")
        })
    }

    private fun androidMusicContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "ANDROID_MUSIC")
            put("clientVersion", ANDROID_MUSIC_VERSION)
            put("androidSdkVersion", 34)
            put("osName", "Android")
            put("osVersion", "14")
            put("hl", "en")
            put("gl", "IN")
            put("platform", "MOBILE")
        })
    }

    private fun iosClientContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "IOS")
            put("clientVersion", IOS_CLIENT_VERSION)
            put("deviceMake", "Apple")
            put("deviceModel", "iPhone16,2")
            put("osName", "iPhone")
            put("osVersion", "17.5.1.21F90")
            put("hl", "en")
            put("gl", "IN")
        })
    }

    private fun postInnerTube(
        url: String,
        payload: JSONObject,
        userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    ): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("User-Agent", userAgent)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", WEB_REMIX_VERSION)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "InnerTube POST failed ($url): ${err.message}")
        }.getOrNull()
    }

    private fun getJson(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun extractStreamsFromInnerTubePlayer(
        videoId: String,
        endpoint: String,
        contextJson: JSONObject,
        userAgent: String
    ): List<String> {
        val payload = JSONObject().apply {
            put("context", contextJson)
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }
        val body = postInnerTube(endpoint, payload, userAgent) ?: return emptyList()
        return runCatching {
            val root = JSONObject(body)
            val streamingData = root.optJSONObject("streamingData") ?: return@runCatching emptyList()
            val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
            val candidates = mutableListOf<Triple<Int, Int, String>>() // (priority, bitrate, url)

            for (i in 0 until adaptive.length()) {
                val fmt = adaptive.optJSONObject(i) ?: continue
                val mime = fmt.optString("mimeType").lowercase()
                if (!mime.startsWith("audio/")) continue
                val directUrl = fmt.optString("url").takeIf { it.startsWith("https://") } ?: continue
                val bitrate = fmt.optInt("bitrate", fmt.optInt("averageBitrate", 128000))
                val priority = when {
                    mime.contains("audio/mp4") -> 0 // Best ExoPlayer compatibility (m4a / AAC)
                    mime.contains("audio/webm") -> 1 // Opus
                    else -> 2
                }
                candidates.add(Triple(priority, bitrate, directUrl))
            }

            // Sort: prefer audio/mp4 first, then highest bitrate <= 256kbps
            candidates
                .sortedWith(
                    compareBy<Triple<Int, Int, String>> { it.first }
                        .thenByDescending { if (it.second <= 260_000) it.second else 150_000 }
                )
                .map { it.third }
                .distinct()
                .take(4)
        }.getOrDefault(emptyList())
    }

    private fun extractStreamsFromPiped(videoId: String): List<String> {
        val ordered = orderedList(pipedInstances, fastestPiped)
        for (base in ordered) {
            val body = getJson("$base/streams/$videoId") ?: continue
            val urls = runCatching {
                val root = JSONObject(body)
                val streams = root.optJSONArray("audioStreams") ?: return@runCatching emptyList()
                val candidates = mutableListOf<Triple<Int, Int, String>>()
                for (i in 0 until streams.length()) {
                    val item = streams.optJSONObject(i) ?: continue
                    val u = item.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val mime = item.optString("mimeType").lowercase()
                    val bitrate = item.optInt("bitrate", 128000)
                    val prio = when {
                        mime.contains("mp4") || mime.contains("m4a") -> 0
                        mime.contains("webm") || mime.contains("opus") -> 1
                        else -> 2
                    }
                    candidates.add(Triple(prio, bitrate, u))
                }
                candidates
                    .sortedWith(compareBy<Triple<Int, Int, String>> { it.first }.thenByDescending { it.second })
                    .map { it.third }
                    .distinct()
                    .take(4)
            }.getOrDefault(emptyList())

            if (urls.isNotEmpty()) {
                fastestPiped = base
                return urls
            }
        }
        return emptyList()
    }

    private fun extractStreamsFromInvidious(videoId: String): List<String> {
        val ordered = orderedList(invidiousInstances, fastestInvidious)
        for (base in ordered) {
            val body = getJson("$base/api/v1/videos/$videoId?fields=adaptiveFormats") ?: continue
            val urls = runCatching {
                val root = JSONObject(body)
                val formats = root.optJSONArray("adaptiveFormats") ?: return@runCatching emptyList()
                val candidates = mutableListOf<Triple<Int, Int, String>>()
                for (i in 0 until formats.length()) {
                    val item = formats.optJSONObject(i) ?: continue
                    val type = item.optString("type").lowercase()
                    if (!type.startsWith("audio/")) continue
                    val u = item.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val bitrate = item.optString("bitrate").toIntOrNull() ?: 128000
                    val prio = if (type.contains("mp4")) 0 else 1
                    candidates.add(Triple(prio, bitrate, u))
                }
                candidates
                    .sortedWith(compareBy<Triple<Int, Int, String>> { it.first }.thenByDescending { it.second })
                    .map { it.third }
                    .distinct()
                    .take(4)
            }.getOrDefault(emptyList())

            if (urls.isNotEmpty()) {
                fastestInvidious = base
                return urls
            }
        }
        return emptyList()
    }

    private fun searchSongsViaPiped(query: String, limit: Int): List<Track> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val ordered = orderedList(pipedInstances, fastestPiped)
        for (base in ordered) {
            val body = getJson("$base/search?q=$encoded&filter=music_songs") ?: continue
            val tracks = runCatching {
                val root = JSONObject(body)
                val items = root.optJSONArray("items") ?: return@runCatching emptyList()
                val out = mutableListOf<Track>()
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val rawUrl = item.optString("url")
                    val vid = rawUrl.substringAfter("v=", "").substringBefore("&")
                        .takeIf { isValidVideoId(it) } ?: continue
                    val title = item.optString("title").trim().takeIf { it.isNotBlank() } ?: continue
                    val artist = item.optString("uploaderName").trim()
                        .removeSuffix(" - Topic")
                        .ifBlank { "Music Artist" }
                    val thumb = item.optString("thumbnail")
                        .takeIf { it.startsWith("http") }
                        ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                    val durationSec = item.optLong("duration", 210L).coerceAtLeast(30L)
                    out.add(buildTrack(vid, title, artist, title, thumb, durationSec * 1000L))
                    if (out.size >= limit) break
                }
                out
            }.getOrDefault(emptyList())
            if (tracks.isNotEmpty()) {
                fastestPiped = base
                return tracks
            }
        }
        return emptyList()
    }

    // =========================================================================
    // InnerTube JSON Recursive Parsers (Resilient to Layout Changes)
    // =========================================================================

    private fun parseSongsFromInnerTubeJson(rawJson: String, limit: Int): List<Track> {
        return runCatching {
            val root = JSONObject(rawJson)
            val collected = LinkedHashMap<String, Track>()
            walkForMusicItems(root, collected, limit)
            collected.values.toList()
        }.getOrDefault(emptyList())
    }

    private fun walkForMusicItems(node: Any?, out: LinkedHashMap<String, Track>, limit: Int) {
        if (node == null || out.size >= limit) return
        when (node) {
            is JSONObject -> {
                val listItem = node.optJSONObject("musicResponsiveListItemRenderer")
                if (listItem != null) {
                    parseResponsiveListItem(listItem)?.let { tr ->
                        val key = tr.youtubeVideoId ?: tr.id
                        if (!out.containsKey(key)) out[key] = tr
                    }
                    if (out.size >= limit) return
                }
                val twoRow = node.optJSONObject("musicTwoRowItemRenderer")
                if (twoRow != null) {
                    parseTwoRowItem(twoRow)?.let { tr ->
                        val key = tr.youtubeVideoId ?: tr.id
                        if (!out.containsKey(key)) out[key] = tr
                    }
                    if (out.size >= limit) return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    val k = keys.next()
                    if (k == "musicResponsiveListItemRenderer" || k == "musicTwoRowItemRenderer") continue
                    walkForMusicItems(node.opt(k), out, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    walkForMusicItems(node.opt(i), out, limit)
                }
            }
        }
    }

    private fun parseResponsiveListItem(item: JSONObject): Track? {
        val videoId = extractVideoId(item) ?: return null
        val flexColumns = item.optJSONArray("flexColumns") ?: return null
        if (flexColumns.length() == 0) return null

        val title = extractFlexColumnText(flexColumns.optJSONObject(0)).trim()
        if (title.isBlank()) return null

        val subtitleParts = extractFlexColumnRuns(flexColumns.optJSONObject(1))
        var artist = "Music Artist"
        var album = title
        var durationMs = 210_000L

        val filteredMeta = subtitleParts.filterNot {
            it == "•" || it == "·" || it.equals("Song", true) || it.equals("Video", true) ||
                it.contains("plays", true) || it.contains("views", true)
        }
        if (filteredMeta.isNotEmpty()) {
            artist = filteredMeta.first()
        }
        filteredMeta.forEach { token ->
            parseDurationMs(token)?.let { durationMs = it }
        }
        val nonDurationMeta = filteredMeta.filter { parseDurationMs(it) == null }
        if (nonDurationMeta.size >= 2) {
            album = nonDurationMeta[1]
        }

        // Fixed columns sometimes carry the track duration
        val fixedCols = item.optJSONArray("fixedColumns")
        if (fixedCols != null) {
            for (i in 0 until fixedCols.length()) {
                val text = extractFixedColumnText(fixedCols.optJSONObject(i))
                parseDurationMs(text)?.let { durationMs = it }
            }
        }

        val artwork = extractBestThumbnail(item) ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return buildTrack(videoId, title, artist, album, artwork, durationMs)
    }

    private fun parseTwoRowItem(item: JSONObject): Track? {
        val videoId = extractVideoId(item) ?: return null
        val title = extractRunsJoined(item.optJSONObject("title")).trim()
        if (title.isBlank()) return null
        val subtitleRuns = extractRunsList(item.optJSONObject("subtitle"))
            .filterNot { it == "•" || it == "·" || it.equals("Song", true) || it.equals("Single", true) }
        val artist = subtitleRuns.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Music Artist"
        val artwork = extractBestThumbnail(item) ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return buildTrack(videoId, title, artist, title, artwork, 210_000L)
    }

    private fun parseWatchNextQueue(rawJson: String, limit: Int): List<Track> {
        return runCatching {
            val root = JSONObject(rawJson)
            val collected = LinkedHashMap<String, Track>()
            walkForWatchNextItems(root, collected, limit)
            collected.values.toList()
        }.getOrDefault(emptyList())
    }

    private fun walkForWatchNextItems(node: Any?, out: LinkedHashMap<String, Track>, limit: Int) {
        if (node == null || out.size >= limit) return
        when (node) {
            is JSONObject -> {
                val panelItem = node.optJSONObject("playlistPanelVideoRenderer")
                if (panelItem != null) {
                    val vid = panelItem.optString("videoId").takeIf { isValidVideoId(it) }
                    val title = extractRunsJoined(panelItem.optJSONObject("title")).trim()
                    if (vid != null && title.isNotBlank() && !out.containsKey(vid)) {
                        val artist = extractRunsList(panelItem.optJSONObject("longBylineText"))
                            .firstOrNull { it != "•" && it != "·" }
                            ?: extractRunsJoined(panelItem.optJSONObject("shortBylineText")).ifBlank { "Music Artist" }
                        val durationMs = parseDurationMs(extractRunsJoined(panelItem.optJSONObject("lengthText")))
                            ?: 210_000L
                        val art = extractBestThumbnail(panelItem) ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                        out[vid] = buildTrack(vid, title, artist, title, art, durationMs)
                    }
                    if (out.size >= limit) return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    val k = keys.next()
                    if (k == "playlistPanelVideoRenderer") continue
                    walkForWatchNextItems(node.opt(k), out, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    walkForWatchNextItems(node.opt(i), out, limit)
                }
            }
        }
    }

    private fun findLyricsBrowseId(rawJson: String): String? {
        return runCatching {
            val root = JSONObject(rawJson)
            findLyricsBrowseIdRecursive(root)
        }.getOrNull()
    }

    private fun findLyricsBrowseIdRecursive(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                val browseId = node.optString("browseId")
                if (browseId.startsWith("MPLYt")) return browseId
                val keys = node.keys()
                while (keys.hasNext()) {
                    val hit = findLyricsBrowseIdRecursive(node.opt(keys.next()))
                    if (hit != null) return hit
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val hit = findLyricsBrowseIdRecursive(node.opt(i))
                    if (hit != null) return hit
                }
            }
        }
        return null
    }

    private fun extractLyricsTextFromBrowse(rawJson: String): String? {
        return runCatching {
            val root = JSONObject(rawJson)
            extractShelfDescriptionText(root)
        }.getOrNull()
    }

    private fun extractShelfDescriptionText(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                val shelf = node.optJSONObject("musicDescriptionShelfRenderer")
                if (shelf != null) {
                    val text = extractRunsJoined(shelf.optJSONObject("description")).trim()
                    if (text.length > 20) return text
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val hit = extractShelfDescriptionText(node.opt(keys.next()))
                    if (hit != null) return hit
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val hit = extractShelfDescriptionText(node.opt(i))
                    if (hit != null) return hit
                }
            }
        }
        return null
    }

    private fun collectSuggestionStrings(node: Any?, out: MutableList<String>) {
        if (out.size >= 10 || node == null) return
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("searchSuggestionRenderer")
                if (renderer != null) {
                    val text = extractRunsJoined(renderer.optJSONObject("suggestion")).trim()
                    if (text.isNotBlank()) out.add(text)
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 10) {
                    collectSuggestionStrings(node.opt(keys.next()), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 10) break
                    collectSuggestionStrings(node.opt(i), out)
                }
            }
        }
    }

    private fun extractVideoId(obj: JSONObject): String? {
        obj.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { isValidVideoId(it) }?.let { return it }
        obj.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")
            ?.takeIf { isValidVideoId(it) }?.let { return it }
        obj.optJSONObject("overlay")
            ?.optJSONObject("musicItemThumbnailOverlayRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("videoId")
            ?.takeIf { isValidVideoId(it) }
            ?.let { return it }

        // Deep scan inside flexColumns[0] runs for watchEndpoint.videoId
        val flex = obj.optJSONArray("flexColumns")?.optJSONObject(0)
        val runs = flex?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")?.optJSONArray("runs")
        if (runs != null) {
            for (i in 0 until runs.length()) {
                val vid = runs.optJSONObject(i)
                    ?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId")
                if (isValidVideoId(vid)) return vid
            }
        }
        return null
    }

    private fun extractFlexColumnText(colObj: JSONObject?): String {
        val textObj = colObj?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")
        return extractRunsJoined(textObj)
    }

    private fun extractFixedColumnText(colObj: JSONObject?): String {
        val textObj = colObj?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")?.optJSONObject("text")
        return extractRunsJoined(textObj)
    }

    private fun extractFlexColumnRuns(colObj: JSONObject?): List<String> {
        val textObj = colObj?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")
        return extractRunsList(textObj)
    }

    private fun extractRunsJoined(textObj: JSONObject?): String {
        if (textObj == null) return ""
        val runs = textObj.optJSONArray("runs")
        if (runs != null && runs.length() > 0) {
            val sb = StringBuilder()
            for (i in 0 until runs.length()) {
                sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
            return sb.toString()
        }
        return textObj.optString("simpleText")
    }

    private fun extractRunsList(textObj: JSONObject?): List<String> {
        if (textObj == null) return emptyList()
        val runs = textObj.optJSONArray("runs") ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until runs.length()) {
            val t = runs.optJSONObject(i)?.optString("text")?.trim().orEmpty()
            if (t.isNotBlank()) out.add(t)
        }
        return out
    }

    private fun extractBestThumbnail(obj: JSONObject): String? {
        val thumbs = obj.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: return null

        var bestUrl: String? = null
        var bestW = -1
        for (i in 0 until thumbs.length()) {
            val t = thumbs.optJSONObject(i) ?: continue
            val u = t.optString("url").takeIf { it.startsWith("http") } ?: continue
            val w = t.optInt("width", 0)
            if (w >= bestW) {
                bestW = w
                bestUrl = u
            }
        }
        return bestUrl?.let { upscaleYoutubeThumb(it) }
    }

    private fun upscaleYoutubeThumb(url: String): String {
        // Request crisp 544x544 artwork from Google/YT Music lh3 CDN
        return url.replace(Regex("=w\\d+-h\\d+"), "=w544-h544")
    }

    private fun parseDurationMs(raw: String): Long? {
        val clean = raw.trim()
        if (!clean.contains(":")) return null
        val parts = clean.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> null
        }?.takeIf { it >= 15_000L }
    }

    private fun buildTrack(
        videoId: String,
        title: String,
        artist: String,
        album: String,
        artworkUrl: String,
        durationMs: Long
    ): Track {
        val slugArtist = artist.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "artist" }
        val slugAlbum = album.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "single" }
        val genre = inferGenre(title, artist)
        val language = when (genre) {
            "Bollywood" -> "Hindi"
            "Punjabi" -> "Punjabi"
            else -> "English"
        }
        return Track(
            id = "ytm_$videoId",
            providerTrackId = videoId,
            providerId = "ytmusic",
            title = title,
            artistId = "art_$slugArtist",
            artistName = artist,
            albumId = "alb_$slugAlbum",
            albumTitle = album,
            genre = genre,
            language = language,
            mood = inferMood(title, artist),
            durationMs = durationMs.coerceAtLeast(30_000L),
            releaseDate = "2025",
            bpm = 120,
            artworkRes = R.drawable.img_trubble_editorial_vinyl,
            artworkUrl = artworkUrl,
            streamUrl = null, // Resolved on demand via ANDROID_MUSIC / IOS / Piped / Invidious
            youtubeVideoId = videoId,
            rightsStatus = StreamingRightsStatus.LICENSED_PROVIDER
        )
    }

    private fun deriveArtistsFromTracks(tracks: List<Track>): List<ArtistProfile> {
        return tracks
            .groupBy { it.artistName.trim() }
            .entries
            .filter { it.key.isNotBlank() && !it.key.equals("Music Artist", true) }
            .take(12)
            .map { (name, items) ->
                val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "artist" }
                ArtistProfile(
                    id = "art_$slug",
                    name = name,
                    primaryGenre = items.first().genre,
                    region = "Global",
                    biography = "Trending artist on Trubble",
                    portraitRes = R.drawable.img_trubble_artist_portrait,
                    portraitUrl = items.firstOrNull()?.artworkUrl,
                    isVerifiedIndependent = true
                )
            }
    }

    private fun deriveAlbumsFromTracks(tracks: List<Track>): List<AlbumRecord> {
        return tracks
            .groupBy { it.albumId }
            .values
            .take(10)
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

    private fun inferGenre(title: String, artist: String): String {
        val text = "$title $artist".lowercase()
        return when {
            listOf("lofi", "lo-fi", "chillhop", "study", "rain").any { text.contains(it) } -> "Lo-Fi"
            listOf("punjabi", "diljit", "ap dhillon", "karan aujla", "sidhu", "shubh").any { text.contains(it) } -> "Punjabi"
            listOf("arijit", "pritam", "shreya", "bollywood", "vishal", "atif", "arman", "darshan").any { text.contains(it) } -> "Bollywood"
            listOf("rap", "hip hop", "hip-hop", "drake", "kendrick", "travis", "divine", "emiway", "krsna").any { text.contains(it) } -> "Hip-Hop"
            listOf("workout", "gym", "phonk", "edm", "remix", "club").any { text.contains(it) } -> "Workout"
            listOf("indie", "acoustic", "anuv", "prateek", "coldplay").any { text.contains(it) } -> "Indie"
            else -> "Pop"
        }
    }

    private fun inferMood(title: String, artist: String): MoodCategory {
        val text = "$title $artist".lowercase()
        return when {
            listOf("lofi", "lo-fi", "study", "focus", "instrumental").any { text.contains(it) } -> MoodCategory.FOCUS
            listOf("workout", "gym", "phonk", "party", "dance").any { text.contains(it) } -> MoodCategory.WORKOUT
            listOf("night", "midnight", "slowed", "reverb", "sad", "alone").any { text.contains(it) } -> MoodCategory.SLEEP
            listOf("chill", "acoustic", "calm", "breeze").any { text.contains(it) } -> MoodCategory.CHILL
            else -> MoodCategory.HAPPY
        }
    }

    private fun orderedList(items: List<String>, preferred: String?): List<String> {
        if (preferred == null || preferred !in items) return items
        return listOf(preferred) + items.filter { it != preferred }
    }

    private fun Double.formatOneDecimal(): String = String.format(java.util.Locale.US, "%.1f", this)

    private fun isValidVideoId(id: String?): Boolean {
        if (id.isNullOrBlank()) return false
        return id.length == 11 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }
}
