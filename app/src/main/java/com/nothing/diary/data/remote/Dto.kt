package com.nothing.diary.data.remote

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import com.nothing.diary.data.local.GradeEntity
import com.nothing.diary.data.local.HomeworkEntity
import com.nothing.diary.data.local.LessonEntity
import com.nothing.diary.data.local.NotificationEventEntity
import com.nothing.diary.data.local.SubjectSummaryEntity
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// --- /api/family/web/v1/profile ---

data class ProfileResponseDto(
    @SerializedName("profile") val profile: ProfileInfoDto? = null,
    @SerializedName("children") val children: List<ChildProfileDto>? = null
) {
    fun resolveClassName(): String? {
        val child = children?.firstOrNull()
        return listOf(
            child?.className,
            child?.classUnit?.name,
            profile?.className,
            profile?.classUnit?.name
        ).firstOrNull { !it.isNullOrBlank() }?.trim()
    }

    fun resolveStudentName(): String? {
        val child = children?.firstOrNull()
        val first = child?.firstName ?: profile?.firstName
        val last = child?.lastName ?: profile?.lastName
        return listOfNotNull(first?.takeIf { it.isNotBlank() }, last?.takeIf { it.isNotBlank() })
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
    }
}

data class ClassUnitDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("name") val name: String? = null
)

data class ProfileInfoDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("class_unit") val classUnit: ClassUnitDto? = null
)

data class ChildProfileDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("contingent_guid") val contingentGuid: String? = null,
    @SerializedName("person_id") val personId: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("class_unit") val classUnit: ClassUnitDto? = null
)

// --- /api/eventcalendar/v1/api/events ---

data class EventsResponseDto(
    @SerializedName("total_count") val totalCount: Int = 0,
    @SerializedName("response") val response: List<MosregEventDto>? = emptyList()
)

data class MosregEventHomeworkDto(
    @SerializedName("descriptions") val descriptions: List<String>? = null
)

data class MosregEventDto(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("source") val source: String? = null,
    @SerializedName("start_at") val startAt: String? = null,
    @SerializedName("finish_at") val finishAt: String? = null,
    @SerializedName("cancelled") val cancelled: Boolean = false,
    @SerializedName("replaced") val replaced: Boolean = false,
    @SerializedName("room_name") val roomName: String? = null,
    @SerializedName("room_number") val roomNumber: String? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("homework") val homework: MosregEventHomeworkDto? = null
) {
    fun eventDate(): LocalDate? = runCatching {
        startAt?.let { OffsetDateTime.parse(it).toLocalDate() }
    }.getOrNull()

    fun toLessonEntity(orderIndex: Int, now: OffsetDateTime = OffsetDateTime.now()): LessonEntity {
        val startParsed = runCatching { startAt?.let { OffsetDateTime.parse(it) } }.getOrNull()
        val finishParsed = runCatching { finishAt?.let { OffsetDateTime.parse(it) } }.getOrNull()

        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        val startStr = startParsed?.format(timeFmt) ?: startAt?.drop(11)?.take(5) ?: "--:--"
        val endStr = finishParsed?.format(timeFmt) ?: finishAt?.drop(11)?.take(5) ?: "--:--"
        val dateIso = startParsed?.toLocalDate()?.toString() ?: startAt?.take(10).orEmpty()

        val isCurrent = !cancelled && startParsed != null && finishParsed != null &&
            !now.isBefore(startParsed) && !now.isAfter(finishParsed)

        val subtitle = when {
            cancelled -> "ОТМЕНЁН"
            replaced -> "ЗАМЕНА · ${roomName ?: "Урок"}"
            !roomName.isNullOrBlank() -> roomName
            source == "EC" -> "Внеурочная деятельность"
            else -> "Урок"
        }

        val hwText = homework?.descriptions.orEmpty()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" · ")

        return LessonEntity(
            id = id,
            orderIndex = orderIndex,
            subject = (subjectName ?: "УРОК").uppercase(),
            teacher = subtitle,
            room = roomNumber?.takeIf { it.isNotBlank() } ?: "—",
            startTime = startStr,
            endTime = endStr,
            isCurrent = isCurrent,
            dateIso = dateIso,
            homeworkText = hwText
        )
    }
}

// --- /api/family/web/v1/homeworks ---

data class HomeworksResponseDto(
    @SerializedName("payload") val payload: List<MosregHomeworkDto>? = emptyList()
)

