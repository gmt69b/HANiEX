package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

/** Pure page parsing for the embed hosts. */
object LatestLeaksExtractors {

    private val ST_ASSIGN = Regex(
        """getElementById\(\s*['"](?:robotlink|ideoooolink|norobotlink)['"]\s*\)\s*\.innerHTML\s*=\s*([^;]+);"""
    )
    private val ST_LITERAL = Regex(
        """(['"])((?:\\.|(?!\1).)*)\1((?:\s*\))*(?:\s*\.\s*(?:substring|substr|slice)\s*\([^)]*\))*)"""
    )
    private val ST_CALL = Regex(
        """\.\s*(substring|substr|slice)\s*\(\s*(-?\d+)\s*(?:,\s*(-?\d+)\s*)?\)"""
    )

    private fun applyCall(text: String, method: String, first: Int, second: Int?): String {
        val length = text.length
        return when (method) {
            "substring" -> {
                val start = first.coerceIn(0, length)
                val end = (second ?: length).coerceIn(0, length)
                text.substring(minOf(start, end), maxOf(start, end))
            }

            "substr" -> {
                val start = (if (first < 0) (length + first).coerceAtLeast(0) else first)
                    .coerceAtMost(length)
                val end = if (second == null) {
                    length
                } else {
                    (start + second.coerceAtLeast(0)).coerceAtMost(length)
                }
                if (start >= end) "" else text.substring(start, end)
            }

            "slice" -> {
                val start = (if (first < 0) length + first else first).coerceIn(0, length)
                val end = second
                    ?.let { (if (it < 0) length + it else it).coerceIn(0, length) }
                    ?: length
                if (start >= end) "" else text.substring(start, end)
            }

            else -> text
        }
    }

    fun streamtape(html: String, origin: String): String? {
        val assign = ST_ASSIGN.findAll(html).lastOrNull()?.groupValues?.get(1) ?: return null
        val parts = ST_LITERAL.findAll(assign).toList()
        if (parts.isEmpty()) return null
        val path = buildString {
            for (part in parts) {
                var text = part.groupValues[2]
                    .replace("\\/", "/")
                    .replace("\\'", "'")
                    .replace("\\\"", "\"")
                for (call in ST_CALL.findAll(part.groupValues[3])) {
                    val first = call.groupValues[2].toIntOrNull() ?: continue
                    text = applyCall(
                        text = text,
                        method = call.groupValues[1],
                        first = first,
                        second = call.groupValues[3].toIntOrNull(),
                    )
                }
                append(text)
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
