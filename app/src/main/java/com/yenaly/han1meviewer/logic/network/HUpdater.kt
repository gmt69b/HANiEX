package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import com.yenaly.han1meviewer.logic.model.github.CommitComparison
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.logic.update.DeltaUnavailableReason
import com.yenaly.han1meviewer.logic.update.UpdateManager
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.checkNeedUpdate
import com.yenaly.han1meviewer.util.runSuspendCatching
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.util.zip.ZipFile
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import dagger.Lazy

@Singleton
class HUpdater @Inject constructor(
    private val hDeltaUpdater: Lazy<HDeltaUpdater>,
    private val updateManager: Lazy<UpdateManager>,
) {

    private val linefeedRegex = Regex("\\n{2,}")

    private val baseHashRegex = Regex("base-([0-9a-f]{16})", RegexOption.IGNORE_CASE)

    private fun deltaOf(name: String, link: String, size: Long = 0L) = Latest.Delta(
        downloadLink = link,
        baseSha256Prefix = baseHashRegex.find(name)?.groupValues?.get(1),
        name = name,
        sizeBytes = size,
    )

    enum class Channel(val logName: String) {

        CI("CI Artifact"),

        RELEASE("Release"),
    }

    suspend fun checkForUpdate(forceCheck: Boolean = false): Latest? {
        if (!forceCheck && !Preferences.isUpdateDialogVisible) return null
        val channel = currentChannel()
        Log.d(TAG, "开始检查更新，渠道：${channel.logName}")
        return when (channel) {
            Channel.CI -> checkCiChannel()
            Channel.RELEASE -> checkReleaseChannel()
        }
    }

    private fun currentChannel(): Channel {
        if (!Preferences.useCIUpdateChannel) return Channel.RELEASE

        val ciEnabled = try {
            Firebase.remoteConfig.getBoolean(FirebaseConstants.ENABLE_CI_UPDATE)
        } catch (e: Exception) {
            Log.w(TAG, "读取 Remote Config 的 ${FirebaseConstants.ENABLE_CI_UPDATE} 失败：${e.message}")
            val detail = applicationContext.getString(
                R.string.update_error_remote_config_failed,
                FirebaseConstants.ENABLE_CI_UPDATE,
                e.message ?: e::class.java.simpleName,
            )
            throw HUpdaterException.VersionCheck(
                message = detail,
                cause = e,
                reason = HUpdaterException.VersionCheck.Reason.NETWORK,
                userDetail = detail,
            )
        }
        if (!ciEnabled) {
            Log.w(TAG, "CI 频道已被 Remote Config（${FirebaseConstants.ENABLE_CI_UPDATE}）下线")
            val detail = applicationContext.getString(
                R.string.update_error_ci_channel_disabled,
                FirebaseConstants.ENABLE_CI_UPDATE,
            )
            throw HUpdaterException.VersionCheck(
                message = detail,
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
                userDetail = detail,
            )
        }
        return Channel.CI
    }

    private suspend fun checkCiChannel(): Latest? {
        val curSha = BuildConfig.COMMIT_SHA

        val runs = requestWorkflowRuns()
        val workflowRun = runs.workflowRuns.firstOrNull()
        if (workflowRun == null) {

            Log.w(TAG, "CI 频道没有可用的工作流运行记录")
            return null
        }

        val shortSha = workflowRun.headSha.take(7)

        if (curSha.isNotBlank() && workflowRun.headSha.startsWith(curSha, ignoreCase = true)) {
            Log.d(TAG, "已是最新的 CI 构建：$shortSha")
            return null
        }

        val artifacts = requestArtifacts(workflowRun.artifactsUrl)

        val artifact = artifacts.artifacts.firstOrNull {
            it.name.startsWith(APK_ARTIFACT_PREFIX) && !it.expired
        }
        val deltaArtifacts = artifacts.artifacts.filter {
            it.name.startsWith(DELTA_ARTIFACT_PREFIX) && !it.expired
        }
        val archiveUrl = artifact?.downloadLink
        val nodeId = artifact?.nodeId.orEmpty()
        if (archiveUrl.isNullOrBlank()) {

            Log.w(TAG, "工作流运行 ${workflowRun.headSha} 没有可下载的构建产物")
            val detail = applicationContext.getString(
                R.string.update_error_ci_no_artifact,
                shortSha,
            )
            throw HUpdaterException.VersionCheck(
                message = detail,
                cause = null,
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
                userDetail = detail,
            )
        }

        val changelog = runSuspendCatching {
            requestCommitComparison(curSha, shortSha).commits.toChangelogPrettyString()
        }.getOrNull() ?: workflowRun.title
        val deltas = deltaArtifacts.map { deltaOf(it.name, it.downloadLink, it.sizeInBytes) }
        return Latest(
            version = "$shortSha (CI)",
            changelog = changelog,
            downloadLink = archiveUrl,
            nodeId = nodeId,
            deltas = deltas,
            apkName = artifact.name,
            apkSize = artifact.sizeInBytes,
            isCi = true,
        )
    }

    private suspend fun checkReleaseChannel(): Latest? {
        val ver = requestLatestRelease()
        if (!checkNeedUpdate(ver.tagName)) return null

        val asset = ver.assets.firstOrNull {
            it.state == "uploaded" && it.name.endsWith(".apk", ignoreCase = true)
        }
        val deltaAssets = ver.assets.filter {
            it.name.contains(DELTA_ASSET_MARKER) && it.name.endsWith(".zip", ignoreCase = true)
        }
        if (asset == null) {

            Log.w(TAG, "Release ${ver.tagName} 没有任何可下载的 asset")
            val detail = applicationContext.getString(
                R.string.update_error_release_no_asset,
                ver.tagName,
            )
            throw HUpdaterException.VersionCheck(
                message = detail,
                cause = null,
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
                userDetail = detail,
            )
        }
        val deltas = deltaAssets.map { deltaOf(it.name, it.browserDownloadURL, it.size) }
        return Latest(
            version = ver.tagName,
            changelog = ver.body,
            downloadLink = asset.browserDownloadURL,
            nodeId = asset.nodeID,
            deltas = deltas,
            apkName = asset.name,
            apkSize = asset.size,
            isCi = false,
        )
    }

    private suspend fun requestLatestRelease() = try {
        HanimeNetwork.githubService.getLatestVersion()
            .orThrowVersionCheck("GET releases/latest")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {

        throw e.toVersionCheckException("GET releases/latest")
    }

    private suspend fun requestWorkflowRuns() = try {
        HanimeNetwork.githubService.getWorkflowRuns()
            .orThrowVersionCheck("GET actions/workflows/ci.yml/runs")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {
        throw e.toVersionCheckException("GET actions/workflows/ci.yml/runs")
    }

    private suspend fun requestArtifacts(url: String) = try {
        HanimeNetwork.githubService.getArtifacts(url)
            .orThrowVersionCheck("GET workflow run artifacts")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {
        throw e.toVersionCheckException("GET workflow run artifacts")
    }

    private suspend fun requestCommitComparison(curSha: String, latestSha: String) =
        HanimeNetwork.githubService.getCommitComparison(curSha, latestSha)
            .orThrowVersionCheck("GET compare/$curSha...$latestSha")

    private fun Exception.toVersionCheckException(api: String): HUpdaterException.VersionCheck {
        return HUpdaterException.VersionCheck(
            message = "请求 $api 失败：${message ?: this::class.java.simpleName}",
            cause = this,
            reason = HUpdaterException.VersionCheck.Reason.NETWORK,
        )
    }

    suspend fun File.injectUpdate(
        url: String,
        deltas: List<Latest.Delta> = emptyList(),
        fullName: String = "",
        fullSize: Long = 0L,
        progress: (suspend (Int, Long, Long) -> Unit)? = null,
    ) {
        updateManager.get().onFullApkInfo(fullName, fullSize)
        if (deltas.isNotEmpty()) {
            Log.d(TAG, "尝试增量更新，候选 ${deltas.size} 个")
            if (hDeltaUpdater.get().tryApply(this, deltas, progress)) return
            Log.d(TAG, "增量更新不可用，回退到完整 APK")
            delete()
        } else {
            updateManager.get().onDeltaUnavailable(DeltaUnavailableReason.NO_DELTA_PUBLISHED)
        }
        val isZip = url.endsWith("zip")
        Log.d(TAG, "开始下载更新包（${if (isZip) "CI zip" else "release"}）：${url.logHost()}")
        updateManager.get().onFullDownloadStarted()
        downloadTo(url, isZip, progress)
    }

    private suspend fun File.downloadTo(
        url: String,
        isZip: Boolean,
        progress: (suspend (Int, Long, Long) -> Unit)?,
    ) {
        if (!isZip) {
            Log.d(TAG, "Injecting update from release (${url.logHost()})")
            UpdateDownloader.download(url, this, progress)
            return
        }
        Log.d(TAG, "Injecting update from zip (${url.logHost()})")
        val zipFile = File(parentFile, "update.full.zip")
        try {
            UpdateDownloader.download(url, zipFile, progress)
            extractApkFrom(zipFile, url)
        } finally {
            zipFile.delete()
        }
    }

    private fun File.extractApkFrom(zipFile: File, url: String) {
        ZipFile(zipFile).use { zip ->
            val entries = zip.entries().asSequence().filterNot { it.isDirectory }.toList()
            val entry = entries.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: entries.firstOrNull()
                ?: throw HUpdaterException.Download(
                    message = applicationContext.getString(R.string.update_error_empty_ci_archive, url),
                    cause = null,
                    reason = HUpdaterException.Download.Reason.INVALID_PAYLOAD,
                    userDetail = applicationContext.getString(R.string.update_error_empty_ci_archive, url),
                )
            zip.getInputStream(entry).use { input ->
                outputStream().use { out ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                    }
                }
            }
        }
    }

    fun errorMessage(e: Throwable?): CharSequence? {
        val reason = e as? HUpdaterException ?: return null
        val template = applicationContext.getString(reason.errorMessageRes)
        val userDetail = reason.userDetail?.takeIf { it.isNotBlank() }

        if (!template.contains("%s")) {
            // 模板不带占位符时（限额 / 权限 / 无发布等），若异常自带更具体的上下文
            // （如 CI 频道已被远端下线、工作流没有构建产物），追加在模板下方，
            // 避免设置页把可操作线索退化成泛化文案。
            if (userDetail == null) return template
            return "$template\n${userDetail.truncateWithEllipsis(MESSAGE_DETAIL_LIMIT)}"
        }

        // 模板带 %s 时补上简短细节：有状态码就用 `HTTP xxx`，如果 GitHub 错误 JSON
        // 里有可读的 message，则一并附上；不再把整段 JSON 塞进用户文案。
        val detail = reason.statusCode?.let { code ->
            buildString {
                append("HTTP ").append(code)
                reason.responseMessage?.takeIf { it.isNotBlank() }?.let {
                    append(" · ").append(it)
                }
            }
        }
            ?: userDetail
            ?: e.cause?.message?.takeIf { it.isNotBlank() }
            ?: e.message?.takeIf { it.isNotBlank() }
            ?: return template

        return runCatching {
            applicationContext.getString(
                reason.errorMessageRes,
                detail.truncateWithEllipsis(MESSAGE_DETAIL_LIMIT),
            )
        }.getOrDefault(template)
    }

    fun errorDetail(e: Throwable?): String? = detailOf(e)

    private val CommitComparison.Commit.CommitDetail.CommitAuthor.isAuthorShouldIgnore: Boolean
        get() = name.contains("dependabot")

    private fun List<CommitComparison.Commit>.toChangelogPrettyString(): String {
        return filterNot { commit ->
            commit.commit.author.isAuthorShouldIgnore
        }.distinct().reversed().joinToString("\n\n") { commit ->
            val message = commit.commit.message.replace(linefeedRegex, "\n")
            "↓ (@${commit.commit.author.name})\n$message"
        }
    }

    companion object {
        const val TAG = "HUpdater"

        const val DEFAULT_BRANCH = "main"

        private const val MESSAGE_DETAIL_LIMIT = 120

        private const val APK_ARTIFACT_PREFIX = "app-release-"

        private const val DELTA_ARTIFACT_PREFIX = "delta-"

        private const val DELTA_ASSET_MARKER = "-delta-"

        private const val RAW_RESPONSE_DETAIL_LIMIT = 2000

        /** 更新失败的详细诊断信息，写日志 / Crashlytics 用。 */
        fun detailOf(e: Throwable?): String? {
            val updaterError = e as? HUpdaterException
                ?: return e?.message?.takeIf { it.isNotBlank() }
            val message = updaterError.message?.takeIf { it.isNotBlank() }
            val rawBody = updaterError.responseBody?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return message
            return buildString {
                if (message != null) append(message).append('\n')
                append("原始响应：")
                    .append(rawBody.truncateWithEllipsis(RAW_RESPONSE_DETAIL_LIMIT))
            }
        }
    }
}
