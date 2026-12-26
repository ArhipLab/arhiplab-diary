package com.nothing.diary.ui.main

import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nothing.diary.BuildConfig
import com.nothing.diary.data.local.AppThemeMode
import com.nothing.diary.data.local.AttendanceStatus
import com.nothing.diary.data.local.GradeEntity
import com.nothing.diary.data.local.HomeworkEntity
import com.nothing.diary.data.local.LessonEntity
import com.nothing.diary.data.local.NotificationEventEntity
import com.nothing.diary.data.local.SessionManager
import com.nothing.diary.data.local.StarostaStorage
import com.nothing.diary.data.local.StarostaStudent
import com.nothing.diary.data.local.SubjectSummaryEntity
import com.nothing.diary.data.local.WallPostEntity
import com.nothing.diary.data.repository.DiaryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.coroutines.resume

internal fun GradeEntity.matchesLesson(lesson: LessonEntity): Boolean {
    val dayIso = lesson.dateIso.trim()
    if (dayIso.isBlank()) return false
    return dateIso.trim() == dayIso && subject.trim().lowercase() == lesson.subject.trim().lowercase()
}

enum class MainTab(val label: String, val shortLabel: String) {
    WALL("Стена", "СТЕНА"),
    HOMEWORK("ДЗ", "ДЗ"),
    LESSONS("Уроки", "УРОКИ"),
    GRADES("Оценки", "ОЦЕНКИ"),
    STAROSTA("Староста", "КЛАСС");

    companion object {
        val visibleTabs: List<MainTab>
            get() = if (BuildConfig.ENABLE_STAROSTA) entries else entries.filter { it != STAROSTA }
    }
}

