package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import kotlinx.coroutines.flow.update
import android.content.Context
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyLink
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyPlaylist
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySaveState
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyUser
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.parser.PimpBunnyParser
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** Sign-in and account actions through the site's /_actions/ endpoints. */
object PimpBunnyAccount {

    private val prefs by lazy {
        applicationContext.getSharedPreferences("pimpbunny_account", Context.MODE_PRIVATE)
    }

    private val _user by lazy { MutableStateFlow(savedUser()) }
    val user: StateFlow<PimpBunnyUser?> get() = _user

    /**
     * Subscribe changes accepted by the site since the pages were fetched, by model id. The video
     * and model pages read these over their own parsed state, so both stay in step.
     */
    private val _subscriptionChanges = MutableStateFlow(emptyMap<Long, Boolean>())
    val subscriptionChanges: StateFlow<Map<Long, Boolean>> get() = _subscriptionChanges

    val isLoggedIn: Boolean get() = _user.value != null

    private fun savedUser(): PimpBunnyUser? {
        val id = prefs.getLong("id", 0L)
        if (id <= 0L) return null
        return PimpBunnyUser(id, prefs.getString("name", "").orEmpty(), prefs.getString("avatar", "").orEmpty())
    }

    private fun save(user: PimpBunnyUser?) {
        prefs.edit().apply {
            if (user == null) clear()
            else putLong("id", user.id).putString("name", user.name).putString("avatar", user.avatarUrl)
        }.apply()
        // Another account has other subscriptions.
        if (_user.value?.id != user?.id) _subscriptionChanges.value = emptyMap()
        _user.value = user
    }

    private fun page(path: String): String {
        val request = Request.Builder().url(PimpBunnyConstants.absUrl(path)).build()
        PimpBunnyNetwork.get().sharedOkHttpClient.newCall(request).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            return it.body.string()
        }
    }

    /** Decodes one entry of the devalue array the site answers with. */
    private fun decode(table: JSONArray, index: Int, depth: Int = 0): Any? {
        if (index < 0 || index >= table.length() || depth > 8) return null
        return when (val value = table.opt(index)) {
            is JSONObject -> JSONObject().also { out ->
                value.keys().forEach { out.put(it, decode(table, value.optInt(it, -1), depth + 1)) }
            }
            is JSONArray -> JSONArray().also { out ->
                for (i in 0 until value.length()) out.put(decode(table, value.optInt(i, -1), depth + 1))
            }
            JSONObject.NULL -> null
            else -> value
        }
    }

    /** Returns the action's `data` object (null when it has none); throws with the site's message. */
    private suspend fun action(name: String, input: JSONObject): JSONObject? = withContext(Dispatchers.IO) {
        val base = PimpBunnyConstants.BASE_URL
        val request = Request.Builder()
            .url("$base/_actions/$name/")
            .post(input.toString().toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .header("Origin", base)
            .header("Referer", "$base/")
            .build()
        val text = PimpBunnyNetwork.get().sharedOkHttpClient.newCall(request).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            it.body.string()
        }
        val reply = decode(JSONArray(text), 0) as? JSONObject ?: throw IOException("Unexpected answer")
        when (reply.optString("status")) {
            "success" -> reply.opt("data") as? JSONObject
            "2fa_required" -> throw IOException("This account uses two-factor sign-in, which the app does not support yet")
            else -> throw IOException(
                reply.optString("error").ifBlank { reply.opt("errors")?.toString().orEmpty() }
                    .ifBlank { "The site refused the request" },
            )
        }
    }

    suspend fun login(username: String, password: String): Result<Unit> = runCatching {
        action("auth.login", JSONObject().put("username", username).put("password", password).put("remember", true))
        refresh().getOrThrow()
        if (!isLoggedIn) throw IOException("Signed in, but the session was not kept")
    }

    /** Re-reads who is signed in; clears the saved user when the session has ended. */
    suspend fun refresh(): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) { save(PimpBunnyParser.parseUser(page("/videos/"))) }
    }

    suspend fun logout() {
        val _ = runCatching { action("auth.logout", JSONObject()) }
        withContext(Dispatchers.IO) { clearSession() }
    }

    fun clearSession() {
        PimpBunnyWebSession.clearCookies()
        PimpBunnyNetwork.get().clearCookies()
        save(null)
    }

    suspend fun rate(videoId: Long, like: Boolean): Result<Unit> = runCatching {
        action(if (like) "video.like" else "video.dislike", JSONObject().put("id", videoId))
        Unit
    }

    suspend fun setSubscribed(modelId: Long, subscribed: Boolean): Result<Unit> = runCatching {
        action(
            if (subscribed) "account.subscribeModel" else "account.unsubscribeModel",
            JSONObject().put("id", modelId),
        )
        _subscriptionChanges.update { it + (modelId to subscribed) }
    }

    suspend fun saveState(videoId: Long): Result<PimpBunnySaveState> = runCatching {
        val data = action("video.getPlaylistsByUser", JSONObject().put("id", videoId).put("page", 1))
        val list = data?.optJSONArray("playlists")
        PimpBunnySaveState(
            favorite = data?.optBoolean("isFavorite") == true,
            watchLater = data?.optBoolean("isWatchLater") == true,
            playlists = (0 until (list?.length() ?: 0)).mapNotNull { i ->
                val item = list?.optJSONObject(i) ?: return@mapNotNull null
                PimpBunnyPlaylist(item.optLong("id"), item.optString("name"), item.optBoolean("inPlaylist"))
            },
        )
    }

    suspend fun setFavorite(videoId: Long, on: Boolean): Result<Unit> = runCatching {
        action(
            if (on) "account.addVideoToFavorites" else "account.removeVideoFromFavorites",
            JSONObject().put("id", videoId),
        )
        Unit
    }

    suspend fun setWatchLater(videoId: Long, on: Boolean): Result<Unit> = runCatching {
        action(
            if (on) "account.addVideoToWatchLater" else "account.removeVideoFromWatchLater",
            JSONObject().put("id", videoId),
        )
        Unit
    }

    suspend fun setInPlaylist(videoId: Long, playlistId: Long, on: Boolean): Result<Unit> = runCatching {
        action(
            if (on) "account.addVideoToPlaylist" else "account.removeVideoFromPlaylist",
            JSONObject().put("videoId", videoId).put("playlistId", playlistId),
        )
        Unit
    }

    suspend fun subscriptions(): Result<List<PimpBunnyLink>> = runCatching {
        withContext(Dispatchers.IO) { PimpBunnyParser.parseSubscriptions(page("/my/subscriptions/")) }
    }
}
