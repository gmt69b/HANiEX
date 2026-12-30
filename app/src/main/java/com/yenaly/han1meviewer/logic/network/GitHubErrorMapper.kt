package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.ResponseBody
import retrofit2.Response

private val RateLimitHints = listOf(
    "rate limit",
    "secondary rate",
    "too many requests",
    "api rate limit exceeded",
)

private const val DETAIL_LIMIT = 300

/** 可读错误摘要的长度上限 */
private const val READABLE_ERROR_LIMIT = 200

/** 保存到异常上的原始响应体长度上限（仅用于日志 / Crashlytics 诊断） */
private const val RAW_RESPONSE_BODY_LIMIT = 4096

private val GitHubErrorJson = Json { isLenient = true }
private val WhitespaceRegex = Regex("\\s+")

/**
 * 按字符数截断文本并补上省略号，结果长度不超过 [maxLength]。
 */
internal fun String.truncateWithEllipsis(maxLength: Int): String {
    if (maxLength <= 0) return ""
    if (length <= maxLength) return this
    if (maxLength == 1) return "…"
    var end = maxLength - 1
    if (this[end - 1].isHighSurrogate() && this[end].isLowSurrogate()) {
        end -= 1
    }
    return substring(0, end).trimEnd() + "…"
}

/**
 * 把 GitHub 错误响应 JSON 压缩成可读的一行说明：
 * `{"message":"Validation Failed","errors":[{"resource":"Release","field":"tag_name","code":"already_exists"}]}`
 * → `Validation Failed (Release.tag_name: already_exists)`。
 *
 * 响应不是 JSON（例如代理 / Cloudflare 返回的 HTML 错误页）时返回 null，
 * 避免把整段 HTML 当成错误信息展示给用户。
 */
internal fun parseGitHubErrorSummary(body: String): String? {
    if (body.isBlank()) return null
    val obj = runCatching {
        GitHubErrorJson.parseToJsonElement(body) as? JsonObject
    }.getOrNull() ?: return null

    val message = obj.stringOrNull("message")
    val details = (obj["errors"] as? JsonArray)
        ?.mapNotNull(::formatErrorEntry)
        .orEmpty()
    val summary = when {
        message != null && details.isNotEmpty() -> "$message (${details.joinToString("; ")})"
        message != null -> message
        details.isNotEmpty() -> details.joinToString("; ")
        else -> return null
    }
    return summary.replace(WhitespaceRegex, " ").trim()
        .truncateWithEllipsis(READABLE_ERROR_LIMIT)
}

private fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

private fun formatErrorEntry(element: JsonElement): String? = when (element) {
    is JsonPrimitive -> element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    is JsonObject -> element.stringOrNull("message") ?: run {
        val target = listOfNotNull(
            element.stringOrNull("resource"),
            element.stringOrNull("field"),
        ).joinToString(".")
        val code = element.stringOrNull("code")
        listOfNotNull(target.ifBlank { null }, code).joinToString(": ")
            .takeIf { it.isNotBlank() }
    }
    else -> null
}

/**
 * 把 Retrofit 响应转换为版本信息，失败时抛出带分类的[HUpdaterException.VersionCheck]。
 *
 * @param api 出错的接口地址，仅用于生成可读的诊断信息
 */
internal fun <T> Response<T>.orThrowVersionCheck(api: String): T {
    if (isSuccessful) {
        return body() ?: throw HUpdaterException.VersionCheck(
            message = "GitHub 接口 $api 返回了空响应体",
            reason = HUpdaterException.VersionCheck.Reason.SERVER,
        )
    }
    throw toVersionCheckException(api)
}

private fun Response<*>.toVersionCheckException(
    api: String,
): HUpdaterException.VersionCheck {
    val code = code()
    val body = errorBodyText()
    val summary = parseGitHubErrorSummary(body)
    val hints = "$body ${message()}".lowercase()
    val reason = when {
        code == 429 || hints.containsAny(RateLimitHints) -> {
            HUpdaterException.VersionCheck.Reason.RATE_LIMITED
        }

        code == 401 -> HUpdaterException.VersionCheck.Reason.BAD_CREDENTIALS

        code == 403 -> HUpdaterException.VersionCheck.Reason.FORBIDDEN

        code == 404 || code == 410 -> HUpdaterException.VersionCheck.Reason.NO_RELEASE

        else -> HUpdaterException.VersionCheck.Reason.SERVER
    }
    return HUpdaterException.VersionCheck(
        message = diagnostic("GitHub 请求失败（$api）", code, summary),
        reason = reason,
        statusCode = code,
        responseMessage = summary,
        responseBody = body.takeIf { it.isNotBlank() }
            ?.truncateWithEllipsis(RAW_RESPONSE_BODY_LIMIT),
    )
}

internal fun Response<ResponseBody>.orThrowDownload(api: String): ResponseBody {
    if (isSuccessful) {
        return body() ?: throw HUpdaterException.Download(
            message = "下载接口 $api 返回了空响应体",
            reason = HUpdaterException.Download.Reason.SERVER,
        )
    }
    throw toDownloadException(api)
}

private fun Response<*>.toDownloadException(api: String): HUpdaterException.Download {
    val code = code()
    val body = errorBodyText()
    val summary = parseGitHubErrorSummary(body)
    val hints = "$body ${message()}".lowercase()
    val reason = when {
        code == 429 || hints.containsAny(RateLimitHints) -> {
            HUpdaterException.Download.Reason.RATE_LIMITED
        }

        code == 401 -> HUpdaterException.Download.Reason.BAD_CREDENTIALS

        code == 403 || code == 404 || code == 410 -> {
            HUpdaterException.Download.Reason.ARTIFACT_EXPIRED
        }

        code >= 500 -> HUpdaterException.Download.Reason.SERVER

        else -> HUpdaterException.Download.Reason.CLIENT
    }
    return HUpdaterException.Download(
        message = diagnostic("更新包下载失败（$api）", code, summary),
        reason = reason,
        statusCode = code,
        responseMessage = summary,
        responseBody = body.takeIf { it.isNotBlank() }
            ?.truncateWithEllipsis(RAW_RESPONSE_BODY_LIMIT),
    )
}

private fun Response<*>.errorBodyText(): String {
    return runCatching { errorBody()?.string() }.getOrNull().orEmpty()
}

private fun diagnostic(prefix: String, code: Int, summary: String?): String {
    return buildString {
        append("$prefix：HTTP $code")
        if (!summary.isNullOrBlank()) append("，${summary.truncateWithEllipsis(DETAIL_LIMIT)}")
    }
}

private fun String.containsAny(keywords: List<String>): Boolean {
    return keywords.any { it in this }
}
