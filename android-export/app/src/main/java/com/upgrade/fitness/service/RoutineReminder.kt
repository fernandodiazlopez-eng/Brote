package com.upgrade.fitness.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import androidx.core.app.NotificationCompat
import com.upgrade.fitness.MainActivity
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit

class RoutineReminder : JobService() {
    companion object {
        private const val INACTIVITY_ID = 4100
        private const val NEXT_INACTIVITY_ID = 4102
        private const val PLANNED_NOTIFICATION_ID = 4101
        private const val CHANNEL_ID = "routine_reminders"
        private const val PLANNED_CHANNEL_ID = "planned_routine_reminders"
        private const val LAST_WORKOUT = "last_workout"
        private const val ACTIVE_WORKOUT = "active_workout"
        private const val LAST_INACTIVITY_ALERT = "last_inactivity_alert"
        private const val DUE_MS = "due_ms"
        private const val LANGUAGE = "language"
        private const val PLANNED_DATES = "planned_dates"
        private const val PLANNED_DATE = "planned_date"
        private const val LAST_PLANNED_ALERT = "last_planned_alert"
        private val reminderDelayMs = TimeUnit.DAYS.toMillis(4) + 1

        private fun preferences(context: Context) =
            context.getSharedPreferences(CHANNEL_ID, Context.MODE_PRIVATE)

        fun sync(context: Context, lastWorkoutMs: Long, plannedDates: String, language: String) {
            val english = language == "en"
            val prefs = preferences(context)
            if (prefs.getString(PLANNED_DATES, "") != plannedDates ||
                prefs.getBoolean(LANGUAGE, false) != english
            ) {
                prefs.edit().putString(PLANNED_DATES, plannedDates)
                    .putBoolean(LANGUAGE, english).apply()
            }
            val today = LocalDate.now()
            val dates = upcomingDates(context, today)
            val nextId = dates.firstOrNull()?.let { plannedJobId(it) }
            val scheduler = context.getSystemService(JobScheduler::class.java)
            for (job in scheduler.allPendingJobs) {
                if (job.extras.containsKey(PLANNED_DATE) && job.id != nextId) scheduler.cancel(job.id)
            }
            val notifications = context.getSystemService(NotificationManager::class.java)
            if (today.toString() !in plannedDates.split(',')) {
                notifications.cancel(PLANNED_NOTIFICATION_ID)
            }
            dates.firstOrNull()?.let { schedulePlanned(context, it, english) }
            syncInactivity(context, lastWorkoutMs, english)
        }

        private fun syncInactivity(context: Context, lastWorkoutMs: Long, english: Boolean) {
            val now = System.currentTimeMillis()
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val notifications = context.getSystemService(NotificationManager::class.java)
            val prefs = preferences(context)
            val activeWorkout = if (lastWorkoutMs in 1..now) lastWorkoutMs else 0
            if (prefs.getLong(ACTIVE_WORKOUT, 0) != activeWorkout || activeWorkout == 0L) {
                scheduler.cancel(INACTIVITY_ID)
                scheduler.cancel(NEXT_INACTIVITY_ID)
                notifications.cancel(INACTIVITY_ID)
                prefs.edit().putLong(ACTIVE_WORKOUT, activeWorkout)
                    .remove(LAST_INACTIVITY_ALERT).apply()
            }
            if (activeWorkout == 0L) return

            notifications.createNotificationChannel(NotificationChannel(
                CHANNEL_ID,
                if (english) "Routine reminders" else "Recordatorios de rutinas",
                NotificationManager.IMPORTANCE_DEFAULT
            ))
            val dueMs = nextInactivityAlert(activeWorkout, prefs.getLong(LAST_INACTIVITY_ALERT, 0))
            val current = scheduler.getPendingJob(INACTIVITY_ID)
                ?: scheduler.getPendingJob(NEXT_INACTIVITY_ID)
            if (current != null && current.extras.getLong(LAST_WORKOUT) == activeWorkout &&
                current.extras.getLong(DUE_MS) == dueMs
            ) return

            scheduleInactivity(context, current?.id ?: INACTIVITY_ID, activeWorkout, dueMs)
        }

        private fun nextInactivityAlert(workoutMs: Long, lastAlertMs: Long): Long {
            if (lastAlertMs == 0L) return workoutMs + reminderDelayMs
            val days = TimeUnit.MILLISECONDS.toDays(lastAlertMs - workoutMs)
            val hours = when {
                days >= 14 -> 8L
                days >= 7 -> 12L
                else -> 24L
            }
            return lastAlertMs + TimeUnit.HOURS.toMillis(hours)
        }

        private fun scheduleInactivity(context: Context, id: Int, workoutMs: Long, dueMs: Long) {
            val extras = PersistableBundle().apply {
                putLong(LAST_WORKOUT, workoutMs)
                putLong(DUE_MS, dueMs)
            }
            schedule(context, id, dueMs, extras)
        }

        private fun upcomingDates(context: Context, from: LocalDate): List<LocalDate> {
            val prefs = preferences(context)
            val delivered = prefs.getString(LAST_PLANNED_ALERT, "")
            return prefs.getString(PLANNED_DATES, "").orEmpty().split(',')
                .mapNotNull { value ->
                    try {
                        LocalDate.parse(value)
                    } catch (_: DateTimeParseException) {
                        null
                    }
                }
                .filter { it >= from && it.toString() != delivered }
        }

        private fun plannedJobId(date: LocalDate) = 100_000 + date.toEpochDay().toInt()

        private fun schedulePlanned(context: Context, date: LocalDate, english: Boolean) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val id = plannedJobId(date)
            val job = scheduler.getPendingJob(id)
            val dueMs = date.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (job?.extras?.getLong("due_ms") == dueMs) return

            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.createNotificationChannel(NotificationChannel(
                PLANNED_CHANNEL_ID,
                if (english) "Planned routines" else "Rutinas planificadas",
                NotificationManager.IMPORTANCE_DEFAULT
            ))
            val extras = PersistableBundle().apply {
                putString(PLANNED_DATE, date.toString())
                putLong("due_ms", dueMs)
            }
            schedule(context, id, dueMs, extras)
        }

