package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

/** Pure page parsing for the fallback hosts. */
object FuckingSessionExtractors {

    private val STREAMTAPE_REGEX = Regex(
        """getElementById\('(?:robotlink|ideoooolink|norobotlink)'\)\.innerHTML\s*=\s*'([^']*)'\s*\+\s*\('([^']*)'\)((?:\.substring\(\d+\))*)"""
    )
    private val SUBSTRING_REGEX = Regex("""substring\((\d+)\)""")
    private val PACKED_REGEX = Regex(
        """\}\('(.*)',\s*(\d+),\s*(\d+),\s*'(.*?)'\.split\('\|'\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val MIXDROP_URL_REGEX = Regex("""wurl\s*=\s*["']([^"']+)["']""")
    private val PASS_MD5_REGEX = Regex("""/pass_md5/[^'"\s]+""")
    private val WORD_REGEX = Regex("""\b\w+\b""")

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

    fun mixdrop(html: String): String? {
        val script = unpack(html) ?: html
        val raw = MIXDROP_URL_REGEX.find(script)?.groupValues?.get(1)?.replace("\\/", "/") ?: return null
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http") -> raw
            else -> null
        }
    }

    fun doodPassPath(html: String): String? = PASS_MD5_REGEX.find(html)?.value

    fun unpack(source: String): String? {
        val m = PACKED_REGEX.find(source) ?: return null
        val payload = m.groupValues[1].replace("\\'", "'")
        val radix = m.groupValues[2].toIntOrNull() ?: return null
        val count = m.groupValues[3].toIntOrNull() ?: return null
        val dict = m.groupValues[4].split('|')
        if (radix !in 2..62) return null

        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        fun encode(n: Int): String {
            var value = n
            val sb = StringBuilder()
            do {
                sb.append(alphabet[value % radix])
                value /= radix
            } while (value > 0)
            return sb.reverse().toString()
        }

        val lookup = HashMap<String, String>(count)
        for (i in 0 until count) {
            val key = encode(i)
            lookup[key] = dict.getOrNull(i)?.takeIf { it.isNotEmpty() } ?: key
        }
        return WORD_REGEX.replace(payload) { lookup[it.value] ?: it.value }
    }
}
