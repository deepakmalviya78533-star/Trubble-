package com.example.integrations

import android.content.Context
import com.example.data.local.DownloadEntity
import com.example.data.local.TrubbleDao
import com.example.data.model.DownloadStatus
import com.example.data.model.Track
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class TrubbleDownloadEngine(
    private val context: Context,
    private val dao: TrubbleDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val offlineDir: File
        get() = File(context.filesDir, "trubble_offline_cache").apply { if (!exists()) mkdirs() }

    fun startDownload(track: Track) {
        activeJobs[track.id]?.cancel()
        val job = scope.launch {
            val dest = File(offlineDir, "${track.id}.m4a")
            val now = System.currentTimeMillis()
            dao.upsertDownload(
                DownloadEntity(track.id, dest.absolutePath, DownloadStatus.DOWNLOADING.name, 0.05f, 0L, now)
            )
            try {
                when {
                    track.rawAudioRes != null -> {
                        context.resources.openRawResource(track.rawAudioRes).use { input ->
                            FileOutputStream(dest).use { output ->
                                val buf = ByteArray(8192)
                                var total = 0L
                                var read: Int
                                while (input.read(buf).also { read = it } != -1) {
                                    output.write(buf, 0, read)
                                    total += read
                                }
                                delay(160L)
                                dao.upsertDownload(
                                    DownloadEntity(
                                        trackId = track.id,
                                        localPath = dest.absolutePath,
                                        status = DownloadStatus.COMPLETED.name,
                                        progress = 1f,
                                        bytesSize = total,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                    !track.streamUrl.isNullOrBlank() -> {
                        val safeUrl = track.streamUrl.trim().let { raw ->
                            if (raw.startsWith("http://", ignoreCase = true)) "https://" + raw.substring(7) else raw
                        }
                        if (!safeUrl.startsWith("https://")) error("Non-HTTPS download URL rejected")
                        val req = Request.Builder()
                            .url(safeUrl)
                            .header(
                                "User-Agent",
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                            )
                            .build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val body = resp.body ?: error("Empty stream body")
                            val contentLen = body.contentLength().coerceAtLeast(1L)
                            body.byteStream().use { input ->
                                FileOutputStream(dest).use { output ->
                                    val buf = ByteArray(16_384)
                                    var total = 0L
                                    var read: Int
                                    var lastUpdateMs = 0L
                                    while (input.read(buf).also { read = it } != -1) {
                                        output.write(buf, 0, read)
                                        total += read
                                        val nowMs = System.currentTimeMillis()
                                        if (nowMs - lastUpdateMs >= 250L) {
                                            lastUpdateMs = nowMs
                                            val prog = (total.toFloat() / contentLen.toFloat()).coerceIn(0.08f, 0.98f)
                                            dao.upsertDownload(
                                                DownloadEntity(track.id, dest.absolutePath, DownloadStatus.DOWNLOADING.name, prog, total, nowMs)
                                            )
                                        }
                                    }
                                    dao.upsertDownload(
                                        DownloadEntity(track.id, dest.absolutePath, DownloadStatus.COMPLETED.name, 1f, total, System.currentTimeMillis())
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        dao.upsertDownload(
                            DownloadEntity(track.id, "", DownloadStatus.FAILED.name, 0f, 0L, System.currentTimeMillis())
                        )
                    }
                }
            } catch (_: Exception) {
                if (dest.exists()) dest.delete()
                dao.upsertDownload(
                    DownloadEntity(track.id, "", DownloadStatus.FAILED.name, 0f, 0L, System.currentTimeMillis())
                )
            } finally {
                activeJobs.remove(track.id)
            }
        }
        activeJobs[track.id] = job
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            dao.upsertDownload(
                DownloadEntity(trackId, "", DownloadStatus.PAUSED.name, 0.35f, 0L, System.currentTimeMillis())
            )
        }
    }

    fun removeDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            listOf("$trackId.m4a", "$trackId.ogg").forEach { name ->
                val file = File(offlineDir, name)
                if (file.exists()) file.delete()
            }
            dao.deleteDownload(trackId)
        }
    }

    fun clearAllDownloads() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.launch {
            offlineDir.listFiles()?.forEach { it.delete() }
            dao.clearDownloads()
        }
    }

    fun totalBytesUsed(): Long {
        return offlineDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun release() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.cancel()
    }
}