class MainViewModel(
    private val repository: DiaryRepository,
    private val sessionManager: SessionManager,
    private val starostaStorage: StarostaStorage
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.WALL)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    val starostaStudents: StateFlow<List<StarostaStudent>> = starostaStorage.students

    fun setStarostaStatus(id: String, status: AttendanceStatus) = starostaStorage.setStatus(id, status)
    fun cycleStarostaStatus(id: String) = starostaStorage.cycleStatus(id)
    fun addStarostaStudents(rawInput: String) = starostaStorage.addStudentsFromInput(rawInput)
    fun removeStarostaStudent(id: String) = starostaStorage.removeStudent(id)
    fun markAllStarostaPresent() = starostaStorage.markAllPresent()

    val themeMode: StateFlow<AppThemeMode> = sessionManager.themeMode

    fun setThemeMode(mode: AppThemeMode) {
        sessionManager.setThemeMode(mode)
    }

    val newYearVibe: StateFlow<Boolean> = sessionManager.newYearVibe

    fun setNewYearVibeEnabled(enabled: Boolean) {
        sessionManager.setNewYearVibeEnabled(enabled)
    }

    private val _studentClass = MutableStateFlow(sessionManager.getClassName().orEmpty())
    val studentClass: StateFlow<String> = _studentClass.asStateFlow()

    private val _selectedLessonDate = MutableStateFlow(
        LocalDate.now().let { if (it.dayOfWeek == DayOfWeek.SUNDAY) it.plusDays(1) else it }
    )
    val selectedLessonDate: StateFlow<LocalDate> = _selectedLessonDate.asStateFlow()

    private val _selectedHomeworkDate = MutableStateFlow(
        LocalDate.now().let { if (it.dayOfWeek == DayOfWeek.SUNDAY) it.plusDays(1) else it }
    )
    val selectedHomeworkDate: StateFlow<LocalDate> = _selectedHomeworkDate.asStateFlow()

    private val _showAllHomeworkInWeek = MutableStateFlow(false)
    val showAllHomeworkInWeek: StateFlow<Boolean> = _showAllHomeworkInWeek.asStateFlow()

    private val _selectedGradesDate = MutableStateFlow(
        LocalDate.now().let { if (it.dayOfWeek == DayOfWeek.SUNDAY) it.minusDays(2) else it }
    )
    val selectedGradesDate: StateFlow<LocalDate> = _selectedGradesDate.asStateFlow()

    private val _showAllGradesInWeek = MutableStateFlow(true)
    val showAllGradesInWeek: StateFlow<Boolean> = _showAllGradesInWeek.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _selectedLessonDetail = MutableStateFlow<com.nothing.diary.data.remote.LessonDetailInfo?>(null)
    val selectedLessonDetail: StateFlow<com.nothing.diary.data.remote.LessonDetailInfo?> = _selectedLessonDetail.asStateFlow()

    private val _isLoadingLessonDetail = MutableStateFlow(false)
    val isLoadingLessonDetail: StateFlow<Boolean> = _isLoadingLessonDetail.asStateFlow()

    private val _statusBanner = MutableStateFlow(
        if (sessionManager.isDemoMode()) "OFFLINE // DEMO CACHE" else "ROOM CACHE READY"
    )
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _syncDiagnostics = MutableStateFlow("Синхронизация ещё не запускалась.")
    val syncDiagnostics: StateFlow<String> = _syncDiagnostics.asStateFlow()

    val wallPosts: StateFlow<List<WallPostEntity>> = repository.wallPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homework: StateFlow<List<HomeworkEntity>> = repository.homework
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lessons: StateFlow<List<LessonEntity>> = repository.lessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val grades: StateFlow<List<GradeEntity>> = repository.grades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subjectSummaries: StateFlow<List<SubjectSummaryEntity>> = repository.subjectSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notifications: StateFlow<List<NotificationEventEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repository.notifications
        .map { list -> list.count { !it.isReadLocal } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _isLoadingNotifications = MutableStateFlow(false)
    val isLoadingNotifications: StateFlow<Boolean> = _isLoadingNotifications.asStateFlow()

    private val _notificationsError = MutableStateFlow<String?>(null)
    val notificationsError: StateFlow<String?> = _notificationsError.asStateFlow()

    private val _canLoadMoreNotifications = MutableStateFlow(true)
    val canLoadMoreNotifications: StateFlow<Boolean> = _canLoadMoreNotifications.asStateFlow()

    private var notificationsPage = 0

    init {
        viewModelScope.launch {
            repository.ensureMockSeeded()
            if (!sessionManager.isDemoMode()) {
                sync()
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun selectLessonDate(date: LocalDate) {
        val prevMonday = _selectedLessonDate.value.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val newMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        _selectedLessonDate.value = date
        if (newMonday != prevMonday) {
            syncWeekFor(date)
        }
    }

    fun shiftLessonWeek(deltaWeeks: Long) {
        val nextDate = _selectedLessonDate.value.plusWeeks(deltaWeeks)
        _selectedLessonDate.value = nextDate
        syncWeekFor(nextDate)
    }

    fun selectHomeworkDate(date: LocalDate) {
        val prevMonday = _selectedHomeworkDate.value.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val newMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        _selectedHomeworkDate.value = date
        _showAllHomeworkInWeek.value = false
        if (newMonday != prevMonday) {
            syncWeekFor(date)
        }
    }

    fun toggleShowAllHomeworkInWeek() {
        _showAllHomeworkInWeek.value = !_showAllHomeworkInWeek.value
    }

    fun shiftHomeworkWeek(deltaWeeks: Long) {
        val nextDate = _selectedHomeworkDate.value.plusWeeks(deltaWeeks)
        _selectedHomeworkDate.value = nextDate
        syncWeekFor(nextDate)
    }

    fun selectGradesDate(date: LocalDate) {
        _selectedGradesDate.value = date
        _showAllGradesInWeek.value = false
    }

    fun toggleShowAllGradesInWeek() {
        _showAllGradesInWeek.value = !_showAllGradesInWeek.value
    }

    fun shiftGradesWeek(deltaWeeks: Long) {
        _selectedGradesDate.value = _selectedGradesDate.value.plusWeeks(deltaWeeks)
    }

    private fun syncWeekFor(date: LocalDate) {
        if (sessionManager.isDemoMode()) return
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        viewModelScope.launch {
            _isSyncing.value = true
            val report = repository.syncWeek(monday)
            _studentClass.value = sessionManager.getClassName().orEmpty()
            _statusBanner.value = report.banner
            _syncDiagnostics.value = report.details
            _isSyncing.value = false
        }
    }

    fun sync() {
        viewModelScope.launch {
            _isSyncing.value = true
            val monday = _selectedLessonDate.value
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val report = repository.syncFromRemote(weekStart = monday)
            _studentClass.value = sessionManager.getClassName().orEmpty()
            _statusBanner.value = report.banner
            _syncDiagnostics.value = report.details
            _isSyncing.value = false
        }
    }

    fun toggleHomework(item: HomeworkEntity) {
        viewModelScope.launch {
            repository.toggleHomeworkDone(item.id, item.isDone)
        }
    }

    fun addHomework(subject: String, task: String, dueDate: String) {
        if (subject.isBlank() || task.isBlank()) return
        viewModelScope.launch {
            repository.addHomework(
                subject = subject,
                task = task,
                dueDate = dueDate,
                dueDateIso = _selectedHomeworkDate.value.toString()
            )
            _selectedTab.value = MainTab.HOMEWORK
        }
    }

    fun addWallPost(title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            repository.addWallPost(title, body)
            _selectedTab.value = MainTab.WALL
        }
    }

    fun deleteHomework(id: Long) {
        viewModelScope.launch {
            repository.deleteHomework(id)
        }
    }

    fun deleteWallPost(id: Long) {
        viewModelScope.launch {
            repository.deleteWallPost(id)
        }
    }

    fun toggleWallPostPinned(post: WallPostEntity) {
        viewModelScope.launch {
            repository.toggleWallPostPinned(post.id, post.isPinned)
        }
    }

    fun openLessonDetail(lesson: LessonEntity) {
        val localGrades = grades.value.filter { it.matchesLesson(lesson) }
        _selectedLessonDetail.value = com.nothing.diary.data.remote.LessonDetailInfo(
            lesson = lesson,
            teacherFullName = lesson.teacher,
            roomFull = "${lesson.teacher} · Каб. ${lesson.room}",
            topic = "",
            homeworks = listOfNotNull(lesson.homeworkText.takeIf { it.isNotBlank() }),
            materials = emptyList(),
            marks = emptyList(),
            isFromNetwork = false,
            lessonGrades = localGrades
        )
        _isLoadingLessonDetail.value = true
        viewModelScope.launch {
            val detail = repository.fetchLessonDetail(lesson)
            val freshGrades = runCatching { repository.getGradesForLesson(lesson) }
                .getOrDefault(localGrades)
            if (_selectedLessonDetail.value?.lesson?.id == lesson.id) {
                _selectedLessonDetail.value = detail.copy(lessonGrades = freshGrades)
            }
            _isLoadingLessonDetail.value = false
        }
    }

    fun dismissLessonDetail() {
        _selectedLessonDetail.value = null
        _isLoadingLessonDetail.value = false
    }

    fun refreshNotifications() {
        if (_isLoadingNotifications.value) return
        viewModelScope.launch {
            _isLoadingNotifications.value = true
            _notificationsError.value = null
            notificationsPage = 0
            repository.refreshNotifications(page = 0, npp = 20)
                .onSuccess { count ->
                    _canLoadMoreNotifications.value = !sessionManager.isDemoMode() && count >= 20
                }
                .onFailure { err ->
                    _notificationsError.value = err.message ?: err.javaClass.simpleName
                }
            _isLoadingNotifications.value = false
        }
    }

    fun loadMoreNotifications() {
        if (_isLoadingNotifications.value || !_canLoadMoreNotifications.value || sessionManager.isDemoMode()) return
        viewModelScope.launch {
            _isLoadingNotifications.value = true
            _notificationsError.value = null
            val nextPage = notificationsPage + 1
            repository.refreshNotifications(page = nextPage, npp = 20)
                .onSuccess { count ->
                    notificationsPage = nextPage
                    _canLoadMoreNotifications.value = count >= 20
                }
                .onFailure { err ->
                    _notificationsError.value = err.message ?: err.javaClass.simpleName
                }
            _isLoadingNotifications.value = false
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _isSyncing.value = true
            _selectedLessonDetail.value = null
            _studentClass.value = ""
            repository.clearAllLocalData()
            withContext(Dispatchers.Main) {
                runCatching {
                    WebStorage.getInstance().deleteAllData()
                }
                val cookieManager = CookieManager.getInstance()
                suspendCancellableCoroutine<Unit> { cont ->
                    cookieManager.removeAllCookies {
                        cookieManager.flush()
                        if (cont.isActive) cont.resume(Unit)
                    }
                }
                cookieManager.removeSessionCookies(null)
                cookieManager.flush()
            }
            _isSyncing.value = false
            onLoggedOut()
        }
    }

    class Factory(
        private val repository: DiaryRepository,
        private val sessionManager: SessionManager,
        private val starostaStorage: StarostaStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, sessionManager, starostaStorage) as T
        }
    }
}
