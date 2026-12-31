package com.yenaly.han1meviewer

import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaTypeOrNull

typealias ResolutionLinkMap = LinkedHashMap<String, HanimeLink>

class HanimeResolution {

    private val resolutions = mutableMapOf<Int, Pair<String, HanimeLink>>()
    private var unknownResolution: Pair<String, HanimeLink>? = null

    companion object {

        const val RES_4K = "4K"
        const val RES_8K = "8K"
        const val RES_1080P = "1080P"
        const val RES_720P = "720P"
        const val RES_480P = "480P"
        const val RES_240P = "240P"
        const val RES_UNKNOWN = "Unknown"

        val QUALITY_OPTIONS = listOf(RES_480P, RES_720P, RES_1080P, RES_4K)

        /**
         * 把站点给出的尺寸统一成视频高度。
         *
         * 既支持 `2160` / `2160P` 这种数字形式，也支持播放器菜单里的 `4K` / `8K`。
         * 解析与画质比较（例如批量下载时判断是否向下回退）共用这一套规则。
         */
        fun parseHeight(resString: String?): Int? {
            val normalized = resString
                ?.trim()
                ?.uppercase()
                ?.removeSuffix("P")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return null
            return when (normalized) {
                "4K", "UHD" -> 2160
                "8K" -> 4320
                else -> normalized.takeWhile { it.isDigit() }
                    .toIntOrNull()
                    ?.takeIf { it > 0 }
            }
        }
    }

    fun parseResolution(resString: String?, resLink: String, type: String? = null) {
        val mediaType = type?.toMediaTypeOrNull()?.takeIf {
            it.type.equals("video", ignoreCase = true)
        }
        val link = HanimeLink(resLink, mediaType?.subtype)
        val height = parseHeight(resString)
        if (height == null) {
            unknownResolution = RES_UNKNOWN to link
        } else {
            resolutions[height] = qualityLabel(height) to link
        }
    }

    fun toResolutionLinkMap(): ResolutionLinkMap {
        return linkedMapOf<String, HanimeLink>().apply {
            resolutions.entries.sortedByDescending { it.key }.forEach { (_, resolution) ->
                put(resolution.first, resolution.second)
            }
            unknownResolution?.let { (quality, link) -> put(quality, link) }
        }
    }

    private fun qualityLabel(height: Int): String = when (height) {
        2160 -> RES_4K
        4320 -> RES_8K
        else -> "${height}P"
    }
}

@Serializable
data class HanimeLink(
    val link: String,
    val subtype: String?,
) {
    val suffix: String
        get() = when (subtype?.lowercase()) {
            "mp4" -> "mp4"
            "mpeg" -> "mpeg"
            "x-msvideo" -> "avi"
            "3gpp" -> "3gp"
            "3gpp2" -> "3g2"
            "ogg" -> "ogv"
            "mp2t" -> "ts"
            "webm" -> "webm"
            else -> HFileManager.DEF_VIDEO_TYPE
        }
}