data class MosregMaterialDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("type_name") val typeName: String? = null
)

data class MosregHomeworkDto(
    @SerializedName("homework_entry_student_id") val homeworkEntryStudentId: Long? = null,
    @SerializedName("homework_id") val homeworkId: Long? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("homework") val homework: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("is_done") val isDone: Boolean = false,
    @SerializedName("materials") val materials: List<MosregMaterialDto>? = null
) {
    fun toEntity(today: LocalDate = LocalDate.now()): HomeworkEntity {
        val mainText = homework?.trim()?.takeIf { it.isNotBlank() }
            ?: description?.trim()?.takeIf { it.isNotBlank() }
            ?: materials.orEmpty().mapNotNull { it.title?.trim() }.joinToString(", ")
                .ifBlank { "Задание с материалами на портале" }

        val parsedDate = runCatching { date?.let { LocalDate.parse(it) } }.getOrNull()
        val dueLabel = formatShortDate(parsedDate, today)
        val dueIso = parsedDate?.toString() ?: date?.take(10).orEmpty()
        val priority = parsedDate != null && !parsedDate.isBefore(today) &&
            !parsedDate.isAfter(today.plusDays(1))

        val materialsSummary = materials.orEmpty().mapNotNull { mat ->
            val t = mat.title?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val kind = mat.typeName?.trim()?.takeIf { it.isNotBlank() }
            if (kind != null) "• $kind: $t" else "• $t"
        }.joinToString("\n")

        return HomeworkEntity(
            id = homeworkEntryStudentId ?: homeworkId ?: 0L,
            subject = (subjectName ?: "ПРЕДМЕТ").uppercase(),
            task = mainText,
            dueDate = dueLabel,
            isDone = isDone,
            isPriority = priority,
            dueDateIso = dueIso,
            materialsText = materialsSummary
        )
    }
}

// --- /api/family/web/v1/marks ---

data class MarksResponseDto(
    @SerializedName("payload") val payload: List<MosregMarkDto>? = emptyList()
)

data class MosregMarkValueWrapperDto(
    @SerializedName("grade") val grade: MosregGradeDetailsDto? = null
)

data class MosregGradeDetailsDto(
    @SerializedName("five") val five: MosregGradeNumberDto? = null
)

data class MosregGradeNumberDto(
    @SerializedName("parsedValue") val parsedValue: Int? = null
)

data class MosregMarkDto(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("value") val value: String? = null,
    @SerializedName("values") val values: List<MosregMarkValueWrapperDto>? = null,
    @SerializedName("comment") val comment: String? = null,
    @SerializedName("weight") val weight: Int? = null,
    @SerializedName("control_form_name") val controlFormName: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("is_behavior_mark") val isBehaviorMark: Boolean = false
) {
    fun toEntityOrNull(
        fallbackSubjectName: String? = null,
        periodTitle: String = "",
        isCurrentPeriod: Boolean = true
    ): GradeEntity? {
        if (isBehaviorMark) return null
        val numericScore = value?.trim()?.toIntOrNull()
            ?: values?.firstOrNull()?.grade?.five?.parsedValue
            ?: return null

        val parsedDate = runCatching { date?.let { LocalDate.parse(it) } }.getOrNull()
        val dateLabel = parsedDate?.format(DateTimeFormatter.ofPattern("dd MMM", Locale("ru")))
            ?.uppercase()
            ?.replace(".", "")
            ?: date.orEmpty()

        val details = listOfNotNull(
            controlFormName?.trim()?.takeIf { it.isNotBlank() },
            comment?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifBlank { "Оценка" }

        return GradeEntity(
            id = id,
            subject = (subjectName ?: fallbackSubjectName ?: "ПРЕДМЕТ").uppercase(),
            score = numericScore,
            weight = "x${weight ?: 1}",
            dateLabel = dateLabel,
            comment = details,
            periodTitle = periodTitle,
            isCurrentPeriod = isCurrentPeriod,
            dateIso = parsedDate?.toString() ?: date.orEmpty()
        )
    }
}

// --- /api/family/web/v1/subject_marks ---

data class SubjectMarksResponseDto(
    @SerializedName("payload") val payload: List<MosregSubjectMarkDto>? = emptyList()
)

data class MosregTargetDto(
    @SerializedName("value") val value: Int? = null,
    @SerializedName("remain") val remain: Int? = null
)

data class MosregPeriodDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("start") val start: String? = null,
    @SerializedName("end") val end: String? = null,
    @SerializedName("start_iso") val startIso: String? = null,
    @SerializedName("end_iso") val endIso: String? = null,
    @SerializedName("value") val value: String? = null,
    @SerializedName("fixed_value") val fixedValue: String? = null,
    @SerializedName("dynamic") val dynamic: String? = null,
    @SerializedName("target") val target: MosregTargetDto? = null,
    @SerializedName("marks") val marks: List<MosregMarkDto>? = null
) {
    fun containsDate(today: LocalDate): Boolean {
        val s = runCatching { startIso?.let { LocalDate.parse(it) } }.getOrNull() ?: return false
        val e = runCatching { endIso?.let { LocalDate.parse(it) } }.getOrNull() ?: return false
        return !today.isBefore(s) && !today.isAfter(e)
    }
}

