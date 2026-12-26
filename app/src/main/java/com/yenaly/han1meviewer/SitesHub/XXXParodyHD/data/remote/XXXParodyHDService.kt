package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url

interface XXXParodyHDService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @POST
    suspend fun postJson(@Url url: String, @Body body: RequestBody): Response<ResponseBody>
}
