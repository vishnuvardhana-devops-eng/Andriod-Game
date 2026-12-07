package com.vishnu.ludo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vishnu.ludo.ui.EconomyStore
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Friendly reminders, checked every few hours: the free spin, a full chest, missions to collect, the daily
 * reward streak. At most [MAX_PER_DAY] a day, never at night, never while the app was used in the last hour,
 * and never when the player turned reminders off.
 */
object Reminders {
    private const val CHANNEL = "rewards"
    private const val WORK = "reminders"
    const val MAX_PER_DAY = 2

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(3, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Called whenever the app is used, so nothing pops up right after playing. */
    fun markUsed(context: Context) {
        prefs(context).edit().putLong("lastUsed", System.currentTimeMillis()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    /** Picks today's best reminder, if one is due. Pure decision, so it is unit-tested. */
    fun pick(
        hour: Int,
        sentToday: Int,
        minutesSinceUse: Long,
        alreadySent: Set<String>,
        spinReady: Boolean,
        chestReady: Boolean,
        missionsToCollect: Int,
        dailyReady: Boolean,
    ): Pair<String, String>? {
        if (hour < 9 || hour >= 22 || sentToday >= MAX_PER_DAY || minutesSinceUse < 60) return null
        val options = listOfNotNull(
            ("daily" to "🎁 Your daily reward is waiting|Keep your streak going — claim today's coins!").takeIf { dailyReady && hour >= 18 },
            ("missions" to "🎯 Mission rewards to collect|You finished $missionsToCollect missions. Collect your coins!").takeIf { missionsToCollect > 0 },
            ("spin" to "🎡 Your free spin is ready|Spin the Lucky Wheel for up to 1,000 coins!").takeIf { spinReady },
            ("chest" to "🧰 Your free chest is full|Open it for free coins").takeIf { chestReady },
        )
        val pick = options.firstOrNull { it.first !in alreadySent } ?: return null
        return pick
    }

    internal fun run(context: Context) {
        val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("notifications", true)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val p = prefs(context)
        val today = LocalDate.now().toEpochDay()
        val sentToday = if (p.getLong("day", -1) == today) p.getInt("count", 0) else 0
        val sentKinds = if (p.getLong("day", -1) == today) p.getStringSet("kinds", emptySet())!! else emptySet()
        val economy = EconomyStore(context)
        val choice = pick(
            hour = LocalTime.now().hour,
            sentToday = sentToday,
            minutesSinceUse = (System.currentTimeMillis() - p.getLong("lastUsed", 0)) / 60_000,
            alreadySent = sentKinds,
            spinReady = economy.spinState().freeAvailable,
            chestReady = economy.freeChestReady(),
            missionsToCollect = economy.missionsToCollect(),
            dailyReady = economy.daily().available,
        ) ?: return
        val (title, body) = choice.second.split('|', limit = 2)
        show(context, choice.first.hashCode(), title, body)
        p.edit().putLong("day", today).putInt("count", sentToday + 1).putStringSet("kinds", sentKinds + choice.first).apply()
        Track.event("reminder_shown", "kind" to choice.first)
    }

    private fun show(context: Context, id: Int, title: String, body: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Rewards & reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFFC83D.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { Reminders.run(applicationContext) }
        return Result.success()
    }
}
