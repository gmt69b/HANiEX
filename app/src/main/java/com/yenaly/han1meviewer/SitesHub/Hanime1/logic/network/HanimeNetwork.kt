package com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network

import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HanimeNotificationService
import com.yenaly.han1meviewer.GETCHU_BASE_URL
import com.yenaly.han1meviewer.HANIME_BASE_URL
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HGitHubService
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.GetchuService
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HanimeBaseService
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HanimeCommentService
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HanimeMyListService
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.service.HanimeSubscriptionService
import android.util.Log
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.di.NetworkEntryPoint
import com.yenaly.han1meviewer.logic.network.ServiceCreator
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HanimeNetwork @Inject constructor(
    private val serviceCreator: ServiceCreator,
) {
    var hanimeService = _hanimeService
        private set
    var githubService = _githubService
        private set
    var getchuService = _getchuService
        private set
    var commentService = _commentService
        private set
    var myListService = _myListService
        private set
    var subscriptionService = _subscriptionService
        private set

    var notificationService = _notificationService
        private set

    private val _notificationService
        get() = serviceCreator.create<HanimeNotificationService>(Preferences.baseUrl)

    private val _hanimeService
        get() = serviceCreator.create<HanimeBaseService>(Preferences.baseUrl)

    private val _githubService
        get() = serviceCreator.createGitHubApi<HGitHubService>()

    private val _getchuService
        get() = serviceCreator.createGetchu<GetchuService>(GETCHU_BASE_URL)

    private val _commentService
        get() = serviceCreator.create<HanimeCommentService>(Preferences.baseUrl)

    private val _myListService
        get() = serviceCreator.create<HanimeMyListService>(Preferences.baseUrl)

    private val _subscriptionService
        get() = serviceCreator.create<HanimeSubscriptionService>(Preferences.baseUrl)

    fun rebuildNetwork() {
        Log.d("HanimeNetwork", "Rebuilding network with baseUrl: ${Preferences.baseUrl}")
        serviceCreator.rebuildOkHttpClient()

        hanimeService = _hanimeService
        getchuService = _getchuService
        commentService = _commentService
        myListService = _myListService
        subscriptionService = _subscriptionService
        notificationService = _notificationService
        Log.d("HanimeNetwork", "Network rebuilt successfully")

        HAnalytics.updateNetworkContextKeys()
    }

    companion object {
        fun get(): HanimeNetwork = NetworkEntryPoint.get(applicationContext).hanimeNetwork()

        val hanimeService get() = get().hanimeService

        val githubService get() = get().githubService

        val getchuService get() = get().getchuService

        val commentService get() = get().commentService

        val myListService get() = get().myListService

        val subscriptionService get() = get().subscriptionService

        val notificationService get() = get().notificationService

        fun rebuildNetwork() = get().rebuildNetwork()
    }
}
