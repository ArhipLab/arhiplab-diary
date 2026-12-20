package com.nothing.diary.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.nothing.diary.MainActivity
import com.nothing.diary.R
import com.nothing.diary.data.local.DiaryDatabase
import com.nothing.diary.data.local.HomeworkEntity
import com.nothing.diary.data.local.LessonEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class NothingDiaryWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_AUTO_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refreshAllNow(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refreshAllNow(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_AUTO_REFRESH = "com.nothing.diary.action.WIDGET_AUTO_REFRESH"

        fun refreshAll(context: Context) {
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                refreshAllNow(appCtx)
            }
        }

        suspend fun refreshAllNow(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(
                ComponentName(appCtx, NothingDiaryWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val (views, nextTriggerAtMillis) = buildRemoteViews(appCtx)
            ids.forEach { id ->
                manager.updateAppWidget(id, views)
            }
            scheduleNextRefresh(appCtx, nextTriggerAtMillis)
        }

        private fun scheduleNextRefresh(context: Context, triggerAtMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, NothingDiaryWidgetProvider::class.java).apply {
                action = ACTION_AUTO_REFRESH
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                100,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.set(AlarmManager.RTC, triggerAtMillis, pendingIntent)
        }

        private suspend fun buildRemoteViews(context: Context): Pair<RemoteViews, Long> {
            val views = RemoteViews(context.packageName, R.layout.widget_diary)
            val dao = DiaryDatabase.getInstance(context).diaryDao()
            val lessons = dao.getAllLessonsSnapshot()
            val homework = dao.getHomeworkSnapshot()

            val today = LocalDate.now()
            val todayIso = today.toString()
            val tomorrowIso = today.plusDays(1).toString()
            val now = LocalTime.now()
            val dateBadge = today.format(DateTimeFormatter.ofPattern("d MMM", Locale("ru")))
                .uppercase()
                .replace(".", "")

            val actualPendingHw = homework.filter {
                !it.isDone && (it.dueDateIso == todayIso || it.dueDateIso == tomorrowIso)
            }
            val pendingHw = actualPendingHw.size
            views.setTextViewText(R.id.widget_brand, "ARHIPLAB // $dateBadge")
            if (pendingHw > 0) {
                views.setViewVisibility(R.id.widget_hw_badge, View.VISIBLE)
                views.setTextViewText(R.id.widget_hw_badge, "ДЗ: $pendingHw")
            } else {
                views.setViewVisibility(R.id.widget_hw_badge, View.GONE)
            }

            val todayLessons = lessons
                .filter { it.dateIso == todayIso && !it.teacher.startsWith("ОТМЕНЁН") }
                .sortedBy { it.orderIndex }

            val activeTuple = todayLessons.mapNotNull { l ->
                val s = runCatching { LocalTime.parse(l.startTime) }.getOrNull() ?: return@mapNotNull null
                val e = runCatching { LocalTime.parse(l.endTime) }.getOrNull() ?: return@mapNotNull null
                Triple(l, s, e)
            }

            val current = activeTuple.firstOrNull { (_, s, e) -> !now.isBefore(s) && now.isBefore(e) }
            val upcomingToday = activeTuple.filter { (_, s, _) -> now.isBefore(s) }

            when {
                current != null -> {
                    val (l, _, e) = current
                    val mins = ChronoUnit.MINUTES.between(now, e) + 1
                    views.setTextViewText(R.id.widget_primary_status, "СЕЙЧАС · ЧЕРЕЗ $mins МИН")
                    views.setTextViewText(R.id.widget_primary_time, "${l.startTime}–${l.endTime}")
                    views.setTextViewText(R.id.widget_primary_subject, l.subject)
                    views.setTextViewText(R.id.widget_primary_meta, "Каб. ${l.room} · ${l.teacher}")

                    bindNextRows(views, upcomingToday.map { it.first }, actualPendingHw)
                }

                upcomingToday.isNotEmpty() -> {
                    val (first, s, _) = upcomingToday.first()
                    val mins = ChronoUnit.MINUTES.between(now, s).coerceAtLeast(1)
                    val isBreak = activeTuple.any { (_, _, e) -> !now.isBefore(e) }
                    val status = if (isBreak) "ПЕРЕМЕНА · ЧЕРЕЗ $mins МИН" else "СКОРО · ЧЕРЕЗ $mins МИН"
                    views.setTextViewText(R.id.widget_primary_status, status)
                    views.setTextViewText(R.id.widget_primary_time, "${first.startTime}–${first.endTime}")
                    views.setTextViewText(R.id.widget_primary_subject, first.subject)
                    views.setTextViewText(R.id.widget_primary_meta, "Каб. ${first.room} · ${first.teacher}")

                    bindNextRows(views, upcomingToday.drop(1).map { it.first }, actualPendingHw)
                }

                else -> {
                    val futureDay = lessons
                        .filter { it.dateIso > todayIso && !it.teacher.startsWith("ОТМЕНЁН") }
                        .minByOrNull { it.dateIso }
                        ?.dateIso

                    if (futureDay != null) {
                        val futureList = lessons
                            .filter { it.dateIso == futureDay && !it.teacher.startsWith("ОТМЕНЁН") }
                            .sortedBy { it.orderIndex }
                        val first = futureList.first()
                        val nextDate = runCatching { LocalDate.parse(futureDay) }.getOrNull()
                        val dayLabel = nextDate?.let { d ->
                            when (d.dayOfWeek.value) {
                                1 -> "ПН"
                                2 -> "ВТ"
                                3 -> "СР"
                                4 -> "ЧТ"
                                5 -> "ПТ"
                                6 -> "СБ"
                                else -> "ВС"
                            } + " ${d.dayOfMonth}"
                        } ?: futureDay
                        val statusPrefix = if (nextDate == today.plusDays(1)) "ЗАВТРА" else "СЛЕД. УРОКИ"

                        views.setTextViewText(R.id.widget_primary_status, "$statusPrefix // $dayLabel")
                        views.setTextViewText(R.id.widget_primary_time, "${first.startTime}–${first.endTime}")
                        views.setTextViewText(R.id.widget_primary_subject, first.subject)
                        views.setTextViewText(R.id.widget_primary_meta, "Каб. ${first.room} · ${first.teacher}")

                        bindNextRows(views, futureList.drop(1), actualPendingHw)
                    } else {
                        views.setTextViewText(
                            R.id.widget_primary_status,
                            if (todayLessons.isNotEmpty()) "ДЕНЬ ЗАКРЫТ" else "ВЫХОДНОЙ"
                        )
                        views.setTextViewText(R.id.widget_primary_time, dateBadge)
                        views.setTextViewText(
                            R.id.widget_primary_subject,
                            if (todayLessons.isNotEmpty()) "УРОКИ ОКОНЧЕНЫ" else "УРОКОВ НЕТ"
                        )
                        views.setTextViewText(R.id.widget_primary_meta, "Открой ArhipLab // Diary для синка")
                        bindNextRows(views, emptyList(), actualPendingHw)
                    }
                }
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val nowMillis = System.currentTimeMillis()
            val nextBoundaryTime = when {
                current != null -> current.third
                upcomingToday.isNotEmpty() -> upcomingToday.first().second
                else -> null
            }
            val boundaryMillis = nextBoundaryTime?.let { t ->
                LocalDateTime.of(today, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() + 2_000L
            }
            val defaultNextMillis = nowMillis + 15 * 60_000L
            val nextTriggerAtMillis = if (boundaryMillis != null && boundaryMillis > nowMillis + 5_000L) {
                minOf(boundaryMillis, defaultNextMillis)
            } else {
                defaultNextMillis
            }

            return views to nextTriggerAtMillis
        }

        private fun bindNextRows(
            views: RemoteViews,
            nextLessons: List<LessonEntity>,
            upcomingHw: List<HomeworkEntity>
        ) {
            if (nextLessons.isEmpty()) {
                val hw1 = upcomingHw.getOrNull(0)
                val hw2 = upcomingHw.getOrNull(1)
                if (hw1 != null) {
                    views.setViewVisibility(R.id.widget_next_1, View.VISIBLE)
                    views.setTextViewText(R.id.widget_next_1, "ДЗ · ${hw1.subject}: ${hw1.task}")
                } else {
                    views.setViewVisibility(R.id.widget_next_1, View.VISIBLE)
                    views.setTextViewText(R.id.widget_next_1, "✓ НА БЛИЖАЙШИЕ ДНИ ДЗ СДЕЛАНО")
                }

                if (hw2 != null) {
                    views.setViewVisibility(R.id.widget_next_2, View.VISIBLE)
                    views.setTextViewText(R.id.widget_next_2, "ДЗ · ${hw2.subject}: ${hw2.task}")
                } else {
                    views.setViewVisibility(R.id.widget_next_2, View.GONE)
                }
                return
            }

            val first = nextLessons.getOrNull(0)
            val second = nextLessons.getOrNull(1)

            if (first != null) {
                views.setViewVisibility(R.id.widget_next_1, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_next_1,
                    "%02d  %s · %s · %s".format(first.orderIndex, first.subject, first.startTime, first.room)
                )
            } else {
                views.setViewVisibility(R.id.widget_next_1, View.GONE)
            }

            if (second != null) {
                views.setViewVisibility(R.id.widget_next_2, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_next_2,
                    "%02d  %s · %s · %s".format(second.orderIndex, second.subject, second.startTime, second.room)
                )
            } else {
                views.setViewVisibility(R.id.widget_next_2, View.GONE)
            }
        }
    }
}