data class MosregSubjectMarkDto(
    @SerializedName("subject_id") val subjectId: Long = 0,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("average") val average: String? = null,
    @SerializedName("average_by_all") val averageByAll: String? = null,
    @SerializedName("dynamic") val dynamic: String? = null,
    @SerializedName("year_mark") val yearMark: String? = null,
    @SerializedName("periods") val periods: List<MosregPeriodDto>? = null
) {
    fun findActivePeriod(today: LocalDate = LocalDate.now()): MosregPeriodDto? {
        val periodList = periods.orEmpty()
        return periodList.firstOrNull { it.containsDate(today) }
            ?: periodList.lastOrNull { p ->
                val endParsed = runCatching { p.endIso?.let { LocalDate.parse(it) } }.getOrNull()
                val notEnded = endParsed == null || !today.isAfter(endParsed)
                p.fixedValue.isNullOrBlank() && notEnded
            }
    }

    fun toSummaryEntity(today: LocalDate = LocalDate.now()): SubjectSummaryEntity {
        val periodList = periods.orEmpty()
        val activePeriod = findActivePeriod(today)

        val periodTitle = if (activePeriod != null) {
            val range = listOfNotNull(activePeriod.start, activePeriod.end).joinToString("–")
            listOfNotNull(activePeriod.title, range.takeIf { it.isNotBlank() }).joinToString(" · ")
        } else {
            "Текущий триместр"
        }

        // Do not mix 1st trimester average into 2nd trimester if 2nd trimester has no period/marks yet
        val currentAvg = activePeriod?.value?.takeIf { it.isNotBlank() } ?: "—"

        val targetHint = activePeriod?.target?.let { tgt ->
            val v = tgt.value
            val r = tgt.remain
            if (v != null && r != null && r > 0) "До $v: ещё $r" else ""
        } ?: ""

        val currentMarksCsv = activePeriod?.marks.orEmpty()
            .mapNotNull { it.value?.trim()?.takeIf { v -> v.isNotBlank() } }
            .joinToString(",")

        val finalPeriods = periodList.filter { p ->
            p != activePeriod && (!p.fixedValue.isNullOrBlank() || !p.marks.isNullOrEmpty() || !p.value.isNullOrBlank())
        }
        val finalParts = finalPeriods.mapNotNull { p ->
            val shortTitle = p.title?.replace("Аттестационный период", "Период") ?: "Период"
            val markVal = p.fixedValue?.takeIf { it.isNotBlank() } ?: p.value?.takeIf { it.isNotBlank() }
            markVal?.let { "$shortTitle: $it" }
        }.toMutableList()
        if (!yearMark.isNullOrBlank()) {
            finalParts.add("Год: $yearMark")
        }

        val period1 = finalPeriods.firstOrNull { it.title?.contains("1") == true }
            ?: finalPeriods.firstOrNull()

        val latestFinal = yearMark?.takeIf { it.isNotBlank() }
            ?: period1?.fixedValue?.takeIf { it.isNotBlank() }
            ?: finalPeriods.lastOrNull()?.fixedValue?.takeIf { it.isNotBlank() }
            ?: ""

        val p1Avg = period1?.value.orEmpty()
        val p1MarksCsv = period1?.marks.orEmpty()
            .mapNotNull { it.value?.trim()?.takeIf { v -> v.isNotBlank() } }
            .joinToString(",")

        return SubjectSummaryEntity(
            subjectId = subjectId,
            subjectName = (subjectName ?: "ПРЕДМЕТ").uppercase(),
            currentPeriodTitle = periodTitle,
            currentAverage = currentAvg,
            averageByAll = averageByAll?.takeIf { it.isNotBlank() } ?: currentAvg,
            dynamic = activePeriod?.dynamic ?: "NONE",
            targetHint = targetHint,
            finalMarksSummary = finalParts.joinToString(" · "),
            currentMarksCsv = currentMarksCsv,
            latestFinalMark = latestFinal,
            period1Average = p1Avg,
            period1MarksCsv = p1MarksCsv
        )
    }

    fun toAllGradeEntities(today: LocalDate = LocalDate.now()): List<GradeEntity> {
        val subj = subjectName ?: "ПРЕДМЕТ"
        val activePeriod = findActivePeriod(today)
        return periods.orEmpty()
            .flatMap { period ->
                val isCurrent = activePeriod != null && period == activePeriod
                val pTitle = period.title.orEmpty()
                period.marks.orEmpty().mapNotNull { mark ->
                    mark.toEntityOrNull(
                        fallbackSubjectName = subj,
                        periodTitle = pTitle,
                        isCurrentPeriod = isCurrent
                    )
                }
            }
    }
}

