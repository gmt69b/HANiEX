package com.yenaly.han1meviewer.base

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.startup.Initializer
import com.yenaly.han1meviewer.util.ActivityManager
import com.yenaly.han1meviewer.util.ScreenSecurity
import com.yenaly.han1meviewer.util.applicationContext as globalApplicationContext
import java.lang.ref.WeakReference

open class BaseApplication : Application(), Application.ActivityLifecycleCallbacks {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        globalApplicationContext = this
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        val _ = runCatching { ScreenSecurity.apply(activity) }
    }

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) {
        ActivityManager.currentActivity = WeakReference(activity)
        val _ = runCatching { ScreenSecurity.apply(activity) }
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

open class BaseInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        globalApplicationContext = context
    }

    override fun dependencies(): MutableList<Class<out Initializer<*>>> = mutableListOf()
}
