package com.nothing.diary.data.remote

import com.google.gson.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

interface DiaryApi {

    @GET("api/family/web/v1/profile")
    suspend fun getProfile(): ProfileResponseDto

    @GET("api/family/web/v1/lesson_schedule_items/{lessonId}")
    suspend fun getLessonDetails(
        @Path("lessonId") lessonId: Long,
        @Query("student_id") studentId: String,
        @Query("type") type: String = "OO",
        @Query("person_id") personId: String? = null
    ): MosregLessonDetailDto

    @GET("diary/")
    suspend fun touchDiaryPage(): Response<ResponseBody>

    @GET("api/eventcalendar/v1/api/events")
    suspend fun getEvents(
        @Query("person_ids") personId: String,
        @Query("begin_date") beginDate: String,
        @Query("end_date") endDate: String,
        @Query("expand") expand: String = "marks,homework,absence_reason_id,health_status,nonattendance_reason_id",
        @Query("source_types") sourceTypes: String = "PLAN,AE,EC,EVENTS,AFISHA,ORGANIZER,OLYMPIAD,PROF"
    ): EventsResponseDto

    @GET("api/eventcalendar/v1/api/events")
    suspend fun getEventsMobile(
        @Query("person_ids") personId: String,
        @Query("begin_date") beginDate: String,
        @Query("end_date") endDate: String,
        @Query("expand") expand: String = "marks,homework,absence_reason_id,health_status,nonattendance_reason_id",
        @Header("X-Mes-Subsystem") subSystem: String = "familymp",
        @Header("Client-Type") clientType: String = "diary-mobile",
        @Header("X-Mes-Role") role: String = "student"
    ): EventsResponseDto

    @GET("api/family/web/v1/homeworks")
    suspend fun getHomeworks(
        @Query("from") fromDate: String,
        @Query("to") toDate: String,
        @Query("student_id") studentId: String
    ): HomeworksResponseDto

    @GET("api/family/web/v1/marks")
    suspend fun getMarks(
        @Query("student_id") studentId: String,
        @Query("from") fromDate: String,
        @Query("to") toDate: String,
        @Query("with_behavior_marks") withBehaviorMarks: Boolean = true
    ): MarksResponseDto

    @GET("api/family/web/v1/subject_marks")
    suspend fun getSubjectMarks(
        @Query("student_id") studentId: String
    ): SubjectMarksResponseDto

    @Headers(
        "X-mes-subsystem: passportweb",
        "Referer: https://authedu.mosreg.ru/passport/notifications"
    )
    @GET("api/instantmessages/v1")
    suspend fun getInstantMessages(
        @Query("page") page: Int = 0,
        @Query("npp") npp: Int = 20
    ): JsonElement
}
