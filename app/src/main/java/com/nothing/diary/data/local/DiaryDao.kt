package com.nothing.diary.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    @Query("SELECT * FROM wall_posts ORDER BY isPinned DESC, id DESC")
    fun observeWallPosts(): Flow<List<WallPostEntity>>

    @Query("SELECT * FROM homework_items ORDER BY isDone ASC, isPriority DESC, id DESC")
    fun observeHomework(): Flow<List<HomeworkEntity>>

    @Query("SELECT * FROM lessons ORDER BY orderIndex ASC")
    fun observeLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM grades ORDER BY id DESC")
    fun observeGrades(): Flow<List<GradeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallPosts(posts: List<WallPostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallPost(post: WallPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeworkList(items: List<HomeworkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(item: HomeworkEntity)

    @Query("UPDATE homework_items SET isDone = :isDone WHERE id = :id")
    suspend fun setHomeworkDone(id: Long, isDone: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrades(grades: List<GradeEntity>)

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun countLessons(): Int

    @Query("DELETE FROM homework_items WHERE id = :id")
    suspend fun deleteHomeworkById(id: Long)

    @Query("DELETE FROM wall_posts WHERE id = :id")
    suspend fun deleteWallPostById(id: Long)

    @Query("UPDATE wall_posts SET isPinned = :isPinned WHERE id = :id")
    suspend fun setWallPostPinned(id: Long, isPinned: Boolean)

    @Query("SELECT * FROM subject_summaries ORDER BY subjectName ASC")
    fun observeSubjectSummaries(): Flow<List<SubjectSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectSummaries(items: List<SubjectSummaryEntity>)

    @Query("DELETE FROM subject_summaries")
    suspend fun clearSubjectSummaries()

    @Query("SELECT COUNT(*) FROM subject_summaries")
    suspend fun countSubjectSummaries(): Int

    @Query("DELETE FROM wall_posts")
    suspend fun clearWallPosts()

    @Query("DELETE FROM homework_items WHERE dueDateIso >= :fromIso AND dueDateIso <= :toIso")
    suspend fun deleteHomeworkInDateRange(fromIso: String, toIso: String)

    @Query("DELETE FROM homework_items")
    suspend fun clearHomework()

    @Query("DELETE FROM lessons WHERE dateIso >= :fromIso AND dateIso <= :toIso")
    suspend fun deleteLessonsInDateRange(fromIso: String, toIso: String)

    @Query("DELETE FROM lessons")
    suspend fun clearLessons()

    @Query("DELETE FROM grades")
    suspend fun clearGrades()

    @Query("SELECT * FROM lessons ORDER BY dateIso ASC, orderIndex ASC")
    suspend fun getAllLessonsSnapshot(): List<LessonEntity>

    @Query("SELECT * FROM homework_items")
    suspend fun getHomeworkSnapshot(): List<HomeworkEntity>

    @Query("SELECT * FROM grades ORDER BY id DESC")
    suspend fun getGradesSnapshot(): List<GradeEntity>

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun observeNotifications(): Flow<List<NotificationEventEntity>>

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    suspend fun getNotificationsSnapshot(): List<NotificationEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<NotificationEventEntity>)

    @Query("UPDATE notifications SET isReadLocal = 1, isNew = 0 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE notifications SET isReadLocal = 1, isNew = 0")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()
}
