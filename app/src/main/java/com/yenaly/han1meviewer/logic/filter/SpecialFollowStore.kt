package com.yenaly.han1meviewer.logic.filter

import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Artists pinned to the front of the subscription list. Stored on this device only. */
object SpecialFollowStore {
    private const val KEY = "special_follow_artists"

    private val _artists by lazy {
        MutableStateFlow(Preferences.preferenceSp.getStringSet(KEY, null).orEmpty().toSet())
    }
    val artists by lazy { _artists.asStateFlow() }

    /** Returns true if the artist is pinned after the call. */
    fun toggle(artistName: String): Boolean {
        val key = artistName.trim()
        val added = key !in _artists.value
        _artists.value = if (added) _artists.value + key else _artists.value - key
        Preferences.preferenceSp.edit { putStringSet(KEY, _artists.value) }
        return added
    }
}
