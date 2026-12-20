package com.nothing.diary.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wall_posts")
data class WallPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val author: String,
    val roleTag: String,
    val title: String,
    val body: String,
    val timestampLabel: String,
    val isPinned: Boolean = false
)

@Entity(tableName = "homework_items")
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val task: String,
    val dueDate: String,
    val isDone: Boolean = false,
    val isPriority: Boolean = false,
    val dueDateIso: String = "",
    val materialsText: String = ""
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderIndex: Int,
    val subject: String,
    val teacher: String,
    val room: String,
    val startTime: String,
    val endTime: String,
    val isCurrent: Boolean = false,
    val dateIso: String = "",
    val homeworkText: String = ""
)

@Entity(tableName = "grades")
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val score: Int,
    val weight: String,
    val dateLabel: String,
    val comment: String,
    val periodTitle: String = "",
    val isCurrentPeriod: Boolean = true,
    val dateIso: String = ""
)

@Entity(tableName = "subject_summaries")
data class SubjectSummaryEntity(
    @PrimaryKey val subjectId: Long,
    val subjectName: String,
    val currentPeriodTitle: String,
    val currentAverage: String,
    val averageByAll: String,
    val dynamic: String,
    val targetHint: String,
    val finalMarksSummary: String,
    val currentMarksCsv: String,
    val latestFinalMark: String,
    val period1Average: String = "",
    val period1MarksCsv: String = ""
)

@Entity(tableName = "notifications")
data class NotificationEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val timestamp: Long,
    val createdAt: String,
    val isNew: Boolean = false,
    val isImportant: Boolean = false,
    val isReadLocal: Boolean = false,
    val sourceId: Int = 0,
    val eventId: Int = 0,
    val icon: String = "bell"
)
