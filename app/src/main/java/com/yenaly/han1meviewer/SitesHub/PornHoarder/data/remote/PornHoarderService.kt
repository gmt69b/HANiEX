package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url

interface PornHoarderService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @FormUrlEncoded
    @POST
    suspend fun postForm(
        @Url url: String,
        @FieldMap fields: Map<String, String>,
    ): Response<ResponseBody>
}
