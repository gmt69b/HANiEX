package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Url

interface PornHubService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @GET
    suspend fun getWithHeaders(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
    ): Response<ResponseBody>
}