private fun formatShortDate(date: LocalDate?, today: LocalDate): String {
    if (date == null) return "СКОРО"
    return when (date) {
        today -> "СЕГОДНЯ"
        today.plusDays(1) -> "ЗАВТРА"
        else -> date.format(DateTimeFormatter.ofPattern("dd MMM", Locale("ru")))
            .uppercase()
            .replace(".", "")
    }
}

// --- /api/family/web/v1/lesson_schedule_items/{lessonId} ---

data class MosregTeacherDto(
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("middle_name") val middleName: String? = null
) {
    fun fullName(): String = listOfNotNull(lastName, firstName, middleName)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .joinToString(" ")
}

data class MosregThemeDto(
    @SerializedName("title") val title: String? = null
)

data class MosregLessonContentDetailsDto(
    @SerializedName("theme") val theme: MosregThemeDto? = null,
    @SerializedName("lesson_topic") val lessonTopic: String? = null
)

data class MosregMaterialUrlDto(
    @SerializedName("url") val url: String? = null
)

data class MosregLessonMaterialItemDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("urls") val urls: List<MosregMaterialUrlDto>? = null
)

data class MosregLessonMaterialDto(
    @SerializedName("type_name") val typeName: String? = null,
    @SerializedName("action_name") val actionName: String? = null,
    @SerializedName("items") val items: List<MosregLessonMaterialItemDto>? = null
)

data class MosregLessonHomeworkDto(
    @SerializedName("homework") val homework: String? = null,
    @SerializedName("materials") val materials: List<MosregLessonMaterialDto>? = null,
    @SerializedName("is_done") val isDone: Boolean = false
)

data class MosregLessonDetailDto(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher") val teacher: MosregTeacherDto? = null,
    @SerializedName("room_number") val roomNumber: String? = null,
    @SerializedName("room_name") val roomName: String? = null,
    @SerializedName("building_name") val buildingName: String? = null,
    @SerializedName("begin_time") val beginTime: String? = null,
    @SerializedName("end_time") val endTime: String? = null,
    @SerializedName("comment") val comment: String? = null,
    @SerializedName("lesson_homeworks") val lessonHomeworks: List<MosregLessonHomeworkDto>? = null,
    @SerializedName("details") val details: MosregLessonContentDetailsDto? = null,
    @SerializedName("marks") val marks: List<MosregMarkDto>? = null
) {
    fun toDomain(fallback: LessonEntity): LessonDetailInfo {
        val teacherFull = teacher?.fullName()?.takeIf { it.isNotBlank() } ?: fallback.teacher
        val topic = details?.lessonTopic?.trim()?.takeIf { it.isNotBlank() }
            ?: details?.theme?.title?.trim()?.takeIf { it.isNotBlank() }
            ?: comment?.trim()?.takeIf { it.isNotBlank() }
            ?: ""

        val roomParts = listOfNotNull(
            roomName?.trim()?.takeIf { it.isNotBlank() },
            roomNumber?.trim()?.takeIf { it.isNotBlank() }?.let { "Каб. $it" }
        ).joinToString(" · ").ifBlank { "${fallback.teacher} · Каб. ${fallback.room}" }

        val hwTexts = lessonHomeworks.orEmpty()
            .mapNotNull { it.homework?.trim()?.takeIf { t -> t.isNotBlank() } }
            .ifEmpty {
                listOfNotNull(fallback.homeworkText.takeIf { it.isNotBlank() })
            }

        val materialLines = lessonHomeworks.orEmpty()
            .flatMap { it.materials.orEmpty() }
            .flatMap { mat ->
                val kind = mat.typeName?.trim()?.takeIf { it.isNotBlank() }
                mat.items.orEmpty().mapNotNull { item ->
                    val title = item.title?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val url = item.link?.takeIf { it.isNotBlank() }
                        ?: item.urls?.firstOrNull()?.url?.takeIf { it.isNotBlank() }
                    LessonMaterialUi(
                        label = if (kind != null) "$kind: $title" else title,
                        url = url
                    )
                }
            }

        val markItems = marks.orEmpty().mapNotNull { m ->
            val v = m.value?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val form = m.controlFormName?.trim()?.takeIf { it.isNotBlank() } ?: "Оценка"
            "$v ($form)"
        }

        return LessonDetailInfo(
            lesson = fallback,
            teacherFullName = teacherFull,
            roomFull = roomParts,
            topic = topic,
            homeworks = hwTexts,
            materials = materialLines,
            marks = markItems,
            isFromNetwork = true
        )
    }
}

