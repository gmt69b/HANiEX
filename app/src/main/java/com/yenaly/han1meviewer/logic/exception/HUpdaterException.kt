package com.yenaly.han1meviewer.logic.exception

import com.yenaly.han1meviewer.R
import java.io.IOException

sealed class HUpdaterException(
    message: String,
    cause: Throwable? = null,

    val errorMessageRes: Int,

    val statusCode: Int? = null,
    /**
     * 从 GitHub 错误响应 JSON 里解析出的简短说明（例如 `API rate limit exceeded`），
     * 作为本地化文案的补充细节展示。
     */
    val responseMessage: String? = null,
    /**
     * GitHub 原始响应体，仅用于日志 / Crashlytics 诊断，不直接展示给用户。
     */
    val responseBody: String? = null,
    /**
     * 客户端侧生成、带有具体上下文的用户可见补充说明（例如 CI 频道已被远端下线、
     * 工作流没有构建产物、Release 没有 asset）。即使对应文案模板不带占位符，
     * 也会追加展示，避免具体线索退化成泛化的分类文案。
     */
    val userDetail: String? = null,
) : IOException(message, cause) {

    class VersionCheck(
        message: String,
        cause: Throwable? = null,

        val reason: Reason,
        statusCode: Int? = null,
        responseMessage: String? = null,
        responseBody: String? = null,
        userDetail: String? = null,
    ) : HUpdaterException(
        message, cause, reason.errorMessageRes, statusCode,
        responseMessage, responseBody, userDetail
    ) {

        enum class Reason(val errorMessageRes: Int) {

            RATE_LIMITED(R.string.update_error_rate_limited),

            BAD_CREDENTIALS(R.string.update_error_bad_credentials),

            FORBIDDEN(R.string.update_error_forbidden),

            NO_RELEASE(R.string.update_error_no_release),

            SERVER(R.string.update_error_server),

            NETWORK(R.string.update_error_network),
        }
    }

    class Download(
        message: String,
        cause: Throwable? = null,

        val reason: Reason,
        statusCode: Int? = null,
        responseMessage: String? = null,
        responseBody: String? = null,
        userDetail: String? = null,
    ) : HUpdaterException(
        message, cause, reason.errorMessageRes, statusCode,
        responseMessage, responseBody, userDetail
    ) {

        enum class Reason(val errorMessageRes: Int) {

            RATE_LIMITED(R.string.update_error_download_rate_limited),

            BAD_CREDENTIALS(R.string.update_error_download_bad_credentials),

            ARTIFACT_EXPIRED(R.string.update_error_download_artifact_expired),

            CLIENT(R.string.update_error_download_client),

            SERVER(R.string.update_error_download_server),

            NETWORK(R.string.update_error_download_network),

            INVALID_PAYLOAD(R.string.update_error_download_invalid_payload),
        }
    }
}
