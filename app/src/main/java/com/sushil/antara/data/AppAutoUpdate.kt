package com.sushil.antara.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.Player
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sushil.antara.BuildConfig
import com.sushil.antara.R
import com.sushil.antara.data.settings.AppSettings
import com.sushil.antara.playback.StableSessionPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Keeps the phone app up to date by itself: looks for a release every few hours,
 * downloads it over Wi-Fi and installs it while the app is not in use.
 *
 * From Android 12 an app may replace itself without a prompt once the listener
 * allows it to install apps. Anywhere that doesn't hold, the system asks for a
 * confirmation instead, and that request becomes a notification to tap.
 *
 * The TV app shares these sources but keeps its own prompt, and a dev build has
 * no release of its own, so neither schedules anything.
 */
object AppAutoUpdate {
    private const val TAG = "AppAutoUpdate"
    private const val WORK_NAME = "app-auto-update"
    private const val CHECK_HOURS = 6L
    private const val CHANNEL_ID = "app_updates"
    private const val NOTIFICATION_ID = 0x0A07
    private const val PREFS_NAME = "antara_auto_update"
    private const val KEY_SKIPPED = "skipped_version"
    private const val EXTRA_VERSION = "version"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val supported: Boolean
        get() = BuildConfig.UPDATE_APK_PREFIX == "Antara-" &&
            BuildConfig.APPLICATION_ID == "com.sushil.antara"

    /** Called once from the application, after the settings are loaded. */
    fun install(context: Context) {
        if (!supported) return
        val app = context.applicationContext
        scope.launch {
            AppSettings.autoUpdateEnabled.collect { enabled ->
                val work = WorkManager.getInstance(app)
                if (enabled) {
                    val request = PeriodicWorkRequestBuilder<UpdateWorker>(CHECK_HOURS, TimeUnit.HOURS)
                        .setConstraints(
                            Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.UNMETERED)
                                .setRequiresBatteryNotLow(true)
                                .build(),
                        )
                        .build()
                    work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
                } else {
                    work.cancelUniqueWork(WORK_NAME)
                }
            }
        }
    }

    class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            if (!supported || !AppSettings.autoUpdateEnabled.value) return Result.success()
            AppUpdateChecker.check()
            val update = AppUpdateChecker.available.value ?: return Result.success()
            // Nothing is installed unattended without a published digest to hold it to.
            if (update.apkUrl == null || update.apkSha256 == null) return Result.success()
            if (prefs(applicationContext).getString(KEY_SKIPPED, null) == update.version) return Result.success()
            val apk = AppUpdateChecker.downloadInBackground(applicationContext) ?: return Result.success()
            // Installing closes the app. In use, it waits for the next check.
            if (inUse()) return Result.success()
            runCatching { commit(applicationContext, apk, update.version) }
                .onFailure { DebugLog.w(TAG, "Couldn't start the update", it) }
            return Result.success()
        }
    }

    /** On screen, or playing (or about to) with the screen off. */
    private suspend fun inUse(): Boolean = withContext(Dispatchers.Main) {
        val visible = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val player = StableSessionPlayer.running
        visible || (
            player != null && player.playWhenReady &&
                (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
            )
    }

    private suspend fun commit(context: Context, apk: File, version: String) = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        // One left waiting for a confirmation that never came holds a whole copy of an APK.
        installer.mySessions.forEach { old -> runCatching { installer.abandonSession(old.sessionId) } }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            // The system then refuses anything that isn't this app, and its signature check still applies.
            setAppPackageName(context.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("antara.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                // Mutable: the installer fills in the outcome.
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val result = Intent(context, ResultReceiver::class.java).putExtra(EXTRA_VERSION, version)
                session.commit(PendingIntent.getBroadcast(context, id, result, flags).intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    /** How the install went. On success the app has already been replaced, so that is rarely heard. */
    class ResultReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val version = intent.getStringExtra(EXTRA_VERSION) ?: return
            when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_SUCCESS -> notifications(context)?.cancel(NOTIFICATION_ID)
                PackageInstaller.STATUS_PENDING_USER_ACTION ->
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                        ?.let { askToInstall(context, version, it) }
                // Worth another go once there is room.
                PackageInstaller.STATUS_FAILURE_STORAGE -> Unit
                // Declined or refused: don't ask again for this version. The
                // app's own update button still offers it.
                else -> {
                    DebugLog.w(TAG, "Update to $version not installed: status $status")
                    prefs(context).edit().putString(KEY_SKIPPED, version).apply()
                    notifications(context)?.cancel(NOTIFICATION_ID)
                }
            }
        }
    }

    private fun askToInstall(context: Context, version: String, confirm: Intent) {
        val manager = notifications(context) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.software_update),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val tap = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle(context.getString(R.string.software_update))
            .setContentText(context.getString(R.string.update_ready_body, version))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        // Without the notification permission there is nobody to tell; the app's own prompt remains.
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    private fun notifications(context: Context) = context.getSystemService(NotificationManager::class.java)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