data class LessonMaterialUi(
    val label: String,
    val url: String? = null
)

data class LessonDetailInfo(
    val lesson: LessonEntity,
    val teacherFullName: String,
    val roomFull: String,
    val topic: String,
    val homeworks: List<String>,
    val materials: List<LessonMaterialUi>,
    val marks: List<String>,
    val isFromNetwork: Boolean,
    /** Оценки из Room-таблицы grades, относящиеся к этому уроку (дата + предмет). */
    val lessonGrades: List<GradeEntity> = emptyList()
)

// --- /api/instantmessages/v1 ---

data class InstantMessageContextDto(
    @SerializedName("source_id") val sourceId: Int? = null,
    @SerializedName("source_name") val sourceName: String? = null,
    @SerializedName("event_id") val eventId: Int? = null,
    @SerializedName("event_name") val eventName: String? = null
)

data class InstantMessageDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("timestamp") val timestamp: Long? = null,
    @SerializedName("is_new") val isNew: Boolean? = null,
    @SerializedName("is_important") val isImportant: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("vcu_icon") val vcuIcon: String? = null,
    @SerializedName("context") val context: InstantMessageContextDto? = null
) {
    fun toEntityOrNull(): NotificationEventEntity? {
        val safeId = id?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return NotificationEventEntity(
            id = safeId,
            title = title?.trim().orEmpty().ifBlank { "Уведомление" },
            description = description?.trim().orEmpty(),
            timestamp = timestamp ?: 0L,
            createdAt = createdAt?.trim().orEmpty(),
            isNew = isNew == true,
            isImportant = isImportant == true,
            isReadLocal = false,
            sourceId = context?.sourceId ?: 0,
            eventId = context?.eventId ?: 0,
            icon = vcuIcon?.trim().orEmpty().ifBlank { "bell" }
        )
    }
}

private val instantMessagesGson = Gson()

fun parseInstantMessagesResponse(json: JsonElement?): List<NotificationEventEntity> {
    if (json == null || json.isJsonNull) return emptyList()
    val rawElements: List<JsonElement> = when {
        json.isJsonArray -> json.asJsonArray.toList()
        json.isJsonObject -> {
            val obj = json.asJsonObject
            // Sometimes API wraps in payload/items/response; otherwise uses numeric string keys {"0": {...}, "1": {...}}
            val nested = listOf("payload", "items", "response", "data")
                .firstNotNullOfOrNull { key -> obj.get(key)?.takeIf { it.isJsonArray || it.isJsonObject } }
            when {
                nested != null && nested.isJsonArray -> nested.asJsonArray.toList()
                nested != null && nested.isJsonObject -> nested.asJsonObject.entrySet().map { it.value }
                else -> obj.entrySet().map { it.value }
            }
        }
        else -> emptyList()
    }

    return rawElements.mapNotNull { elem ->
        if (!elem.isJsonObject) return@mapNotNull null
        runCatching {
            instantMessagesGson.fromJson(elem, InstantMessageDto::class.java)?.toEntityOrNull()
        }.getOrNull()
    }.sortedByDescending { it.timestamp }
}
