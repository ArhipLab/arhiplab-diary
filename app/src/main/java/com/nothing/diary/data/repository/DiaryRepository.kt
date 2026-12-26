package com.nothing.diary.data.repository

import com.nothing.diary.data.local.AppLogger
import com.nothing.diary.data.local.DiaryDao
import com.nothing.diary.data.local.GradeEntity
import com.nothing.diary.data.local.HomeworkEntity
import com.nothing.diary.data.local.LessonEntity
import com.nothing.diary.data.local.NotificationEventEntity
import com.nothing.diary.data.local.SessionManager
import com.nothing.diary.data.local.SubjectSummaryEntity
import com.nothing.diary.data.local.WallPostEntity
import com.nothing.diary.data.remote.DiaryApi
import com.nothing.diary.data.remote.parseInstantMessagesResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Offline-first repository backed by Room.
 * UI observes Room Flows directly for instant startup, while network sync updates local cache.
 */
class DiaryRepository(
    private val dao: DiaryDao,
    private val apiProvider: () -> DiaryApi,
    private val sessionManager: SessionManager,
    private val onCacheUpdated: () -> Unit = {}
) {

    val wallPosts: Flow<List<WallPostEntity>> = dao.observeWallPosts()
    val homework: Flow<List<HomeworkEntity>> = dao.observeHomework()
    val lessons: Flow<List<LessonEntity>> = dao.observeLessons()
    val grades: Flow<List<GradeEntity>> = dao.observeGrades()
    val subjectSummaries: Flow<List<SubjectSummaryEntity>> = dao.observeSubjectSummaries()
    val notifications: Flow<List<NotificationEventEntity>> = dao.observeNotifications()

    suspend fun ensureMockSeeded() = withContext(Dispatchers.IO) {
        val dbWiped = dao.countLessons() == 0 && dao.countSubjectSummaries() == 0
        if (!sessionManager.isDemoMode()) return@withContext
        if (sessionManager.isMockSeeded() && !dbWiped) return@withContext
        if (dao.countLessons() > 0 && dao.countSubjectSummaries() > 0) {
            sessionManager.setMockSeeded()
            return@withContext
        }

        dao.insertWallPosts(
            listOf(
                WallPostEntity(
                    author = "ARHIPLAB // DIARY",
                    roleTag = "PINNED",
                    title = "ДЕМО-РЕЖИМ ДНЕВНИКА",
                    body = "Это локальный оффлайн-кэш. Войди через Госуслуги / Мою школу, чтобы подтянуть реальное расписание, ДЗ, класс и оценки.",
                    timestampLabel = "СЕГОДНЯ · 08:15",
                    isPinned = true
                ),
                WallPostEntity(
                    author = "ИНФОРМАТИКА",
                    roleTag = "LAB",
                    title = "ОЛИМПИАДА ПО PYTHON И CTF",
                    body = "Скинули тренировочные таски по криптографии и вебу. Регистрация открыта до четверга.",
                    timestampLabel = "ВЧЕРА · 19:40",
                    isPinned = false
                ),
                WallPostEntity(
                    author = "ДЕЖУРСТВО",
                    roleTag = "INFO",
                    title = "ЗАМЕНА КАБИНЕТА ПО ФИЗИКЕ",
                    body = "Завтра физика переносится из 304 в 212 кабинет (лабораторная работа по оптике).",
                    timestampLabel = "ВЧЕРА · 14:20",
                    isPinned = false
                )
            )
        )

        val today = LocalDate.now()
        val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val targetWeekMonday = if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY) monday.plusWeeks(1) else monday
        val monIso = targetWeekMonday.toString()
        val tueIso = targetWeekMonday.plusDays(1).toString()
        val wedIso = targetWeekMonday.plusDays(2).toString()

        dao.insertHomeworkList(
            listOf(
                HomeworkEntity(
                    subject = "АЛГЕБРА",
                    task = "№ 412, 415 (а, б) — квадратные уравнения и разложение на множители",
                    dueDate = "ПН",
                    isDone = false,
                    isPriority = true,
                    dueDateIso = monIso
                ),
                HomeworkEntity(
                    subject = "ИНФОРМАТИКА",
                    task = "Написать парсер логов на Python + залить отчёт в репозиторий",
                    dueDate = "ВТ",
                    isDone = false,
                    isPriority = true,
                    dueDateIso = tueIso
                ),
                HomeworkEntity(
                    subject = "АНГЛИЙСКИЙ ЯЗЫК",
                    task = "Unit 4B: выучить фразовые глаголы + эссе 120 слов",
                    dueDate = "СР",
                    isDone = false,
                    isPriority = false,
                    dueDateIso = wedIso
                ),
                HomeworkEntity(
                    subject = "ИСТОРИЯ",
                    task = "Параграф 16, конспект основных дат",
                    dueDate = "ПН",
                    isDone = true,
                    isPriority = false,
                    dueDateIso = monIso
                )
            )
        )

        dao.insertLessons(
            listOf(
                LessonEntity(
                    orderIndex = 1,
                    subject = "АЛГЕБРА",
                    teacher = "Кабинет математики",
                    room = "302",
                    startTime = "08:30",
                    endTime = "09:15",
                    isCurrent = false,
                    dateIso = monIso,
                    homeworkText = "№ 412, 415 (а, б)"
                ),
                LessonEntity(
                    orderIndex = 2,
                    subject = "ИНФОРМАТИКА",
                    teacher = "Кабинет информатики",
                    room = "208",
                    startTime = "09:25",
                    endTime = "10:10",
                    isCurrent = today.toString() == monIso,
                    dateIso = monIso,
                    homeworkText = "Парсер логов на Python"
                ),
                LessonEntity(
                    orderIndex = 3,
                    subject = "ФИЗИКА",
                    teacher = "Кабинет физики",
                    room = "212",
                    startTime = "10:30",
                    endTime = "11:15",
                    isCurrent = false,
                    dateIso = monIso
                ),
                LessonEntity(
                    orderIndex = 1,
                    subject = "РУССКИЙ ЯЗЫК",
                    teacher = "Кабинет русского языка",
                    room = "101",
                    startTime = "08:30",
                    endTime = "09:15",
                    isCurrent = false,
                    dateIso = tueIso
                ),
                LessonEntity(
                    orderIndex = 2,
                    subject = "АНГЛИЙСКИЙ ЯЗЫК",
                    teacher = "Кабинет 109",
                    room = "109",
                    startTime = "09:25",
                    endTime = "10:10",
                    isCurrent = false,
                    dateIso = tueIso,
                    homeworkText = "Unit 4B + эссе 120 слов"
                ),
                LessonEntity(
                    orderIndex = 1,
                    subject = "ЛИТЕРАТУРА",
                    teacher = "Кабинет ОБЖ",
                    room = "101",
                    startTime = "08:00",
                    endTime = "08:40",
                    isCurrent = false,
                    dateIso = wedIso,
                    homeworkText = "Рассказ \"После бала\" — пересказ"
                ),
                LessonEntity(
                    orderIndex = 2,
                    subject = "ИСТОРИЯ",
                    teacher = "Кабинет ОБЖ",
                    room = "101",
                    startTime = "09:00",
                    endTime = "09:40",
                    isCurrent = false,
                    dateIso = wedIso
                )
            )
        )

        dao.insertGrades(
            listOf(
                GradeEntity(
                    subject = "ИНФОРМАТИКА",
                    score = 5,
                    weight = "x2",
                    dateLabel = "ПН",
                    comment = "Автоматизация + чистый код",
                    periodTitle = "Аттестационный период 2",
                    isCurrentPeriod = true,
                    dateIso = monIso
                ),
                GradeEntity(
                    subject = "АЛГЕБРА",
                    score = 5,
                    weight = "x1",
                    dateLabel = "ВТ",
                    comment = "Самостоятельная работа",
                    periodTitle = "Аттестационный период 2",
                    isCurrentPeriod = true,
                    dateIso = tueIso
                ),
                GradeEntity(
                    subject = "ФИЗИКА",
                    score = 4,
                    weight = "x2",
                    dateLabel = "СР",
                    comment = "Лабораторная №4",
                    periodTitle = "Аттестационный период 2",
                    isCurrentPeriod = true,
                    dateIso = wedIso
                ),
                GradeEntity(
                    subject = "АНГЛИЙСКИЙ ЯЗЫК",
                    score = 5,
                    weight = "x1",
                    dateLabel = "ПР. ПН",
                    comment = "Аудирование",
                    periodTitle = "Аттестационный период 2",
                    isCurrentPeriod = true,
                    dateIso = targetWeekMonday.minusWeeks(1).toString()
                ),
                GradeEntity(
                    subject = "РУССКИЙ ЯЗЫК",
                    score = 4,
                    weight = "x1",
                    dateLabel = "ПР. ВТ",
                    comment = "Диктант",
                    periodTitle = "Аттестационный период 2",
                    isCurrentPeriod = true,
                    dateIso = targetWeekMonday.minusWeeks(1).plusDays(1).toString()
                )
            )
        )

        dao.insertSubjectSummaries(
            listOf(
                SubjectSummaryEntity(
                    subjectId = 1,
                    subjectName = "ИНФОРМАТИКА",
                    currentPeriodTitle = "Аттестационный период 2 · 23.11–21.02",
                    currentAverage = "5.00",
                    averageByAll = "5.00",
                    dynamic = "UP",
                    targetHint = "",
                    finalMarksSummary = "Период 1: 5",
                    currentMarksCsv = "5,5",
                    latestFinalMark = "5",
                    period1Average = "5.00",
                    period1MarksCsv = "5,5,5"
                ),
                SubjectSummaryEntity(
                    subjectId = 2,
                    subjectName = "АЛГЕБРА",
                    currentPeriodTitle = "Аттестационный период 2 · 23.11–21.02",
                    currentAverage = "4.50",
                    averageByAll = "4.67",
                    dynamic = "UP",
                    targetHint = "До 5: ещё 1",
                    finalMarksSummary = "Период 1: 5",
                    currentMarksCsv = "5,4",
                    latestFinalMark = "5",
                    period1Average = "4.80",
                    period1MarksCsv = "5,5,4,5,5"
                ),
                SubjectSummaryEntity(
                    subjectId = 3,
                    subjectName = "ФИЗИКА",
                    currentPeriodTitle = "Аттестационный период 2 · 23.11–21.02",
                    currentAverage = "4.00",
                    averageByAll = "4.25",
                    dynamic = "NONE",
                    targetHint = "До 5: ещё 2",
                    finalMarksSummary = "Период 1: 4",
                    currentMarksCsv = "4",
                    latestFinalMark = "4",
                    period1Average = "4.20",
                    period1MarksCsv = "4,4,5,4"
                ),
                SubjectSummaryEntity(
                    subjectId = 4,
                    subjectName = "АНГЛИЙСКИЙ ЯЗЫК",
                    currentPeriodTitle = "Аттестационный период 2 · 23.11–21.02",
                    currentAverage = "5.00",
                    averageByAll = "4.80",
                    dynamic = "UP",
                    targetHint = "",
                    finalMarksSummary = "Период 1: 5",
                    currentMarksCsv = "5",
                    latestFinalMark = "5",
                    period1Average = "4.75",
                    period1MarksCsv = "5,4,5,5"
                ),
                SubjectSummaryEntity(
                    subjectId = 5,
                    subjectName = "РУССКИЙ ЯЗЫК",
                    currentPeriodTitle = "Аттестационный период 2 · 23.11–21.02",
                    currentAverage = "4.00",
                    averageByAll = "4.33",
                    dynamic = "DOWN",
                    targetHint = "До 5: ещё 2",
                    finalMarksSummary = "Период 1: 4",
                    currentMarksCsv = "4",
                    latestFinalMark = "4",
                    period1Average = "4.33",
                    period1MarksCsv = "4,5,4"
                )
            )
        )
        val nowSec = System.currentTimeMillis() / 1000L
        dao.insertNotifications(
            listOf(
                NotificationEventEntity(
                    id = "demo-notif-1",
                    title = "Оценки за день",
                    description = "Информатика - 5\nАлгебра - 5\nФизика - 4",
                    timestamp = nowSec - 1800,
                    createdAt = "СЕГОДНЯ · 17:05",
                    isNew = true,
                    isImportant = false,
                    isReadLocal = false,
                    sourceId = 9,
                    eventId = 79
                ),
                NotificationEventEntity(
                    id = "demo-notif-2",
                    title = "ДЗ на завтра!",
                    description = "Алгебра, Информатика, Английский язык",
                    timestamp = nowSec - 86400,
                    createdAt = "ВЧЕРА · 17:13",
                    isNew = false,
                    isImportant = false,
                    isReadLocal = true,
                    sourceId = 9,
                    eventId = 80
                )
            )
        )
        sessionManager.setMockSeeded()
    }

    data class SyncReport(
        val banner: String,
        val details: String
    )

    suspend fun syncFromRemote(
        weekStart: LocalDate = defaultWeekMonday()
    ): SyncReport = withContext(Dispatchers.IO) {
        if (sessionManager.isDemoMode()) {
            ensureMockSeeded()
            AppLogger.log("SYNC", "Demo mode active, seeded local mocks")
            return@withContext SyncReport(
                banner = "OFFLINE // DEMO CACHE",
                details = "Режим оффлайн-демо. Выйди и войди через WebView, чтобы тянуть данные с authedu.mosreg.ru."
            )
        }

        if (sessionManager.isMockSeeded()) {
            dao.clearLessons()
            dao.clearHomework()
            dao.clearGrades()
            dao.clearSubjectSummaries()
            dao.clearNotifications()
            sessionManager.clearMockSeededFlag()
            AppLogger.log("SYNC", "Cleared previous demo cache before Mosreg sync")
        }

        val tokenExpiry = SessionManager.describeTokenExpiry(sessionManager.getToken())
        AppLogger.log("SYNC", "Starting Mosreg sync for week $weekStart ($tokenExpiry)")
        val api = apiProvider()
        val hasToken = !sessionManager.getToken().isNullOrBlank()
        val hasCookies = !sessionManager.getCookies().isNullOrBlank()
        var profileId = sessionManager.getProfileId()
        var personId = sessionManager.getPersonId()
        var className = sessionManager.getClassName()
        var profileDiag = "cookie"

        if (profileId.isNullOrBlank() || personId.isNullOrBlank() || className.isNullOrBlank()) {
            val profileRes = runCatching { api.getProfile() }
            profileRes.onSuccess { dto ->
                val child = dto.children?.firstOrNull()
                if (profileId.isNullOrBlank()) {
                    profileId = (child?.id ?: dto.profile?.id)?.toString()
                }
                if (personId.isNullOrBlank()) {
                    personId = child?.contingentGuid ?: child?.personId
                }
                val resolvedClass = dto.resolveClassName()
                val resolvedName = dto.resolveStudentName()
                if (!resolvedClass.isNullOrBlank()) {
                    className = resolvedClass
                }
                sessionManager.saveResolvedIds(
                    profileId = profileId,
                    personId = personId,
                    className = resolvedClass,
                    studentName = resolvedName
                )
                profileDiag = "api/profile OK"
                AppLogger.log("AUTH", "Resolved profileId=${!profileId.isNullOrBlank()} personId=${personId != null} class=${className ?: "?"} via api/profile")
            }.onFailure { err ->
                profileDiag = "api/profile ERR: ${describeError(err)}"
                AppLogger.error("AUTH", profileDiag)
            }
        }

        if (profileId.isNullOrBlank()) {
            val diag = buildString {
                appendLine("token=${if (hasToken) "OK ($tokenExpiry)" else "MISSING"} | cookies=${if (hasCookies) "OK" else "MISSING"}")
                appendLine("Profile-Id=MISSING ($profileDiag)")
            }
            AppLogger.error("SYNC", "Aborted: Profile-Id missing")
            return@withContext SyncReport("RE-LOGIN // NO PROFILE ID", diag)
        }

        val today = LocalDate.now()
        val now = OffsetDateTime.now()
        val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
        val rangeStart = weekStart.minusWeeks(1)
        val rangeEnd = weekStart.plusDays(13)

        var hwStatus = "SKIP"
        var marksStatus = "SKIP"
        var eventsStatus = "SKIP"
        var notifStatus = "SKIP"
        var authFailed = false
        var anySuccess = false

        coroutineScope {
            val hwDeferred = async {
                runCatching {
                    api.getHomeworks(
                        fromDate = rangeStart.format(isoDate),
                        toDate = rangeEnd.format(isoDate),
                        studentId = profileId!!
                    )
                }
            }

            val subjectMarksDeferred = async {
                runCatching {
                    api.getSubjectMarks(studentId = profileId!!)
                }
            }

            val notifDeferred = async {
                runCatching {
                    fetchAndStoreNotifications(api, page = 0, npp = 20)
                }
            }

            val daysToFetch = (-7L..6L).map { weekStart.plusDays(it) }
            val eventsDeferred = if (!personId.isNullOrBlank()) {
                async {
                    fetchEventsDays(api, personId!!, daysToFetch, isoDate, now)
                }
            } else {
                null
            }

            val diffEvents = mutableListOf<NotificationEventEntity>()
            val syncTsSec = System.currentTimeMillis() / 1000L
            val syncCreatedAt = OffsetDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss"))

            hwDeferred.await().onSuccess { resp ->
                val doneKeys = sessionManager.getDoneHomeworkKeys()
                val oldHw = dao.getHomeworkSnapshot()
                val hwEntities = resp.payload.orEmpty().map { dto ->
                    val entity = dto.toEntity(today)
                    if (entity.isDone || homeworkKey(entity) in doneKeys) entity.copy(isDone = true) else entity
                }
                diffEvents.addAll(
                    computeHomeworkDiffs(
                        oldList = oldHw,
                        newList = hwEntities,
                        rangeStartIso = rangeStart.format(isoDate),
                        rangeEndIso = rangeEnd.format(isoDate),
                        tsSec = syncTsSec,
                        createdAt = syncCreatedAt
                    )
                )
                dao.clearHomework()
                dao.insertHomeworkList(hwEntities)
                hwStatus = "OK (${hwEntities.size})"
                anySuccess = true
                AppLogger.log("SYNC", "homeworks: loaded ${hwEntities.size} items (${rangeStart}..${rangeEnd})")
            }.onFailure { err ->
                if (isAuthError(err)) authFailed = true
                hwStatus = "ERR: ${describeError(err)}"
                AppLogger.error("SYNC", "homeworks $hwStatus")
            }

            subjectMarksDeferred.await().onSuccess { resp ->
                val oldGrades = dao.getGradesSnapshot()
                val subjectDtos = resp.payload.orEmpty()
                val summaryEntities = subjectDtos.map { it.toSummaryEntity(today) }
                val gradeEntities = subjectDtos
                    .flatMap { dto ->
                        val subj = dto.subjectName ?: "ПРЕДМЕТ"
                        val activePeriod = dto.findActivePeriod(today)
                        dto.periods.orEmpty().flatMap { period ->
                            val isCurrent = period == activePeriod
                            val pTitle = period.title.orEmpty()
                            period.marks.orEmpty().map { mark ->
                                Triple(subj, pTitle to isCurrent, mark)
                            }
                        }
                    }
                    .sortedByDescending { (_, _, mark) -> mark.date.orEmpty() }
                    .mapNotNull { (subj, periodMeta, mark) ->
                        mark.toEntityOrNull(
                            fallbackSubjectName = subj,
                            periodTitle = periodMeta.first,
                            isCurrentPeriod = periodMeta.second
                        )
                    }

                diffEvents.addAll(
                    computeGradesDiffs(
                        oldList = oldGrades,
                        newList = gradeEntities,
                        tsSec = syncTsSec,
                        createdAt = syncCreatedAt
                    )
                )
                dao.clearSubjectSummaries()
                dao.insertSubjectSummaries(summaryEntities)
                dao.clearGrades()
                dao.insertGrades(gradeEntities)
                marksStatus = "OK (${summaryEntities.size} предм, ${gradeEntities.size} оц)"
                anySuccess = true
                AppLogger.log("SYNC", "subject_marks: ${summaryEntities.size} subjects, ${gradeEntities.size} marks")
            }.onFailure { err ->
                if (isAuthError(err)) authFailed = true
                marksStatus = "ERR: ${describeError(err)}"
                AppLogger.error("SYNC", "subject_marks $marksStatus")
            }

            notifDeferred.await().onSuccess { count ->
                notifStatus = "OK ($count)"
                anySuccess = true
            }.onFailure { err ->
                notifStatus = "ERR: ${describeError(err)}"
                AppLogger.error("SYNC", "instantmessages $notifStatus")
            }

            if (eventsDeferred == null) {
                eventsStatus = "NO person_id ($profileDiag)"
                AppLogger.error("SYNC", "events skipped: person_id missing")
            } else {
                val eventsRes = eventsDeferred.await()
                if (eventsRes.failedDays < daysToFetch.size) {
                    val rangeFromIso = daysToFetch.first().format(isoDate)
                    val rangeToIso = daysToFetch.last().format(isoDate)
                    val oldLessons = dao.getAllLessonsSnapshot()
                    diffEvents.addAll(
                        computeLessonsDiffs(
                            oldList = oldLessons,
                            newList = eventsRes.lessons,
                            rangeFromIso = rangeFromIso,
                            rangeToIso = rangeToIso,
                            tsSec = syncTsSec,
                            createdAt = syncCreatedAt
                        )
                    )
                    dao.deleteLessonsInDateRange("", "")
                    dao.deleteLessonsInDateRange(rangeFromIso, rangeToIso)
                    dao.insertLessons(eventsRes.lessons)
                    if (sessionManager.getClassName().isNullOrBlank()) {
                        val detectedClass = eventsRes.lessons.firstOrNull {
                            it.teacher.contains("Внеуроч", ignoreCase = true) &&
                                Regex("^\\d{1,2}[А-ЯЁA-Z]$").matches(it.subject.trim())
                        }?.subject?.trim()
                        if (!detectedClass.isNullOrBlank()) {
                            sessionManager.saveResolvedIds(profileId, personId, className = detectedClass)
                            AppLogger.log("AUTH", "Inferred class=$detectedClass from events EC")
                        }
                    }
                    eventsStatus = "OK (${eventsRes.lessons.size} уроков за 2 нед., ${eventsRes.usedMode})"
                    anySuccess = true
                    AppLogger.log(
                        "SYNC",
                        "events: loaded ${eventsRes.lessons.size} lessons across ${daysToFetch.size} days (mode=${eventsRes.usedMode}, failedDays=${eventsRes.failedDays})"
                    )
                } else {
                    if (eventsRes.authFailed) authFailed = true
                    eventsStatus = "ERR: ${eventsRes.firstError ?: "unknown"}"
                }
            }

            if (diffEvents.isNotEmpty()) {
                dao.insertNotifications(diffEvents)
                AppLogger.log("DIFF", "Recorded ${diffEvents.size} local change events")
            }
        }

        if (anySuccess) {
            if (sessionManager.getKnownGradeIds() == null) {
                sessionManager.saveKnownEntityIds(
                    gradeIds = dao.getGradesSnapshot().map { it.id },
                    homeworkIds = dao.getHomeworkSnapshot().map { it.id }
                )
            }
            onCacheUpdated()
        }

        val banner = when {
            authFailed -> "SESSION EXPIRED // RE-LOGIN"
            anySuccess -> "SYNCED // MOSREG"
            else -> "OFFLINE // CACHED"
        }
        val details = buildString {
            appendLine("aupd_token: ${if (hasToken) "OK ($tokenExpiry)" else "MISSING"}")
            appendLine("Profile-Id: $profileId ($profileDiag)")
            appendLine("person_id: ${if (!personId.isNullOrBlank()) "OK" else "MISSING"}")
            appendLine("events: $eventsStatus")
            appendLine("homeworks: $hwStatus")
            appendLine("subject_marks: $marksStatus")
            append("notifications: $notifStatus")
        }
        SyncReport(banner = banner, details = details)
    }

    suspend fun syncWeek(weekStart: LocalDate): SyncReport = withContext(Dispatchers.IO) {
        if (sessionManager.isDemoMode()) {
            return@withContext SyncReport("OFFLINE // DEMO CACHE", "Demo mode")
        }
        val api = apiProvider()
        val profileId = sessionManager.getProfileId()
        val personId = sessionManager.getPersonId()
        val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
        val weekEnd = weekStart.plusDays(6)
        val today = LocalDate.now()
        val now = OffsetDateTime.now()

        AppLogger.log("SYNC", "Syncing week $weekStart..$weekEnd")
        var authFailed = false
        var anySuccess = false
        var eventsMsg = "SKIP"
        var hwMsg = "SKIP"

        coroutineScope {
            val hwDeferred = if (!profileId.isNullOrBlank()) {
                async {
                    runCatching {
                        api.getHomeworks(
                            fromDate = weekStart.format(isoDate),
                            toDate = weekEnd.format(isoDate),
                            studentId = profileId
                        )
                    }
                }
            } else {
                null
            }

            val days = (0L..6L).map { weekStart.plusDays(it) }
            val eventsDeferred = if (!personId.isNullOrBlank()) {
                async { fetchEventsDays(api, personId, days, isoDate, now) }
            } else {
                null
            }

            hwDeferred?.await()?.onSuccess { resp ->
                val doneKeys = sessionManager.getDoneHomeworkKeys()
                val hwEntities = resp.payload.orEmpty().map { dto ->
                    val entity = dto.toEntity(today)
                    if (entity.isDone || homeworkKey(entity) in doneKeys) entity.copy(isDone = true) else entity
                }
                dao.deleteHomeworkInDateRange(weekStart.format(isoDate), weekEnd.format(isoDate))
                dao.insertHomeworkList(hwEntities)
                hwMsg = "OK (${hwEntities.size})"
                anySuccess = true
                AppLogger.log("SYNC", "week homeworks ($weekStart..$weekEnd): ${hwEntities.size}")
            }?.onFailure { err ->
                if (isAuthError(err)) authFailed = true
                hwMsg = "ERR: ${describeError(err)}"
                AppLogger.error("SYNC", "week homeworks ERR: $hwMsg")
            }

            if (eventsDeferred != null) {
                val eventsRes = eventsDeferred.await()
                if (eventsRes.failedDays < days.size) {
                    dao.deleteLessonsInDateRange(weekStart.format(isoDate), weekEnd.format(isoDate))
                    dao.insertLessons(eventsRes.lessons)
                    eventsMsg = "OK (${eventsRes.lessons.size}, ${eventsRes.usedMode})"
                    anySuccess = true
                    AppLogger.log(
                        "SYNC",
                        "week events ($weekStart..$weekEnd): ${eventsRes.lessons.size} lessons (${eventsRes.usedMode})"
                    )
                } else {
                    if (eventsRes.authFailed) authFailed = true
                    eventsMsg = "ERR: ${eventsRes.firstError ?: "unknown"}"
                    AppLogger.error("SYNC", "week events $eventsMsg")
                }
            }
        }

        if (anySuccess) onCacheUpdated()

        val banner = when {
            authFailed -> "SESSION EXPIRED // RE-LOGIN"
            anySuccess -> "SYNCED // MOSREG"
            else -> "OFFLINE // CACHED"
        }
        SyncReport(banner, "week $weekStart..$weekEnd\nevents: $eventsMsg\nhomeworks: $hwMsg")
    }

    private data class EventsFetchBatchResult(
        val lessons: List<LessonEntity>,
        val failedDays: Int,
        val authFailed: Boolean,
        val firstError: String?,
        val usedMode: String
    )

    private suspend fun fetchEventsDays(
        api: DiaryApi,
        personId: String,
        days: List<LocalDate>,
        isoDate: DateTimeFormatter,
        now: OffsetDateTime
    ): EventsFetchBatchResult {
        if (days.isEmpty()) return EventsFetchBatchResult(emptyList(), 0, false, null, "empty")

        // Probe first weekday (or first day) to determine which auth/header mode succeeds
        // and attempt a cookie/token touch-refresh if 401 occurs.
        val probeDay = days.firstOrNull { it.dayOfWeek.value <= 5 } ?: days.first()
        val probeIso = probeDay.format(isoDate)
        var mode = "web"
        var probeResult = runCatching {
            api.getEvents(personId = personId, beginDate = probeIso, endDate = probeIso)
        }

        if (probeResult.isFailure && isAuthError(probeResult.exceptionOrNull()!!)) {
            val webErr = describeError(probeResult.exceptionOrNull()!!)
            AppLogger.error("SYNC", "events probe(web) $probeIso failed: $webErr; trying familymp")
            val mobileAttempt = runCatching {
                api.getEventsMobile(personId = personId, beginDate = probeIso, endDate = probeIso)
            }
            if (mobileAttempt.isSuccess) {
                mode = "mobile"
                probeResult = mobileAttempt
            } else {
                val mobErr = describeError(mobileAttempt.exceptionOrNull()!!)
                AppLogger.error("SYNC", "events probe(mobile) $probeIso failed: $mobErr; refreshing /diary/")
                runCatching { api.touchDiaryPage() }
                    .onSuccess { resp ->
                        val newExpiry = SessionManager.describeTokenExpiry(sessionManager.getToken())
                        AppLogger.log("AUTH", "touch /diary/ HTTP ${resp.code()} -> token $newExpiry")
                    }
                    .onFailure { touchErr ->
                        AppLogger.error("AUTH", "touch /diary/ ERR: ${describeError(touchErr)}")
                    }
                val retryWeb = runCatching {
                    api.getEvents(personId = personId, beginDate = probeIso, endDate = probeIso)
                }
                if (retryWeb.isSuccess) {
                    mode = "web-refreshed"
                    probeResult = retryWeb
                } else {
                    val retryMobile = runCatching {
                        api.getEventsMobile(personId = personId, beginDate = probeIso, endDate = probeIso)
                    }
                    if (retryMobile.isSuccess) {
                        mode = "mobile-refreshed"
                        probeResult = retryMobile
                    }
                }
            }
        }

        if (probeResult.isFailure) {
            val err = probeResult.exceptionOrNull()!!
            val errDesc = describeError(err)
            AppLogger.error("SYNC", "events probe failed ($errDesc)")
            return EventsFetchBatchResult(
                lessons = emptyList(),
                failedDays = days.size,
                authFailed = isAuthError(err),
                firstError = errDesc,
                usedMode = mode
            )
        }

        val probeLessons = probeResult.getOrNull()?.response.orEmpty()
            .sortedBy { it.startAt.orEmpty() }
            .mapIndexed { index, dto -> dto.toLessonEntity(orderIndex = index + 1, now = now) }

        val remainingDays = days.filter { it != probeDay }
        val useMobile = mode.startsWith("mobile")
        val remainingResults = coroutineScope {
            remainingDays.map { day ->
                async {
                    val dayIso = day.format(isoDate)
                    day to runCatching {
                        if (useMobile) {
                            api.getEventsMobile(personId = personId, beginDate = dayIso, endDate = dayIso)
                        } else {
                            api.getEvents(personId = personId, beginDate = dayIso, endDate = dayIso)
                        }
                    }
                }
            }.map { it.await() }
        }

        val allLessons = mutableListOf<LessonEntity>().apply { addAll(probeLessons) }
        var failedDays = 0
        var firstErr: String? = null
        var anyAuthFail = false

        remainingResults.forEach { (day, result) ->
            result.onSuccess { resp ->
                val dayLessons = resp.response.orEmpty()
                    .sortedBy { it.startAt.orEmpty() }
                    .mapIndexed { index, dto ->
                        dto.toLessonEntity(orderIndex = index + 1, now = now)
                    }
                allLessons.addAll(dayLessons)
            }.onFailure { err ->
                failedDays++
                val desc = describeError(err)
                if (firstErr == null) firstErr = desc
                if (isAuthError(err)) anyAuthFail = true
                AppLogger.error("SYNC", "events $day ERR: $desc")
            }
        }

        return EventsFetchBatchResult(
            lessons = allLessons,
            failedDays = failedDays,
            authFailed = anyAuthFail,
            firstError = firstErr,
            usedMode = mode
        )
    }

    private fun defaultWeekMonday(): LocalDate {
        val today = LocalDate.now()
        val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        return if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY) monday.plusWeeks(1) else monday
    }

    private fun isAuthError(err: Throwable): Boolean =
        err is retrofit2.HttpException && (err.code() == 401 || err.code() == 403)

    private fun describeError(err: Throwable): String = when (err) {
        is retrofit2.HttpException -> {
            val wwwAuth = err.response()?.headers()?.get("WWW-Authenticate")?.take(80)
            val bodySnippet = runCatching {
                err.response()?.errorBody()?.string()?.replace("\n", " ")?.trim()?.take(140)
            }.getOrNull()
            buildString {
                append("HTTP ${err.code()}")
                if (!wwwAuth.isNullOrBlank()) append(" [$wwwAuth]")
                if (!bodySnippet.isNullOrBlank()) append(" $bodySnippet")
            }
        }
        else -> err.javaClass.simpleName + (err.message?.let { ": ${it.take(60)}" } ?: "")
    }

    private fun homeworkKey(item: HomeworkEntity): String =
        "${item.subject.trim()}|${item.dueDateIso.trim()}|${item.task.trim().hashCode()}"

    suspend fun toggleHomeworkDone(id: Long, currentDone: Boolean) = withContext(Dispatchers.IO) {
        val item = dao.getHomeworkSnapshot().firstOrNull { it.id == id }
        val newDone = !currentDone
        if (item != null) {
            sessionManager.setHomeworkDoneKey(homeworkKey(item), newDone)
        }
        dao.setHomeworkDone(id, newDone)
        onCacheUpdated()
    }

    suspend fun addHomework(
        subject: String,
        task: String,
        dueDate: String,
        dueDateIso: String = LocalDate.now().toString()
    ) = withContext(Dispatchers.IO) {
        dao.insertHomework(
            HomeworkEntity(
                subject = subject.trim().uppercase(),
                task = task.trim(),
                dueDate = dueDate.trim().ifBlank { "СКОРО" }.uppercase(),
                isDone = false,
                isPriority = true,
                dueDateIso = dueDateIso
            )
        )
        onCacheUpdated()
    }

    suspend fun addWallPost(title: String, body: String) = withContext(Dispatchers.IO) {
        dao.insertWallPost(
            WallPostEntity(
                author = "МОЯ ЗАМЕТКА",
                roleTag = "NOTE",
                title = title.trim().uppercase(),
                body = body.trim(),
                timestampLabel = "ТОЛЬКО ЧТО",
                isPinned = false
            )
        )
    }

    suspend fun deleteHomework(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteHomeworkById(id)
        onCacheUpdated()
    }

    suspend fun deleteWallPost(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteWallPostById(id)
    }

    suspend fun toggleWallPostPinned(id: Long, currentPinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setWallPostPinned(id, !currentPinned)
    }

    suspend fun getGradesForLesson(lesson: LessonEntity): List<GradeEntity> =
        withContext(Dispatchers.IO) {
            val dayIso = lesson.dateIso.trim()
            if (dayIso.isBlank()) return@withContext emptyList()
            val subjectKey = lesson.subject.trim().lowercase()
            dao.getGradesSnapshot().filter { g ->
                g.dateIso.trim() == dayIso && g.subject.trim().lowercase() == subjectKey
            }
        }

    suspend fun fetchLessonDetail(lesson: LessonEntity): com.nothing.diary.data.remote.LessonDetailInfo =
        withContext(Dispatchers.IO) {
            val cachedFallback = com.nothing.diary.data.remote.LessonDetailInfo(
                lesson = lesson,
                teacherFullName = lesson.teacher,
                roomFull = "${lesson.teacher} · Каб. ${lesson.room}",
                topic = "",
                homeworks = listOfNotNull(lesson.homeworkText.takeIf { it.isNotBlank() }),
                materials = emptyList(),
                marks = emptyList(),
                isFromNetwork = false
            )
            if (sessionManager.isDemoMode() || lesson.id <= 0L) {
                return@withContext cachedFallback
            }

            val profileId = sessionManager.getProfileId() ?: return@withContext cachedFallback
            val personId = sessionManager.getPersonId()
            val studentClass = sessionManager.getClassName()
            val api = apiProvider()

            val isClassHour = !studentClass.isNullOrBlank() && lesson.subject.equals(studentClass, ignoreCase = true)
            val primaryType = if (lesson.teacher.contains("Внеуроч", ignoreCase = true) || isClassHour) "EC" else "OO"
            val secondaryType = if (primaryType == "OO") "EC" else "OO"

            val firstAttempt = runCatching {
                api.getLessonDetails(
                    lessonId = lesson.id,
                    studentId = profileId,
                    type = primaryType,
                    personId = personId
                )
            }
            val dto = firstAttempt.getOrNull() ?: runCatching {
                api.getLessonDetails(
                    lessonId = lesson.id,
                    studentId = profileId,
                    type = secondaryType,
                    personId = personId
                )
            }.getOrNull()

            if (dto != null) {
                AppLogger.log("SYNC", "lesson_detail(${lesson.id}): loaded topic/teacher")
                dto.toDomain(lesson)
            } else {
                val err = firstAttempt.exceptionOrNull()
                if (err != null) AppLogger.error("SYNC", "lesson_detail(${lesson.id}) ERR: ${describeError(err)}")
                cachedFallback
            }
        }

    private suspend fun fetchAndStoreNotifications(
        api: DiaryApi,
        page: Int,
        npp: Int
    ): Int {
        val raw = api.getInstantMessages(page = page, npp = npp)
        val parsed = parseInstantMessagesResponse(raw)
        if (parsed.isEmpty()) {
            AppLogger.log("SYNC", "instantmessages(page=$page): 0 items")
            return 0
        }
        val existingList = dao.getNotificationsSnapshot()
        val existing = existingList.associateBy { it.id }
        val isFirstImport = existing.isEmpty()
        val latestKnownTimestamp = existingList.maxOfOrNull { it.timestamp } ?: 0L
        val merged = parsed.map { item ->
            val prev = existing[item.id]
            when {
                // Keep local read flag if user already saw this notification in app
                prev != null && prev.isReadLocal -> item.copy(isReadLocal = true, isNew = false)
                // Already existed unread — keep unread
                prev != null -> item.copy(isReadLocal = prev.isReadLocal, isNew = prev.isNew || item.isNew)
                // Older archive pages or first import: trust server is_new flag instead of marking everything unread
                isFirstImport || page > 0 -> item.copy(isReadLocal = !item.isNew)
                // Brand new event on page 0: mark unread only if newer than latest cached or server says is_new
                item.isNew || item.timestamp > latestKnownTimestamp -> item.copy(isReadLocal = false, isNew = true)
                else -> item.copy(isReadLocal = true, isNew = false)
            }
        }
        dao.insertNotifications(merged)
        AppLogger.log("SYNC", "instantmessages(page=$page): loaded ${merged.size} items")
        return merged.size
    }

    suspend fun refreshNotifications(page: Int = 0, npp: Int = 20): Result<Int> =
        withContext(Dispatchers.IO) {
            if (sessionManager.isDemoMode()) {
                return@withContext Result.success(dao.getNotificationsSnapshot().size)
            }
            val api = apiProvider()
            runCatching { fetchAndStoreNotifications(api, page = page, npp = npp) }
                .onFailure { err ->
                    AppLogger.error("SYNC", "instantmessages(page=$page) ERR: ${describeError(err)}")
                }
        }

    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        dao.markNotificationRead(id)
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead()
    }

    private fun computeHomeworkDiffs(
        oldList: List<HomeworkEntity>,
        newList: List<HomeworkEntity>,
        rangeStartIso: String,
        rangeEndIso: String,
        tsSec: Long,
        createdAt: String
    ): List<NotificationEventEntity> {
        // Ignore initial empty cache or local user-created items (small auto-generated IDs)
        val oldRemote = oldList.filter { it.id >= 10_000L && it.dueDateIso in rangeStartIso..rangeEndIso }
        if (oldRemote.isEmpty()) return emptyList()
        val newRemote = newList.filter { it.id >= 10_000L }
        val oldById = oldRemote.associateBy { it.id }
        val newById = newRemote.associateBy { it.id }
        val events = mutableListOf<NotificationEventEntity>()

        for (item in newRemote) {
            val prev = oldById[item.id]
            if (prev == null) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_hw_add_${item.id}_$tsSec",
                        title = "ДОБАВЛЕНО // ДЗ",
                        description = "${item.subject} (${item.dueDate}): ${item.task}",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = false,
                        isReadLocal = false,
                        icon = "diff_added"
                    )
                )
            } else if (prev.task.trim() != item.task.trim()) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_hw_upd_${item.id}_$tsSec",
                        title = "ИЗМЕНЕНО // ДЗ",
                        description = "${item.subject} (${item.dueDate})\nБыло: ${prev.task}\nСтало: ${item.task}",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = false,
                        isReadLocal = false,
                        icon = "diff_changed"
                    )
                )
            }
        }

        for (prev in oldRemote) {
            if (prev.id !in newById) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_hw_del_${prev.id}_$tsSec",
                        title = "УДАЛЕНО // ДЗ",
                        description = "${prev.subject} (${prev.dueDate}): ${prev.task}",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = false,
                        isReadLocal = false,
                        icon = "diff_removed"
                    )
                )
            }
        }

        return capDiffEvents(events, "ДЗ", tsSec, createdAt)
    }

    private fun computeGradesDiffs(
        oldList: List<GradeEntity>,
        newList: List<GradeEntity>,
        tsSec: Long,
        createdAt: String
    ): List<NotificationEventEntity> {
        val oldRemote = oldList.filter { it.id > 0L }
        if (oldRemote.isEmpty()) return emptyList()
        val newRemote = newList.filter { it.id > 0L }
        val oldById = oldRemote.associateBy { it.id }
        val newById = newRemote.associateBy { it.id }
        val events = mutableListOf<NotificationEventEntity>()

        for (item in newRemote) {
            val prev = oldById[item.id]
            if (prev == null) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_mark_add_${item.id}_$tsSec",
                        title = "ДОБАВЛЕНО // ОЦЕНКА",
                        description = "${item.subject} - ${item.score} (${item.dateLabel})",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = item.score <= 3,
                        isReadLocal = false,
                        icon = "diff_added"
                    )
                )
            } else if (prev.score != item.score || prev.weight != item.weight) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_mark_upd_${item.id}_$tsSec",
                        title = "ИЗМЕНЕНО // ОЦЕНКА",
                        description = "${item.subject}: ${prev.score} → ${item.score} (${item.dateLabel})",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = item.score <= 3,
                        isReadLocal = false,
                        icon = "diff_changed"
                    )
                )
            }
        }

        for (prev in oldRemote) {
            if (prev.id !in newById) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_mark_del_${prev.id}_$tsSec",
                        title = "УДАЛЕНО // ОЦЕНКА",
                        description = "${prev.subject} - ${prev.score} (${prev.dateLabel})",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = false,
                        isReadLocal = false,
                        icon = "diff_removed"
                    )
                )
            }
        }

        return capDiffEvents(events, "ОЦЕНКИ", tsSec, createdAt)
    }

    private fun computeLessonsDiffs(
        oldList: List<LessonEntity>,
        newList: List<LessonEntity>,
        rangeFromIso: String,
        rangeToIso: String,
        tsSec: Long,
        createdAt: String
    ): List<NotificationEventEntity> {
        val oldInRange = oldList.filter { it.id > 0L && it.dateIso in rangeFromIso..rangeToIso }
        if (oldInRange.isEmpty()) return emptyList()
        val newInRange = newList.filter { it.id > 0L && it.dateIso in rangeFromIso..rangeToIso }
        val oldById = oldInRange.associateBy { it.id }
        val newById = newInRange.associateBy { it.id }
        val events = mutableListOf<NotificationEventEntity>()

        for (item in newInRange) {
            val prev = oldById[item.id] ?: continue
            val wasCancelled = prev.teacher.startsWith("ОТМЕНЁН")
            val isCancelled = item.teacher.startsWith("ОТМЕНЁН")
            when {
                !wasCancelled && isCancelled -> {
                    events.add(
                        NotificationEventEntity(
                            id = "diff_lesson_cancel_${item.id}_$tsSec",
                            title = "УДАЛЕНО // УРОК ОТМЕНЁН",
                            description = "${item.subject} (${item.dateIso} · ${item.startTime})",
                            timestamp = tsSec,
                            createdAt = createdAt,
                            isNew = true,
                            isImportant = true,
                            isReadLocal = false,
                            icon = "diff_removed"
                        )
                    )
                }
                prev.room != item.room || prev.subject != item.subject || prev.startTime != item.startTime -> {
                    val changes = buildList {
                        if (prev.subject != item.subject) add("${prev.subject} → ${item.subject}")
                        if (prev.room != item.room) add("каб. ${prev.room} → ${item.room}")
                        if (prev.startTime != item.startTime) add("${prev.startTime} → ${item.startTime}")
                    }.joinToString(" · ")
                    events.add(
                        NotificationEventEntity(
                            id = "diff_lesson_upd_${item.id}_$tsSec",
                            title = "ИЗМЕНЕНО // РАСПИСАНИЕ",
                            description = "${item.subject} (${item.dateIso}): $changes",
                            timestamp = tsSec,
                            createdAt = createdAt,
                            isNew = true,
                            isImportant = false,
                            isReadLocal = false,
                            icon = "diff_changed"
                        )
                    )
                }
            }
        }

        for (prev in oldInRange) {
            if (prev.id !in newById) {
                events.add(
                    NotificationEventEntity(
                        id = "diff_lesson_del_${prev.id}_$tsSec",
                        title = "УДАЛЕНО // УРОК",
                        description = "${prev.subject} (${prev.dateIso} · ${prev.startTime})",
                        timestamp = tsSec,
                        createdAt = createdAt,
                        isNew = true,
                        isImportant = false,
                        isReadLocal = false,
                        icon = "diff_removed"
                    )
                )
            }
        }

        return capDiffEvents(events, "РАСПИСАНИЕ", tsSec, createdAt)
    }

    private fun capDiffEvents(
        events: List<NotificationEventEntity>,
        category: String,
        tsSec: Long,
        createdAt: String
    ): List<NotificationEventEntity> {
        if (events.size <= 15) return events
        return listOf(
            NotificationEventEntity(
                id = "diff_bulk_${category}_$tsSec",
                title = "ИЗМЕНЕНО // $category",
                description = "Массовое обновление: зафиксировано ${events.size} изменений.",
                timestamp = tsSec,
                createdAt = createdAt,
                isNew = true,
                isImportant = false,
                isReadLocal = false,
                icon = "diff_changed"
            )
        )
    }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        dao.clearWallPosts()
        dao.clearHomework()
        dao.clearLessons()
        dao.clearGrades()
        dao.clearSubjectSummaries()
        dao.clearNotifications()
        sessionManager.clearSession()
        AppLogger.clear()
        onCacheUpdated()
    }
}
