package com.yenaly.han1meviewer.SitesHub.Hanime1.logic

import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.UserCommentHistoryFilter
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimeNotificationFilter
import com.yenaly.han1meviewer.di.ServicesEntryPoint
import javax.inject.Inject
import javax.inject.Singleton
import android.util.Log
import com.yenaly.han1meviewer.EMPTY_STRING
import com.yenaly.han1meviewer.NEW_ANIME_PREVIEW_GENRE
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.Preferences.Companion.isAlreadyLogin
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.exception.HanimeNotFoundException
import com.yenaly.han1meviewer.logic.exception.IPBlockedException
import com.yenaly.han1meviewer.logic.exception.ParseException
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.CommentPlace
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.CreatorSort
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimePreview
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.ModifiedPlaylistArgs
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.MyListType
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.OnlineWatchHistorySort
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.VideoCommentArgs
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.network.HUpdater
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.replaceBackupMediaCdnHost
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Response
import java.io.File
import javax.net.ssl.SSLHandshakeException
import dagger.Lazy

@Singleton
class NetworkRepo @Inject constructor(
    private val hUpdater: Lazy<HUpdater>,
) {
    fun getHomePage() = websiteIOFlow(
        source = "home_page",
        request = { HanimeNetwork.hanimeService.getHomePage(Preferences.homeUrl) },
        action = Parser::homePageVer2
    )

    fun getHanimeSearchResult(
        page: Int, query: String?, genre: String?,
        sort: String?, broad: Boolean, date: String?,
        duration: String?, tags: Set<String>, brands: Set<String>,
    ) = pageIOFlow(
        source = "search",
        request = {
            HanimeNetwork.hanimeService.getHanimeSearchResult(
                page, query, genre, sort,
                if (broad) "on" else null,
                date, duration, tags, brands
            )
        },
        action = Parser::hanimeSearch
    )

    fun getHanimeVideo(videoCode: String) = videoIOFlow(
        source = "video",
        request = { HanimeNetwork.hanimeService.getHanimeVideo(videoCode) },
        action = Parser::hanimeVideoVer2
    )

    fun getHanimePreview(date: String) = websiteIOFlow(
        source = "preview",
        request = { HanimeNetwork.hanimeService.getHanimePreview(date) },
        action = Parser::hanimePreview
    )

    fun getHanimePreviewFromSearch() = flow<WebsiteState<HanimePreview>> {
        val requestResult = HanimeNetwork.hanimeService.getHanimeSearchResult(
            page = 1,
            genre = NEW_ANIME_PREVIEW_GENRE,
        )
        val resultBody = requestResult.body()?.string()?.replaceBackupMediaCdnHost()
        if (!requestResult.isSuccessful || resultBody == null) {
            requestResult.throwRequestException()
        }
        val list = when (val state = Parser.hanimeSearch(resultBody)) {
            is PageLoadingState.Success -> state.info.list
            is PageLoadingState.NoMoreData -> emptyList()
            is PageLoadingState.Error -> throw state.throwable
            PageLoadingState.Loading -> emptyList()
        }
        emit(WebsiteState.Success(Parser.hanimePreviewFromSearch(list)))
    }.catch { e ->
        if (e is CancellationException) throw e
        HAnalytics.logNetworkError("preview", e)
        emit(WebsiteState.Error(handleException(e)))
    }.flowOn(Dispatchers.IO)

    fun getMySubscriptions(page: Int) = websiteIOFlow(
        source = "subscriptions",
        request = { HanimeNetwork.hanimeService.getMySubscriptions(page) },
        action = Parser::getMySubscriptions
    )

    fun getMyListItems(userId: String, listType: Any, page: Int) = pageIOFlow(
        source = "my_list",
        request = {
            when (listType) {
                is String ->
                    HanimeNetwork.myListService.getMyListItems(userId, listType, page)

                is MyListType ->
                    HanimeNetwork.myListService.getMyListItems(userId, listType.value, page)

                else ->
                    throw IllegalArgumentException("typeOrId must be String or MyListType")
            }
        },
        action = Parser::myListItems
    )

    fun getMyPlayListItems(page: Int = 1, listCode: String = "0") = pageIOFlow(
        source = "my_playlist",
        request = {
            HanimeNetwork.myListService.getMyPlayListItems(listCode, page)
        },
        action = Parser::myPlayListItems
    )

    fun getOnlineWatchHistories(
        userId: String,
        sort: OnlineWatchHistorySort,
        page: Int,
    ) = pageIOFlow(
        source = "online_watch_history",
        request = {
            HanimeNetwork.myListService.getOnlineWatchHistories(userId, sort.value, page)
        },
        action = Parser::onlineWatchHistoryItems,
    )

    fun getUserAccountPage(userId: String) = websiteIOFlow(
        source = "account_page",
        request = { HanimeNetwork.myListService.getUserAccountPage(userId) },
        action = Parser::userAccountPage,
    )

    fun getUploadedVideos(
        userId: String,
        sort: CreatorSort,
        page: Int,
    ) = pageIOFlow(
        source = "uploaded_videos",
        request = {
            HanimeNetwork.myListService.getUploadedVideos(userId, sort.value, page)
        },
        action = Parser::creatorUploadedItems,
    )

    fun getUploadingVideos(
        userId: String,
        sort: CreatorSort,
        page: Int,
    ) = pageIOFlow(
        source = "uploading_videos",
        request = {
            HanimeNetwork.myListService.getUploadingVideos(userId, sort.value, page)
        },
        action = Parser::creatorUploadingItems,
    )

    fun updateUserAccountProfile(
        userId: String,
        csrfToken: String?,
        name: String,
    ) = websiteIOFlow(
        source = "update_profile",
        request = {
            HanimeNetwork.myListService.updateUserAccountProfile(
                userId = userId,
                csrfToken = csrfToken,
                name = name,
            )
        },
        permittedSuccessCode = intArrayOf(302),
        action = ::accountActionResult,
    )

    fun updateUserAccountPassword(
        userId: String,
        csrfToken: String?,
        oldPassword: String,
        newPassword: String,
        newPasswordConfirm: String,
    ) = websiteIOFlow(
        source = "update_password",
        request = {
            HanimeNetwork.myListService.updateUserAccountPassword(
                userId = userId,
                csrfToken = csrfToken,
                oldPassword = oldPassword,
                newPassword = newPassword,
                newPasswordConfirm = newPasswordConfirm,
            )
        },
        permittedSuccessCode = intArrayOf(302),
        action = ::accountActionResult,
    )

    fun updateUserAccountAvatar(
        userId: String,
        csrfToken: String?,
        avatarFile: File,
    ) = websiteIOFlow(
        source = "update_avatar",
        request = {
            val imageRequestBody = avatarFile.asRequestBody("image/jpeg".toMediaType())
            val imagePart = MultipartBody.Part.createFormData(
                "photo",
                avatarFile.name,
                imageRequestBody,
            )
            HanimeNetwork.myListService.updateUserAccountAvatar(
                userId = userId,
                csrfToken = (csrfToken ?: EMPTY_STRING).toRequestBody("text/plain".toMediaType()),
                method = "patch".toRequestBody("text/plain".toMediaType()),
                type = "photo".toRequestBody("text/plain".toMediaType()),
                photo = imagePart,
            )
        },
        permittedSuccessCode = intArrayOf(302),
        action = ::accountActionResult,
    )

    fun deleteOnlineWatchHistory(
        videoCode: String,
        position: Int,
        csrfToken: String?,
    ) = websiteIOFlow(
        source = "delete_watch_history",
        request = {
            HanimeNetwork.myListService.deleteOnlineWatchHistory(
                videoCode = videoCode,
                csrfToken = csrfToken,
            )
        },
    ) {
        val jsonObject = JSONObject(it)
        val success = jsonObject.optBoolean("success", false)
        if (success) {
            WebsiteState.Success(position)
        } else {
            WebsiteState.Error(IllegalStateException("cannot delete it ?!"))
        }
    }

    fun deleteMyListItems(
        itemId: String,
        position: Int,
        token: String?,
    ) = websiteIOFlow(
        source = "delete_my_list",
        request = {
            HanimeNetwork.myListService.deleteMyListItems(
                itemId = itemId,
                csrfToken = token
            )
        },
    ) { deleteBody ->
        val jsonObject = JSONObject(deleteBody)
        val success = jsonObject.optBoolean("success", false)
        if (success) {
            WebsiteState.Success(position)
        } else {
            WebsiteState.Error(IllegalStateException("cannot delete it ?!"))
        }
    }

    fun getPlaylists(page: Int, userId: String ) = websiteIOFlow(
        source = "playlists",
        request = { HanimeNetwork.myListService.getPlaylists(userId, page) },
        action = Parser::playlists
    )

    fun addToMyFavVideo(
        videoCode: String,
        likeStatus: Boolean,
        currentUserId: String?,
        token: String?,
    ) = websiteIOFlow(
        source = "fav_video",
        request = {
            HanimeNetwork.myListService.addToMyFavVideo(
                videoCode, if (likeStatus) "1" else EMPTY_STRING,
                token, currentUserId
            )
        }
    ) {
        Log.d("add_to_fav_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(likeStatus)
    }

    fun rateVideo(
        videoCode: String,
        isPositive: Boolean,
        likeStatus: Boolean,
        unlikeStatus: Boolean,
        likesCount: Int,
        unlikesCount: Int,
        currentUserId: String?,
        token: String?,
    ) = websiteIOFlow(
        source = "rate_video",
        request = {
            HanimeNetwork.myListService.rateVideo(
                videoCode = videoCode,
                isPositive = if (isPositive) 1 else 0,
                likeStatus = if (likeStatus) "1" else EMPTY_STRING,
                unlikeStatus = if (unlikeStatus) "1" else EMPTY_STRING,
                likesCount = likesCount,
                unlikesCount = unlikesCount,
                csrfToken = token,
                userId = currentUserId,
            )
        }
    ) {
        Log.d("rate_video_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(isPositive)
    }

    fun createPlaylist(
        videoCode: String,
        title: String,
        description: String,
        csrfToken: String?,
    ) = websiteIOFlow(
        source = "create_playlist",
        request = {
            HanimeNetwork.myListService.createPlaylist(
                csrfToken, videoCode, title, description
            )
        },
        permittedSuccessCode = intArrayOf(500)
    ) {
        Log.d("create_playlist_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(Unit)
    }

    fun addToMyList(
        listCode: String,
        videoCode: String,
        isChecked: Boolean,
        csrfToken: String?,
    ) = websiteIOFlow(
        source = "add_to_list",
        request = {
            HanimeNetwork.myListService.addToMyList(
                csrfToken, listCode, videoCode, isChecked
            )
        }
    ) {
        Log.d("add_to_playlist_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(Unit)
    }

    fun modifyPlaylist(
        listCode: String,
        title: String,
        description: String,
        delete: Boolean,
        csrfToken: String?,
    ) = websiteIOFlow(
        source = "modify_playlist",
        request = {
            HanimeNetwork.myListService.modifyPlaylist(
                listCode, title, description,
                if (delete) "on" else null,
                csrfToken
            )
        },
        permittedSuccessCode = intArrayOf(302)
    ) {
        Log.d("modify_playlist_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(
            ModifiedPlaylistArgs(
                title = title, desc = description, isDeleted = delete,
            )
        )
    }

    fun getComments(type: String, code: String, offset: Int? = null) = websiteIOFlow(
        source = if (offset == null) "comments" else "comments_page",
        request = { HanimeNetwork.commentService.getComments(type, code, offset) },
        action = if (offset == null) Parser::comments else Parser::commentsPage
    )

    fun getNotifications(filter: HanimeNotificationFilter, page: Int) = websiteIOFlow(
        source = "notifications",
        request = { HanimeNetwork.notificationService.getNotifications(filter.queryValue, page) },
        action = { NotificationParser.parsePage(it, page) },
    )

    fun getNotificationDropdown() = websiteIOFlow(
        source = "notification_dropdown",
        request = { HanimeNetwork.notificationService.getNotificationDropdown() },
        action = NotificationParser::parseDropdown,
    )

    suspend fun markNotificationRead(notificationId: String, type: String, csrfToken: String?): Boolean =
        try {
            if (csrfToken.isNullOrBlank()) {
                false
            } else {
                val body = JSONObject().put("type", type).toString()
                    .toRequestBody("application/json".toMediaType())
                HanimeNetwork.notificationService
                    .markNotificationRead(notificationId, csrfToken, body)
                    .isSuccessful
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NetworkRepo", "mark notification read failed: ${e.javaClass.simpleName}")
            false
        }

    fun getUserCommentHistory(userId: String, filter: UserCommentHistoryFilter, page: Int) = websiteIOFlow(
        source = "user_comment_history",
        request = { HanimeNetwork.commentService.getUserCommentHistory(userId, filter.queryValue, page) },
        action = { UserCommentHistoryParser.parse(it, page) },
    )

    fun getCommentReply(commentId: String) = websiteIOFlow(
        source = "comment_reply",
        request = { HanimeNetwork.commentService.getCommentReply(commentId) },
        action = Parser::commentReply
    )

    fun postComment(
        csrfToken: String?,
        currentUserId: String,
        targetUserId: String,
        type: String,
        text: String,
    ) = websiteIOFlow(
        source = "post_comment",
        request = {
            HanimeNetwork.commentService.postComment(
                csrfToken, currentUserId,
                type, targetUserId, text
            )
        }
    ) {
        Log.d("post_comment_body", "length=${it.length}")

        Parser.postCommentResponse(it)
    }

    fun postCommentReply(
        csrfToken: String?,
        replyCommentId: String,
        text: String,
    ) = websiteIOFlow(
        source = "post_comment_reply",
        request = {
            HanimeNetwork.commentService.postCommentReply(
                csrfToken, replyCommentId, text
            )
        }
    ) {
        Log.d("post_comment_reply_body", "length=${it.length}")
        Parser.postReplyResponse(it)
    }

    fun likeComment(
        csrfToken: String?,
        commentPlace: CommentPlace,
        foreignId: String?,
        isPositive: Boolean,
        commentLikesCount: Int,
        commentLikesSum: Int,
        likeCommentStatus: Boolean,
        unlikeCommentStatus: Boolean,
        commentPosition: Int, comment: VideoComments.VideoComment,
    ) = websiteIOFlow(
        source = "like_comment",
        request = {
            HanimeNetwork.commentService.likeComment(
                csrfToken, commentPlace.value, foreignId,
                if (isPositive) 1 else 0,
                commentLikesCount, commentLikesSum,
                if (likeCommentStatus) 1 else 0,
                if (unlikeCommentStatus) 1 else 0
            )
        }
    ) {
        Log.d("like_comment_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(
            VideoCommentArgs(
                commentPosition, isPositive, comment
            )
        )
    }

    fun reportComment(
        csrfToken: String?,
        reason: String,
        currentUserId: String?,
        redirectUrl: String,
        reportableType: String?,
        reportableId: String?
    ) = websiteIOFlow(
        source = "report_comment",
        request = {
            HanimeNetwork.commentService.submitReport(
                userId = currentUserId,
                csrfToken = csrfToken,
                redirectUrl = redirectUrl,
                reportableId = reportableId,
                reportableType = reportableType,
                reason = reason
            )
        },
        action = Parser::reportCommentResponse
    )

    fun subscribeArtist(
        csrfToken: String?,
        userId: String,
        artistId: String,

        status: Boolean,
    ) = websiteIOFlow(
        source = "subscribe_artist",
        request = {
            HanimeNetwork.subscriptionService.subscribeArtist(
                csrfToken, userId, artistId,
                if (status) "" else "1"
            )
        }
    ) {
        Log.d("subscribe_artist_body", "length=${it.length}")
        return@websiteIOFlow WebsiteState.Success(status)
    }

    fun getLatestVersion(forceCheck: Boolean = true) = flow {
        emit(WebsiteState.Loading)
        val versionInfo = hUpdater.get().checkForUpdate(forceCheck)
        emit(WebsiteState.Success(versionInfo))
    }.catch { e ->
        when (e) {
            is CancellationException -> throw e
            else -> {
                HAnalytics.logNetworkError("version_check", e)
                e.printStackTrace()
                emit(WebsiteState.Error(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    fun login(email: String, password: String) = flow {
        emit(WebsiteState.Loading)

        val loginPage = HanimeNetwork.hanimeService.getLoginPage()
        val token = loginPage.body()?.string()?.let(Parser::extractTokenFromLoginPage)
        val req = HanimeNetwork.hanimeService.login(token, email, password)
        if (req.isSuccessful) {

            val loginPageAgain = HanimeNetwork.hanimeService.getLoginPage()
            if (loginPageAgain.code() == 404) {

                Log.d("login_headers", "Set-Cookie headers: ${req.headers().values("Set-Cookie").size}")
                emit(WebsiteState.Success(req.headers().values("Set-Cookie")))
            } else {
                emit(WebsiteState.Error(IllegalStateException(getString(R.string.account_or_password_wrong))))
            }
        } else {

            emit(WebsiteState.Error(IllegalStateException(getString(R.string.account_or_password_wrong))))
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        HAnalytics.logNetworkError("login", e)
        emit(WebsiteState.Error(handleException(e)))
    }.flowOn(Dispatchers.IO)

    private fun accountActionResult(body: String): WebsiteState<Unit> =
        if (body.isBlank()) {
            WebsiteState.Success(Unit)
        } else {
            when (val result = Parser.userAccountPage(body)) {
                is WebsiteState.Error -> WebsiteState.Error(result.throwable)
                else -> WebsiteState.Success(Unit)
            }
        }

    private fun <T> websiteIOFlow(
        source: String,
        request: suspend () -> Response<ResponseBody>,
        permittedSuccessCode: IntArray? = null,
        action: (String) -> WebsiteState<T>,
    ) = flow {
        val requestResult = request.invoke()
        val resultBody = requestResult.body()?.string()?.replaceBackupMediaCdnHost()
        val permitted = permittedSuccessCode?.contains(requestResult.code()) == true
        if ((permitted || requestResult.isSuccessful)) {
            emit(action.invoke(resultBody ?: EMPTY_STRING))
        } else {
            requestResult.throwRequestException()
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        HAnalytics.logNetworkError(source, e)
        emit(WebsiteState.Error(handleException(e)))
    }.flowOn(Dispatchers.IO)

    private fun <T> pageIOFlow(
        source: String,
        request: suspend () -> Response<ResponseBody>,
        action: (String) -> PageLoadingState<T>,
    ) = flow {
        val requestResult = request.invoke()
        val resultBody = requestResult.body()?.string()?.replaceBackupMediaCdnHost()
        if (requestResult.isSuccessful && resultBody != null) {
            emit(action.invoke(resultBody))
        } else {
            requestResult.throwRequestException()
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        HAnalytics.logNetworkError(source, e)
        emit(PageLoadingState.Error(handleException(e)))
    }.flowOn(Dispatchers.IO)

    private fun <T> videoIOFlow(
        source: String,
        request: suspend () -> Response<ResponseBody>,
        action: (String) -> VideoLoadingState<T>,
    ) = flow {
        val requestResult = request.invoke()
        val resultBody = requestResult.body()?.string()?.replaceBackupMediaCdnHost()
        if (requestResult.isSuccessful && resultBody != null) {
            emit(action.invoke(resultBody))
        } else {
            requestResult.throwRequestException()
        }
    }.catch { e ->
        if (e is CancellationException) throw e
        HAnalytics.logNetworkError(source, e)
        emit(VideoLoadingState.Error(handleException(e)))
    }.flowOn(Dispatchers.IO)

    internal fun handleException(e: Throwable): Throwable {
        return when (e) {
            is CancellationException -> throw e
            is ParseException -> {
                e.printStackTrace()
                ParseException(getString(R.string.parse_error_msg))
            }

            is SSLHandshakeException -> {
                e.printStackTrace()
                SSLHandshakeException(getString(R.string.ssl_handshake_error))
            }

            else -> {
                e.printStackTrace()
                e
            }
        }
    }

    private fun getString(resId: Int) = applicationContext.getString(resId)

    companion object {
        private fun getString(resId: Int) = applicationContext.getString(resId)

        internal fun Response<ResponseBody>.throwRequestException(): Nothing {
            val body = errorBody()?.string()
            when (val code = code()) {
                403 -> if (!body.isNullOrBlank()) {
                    when {
                        "you have been blocked" in body ->
                            throw IPBlockedException(getString(R.string.cloudflare_ip_block_warning))

                        "Just a moment" in body ->
                            throw CloudFlareBlockedException(getString(R.string.cloudflare_network_mismatch))

                        else ->
                            throw HanimeNotFoundException(getString(R.string.video_might_not_exist))
                    }
                } else throw IllegalStateException("$code ${message()}")

                500 -> throw HanimeNotFoundException(getString(R.string.video_might_not_exist))

                404 -> if (!isAlreadyLogin) {
                    throw IllegalStateException(getString(R.string.not_logged_in_currently))
                } else {
                    throw IllegalStateException("$code ${message()}")
                }

                else -> throw IllegalStateException("$code ${message()}")
            }
        }

        fun get(): NetworkRepo = ServicesEntryPoint.get(applicationContext).networkRepo()

        fun getHomePage() = get().getHomePage()

        fun getHanimeSearchResult(
            page: Int, query: String?, genre: String?,
            sort: String?, broad: Boolean, date: String?,
            duration: String?, tags: Set<String>, brands: Set<String>,
        ) = get().getHanimeSearchResult(page, query, genre, sort, broad, date, duration, tags, brands)

        fun getHanimeVideo(videoCode: String) = get().getHanimeVideo(videoCode)

        fun getHanimePreview(date: String) = get().getHanimePreview(date)

        fun getHanimePreviewFromSearch() = get().getHanimePreviewFromSearch()

        fun getMySubscriptions(page: Int) = get().getMySubscriptions(page)

        fun getMyListItems(userId: String, listType: Any, page: Int) = get().getMyListItems(userId, listType, page)

        fun getMyPlayListItems(page: Int = 1, listCode: String = "0") = get().getMyPlayListItems(page, listCode)

        fun getOnlineWatchHistories(
            userId: String,
            sort: OnlineWatchHistorySort,
            page: Int,
        ) = get().getOnlineWatchHistories(userId, sort, page)

        fun getUserAccountPage(userId: String) = get().getUserAccountPage(userId)

        fun getUploadedVideos(
            userId: String,
            sort: CreatorSort,
            page: Int,
        ) = get().getUploadedVideos(userId, sort, page)

        fun getUploadingVideos(
            userId: String,
            sort: CreatorSort,
            page: Int,
        ) = get().getUploadingVideos(userId, sort, page)

        fun updateUserAccountProfile(
            userId: String,
            csrfToken: String?,
            name: String,
        ) = get().updateUserAccountProfile(userId, csrfToken, name)

        fun updateUserAccountPassword(
            userId: String,
            csrfToken: String?,
            oldPassword: String,
            newPassword: String,
            newPasswordConfirm: String,
        ) = get().updateUserAccountPassword(userId, csrfToken, oldPassword, newPassword, newPasswordConfirm)

        fun updateUserAccountAvatar(
            userId: String,
            csrfToken: String?,
            avatarFile: File,
        ) = get().updateUserAccountAvatar(userId, csrfToken, avatarFile)

        fun deleteOnlineWatchHistory(
            videoCode: String,
            position: Int,
            csrfToken: String?,
        ) = get().deleteOnlineWatchHistory(videoCode, position, csrfToken)

        fun deleteMyListItems(
            itemId: String,
            position: Int,
            token: String?,
        ) = get().deleteMyListItems(itemId, position, token)

        fun getPlaylists(page: Int, userId: String) = get().getPlaylists(page, userId)

        fun addToMyFavVideo(
            videoCode: String,
            likeStatus: Boolean,
            currentUserId: String?,
            token: String?,
        ) = get().addToMyFavVideo(videoCode, likeStatus, currentUserId, token)

        fun rateVideo(
            videoCode: String,
            isPositive: Boolean,
            likeStatus: Boolean,
            unlikeStatus: Boolean,
            likesCount: Int,
            unlikesCount: Int,
            currentUserId: String?,
            token: String?,
        ) = get().rateVideo(videoCode, isPositive, likeStatus, unlikeStatus, likesCount, unlikesCount, currentUserId, token)

        fun createPlaylist(
            videoCode: String,
            title: String,
            description: String,
            csrfToken: String?,
        ) = get().createPlaylist(videoCode, title, description, csrfToken)

        fun addToMyList(
            listCode: String,
            videoCode: String,
            isChecked: Boolean,
            csrfToken: String?,
        ) = get().addToMyList(listCode, videoCode, isChecked, csrfToken)

        fun modifyPlaylist(
            listCode: String,
            title: String,
            description: String,
            delete: Boolean,
            csrfToken: String?,
        ) = get().modifyPlaylist(listCode, title, description, delete, csrfToken)

        fun getComments(type: String, code: String, offset: Int? = null) = get().getComments(type, code, offset)

        fun getCommentReply(commentId: String) = get().getCommentReply(commentId)

        fun getNotifications(filter: HanimeNotificationFilter, page: Int) =
            get().getNotifications(filter, page)

        fun getNotificationDropdown() = get().getNotificationDropdown()

        suspend fun markNotificationRead(notificationId: String, type: String, csrfToken: String?) =
            get().markNotificationRead(notificationId, type, csrfToken)

        fun getUserCommentHistory(userId: String, filter: UserCommentHistoryFilter, page: Int) =
            get().getUserCommentHistory(userId, filter, page)

        fun postComment(
            csrfToken: String?,
            currentUserId: String,
            targetUserId: String,
            type: String,
            text: String,
        ) = get().postComment(csrfToken, currentUserId, targetUserId, type, text)

        fun postCommentReply(
            csrfToken: String?,
            replyCommentId: String,
            text: String,
        ) = get().postCommentReply(csrfToken, replyCommentId, text)

        fun likeComment(
            csrfToken: String?,
            commentPlace: CommentPlace,
            foreignId: String?,
            isPositive: Boolean,
            commentLikesCount: Int,
            commentLikesSum: Int,
            likeCommentStatus: Boolean,
            unlikeCommentStatus: Boolean,
            commentPosition: Int, comment: VideoComments.VideoComment,
        ) = get().likeComment(csrfToken, commentPlace, foreignId, isPositive, commentLikesCount, commentLikesSum, likeCommentStatus, unlikeCommentStatus, commentPosition, comment)

        fun reportComment(
            csrfToken: String?,
            reason: String,
            currentUserId: String?,
            redirectUrl: String,
            reportableType: String?,
            reportableId: String?
        ) = get().reportComment(csrfToken, reason, currentUserId, redirectUrl, reportableType, reportableId)

        fun subscribeArtist(
            csrfToken: String?,
            userId: String,
            artistId: String,
            status: Boolean,
        ) = get().subscribeArtist(csrfToken, userId, artistId, status)

        fun getLatestVersion(forceCheck: Boolean = true) = get().getLatestVersion(forceCheck)

        fun login(email: String, password: String) = get().login(email, password)

        internal fun handleException(e: Throwable): Throwable = get().handleException(e)
    }
}