        private fun schedule(context: Context, id: Int, dueMs: Long, extras: PersistableBundle) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val delayMs = (dueMs - System.currentTimeMillis()).coerceAtLeast(0)
            scheduler.schedule(JobInfo.Builder(id, ComponentName(context, RoutineReminder::class.java))
                .setExtras(extras)
                .setMinimumLatency(delayMs)
                .setOverrideDeadline(delayMs + TimeUnit.MINUTES.toMillis(15))
                .setPersisted(true)
                .build())
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        if (params.extras.containsKey(PLANNED_DATE)) {
            showPlannedReminder(params)
            return false
        }

        val lastWorkoutMs = params.extras.getLong(LAST_WORKOUT)
        val prefs = preferences(this)
        if (lastWorkoutMs <= 0 || lastWorkoutMs != prefs.getLong(ACTIVE_WORKOUT, 0)) return false
        val now = System.currentTimeMillis()
        val expectedDue = nextInactivityAlert(lastWorkoutMs, prefs.getLong(LAST_INACTIVITY_ALERT, 0))
        if (expectedDue != params.extras.getLong(DUE_MS)) return false
        val nextId = if (params.jobId == INACTIVITY_ID) NEXT_INACTIVITY_ID else INACTIVITY_ID
        if (now < expectedDue) {
            scheduleInactivity(this, nextId, lastWorkoutMs, expectedDue)
            return false
        }

        val english = prefs.getBoolean(LANGUAGE, false)
        val days = TimeUnit.MILLISECONDS.toDays(now - lastWorkoutMs)
        notify(INACTIVITY_ID, CHANNEL_ID,
            if (english) "Time for a workout?" else "¿Te apetece retomar una rutina?",
            if (english) "It's been over $days days since your last workout."
            else "Han pasado más de $days días desde tu última rutina."
        )
        prefs.edit().putLong(LAST_INACTIVITY_ALERT, now).apply()
        scheduleInactivity(this, nextId, lastWorkoutMs, nextInactivityAlert(lastWorkoutMs, now))
        return false
    }

    private fun showPlannedReminder(params: JobParameters) {
        val today = LocalDate.now()
        val prefs = preferences(this)
        val english = prefs.getBoolean(LANGUAGE, false)
        val dates = upcomingDates(this, today)
        val plannedDate = params.extras.getString(PLANNED_DATE)
        if (plannedDate == today.toString() && today in dates &&
            notify(PLANNED_NOTIFICATION_ID, PLANNED_CHANNEL_ID,
                if (english) "Workout planned for today" else "Rutina planificada para hoy",
                if (english) "Open Upgrade to see your pending workouts."
                else "Abre Upgrade para ver las rutinas que tienes pendientes."
            )
        ) prefs.edit().putString(LAST_PLANNED_ALERT, plannedDate).apply()
        dates.firstOrNull { it.toString() != plannedDate }?.let { schedulePlanned(this, it, english) }
    }

    private fun notify(id: Int, channelId: String, title: String, message: String): Boolean {
        val notifications = getSystemService(NotificationManager::class.java)
        val channel = notifications.getNotificationChannel(channelId)
        if (!notifications.areNotificationsEnabled() ||
            channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE
        ) return false

        val open = PendingIntent.getActivity(this, id, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        notifications.notify(id, notification)
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false
}
