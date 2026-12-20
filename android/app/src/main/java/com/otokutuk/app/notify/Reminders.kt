package com.otokutuk.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.otokutuk.app.MainActivity
import com.otokutuk.app.R
import com.otokutuk.app.data.Store
import com.otokutuk.app.data.Vehicle
import com.otokutuk.app.domain.*
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Daily check for upcoming service, insurance and inspection deadlines. */
object Reminders {
    private const val WORK = "reminders"
    private const val CHANNEL = "reminders"

    fun schedule(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            manager.cancelUniqueWork(WORK)
            return
        }
        manager.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build(),
        )
    }

    fun messages(v: Vehicle, today: LocalDate): List<Pair<String, String>> = buildList {
        val km = kmToService(v)
        if (v.nextServiceKm > 0 && km <= SERVICE_ALERT_KM) {
            add("service" to if (km > 0) "Periyodik bakıma ${formatNumber(km)} km kaldı." else "Periyodik bakım kilometresi geçildi.")
        }
        listOf(Triple("insurance", "Trafik sigortası", v.insuranceDate), Triple("kasko", "Kasko", v.kaskoDate), Triple("inspection", "Araç muayenesi", v.inspectionDate))
            .forEach { (key, name, date) ->
                val days = daysUntil(date, today) ?: return@forEach
                if (days <= DATE_ALERT_DAYS) {
                    add(key to if (days > 0) "$name bitimine $days gün kaldı." else "$name süresi doldu.")
                }
            }
    }

    fun notifyDue(context: Context) {
        val state = Store(context).load()
        if (!state.prefs.notifications) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Araç hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT))
        val sent = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val today = LocalDate.now()
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

        state.vehicles.forEach { v ->
            messages(v, today).forEach { (key, text) ->
                val id = "${v.id}:$key"
                // Repeat at most weekly so a standing warning does not nag every day.
                if (today.toEpochDay() - sent.getLong(id, 0) < 7) return@forEach
                manager.notify(
                    id.hashCode(),
                    NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_car_front)
                        .setContentTitle(v.plate)
                        .setContentText(text)
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build(),
                )
                sent.edit().putLong(id, today.toEpochDay()).apply()
            }
        }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        Reminders.notifyDue(applicationContext)
        return Result.success()
    }
}
