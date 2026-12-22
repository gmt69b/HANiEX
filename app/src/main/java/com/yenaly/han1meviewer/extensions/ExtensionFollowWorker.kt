package com.yenaly.han1meviewer.extensions

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import java.io.File
import java.util.concurrent.TimeUnit

/** Checks the first page of each followed target about twice a day. */
class ExtensionFollowWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        ExtensionStore.installed(applicationContext).forEach { source ->
            val dir = ExtensionStore.dataDir(applicationContext, source.key)
            val targets = readList(File(dir, "subscriptions.json")).mapNotNull { it.obj() }
            if (targets.isEmpty()) return@forEach
            var engine: ParkEngine? = null
            try {
                val runtime = ParkEngine.create(applicationContext, source.key).also { engine = it }
                val seenFile = File(dir, "seen.json")
                val seen = ExtensionStore.readObject(seenFile).toMutableMap()
                var fresh = 0
                targets.forEach { target ->
                    val id = target.str("id")
                    val ids = runtime.invoke("subscription.posts", str(id), jsonOf()).obj()
                        .objects("items").map { it.str("id") }
                    val old = seen[id].arr().map { it.text() }
                    // The first check only records a baseline.
                    if (id in seen) fresh += ids.count { it !in old }
                    seen[id] = JsonArray((ids + old).distinct().take(200).map(::str))
                }
                ExtensionStore.write(seenFile, kotlinx.serialization.json.JsonObject(seen).toString())
                if (fresh > 0) notify(source, fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("ExtensionFollow", "${source.key}: check failed")
            } finally {
                withContext(Dispatchers.Main) { engine?.close() }
            }
        }
        return Result.success()
    }

    private fun readList(file: File) =
        ExtensionStore.read(file)?.let { runCatching { ParkJson.parseToJsonElement(it) }.getOrNull() }.arr()

    private fun notify(source: ExtensionSource, count: Int) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL, context.getString(R.string.ext_follows), NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        val open = PendingIntent.getActivity(
            context, source.key.hashCode(), ExtensionBrowserActivity.intent(context, source.key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationManagerCompat.from(context).notify(
            source.key.hashCode(),
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_baseline_download_24)
                .setContentTitle(source.name)
                .setContentText(context.getString(R.string.ext_new_posts, count))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL = "extension_follows"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ExtensionFollowWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
