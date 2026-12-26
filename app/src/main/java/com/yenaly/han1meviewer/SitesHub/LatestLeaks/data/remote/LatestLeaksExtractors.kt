package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

/** Pure page parsing for the embed hosts. */
object LatestLeaksExtractors {

    private val ST_ASSIGN = Regex(
        """getElementById\(\s*['"](?:robotlink|ideoooolink|norobotlink)['"]\s*\)\s*\.innerHTML\s*=\s*([^;]+);"""
    )
    private val ST_PART = Regex(
        """['"]([^'"]*)['"]\s*(?:\.\s*substring\(\s*(\d+)\s*\))?"""
    )

    fun streamtape(html: String, origin: String): String? {
        val assign = ST_ASSIGN.findAll(html).lastOrNull()?.groupValues?.get(1) ?: return null
        val parts = ST_PART.findAll(assign).toList()
        if (parts.isEmpty()) return null
        val path = buildString {
            for (part in parts) {
                val text = part.groupValues[1]
                val skip = part.groupValues[2].toIntOrNull()
                append(if (skip != null) text.substring(skip.coerceAtMost(text.length)) else text)
            }
        }.trim()
        if (path.isBlank()) return null
        val url = when {
            path.startsWith("//") -> "https:$path"
            path.startsWith("http") -> path
            else -> "$origin/${path.trimStart('/')}"
        }
        if (url.contains("stream=")) return url
        return url + if (url.contains('?')) "&stream=1" else "?stream=1"
    }
}
