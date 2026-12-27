package com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface HanimeCommentService {
    @GET("loadComment")
    suspend fun getComments(
        @Query("type") type: String,
        @Query("id") code: String,

        @Query("offset") offset: Int? = null,
    ): Response<ResponseBody>

    @GET("loadReplies")
    suspend fun getCommentReply(
        @Query("id") commentId: String,
    ): Response<ResponseBody>

    @GET("user/{userId}/comments")
    suspend fun getUserCommentHistory(
        @Path("userId") userId: String,
        @Query("sub") filter: String,
        @Query("page") page: Int,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("createComment")
    suspend fun postComment(
        @Field("_token") csrfToken: String?,
        @Field("comment-user-id") currentUserId: String,
        @Field("comment-type") type: String,
        @Field("comment-foreign-id") targetUserId: String,
        @Field("comment-text") text: String,
        @Field("comment-count") count: Int = 1,

        @Header("X-CSRF-TOKEN") csrfToken_1: String? = csrfToken,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("replyComment")
    suspend fun postCommentReply(
        @Field("_token") csrfToken: String?,
        @Field("reply-comment-id") replyCommentId: String,
        @Field("reply-comment-text") text: String,
        @Header("X-CSRF-TOKEN") csrfToken_1: String? = csrfToken,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("commentLike")
    suspend fun likeComment(
        @Field("_token") csrfToken: String?,
        @Field("foreign_type") foreignType: String,
        @Field("foreign_id") foreignId: String?,
        @Field("is_positive") isPositive: Int,
        @Field("comment-likes-count") commentLikesCount: Int,
        @Field("comment-likes-sum") commentLikesSum: Int,
        @Field("like-comment-status") likeCommentStatus: Int,
        @Field("unlike-comment-status") unlikeCommentStatus: Int,
        @Header("X-CSRF-TOKEN") csrfToken_1: String? = csrfToken,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("user/{userId}/report")
    suspend fun submitReport(
        @Path("userId") userId: String?,
        @Field("_token") csrfToken: String?,
        @Field("redirect-url") redirectUrl: String,
        @Field("reportable-id") reportableId: String?,
        @Field("reportable-type") reportableType: String?,
        @Field("reason") reason: String,
        @Header("X-CSRF-TOKEN") csrfToken_1: String? = csrfToken
    ): Response<ResponseBody>
}
