package com.yenaly.han1meviewer.logic.filter

import android.content.SharedPreferences
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.model.VideoItemType
import com.yenaly.han1meviewer.util.toSimplified
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.Normalizer
import java.util.Locale

/** Keywords and text are both normalised (NFKC, simplified Chinese, lower case) and matched literally. */
class KeywordMatcher(keywords: List<String>) {
    private val normalizedKeywords = keywords.map(::normalizeForKeywordMatch)
        .filter { it.isNotEmpty() }
        .distinct()

    fun matches(text: String?): Boolean {
        if (text.isNullOrEmpty() || normalizedKeywords.isEmpty()) return false
        val normalizedText = normalizeForKeywordMatch(text)
        return normalizedKeywords.any { normalizedText.contains(it) }
    }
}

fun normalizeForKeywordMatch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC)
        .toSimplified()
        .lowercase(Locale.ROOT)
        .trim()

data class ContentFilterSettings(
    val enabled: Boolean = true,
    val keywords: List<String> = emptyList(),
    val blockTitles: Boolean = true,
    val blockTags: Boolean = true,
    val blockComments: Boolean = true,
    /** false: blur mask; true: hide completely. */
    val hideBlocked: Boolean = false,
)

class ContentFilter(private val settings: ContentFilterSettings) {
    private val matcher = if (settings.enabled) KeywordMatcher(settings.keywords) else null

    val hideBlocked: Boolean get() = settings.enabled && settings.hideBlocked

    fun matchesTitle(title: String?): Boolean =
        settings.blockTitles && matcher?.matches(title) == true

    fun matchingTags(tags: Iterable<String>): List<String> =
        if (!settings.blockTags) emptyList() else tags.filter { matcher?.matches(it) == true }.distinct()

    fun matchesComment(content: String?): Boolean =
        settings.blockComments && matcher?.matches(content) == true
}

/** In hide mode matching titles leave the list; in blur mode the card draws its own mask. */
fun <T : VideoItemType> List<T>.applyKeywordDisplayFilter(filter: ContentFilter): List<T> =
    if (!filter.hideBlocked) this else filterNot { filter.matchesTitle(it.title) }

/** Keyword filter settings, kept in the app's SharedPreferences. */
object ContentFilterStore {
    private const val KEY_ENABLED = "content_filter_enabled"
    private const val KEY_KEYWORDS = "content_filter_keywords"
    private const val KEY_TITLES = "content_filter_titles"
    private const val KEY_TAGS = "content_filter_tags"
    private const val KEY_COMMENTS = "content_filter_comments"
    private const val KEY_HIDE = "content_filter_hide"

    private val prefs get() = Preferences.preferenceSp

    private fun read() = ContentFilterSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, true),
        keywords = prefs.getString(KEY_KEYWORDS, null).orEmpty().lines().filter { it.isNotBlank() },
        blockTitles = prefs.getBoolean(KEY_TITLES, true),
        blockTags = prefs.getBoolean(KEY_TAGS, true),
        blockComments = prefs.getBoolean(KEY_COMMENTS, true),
        hideBlocked = prefs.getBoolean(KEY_HIDE, false),
    )

    private val _settings by lazy { MutableStateFlow(read()) }
    private val _filter by lazy { MutableStateFlow(ContentFilter(_settings.value)) }

    // SharedPreferences holds listeners weakly, so this strong reference is required.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key.startsWith("content_filter_")) refresh()
    }

    private val registered by lazy { prefs.registerOnSharedPreferenceChangeListener(listener) }

    private fun refresh() {
        _settings.value = read()
        _filter.value = ContentFilter(_settings.value)
    }

    val settings: StateFlow<ContentFilterSettings> by lazy {
        registered
        _settings.asStateFlow()
    }

    val filter: StateFlow<ContentFilter> by lazy {
        registered
        _filter.asStateFlow()
    }

    fun update(transform: (ContentFilterSettings) -> ContentFilterSettings) {
        registered
        val new = transform(read())
        prefs.edit {
            putBoolean(KEY_ENABLED, new.enabled)
            putString(KEY_KEYWORDS, new.keywords.joinToString("\n"))
            putBoolean(KEY_TITLES, new.blockTitles)
            putBoolean(KEY_TAGS, new.blockTags)
            putBoolean(KEY_COMMENTS, new.blockComments)
            putBoolean(KEY_HIDE, new.hideBlocked)
        }
        refresh()
    }

    /** Accepts several lines at once; blanks and duplicates are ignored. */
    fun addKeywords(input: String) = update { current ->
        val seen = current.keywords.mapTo(mutableSetOf()) { normalizeForKeywordMatch(it) }
        val added = input.lines().map { it.trim() }
            .filter { it.isNotEmpty() && seen.add(normalizeForKeywordMatch(it)) }
        current.copy(keywords = current.keywords + added)
    }
}
