package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

/** Pure page parsing for the embed hosts. */
object LatestLeaksExtractors {

    private val STREAMTAPE_REGEX = Regex(
        """getElementById\('(?:robotlink|ideoooolink|norobotlink)'\)\.innerHTML\s*=\s*'([^']*)'\s*\+\s*\('([^']*)'\)((?:\.substring\(\d+\))*)"""
    )
    private val SUBSTRING_REGEX = Regex("""substring\((\d+)\)""")

    fun streamtape(html: String, origin: String): String? {
        val match = STREAMTAPE_REGEX.findAll(html).lastOrNull() ?: return null
        val (prefix, inner, subs) = match.destructured
        var tail = inner
        SUBSTRING_REGEX.findAll(subs).forEach { tail = tail.drop(it.groupValues[1].toInt()) }
        val path = prefix + tail
        return when {
            path.startsWith("//") -> "https:$path"
            path.startsWith("http") -> path
            path.isBlank() -> null
            else -> "$origin/${path.trimStart('/')}"
        }
    }
}
