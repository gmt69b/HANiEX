package com.yenaly.han1meviewer.worker

import com.yenaly.han1meviewer.util.logId
import com.yenaly.han1meviewer.util.logHost

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import kotlinx.serialization.json.put
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.toBitmap
import com.yenaly.han1meviewer.DOWNLOAD_NOTIFICATION_CHANNEL
import com.yenaly.han1meviewer.EMPTY_STRING
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.HFileManager
import com.yenaly.han1meviewer.HFileManager.createVideoName
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.network.ServiceCreator
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.util.SafFileManager
import com.yenaly.han1meviewer.util.DownloadFailure
import com.yenaly.han1meviewer.util.DownloadFailureKind
import com.yenaly.han1meviewer.util.DownloadFailureStore
import com.yenaly.han1meviewer.util.SiteDownloadClients
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.util.await
import com.yenaly.han1meviewer.util.createFileIfNotExists
import com.yenaly.han1meviewer.util.saveTo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.internal.closeQuietly
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.CancellationException
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import androidx.hilt.work.HiltWorker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@HiltWorker
class HanimeDownloadWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val downloadFailureStore: Lazy<DownloadFailureStore>,
    private val downloadSchedule: Lazy<DownloadSchedule>,
    private val safFileManager: Lazy<SafFileManager>,
    private val siteDownloadClients: Lazy<SiteDownloadClients>,
) : CoroutineWorker(context, workerParams), WorkerMixin {

    data class Args(
        val quality: String?,
        val downloadUrl: String?,
        val videoType: String?,
        val hanimeName: String,
        val videoCode: String,
        val coverUrl: String,

        val groupId: Int? = null,
    ) {
        companion object {
            fun fromEntity(entity: HanimeDownloadEntity): Args {
                return Args(
                    quality = entity.quality,
                    downloadUrl = entity.videoUrl,
                    videoType = entity.suffix,
                    hanimeName = entity.title,
                    videoCode = entity.videoCode,
                    coverUrl = entity.coverUrl,
                    groupId = entity.groupId,
                )
            }
        }
    }

    companion object {
        const val TAG = "HanimeDownloadWorker"

        const val RESPONSE_INTERVAL = 500L

        const val BACKOFF_DELAY = 10_000L

        private const val READ_BUFFER_SIZE = 256 * 1024
        private const val SYNC_INTERVAL = 5_000L

        private const val MAX_STREAM_RETRY_COUNT = 3

        const val FAST_PATH_CANCEL = "fast_path_cancel"
        const val DELETE = "delete"
        const val QUALITY = "quality"
        const val DOWNLOAD_URL = "download_url"
        const val VIDEO_TYPE = "video_type"
        const val HANIME_NAME = "hanime_name"
        const val VIDEO_CODE = "video_code"
        const val COVER_URL = "cover_url"
        const val GROUP_ID = "group_id"
        const val NO_GROUP_ID = -1
        const val REDOWNLOAD = "redownload"
        const val IN_WAITING_QUEUE = "in_waiting_queue"

        const val PROGRESS = "progress"

        private val CONTENT_RANGE_LENGTH_REGEX = Regex("/([0-9]+)$")

        inline fun build(
            constraintsRequired: Boolean = true,
            unmeteredOnly: Boolean = false,
            action: OneTimeWorkRequest.Builder.() -> Unit = {}
        ): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .setRequiresStorageNotLow(true)
                .build()
            return OneTimeWorkRequestBuilder<HanimeDownloadWorker>()
                .addTag(TAG)
                .let { builder ->
                    if (constraintsRequired) {
                        builder.setConstraints(constraints)
                    } else {
                        builder
                    }
                }.setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    BACKOFF_DELAY, TimeUnit.MILLISECONDS
                ).apply(action).build()
        }

        fun getRunningWorkInfoCount(context: Context): Flow<Int> {
            return WorkManager.getInstance(context)
                .getWorkInfosByTagFlow(TAG)
                .map { workInfos ->
                    workInfos.count {
                        it.state == WorkInfo.State.RUNNING
                    }
                }.distinctUntilChanged()
        }
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    private val hanimeName by inputData(HANIME_NAME, EMPTY_STRING)
    private val downloadUrl by inputData(DOWNLOAD_URL, EMPTY_STRING)
    private val videoType by inputData(VIDEO_TYPE, HFileManager.DEF_VIDEO_TYPE)
    private val quality by inputData(QUALITY, EMPTY_STRING)
    private val videoCode by inputData(VIDEO_CODE, EMPTY_STRING)
    private val coverUrl by inputData(COVER_URL, EMPTY_STRING)
    private val groupId by inputData(GROUP_ID, NO_GROUP_ID)

    private val fastPathCancel by inputData(FAST_PATH_CANCEL, false)
    private val shouldDelete by inputData(DELETE, false)
    private val shouldRedownload by inputData(REDOWNLOAD, false)
    private val isInWaitingQueue by inputData(IN_WAITING_QUEUE, false)

    private val downloadId = Random.nextInt()

    private val mainScope = CoroutineScope(Dispatchers.Main.immediate)
    private val dbScope = CoroutineScope(Dispatchers.IO)

    override suspend fun doWork(): Result {
        Log.i(
            TAG,
            "▶ Worker 开始：videoCode=${videoCode.logId()}, quality=$quality, redownload=$shouldRedownload, " +
                    "waiting=$isInWaitingQueue, delete=$shouldDelete, attempt=$runAttemptCount"
        )
        if (fastPathCancel) return Result.success()

        if (!isInWaitingQueue && !shouldDelete) {
            if (!downloadSchedule.get().isAllowed(context)) {
                DatabaseRepo.HanimeDownload.markQueued(videoCode)
                downloadSchedule.get().arm(context)
                return Result.success(workDataOf(DownloadState.STATE to DownloadState.Queued.mask))
            }
            downloadFailureStore.get().clear(context, videoCode)
            try {
                setForeground(createForegroundInfo())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "setForeground refused", e)
            }
        }
        return download()
    }

    private var lastHttpCode: Int? = null
    private var lastSetupError: Exception? = null

    private suspend fun insertPlaceholder(state: DownloadState) {
        if (DatabaseRepo.HanimeDownload.find(videoCode, quality) != null) return
        DatabaseRepo.HanimeDownload.insert(
            HanimeDownloadEntity(
                groupId = groupId.takeIf { it > 0 }
                    ?: DatabaseRepo.HanimeDownload.groupIdForVideoCode(videoCode),
                coverUrl = coverUrl,
                coverUri = null,
                title = hanimeName,
                addDate = System.currentTimeMillis(),
                videoCode = videoCode,
                videoUri = "pending.$videoType",
                quality = quality,
                videoUrl = downloadUrl,
                length = 0,
                downloadedLength = 0,
                state = state,
            )
        )
    }

    private suspend fun failBeforeStart(error: Exception?): Result {
        if (isInWaitingQueue) {
            insertPlaceholder(DownloadState.Queued)
            return Result.success()
        }
        val entity = DatabaseRepo.HanimeDownload.find(videoCode, quality)
        if (entity == null) {
            insertPlaceholder(DownloadState.Failed)
        } else {
            DatabaseRepo.HanimeDownload.updateKeepingGroup(entity.copy(state = DownloadState.Failed))
        }
        val reason = error?.toDownloadErrorMessage()
            ?: context.getString(R.string.download_error_file_info)
        reportFailure(error, null, reason)
        logDownloadResult("failure", "setup")
        return Result.failure(workDataOf(DownloadState.STATE to DownloadState.Failed.mask))
    }

    private fun reportFailure(e: Throwable?, httpCode: Int?, fallbackMessage: String) {
        val failure = recordFailure(e, httpCode, fallbackMessage)
        val retrying = DownloadRetry.willRetry(context, videoCode, failure)
        if (retrying) showRetryNotification(failure.message) else showFailureNotification(failure.message)
        val text = context.getString(
            if (retrying) R.string.download_task_retrying_s_reason_s
            else R.string.download_task_failed_s_reason_s,
            hanimeName, failure.message,
        )
        mainScope.launch {
            GlobalToasts.show(
                text,
                level = if (retrying) GlobalToasts.ToastLevel.WARNING else GlobalToasts.ToastLevel.ERROR,
            )
        }
    }

    private suspend fun createNewRaf(file: File): HanimeDownloadEntity? {
        return withContext(Dispatchers.IO) {
            var raf: RandomAccessFile? = null
            var safUri: Uri? = null
            try {

                safUri = resolveSafUri()
                Log.i(TAG, "SAF uri resolved: ${safUri != null}")
                if (safUri != null) {
                    context.contentResolver.openFileDescriptor(safUri, "rw")?.closeQuietly()
                } else {
                    file.createFileIfNotExists()
                    raf = RandomAccessFile(file, "rw")
                }

                val len = fetchContentLength()
                if (len == null) {
                    Log.e(TAG, "❌ 文件长度获取失败：videoCode=${videoCode.logId()}, url host=${downloadUrl.logHost()}")
                    safFileManager.get().cleanupFailedDownload(context, videoCode, file.name, safUri)
                    return@withContext null
                }
                Log.i(TAG, "文件长度获取成功：videoCode=${videoCode.logId()}, length=$len")
                if (len > 0) {

                    val entity = HanimeDownloadEntity(
                        groupId = groupId.takeIf { it > 0 }
                            ?: DatabaseRepo.HanimeDownload.groupIdForVideoCode(videoCode),
                        coverUrl = coverUrl,
                        coverUri = null,
                        title = hanimeName,
                        addDate = System.currentTimeMillis(),
                        videoCode = videoCode,
                        videoUri = safUri?.toString() ?: file.toUri().toString(),
                        quality = quality,
                        videoUrl = downloadUrl,
                        length = len,
                        downloadedLength = 0,
                        state = if (isInWaitingQueue) DownloadState.Queued else DownloadState.Downloading
                    )
                    DatabaseRepo.HanimeDownload.insert(entity)
                    Log.i(TAG, "📥 实体入库：videoCode=${videoCode.logId()}, quality=$quality, length=$len")

                    raf?.setLength(len)
                    return@withContext entity
                }
            } catch (e: Exception) {
                if (e is CancellationException || e.isStoppedCancellation() || e.isRetryableNetworkError()) {
                    throw e
                }
                lastSetupError = e
                e.printStackTrace()
                safFileManager.get().cleanupFailedDownload(context, videoCode, file.name, safUri)
            } finally {
                raf?.closeQuietly()
            }
            null
        }
    }

    private suspend fun fetchContentLength(): Long? {
        requestContentLength(useHead = true)?.let { return it }
        return requestContentLength(useHead = false)
    }

    private suspend fun requestContentLength(useHead: Boolean): Long? {
        val requestBuilder = Request.Builder().url(downloadUrl).apply {
            siteDownloadClients.get().headersFor(videoCode, downloadUrl).forEach { (k, v) -> header(k, v) }
        }
        val request = if (useHead) {
            requestBuilder.head().build()
        } else {
            requestBuilder.header("Range", "bytes=0-0").get().build()
        }
        return try {
            siteClient().newCall(request).await().use { response ->
                if (!response.isSuccessful) {
                    lastHttpCode = response.code
                    return@use null
                }
                lastHttpCode = null
                if (useHead) {
                    response.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
                        ?: response.contentLengthFromContentRange()
                } else {

                    if (response.code == 200) {
                        response.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
                    } else {
                        response.contentLengthFromContentRange()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.isRetryableNetworkError()) throw e
            null
        }
    }

    private fun Response.contentLengthFromContentRange(): Long? {
        return header("Content-Range")
            ?.let { CONTENT_RANGE_LENGTH_REGEX.find(it)?.groupValues?.getOrNull(1) }
            ?.toLongOrNull()
            ?.takeIf { it > 0 }
    }

    private fun siteClient() = siteDownloadClients.get().clientFor(videoCode)

    private fun isOnAir() = SiteCheckIn.siteOfDishCode(videoCode).let {
        it == SiteType.ONAIR || it == SiteType.STRAWBERRY
    }

    private fun recordFailure(e: Throwable?, httpCode: Int?, fallbackMessage: String): DownloadFailure {
        val code = httpCode ?: (e as? HlsHttpException)?.code ?: lastHttpCode
        val raw = e?.message.orEmpty()
        val storage = raw.contains("SAF") ||
                listOf("No space", "ENOSPC", "Permission", "EACCES", "EROFS")
                    .any { raw.contains(it, ignoreCase = true) }
        val kind = when {
            storage -> DownloadFailureKind.STORAGE
            code == 401 || code == 403 -> DownloadFailureKind.COOKIES
            code == 404 || code == 410 -> DownloadFailureKind.EXPIRED
            code != null && (code == 408 || code == 429 || code in 500..599) -> DownloadFailureKind.SERVER
            code != null && code >= 400 -> DownloadFailureKind.OTHER
            raw.contains("login", ignoreCase = true) -> DownloadFailureKind.COOKIES
            isOnAir() && e is IOException -> DownloadFailureKind.TOR
            e is IOException -> DownloadFailureKind.NETWORK
            e == null -> DownloadFailureKind.NETWORK
            else -> DownloadFailureKind.OTHER
        }
        val reason = when (kind) {
            DownloadFailureKind.TOR -> context.getString(R.string.retry_reason_tor)
            DownloadFailureKind.COOKIES -> context.getString(R.string.retry_reason_denied)
            DownloadFailureKind.EXPIRED -> context.getString(R.string.retry_reason_expired)
            DownloadFailureKind.SERVER -> context.getString(R.string.retry_reason_server)
            DownloadFailureKind.STORAGE -> context.getString(R.string.download_error_storage)
            else -> fallbackMessage
        }
        val message = if (code != null && code >= 400) {
            context.getString(R.string.retry_http_code, reason, code)
        } else reason
        val failure = DownloadFailure(kind, message)
        downloadFailureStore.get().put(context, videoCode, failure)
        return failure
    }

    private class Target(val file: File?, val safUri: Uri?) {
        val uriString: String get() = safUri?.toString() ?: file!!.toUri().toString()
    }

    /**
     * SAF document of this download. File names only use videoCode / quality (see [DownloadFileNames]),
     * so a long title can no longer break them. Downloads started with the old title-based name keep
     * their stored document: it is reused instead of creating a second, empty file next to it.
     */
    private suspend fun resolveSafUri(): Uri? {
        val stored = DatabaseRepo.HanimeDownload.find(videoCode, quality)?.videoUri
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { it.toUri() }.getOrNull() }
        if (stored != null && stored.scheme == "content") {
            val doc = runCatching { DocumentFile.fromSingleUri(context, stored) }.getOrNull()
            if (doc != null && doc.exists() && doc.isFile) return stored
        }
        return safFileManager.get().getDownloadVideoFileUri(
            context, videoCode, createVideoName(videoCode, quality, videoType)
        )
    }

    private fun resolveTarget(entityUri: String?, computedFile: File, computedSaf: Uri?): Target {
        val stored = entityUri?.takeIf { it.isNotBlank() }
            ?.let { runCatching { it.toUri() }.getOrNull() }
        if (stored != null) {
            if (stored.scheme == "content") {
                val doc = runCatching { DocumentFile.fromSingleUri(context, stored) }.getOrNull()
                if (doc != null && doc.exists() && doc.isFile) return Target(null, stored)
            } else if (computedSaf == null) {
                val path = stored.path
                if (!path.isNullOrBlank()) {
                    val f = File(path)
                    if (f.isFile || f.parentFile?.isDirectory == true) return Target(f, null)
                }
            }
        }
        return if (computedSaf != null) Target(null, computedSaf) else Target(computedFile, null)
    }

    private class HlsOutput(
        val stream: OutputStream,
        val closeables: List<Closeable>,
        val startSegment: Int,
        val startBytes: Long,
    ) {
        fun close() {
            ignoreErrors { stream.close() }
            closeables.forEach { ignoreErrors { it.close() } }
        }
    }

    private fun openHlsOutput(target: Target, checkpoint: HlsResumeStore.Checkpoint?): HlsOutput {
        if (target.safUri != null) {
            val pfd = context.contentResolver.openFileDescriptor(target.safUri, "rw")
                ?: throw IOException("Open SAF file failed")
            try {
                val fos = FileOutputStream(pfd.fileDescriptor)
                val channel = fos.channel
                val resume = checkpoint?.takeIf { channel.size() >= it.bytes }
                val startBytes = resume?.bytes ?: 0L
                channel.truncate(startBytes)
                channel.position(startBytes)
                return HlsOutput(fos, listOf(pfd), resume?.segments ?: 0, startBytes)
            } catch (e: Exception) {
                pfd.closeQuietly()
                if (checkpoint == null && e is IOException) {

                    val os = context.contentResolver.openOutputStream(target.safUri, "wt")
                        ?: throw IOException("Open SAF file failed")
                    return HlsOutput(os, emptyList(), 0, 0L)
                }
                throw e
            }
        }
        val file = target.file ?: throw IOException("No download target")
        file.createFileIfNotExists()
        val resume = checkpoint?.takeIf { file.length() >= it.bytes }
        val startBytes = resume?.bytes ?: 0L
        RandomAccessFile(file, "rw").use { it.setLength(startBytes) }
        return HlsOutput(FileOutputStream(file, true), emptyList(), resume?.segments ?: 0, startBytes)
    }

    private suspend fun downloadHls(): Result {
        return withContext(Dispatchers.IO) {
            val file = HFileManager.getDownloadVideoFile(
                context = context, quality = quality,
                suffix = videoType, videoCode = videoCode
            )
            if (shouldRedownload || shouldDelete) {
                if (shouldDelete) {

                    safFileManager.get().deleteDownloadVideoFolder(context, videoCode)
                } else {
                    HFileManager.getDownloadVideoFolder(context, videoCode).deleteRecursively()
                }
                DatabaseRepo.HanimeDownload.delete(videoCode)
                HlsResumeStore.clearAll(context, videoCode)
                if (shouldDelete) return@withContext Result.success()
            }
            downloadFailureStore.get().clear(context, videoCode)

            val safUri = resolveSafUri()
            var entity = DatabaseRepo.HanimeDownload.find(videoCode, quality)
                ?: HanimeDownloadEntity(
                    groupId = groupId.takeIf { it > 0 }
                        ?: DatabaseRepo.HanimeDownload.groupIdForVideoCode(videoCode),
                    coverUrl = coverUrl,
                    coverUri = null,
                    title = hanimeName,
                    addDate = System.currentTimeMillis(),
                    videoCode = videoCode,
                    videoUri = safUri?.toString() ?: file.toUri().toString(),
                    quality = quality,
                    videoUrl = downloadUrl,
                    length = 0,
                    downloadedLength = 0,
                    state = if (isInWaitingQueue) DownloadState.Queued else DownloadState.Downloading,
                ).also { DatabaseRepo.HanimeDownload.insert(it) }
                    .let { DatabaseRepo.HanimeDownload.find(videoCode, quality)!! }

            if (entity.state == DownloadState.Finished && entity.length > 0) {
                return@withContext Result.success(
                    workDataOf(DownloadState.STATE to DownloadState.Finished.mask)
                )
            }
            if (entity.coverUri == null) updateCoverImage(entity)
            if (isInWaitingQueue) {
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity.copy(state = DownloadState.Queued))
                return@withContext Result.success()
            }

            val target = resolveTarget(entity.videoUri, file, safUri)
            if (target.uriString != entity.videoUri) {
                entity = entity.copy(videoUri = target.uriString)
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity)
            }

            var written = 0L
            var result: Result = Result.failure(
                workDataOf(DownloadState.STATE to DownloadState.Failed.mask)
            )
            var cancelled = false
            var finished = false
            var output: HlsOutput? = null
            var lastDone = 0
            var lastBytes = 0L
            var signature: String? = null
            try {
                val downloader = HlsDownloader(
                    siteClient(),
                    siteDownloadClients.get().headersFor(videoCode, downloadUrl),
                    siteDownloadClients.get().useUrlConnectionFallback(videoCode),
                )

                val playlist = downloader.resolvePlaylist(downloadUrl)
                val sig = HlsResumeStore.signature(playlist)
                signature = sig
                val checkpoint = HlsResumeStore.load(context, videoCode, quality)
                    ?.takeIf { it.signature == sig && it.segments in 1 until playlist.segments.size && it.bytes > 0 }
                val opened = openHlsOutput(target, checkpoint)
                output = opened
                lastDone = opened.startSegment
                lastBytes = opened.startBytes
                if (opened.startSegment > 0) {
                    Log.i(TAG, "HLS resume: ${videoCode.logId()} segment ${opened.startSegment}/${playlist.segments.size}")
                }
                var lastUpdate = 0L
                written = downloader.download(
                    playlist, opened.stream,
                    parallelism = HlsDownloader.MAX_PARALLELISM,
                    startSegment = opened.startSegment,
                    startBytes = opened.startBytes,
                ) { done, total, bytes ->
                    lastDone = done
                    lastBytes = bytes
                    currentCoroutineContext().ensureActive()
                    val now = System.currentTimeMillis()
                    if (now - lastUpdate > RESPONSE_INTERVAL || done == total) {
                        lastUpdate = now
                        val estimated = if (done > 0) bytes * total / done else bytes
                        val progress = (done * 100 / total).coerceAtMost(100)
                        setProgress(workDataOf(PROGRESS to progress))
                        updateDownloadNotification(progress)
                        entity = entity.copy(
                            length = estimated.coerceAtLeast(bytes),
                            downloadedLength = bytes,
                        )
                        HlsResumeStore.save(
                            context, videoCode, quality,
                            HlsResumeStore.Checkpoint(sig, done, bytes)
                        )
                        DatabaseRepo.HanimeDownload.updateProgress(
                            entity.id, entity.downloadedLength, entity.length
                        )
                    }
                }
                finished = true
                entity = entity.copy(length = written, downloadedLength = written)
                writeInfoJson(entity)
                showSuccessNotification()
                result = Result.success(workDataOf(DownloadState.STATE to DownloadState.Finished.mask))
            } catch (e: Exception) {

                cancelled = e is CancellationException || isStopped || e.isStoppedCancellation()
                result = if (cancelled) {
                    cancelDownloadNotification()
                    Result.success(workDataOf(DownloadState.STATE to DownloadState.Paused.mask))
                } else {
                    val reason = if (e is IOException && e !is HlsHttpException) {
                        e.toDownloadErrorMessage()
                    } else {
                        e.message?.takeIf { it.isNotBlank() } ?: e.toDownloadErrorMessage()
                    }
                    reportFailure(e, null, reason)
                    Result.failure(workDataOf(DownloadState.STATE to DownloadState.Failed.mask))
                }
            } finally {
                val state = DownloadState.from(
                    result.outputData.getInt(DownloadState.STATE, DownloadState.Unknown.mask)
                )
                withContext(NonCancellable) {
                    if (cancelled) {

                        DatabaseRepo.HanimeDownload.updateDownloadedLength(
                            entity.id, lastBytes.coerceAtLeast(entity.downloadedLength)
                        )
                    } else {
                        DatabaseRepo.HanimeDownload.updateKeepingGroup(
                            entity.copy(state = state)
                        )
                    }
                    val sig = signature
                    if (finished) {
                        HlsResumeStore.clear(context, videoCode, quality)
                    } else if (sig != null && lastDone > 0 && lastBytes > 0) {

                        HlsResumeStore.save(
                            context, videoCode, quality,
                            HlsResumeStore.Checkpoint(sig, lastDone, lastBytes)
                        )
                    }
                }
                output?.close()
            }
            result
        }
    }

    private suspend fun download(): Result {
        if (HlsDownloader.isHls(downloadUrl)) return downloadHls()
        return withContext(Dispatchers.IO) {
            val file = HFileManager.getDownloadVideoFile(
                context = context, quality = quality, suffix = videoType, videoCode = videoCode
            )
            val safUri = resolveSafUri()

            if (shouldRedownload || shouldDelete) {
                if (shouldDelete) {

                    safFileManager.get().deleteDownloadVideoFolder(context, videoCode)
                } else {
                    HFileManager.getDownloadVideoFolder(context, videoCode).deleteRecursively()
                }
                DatabaseRepo.HanimeDownload.delete(videoCode)
                if (shouldDelete) {
                    logDownloadResult("deleted")
                    return@withContext Result.success()
                }
            }
            var entity = try {
                DatabaseRepo.HanimeDownload.find(videoCode, quality) ?: run {
                    createNewRaf(file)
                    DatabaseRepo.HanimeDownload.find(videoCode, quality)
                        ?: return@withContext failBeforeStart(lastSetupError)
                }
            } catch (e: Exception) {
                if (e is CancellationException || e.isStoppedCancellation()) throw e
                return@withContext failBeforeStart(e)
            }

            val targetGroupId = groupId.takeIf { it > 0 }
            if (targetGroupId != null && entity.groupId != targetGroupId) {

                val siteGroupId = DatabaseRepo.HanimeDownload.groupIdForVideoCode(videoCode)
                if (entity.groupId == DownloadGroupEntity.DEFAULT_GROUP_ID ||
                    entity.groupId == siteGroupId
                ) {
                    entity = entity.copy(groupId = targetGroupId)
                    DatabaseRepo.HanimeDownload.update(entity)
                }
            }

            if (entity.downloadedLength >= entity.length && entity.length > 0) {
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity.copy(state = DownloadState.Finished))
                writeInfoJson(entity)
                showSuccessNotification()
                logDownloadResult("finished")
                return@withContext Result.success(
                    workDataOf(DownloadState.STATE to DownloadState.Finished.mask)
                )
            }

            Log.i(
                TAG,
                "实体就绪：videoCode=${videoCode.logId()}, state=${entity.state}, " +
                        "downloaded=${entity.downloadedLength}/${entity.length}, " +
                        "hasCover=${entity.coverUri != null}"
            )

            if (entity.length <= 0) {
                var lengthError: Exception? = null
                val len = try {
                    fetchContentLength()
                } catch (e: Exception) {
                    if (e is CancellationException || e.isStoppedCancellation()) throw e
                    lengthError = e
                    null
                }
                if (len == null || len <= 0) {
                    Log.e(TAG, "❌ 占位实体长度补全失败：videoCode=${videoCode.logId()}")
                    return@withContext failBeforeStart(lengthError)
                }
                entity = entity.copy(
                    length = len,

                    videoUri = safUri?.toString() ?: file.toUri().toString()
                )
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity)
                Log.i(TAG, "占位实体长度已补全：videoCode=${videoCode.logId()}, length=$len")
            }

            if (entity.downloadedLength < 0 || entity.downloadedLength > entity.length) {
                Log.w(TAG, "断点异常，重置为 0：videoCode=${videoCode.logId()}, ${entity.downloadedLength}/${entity.length}")
                entity = entity.copy(downloadedLength = 0, state = DownloadState.Queued)
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity)
            }

            if (entity.coverUri == null) {
                updateCoverImage(entity)
            }
            if (isInWaitingQueue) {
                DatabaseRepo.HanimeDownload.updateKeepingGroup(
                    entity.copy(state = DownloadState.Queued)
                )
                logDownloadResult("queued")
                return@withContext Result.success()
            }

            val target = resolveTarget(entity.videoUri, file, safUri)
            if (target.uriString != entity.videoUri) {
                entity = entity.copy(videoUri = target.uriString)
                DatabaseRepo.HanimeDownload.updateKeepingGroup(entity)
            }

            var downloadedLength = entity.downloadedLength
            val needRange = downloadedLength > 0
            var raf: RandomAccessFile? = null
            var safPfd: ParcelFileDescriptor? = null
            var safChannel: FileChannel? = null
            var response: Response? = null
            var body: ResponseBody? = null
            var bodyStream: InputStream? = null

            var result: Result = Result.failure(
                workDataOf(DownloadState.STATE to DownloadState.Failed.mask)
            )
            var cancelled = false

            try {
                if (target.safUri != null) {
                    safPfd = context.contentResolver.openFileDescriptor(target.safUri, "rw")
                    safChannel = safPfd?.fileDescriptor?.let { FileOutputStream(it).channel }
                        ?: throw IOException("Open SAF file failed")
                    if (downloadedLength > safChannel.size()) {
                        downloadedLength = safChannel.size()
                    }
                    safChannel.position(downloadedLength)
                } else {
                    val targetFile = target.file ?: file
                    targetFile.createFileIfNotExists()

                    raf = RandomAccessFile(targetFile, "rw")
                    if (downloadedLength > raf.length()) downloadedLength = raf.length()
                    raf.seek(downloadedLength)
                }
                val buffer = ByteArray(READ_BUFFER_SIZE)
                var delayTime = 0L
                var lastSyncTime = System.currentTimeMillis()
                var retryCount = 0

                while (downloadedLength < entity.length) {
                    val requestNeedRange = downloadedLength > 0
                    val requestBuilder = Request.Builder().url(downloadUrl).get()
                    siteDownloadClients.get().headersFor(videoCode, downloadUrl)
                        .forEach { (k, v) -> requestBuilder.header(k, v) }
                    if (requestNeedRange) requestBuilder.header("Range", "bytes=$downloadedLength-")
                    val request = requestBuilder.build()
                    val call = siteClient().newCall(request)

                    val watchdog = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            call.cancel()
                        }
                    }
                    try {
                        response = call.await()

                        if (requestNeedRange && response.code == 200) {
                            Log.i(TAG, "download: server ignored Range header (200), restart from beginning")
                            logDownloadResult("restart", "range_ignored")
                            downloadedLength = 0
                            raf?.seek(0L)
                            safChannel?.position(0L)
                        }

                        else if (requestNeedRange && response.code == 416) {
                            Log.i(TAG, "download: 416 Range Not Satisfiable, restart from beginning")
                            logDownloadResult("restart", "range_not_satisfiable")
                            downloadedLength = 0
                            raf?.seek(0L)
                            safChannel?.position(0L)
                            response.closeQuietly()
                            response = null
                            continue
                        }
                        val canWrite = if (requestNeedRange) {
                            response.code == 206 || response.code == 200
                        } else response.isSuccessful
                        if (!canWrite) {
                            reportFailure(null, response.code, response.toDownloadErrorMessage())
                            result = Result.failure(workDataOf(DownloadState.STATE to DownloadState.Failed.mask))
                            return@withContext result
                        }

                        body = response.body
                        val responseBody = body
                        bodyStream = responseBody.byteStream()
                        var len: Int = bodyStream.read(buffer)

                        try {
                            while (len != -1) {
                                if (raf != null) {
                                    raf.write(buffer, 0, len)
                                } else safChannel?.writeFully(buffer, len)
                                downloadedLength += len

                                if (PlaybackPriority.isBuffering) PlaybackPriority.yieldToPlayback()
                                if (System.currentTimeMillis() - delayTime > RESPONSE_INTERVAL) {
                                    currentCoroutineContext().ensureActive()
                                    val syncNow = System.currentTimeMillis()
                                    if (syncNow - lastSyncTime > SYNC_INTERVAL) {
                                        ignoreErrors { raf?.fd?.sync() }
                                        lastSyncTime = syncNow
                                    }
                                    val progress = (downloadedLength * 100 / entity.length).coerceAtMost(100)
                                    setProgress(workDataOf(PROGRESS to progress.toInt()))
                                    updateDownloadNotification(progress.toInt())

                                    DatabaseRepo.HanimeDownload.updateProgress(
                                        entity.id, downloadedLength, entity.length
                                    )
                                    delayTime = System.currentTimeMillis()
                                }
                                len = bodyStream.read(buffer)
                            }
                        } catch (e: IOException) {
                            if (!e.isStreamResetCancel() || retryCount >= MAX_STREAM_RETRY_COUNT) {
                                throw e
                            }
                            retryCount++
                            response.closeQuietly()
                            body.closeQuietly()
                            bodyStream.closeQuietly()
                            response = null
                            body = null
                            bodyStream = null
                            continue
                        }

                        break
                    } finally {
                        watchdog.cancel()
                    }
                }

                ignoreErrors { raf?.fd?.sync() }
                if (downloadedLength < entity.length) {
                    throw IOException("Download incomplete: $downloadedLength/${entity.length}")
                }

                Log.i(TAG, "✅ 下载写入完成：videoCode=${videoCode.logId()}, $downloadedLength/${entity.length}")
                showSuccessNotification()
                logDownloadResult("finished")
                result = Result.success(
                    workDataOf(DownloadState.STATE to DownloadState.Finished.mask)
                )

            } catch (e: Exception) {

                cancelled = e is CancellationException || isStopped || e.isStoppedCancellation()
                result = if (cancelled) {
                    cancelDownloadNotification()
                    logDownloadResult("paused", e.javaClass.simpleName)
                    if (downloadSchedule.get().isAllowed(context)) {
                        mainScope.launch { GlobalToasts.show(context.getString(R.string.download_error_cancelled), level = GlobalToasts.ToastLevel.INFO) }
                    }
                    Result.success(
                        workDataOf(DownloadState.STATE to DownloadState.Paused.mask)
                    )
                } else {
                    reportFailure(e, null, e.toDownloadErrorMessage())
                    logDownloadResult("failure", e.javaClass.simpleName)
                    e.printStackTrace()
                    Result.failure(
                        workDataOf(DownloadState.STATE to DownloadState.Failed.mask)
                    )
                }
            } finally {
                val state = DownloadState.from(
                    result.outputData.getInt(DownloadState.STATE, DownloadState.Unknown.mask)
                )
                withContext(NonCancellable) {
                    if (cancelled) {

                        DatabaseRepo.HanimeDownload.updateDownloadedLength(entity.id, downloadedLength)
                    } else {
                        DatabaseRepo.HanimeDownload.updateKeepingGroup(
                            entity.copy(
                                state = state,
                                downloadedLength = downloadedLength
                            )
                        )
                    }
                }
                raf?.closeQuietly()
                safChannel?.closeQuietly()
                safPfd?.closeQuietly()
                response?.closeQuietly()
                body?.closeQuietly()
                bodyStream?.closeQuietly()
            }
            return@withContext result
        }
    }

    private fun IOException.isStreamResetCancel(): Boolean {
        return message?.contains("stream was reset: CANCEL", ignoreCase = true) == true
    }

    private fun logDownloadResult(state: String, reason: String? = null) {
        HAnalytics.logEvent(
            FirebaseConstants.EVENT_DOWNLOAD_RESULT,
            FirebaseConstants.PARAM_VIDEO_CODE to videoCode,
            FirebaseConstants.PARAM_QUALITY to quality,
            FirebaseConstants.PARAM_RESULT to state,
            FirebaseConstants.PARAM_REASON to reason,
        )
    }

    private fun Exception.isStoppedCancellation(): Boolean {
        return isStopped && this is IOException && message.equals("Canceled", ignoreCase = true)
    }

    private fun Exception.isRetryableNetworkError(): Boolean {
        return this is UnknownHostException ||
                this is SocketTimeoutException ||
                this is ConnectException ||
                this is SocketException ||
                (this is IOException && message.equals("Canceled", ignoreCase = true).not())
    }

    private fun Exception.toDownloadErrorMessage(): String {
        return when (this) {
            is UnknownHostException -> context.getString(R.string.download_error_dns)
            is SocketTimeoutException -> context.getString(R.string.download_error_timeout)
            is ConnectException -> context.getString(R.string.download_error_connect)
            is SocketException -> context.getString(R.string.download_error_network)
            is IOException -> {
                val rawMessage = message.orEmpty()
                when {
                    rawMessage.contains("No space", ignoreCase = true) ||
                            rawMessage.contains("Permission", ignoreCase = true) ||
                            rawMessage.contains("Open SAF file failed", ignoreCase = true) -> {
                        context.getString(R.string.download_error_storage)
                    }
                    rawMessage.contains("Download incomplete", ignoreCase = true) -> {
                        context.getString(R.string.download_error_network)
                    }
                    else -> context.getString(R.string.download_error_network)
                }
            }
            else -> localizedMessage?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.unknown_download_error)
        }
    }

    private fun Response.toDownloadErrorMessage(): String {
        return when {
            code in 500..599 -> context.getString(R.string.download_error_network)

            code == 401 || code == 403 || code == 404 ->
                context.getString(R.string.download_error_link_invalid)
            else -> message.takeIf { it.isNotBlank() } ?: context.getString(R.string.unknown_download_error)
        }
    }

    private fun FileChannel.writeFully(buffer: ByteArray, length: Int) {
        val byteBuffer = ByteBuffer.wrap(buffer, 0, length)
        while (byteBuffer.hasRemaining()) {
            write(byteBuffer)
        }
    }

    private fun writeInfoJson(entity: HanimeDownloadEntity) {
        runCatching {
            val site = SiteCheckIn.siteOfDishCode(videoCode)?.name ?: "HANIME"
            val text = kotlinx.serialization.json.buildJsonObject {
                put("version", 2)
                put("videoCode", videoCode)
                put("site", site)
                put("title", hanimeName)
                put("coverUrl", entity.coverUrl)
                put("quality", quality)
                put("suffix", videoType)
                put("videoFile", createVideoName(videoCode, quality, videoType))
                put("coverFile", HFileManager.createVideoCoverName(HFileManager.DEF_VIDEO_COVER_TYPE))
                put("addDate", entity.addDate)
                put("videoUrls", kotlinx.serialization.json.buildJsonObject {
                    put(quality, kotlinx.serialization.json.buildJsonObject { put("link", entity.videoUrl) })
                })
            }.toString()
            safFileManager.get().writeInfoJson(context, videoCode, text)
        }.onFailure { Log.w("DownloadWorker", "info.json failed", it) }
    }

    private fun CoroutineScope.updateCoverImage(entity: HanimeDownloadEntity) {
        launch {
            val imgRes = SingletonImageLoader.get(context).execute(
                ImageRequest.Builder(context).data(entity.coverUrl).build()
            )
            val (os, uri) = safFileManager.get().openOutputStreamForCover(
                context, entity.videoCode
            )
            val isSuccess = os?.use { out -> imgRes.image?.toBitmap()?.saveTo(out) == true } ?: false
            if (isSuccess && uri != null) {
                val coverUriStr = uri.toString()
                withContext(Dispatchers.IO) {

                    DatabaseRepo.HanimeDownload.updateCoverUri(entity.id, coverUriStr)
                }
                entity.coverUri = coverUriStr
            }
        }
    }

    private fun createDownloadNotification(progress: Int = 0): Notification {
        val builder = NotificationCompat.Builder(context, DOWNLOAD_NOTIFICATION_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher_new)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentTitle(context.getString(R.string.downloading_s, hanimeName))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentText("$progress%")
            .setProgress(100, progress, false)
        DownloadNotificationActions.addDownloadingActions(context, builder, videoCode, quality)
        return builder.build()
    }

    private fun cancelDownloadNotification() {
        notificationManager.cancel(downloadId)
    }

    @SuppressLint("MissingPermission")
    private fun updateDownloadNotification(progress: Int) {
        notificationManager.notify(downloadId, createDownloadNotification(progress))
    }

    private fun createForegroundInfo(progress: Int = 0): ForegroundInfo {
        val notification = createDownloadNotification(progress)
        return ForegroundInfo(
            downloadId, notification,

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else 0
        )
    }

    @SuppressLint("MissingPermission")
    private fun showSuccessNotification() {
        DownloadRetry.clear(context, videoCode)
        notificationManager.notify(
            downloadId, NotificationCompat.Builder(context, DOWNLOAD_NOTIFICATION_CHANNEL)
                .setSmallIcon(R.drawable.ic_baseline_check_circle_24)
                .setContentTitle(context.getString(R.string.download_task_completed))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentText(context.getString(R.string.download_completed_s, hanimeName))
                .build()
        )
    }

    @SuppressLint("MissingPermission")
    private fun showFileExistsFailureNotification(fileName: String) {
        notificationManager.notify(
            downloadId, NotificationCompat.Builder(context, DOWNLOAD_NOTIFICATION_CHANNEL)
                .setSmallIcon(R.drawable.ic_baseline_cancel_24)
                .setContentTitle(context.getString(R.string.this_data_exists))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentText(context.getString(R.string.download_failed_s_exists, fileName))
                .build()
        )
    }

    @SuppressLint("MissingPermission")
    private fun showFailureNotification(errMsg: String? = null) {
        notificationManager.notify(
            downloadId, NotificationCompat.Builder(context, DOWNLOAD_NOTIFICATION_CHANNEL)
                .setSmallIcon(R.drawable.ic_baseline_cancel_24)
                .setContentTitle(context.getString(R.string.download_task_failed))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentText(
                    context.getString(
                        R.string.download_task_failed_s_reason_s,
                        hanimeName, errMsg ?: context.getString(R.string.unknown_download_error)
                    )
                )
                .build()
        )
    }

    @SuppressLint("MissingPermission")
    private fun showRetryNotification(reason: String) {
        notificationManager.notify(
            downloadId, NotificationCompat.Builder(context, DOWNLOAD_NOTIFICATION_CHANNEL)
                .setSmallIcon(R.drawable.ic_baseline_download_24)
                .setContentTitle(context.getString(R.string.download_task_retrying))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentText(
                    context.getString(
                        R.string.download_task_retrying_s_reason_s,
                        hanimeName, reason
                    )
                )
                .build()
        )
    }
}
