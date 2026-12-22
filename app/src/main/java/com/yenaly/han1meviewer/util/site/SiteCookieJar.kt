package com.yenaly.han1meviewer.util.site

import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

open class SiteCookieJar(
    storeKey: String,
    private val cloudflare: CloudflareCookieStore? = null,
    /** Called after cookies from a response were stored (e.g. to save a signed-in session). */
    private val onSaved: (() -> Unit)? = null,
) : CookieJar {

    private companion object {
        val stores = HashMap<String, MutableMap<String, MutableMap<String, Cookie>>>()
    }

    private val store: MutableMap<String, MutableMap<String, Cookie>> =
        synchronized(stores) { stores.getOrPut(storeKey) { mutableMapOf() } }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host
        val now = System.currentTimeMillis()
        val local = synchronized(store) {
            val own = store[host]?.values?.filter { it.expiresAt > now }.orEmpty()
            val shared = store.entries.asSequence()
                .filter { it.key != host }
                .flatMap { it.value.values.asSequence() }
                .filter { it.expiresAt > now && !it.hostOnly && it.matches(url) }
                .toList()
            own + shared
        }
        val cf = cloudflare?.getOkHttpCookies(host).orEmpty()
        return (local + cf).distinctBy { it.name to it.domain }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        val now = System.currentTimeMillis()
        val valid = cookies.filter { it.expiresAt > now }
        if (valid.isEmpty()) return
        synchronized(store) {
            val bucket = store.getOrPut(host) { mutableMapOf() }
            valid.forEach { bucket[it.name] = it }
        }
        val _ = runCatching { onSaved?.invoke() }
        val cfStore = cloudflare ?: return
        valid.firstOrNull { it.name == "cf_clearance" }?.let { clearance ->
            cfStore.saveCloudflareCookie(host, "${clearance.name}=${clearance.value}")
        }
    }

    fun clearCookies() {
        synchronized(store) { store.clear() }
        cloudflare?.clearAllCloudflareCookies()
    }
}
