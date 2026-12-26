package com.nothing.diary.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import android.widget.Toast
import com.nothing.diary.BuildConfig
import com.nothing.diary.data.local.AppLogger
import com.nothing.diary.data.local.AppThemeMode
import com.nothing.diary.data.local.LessonEntity
import com.nothing.diary.data.local.NotificationEventEntity
import com.nothing.diary.data.remote.LessonDetailInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nothing.diary.ui.common.LegalDocDialog
import com.nothing.diary.ui.common.LegalDocType
import com.nothing.diary.ui.theme.DotMatrixClock
import com.nothing.diary.ui.theme.NothingBlack
import com.nothing.diary.ui.theme.NothingBorder
import com.nothing.diary.ui.theme.NothingMuted
import com.nothing.diary.ui.theme.NothingOffWhite
import com.nothing.diary.ui.theme.NothingRed
import com.nothing.diary.ui.theme.NothingSurface
import com.nothing.diary.ui.theme.NothingSurfaceElevated
import com.nothing.diary.ui.theme.NothingWhite
import com.nothing.diary.ui.theme.NewYearHeaderAccent
import com.nothing.diary.ui.theme.NewYearGarland
import com.nothing.diary.ui.theme.SnowfallOverlay
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private enum class QuickAddMode(val label: String) {
    HOMEWORK("ДЗ"),
    WALL("СТЕНА")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onLoggedOut: () -> Unit
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedLessonDate by viewModel.selectedLessonDate.collectAsStateWithLifecycle()
    val selectedHomeworkDate by viewModel.selectedHomeworkDate.collectAsStateWithLifecycle()
    val showAllHomeworkInWeek by viewModel.showAllHomeworkInWeek.collectAsStateWithLifecycle()
    val selectedGradesDate by viewModel.selectedGradesDate.collectAsStateWithLifecycle()
    val showAllGradesInWeek by viewModel.showAllGradesInWeek.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val selectedLessonDetail by viewModel.selectedLessonDetail.collectAsStateWithLifecycle()
    val isLoadingLessonDetail by viewModel.isLoadingLessonDetail.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val syncDiagnostics by viewModel.syncDiagnostics.collectAsStateWithLifecycle()
    val studentClass by viewModel.studentClass.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val newYearVibe by viewModel.newYearVibe.collectAsStateWithLifecycle()

    val wallPosts by viewModel.wallPosts.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    val grades by viewModel.grades.collectAsStateWithLifecycle()
    val subjectSummaries by viewModel.subjectSummaries.collectAsStateWithLifecycle()
    val starostaStudents by viewModel.starostaStudents.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val isLoadingNotifications by viewModel.isLoadingNotifications.collectAsStateWithLifecycle()
    val notificationsError by viewModel.notificationsError.collectAsStateWithLifecycle()
    val canLoadMoreNotifications by viewModel.canLoadMoreNotifications.collectAsStateWithLifecycle()

    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showLogsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    val appContext = LocalContext.current

    Scaffold(
        containerColor = NothingBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NothingBlack)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDiagnosticsDialog = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(NothingRed)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val headerBanner = if (studentClass.isNotBlank()) {
                            "$studentClass · $statusBanner ⓘ"
                        } else {
                            "$statusBanner ⓘ"
                        }
                        Text(
                            text = headerBanner,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            color = NothingMuted,
                            maxLines = 1
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.sync() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Обновить",
                                tint = NothingWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Настройки",
                                tint = NothingWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        IconButton(
                            onClick = {
                                showNotificationsSheet = true
                                viewModel.refreshNotifications()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Уведомления",
                                    tint = NothingWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (unreadNotificationsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(NothingBlack)
                                            .padding(1.dp)
                                            .clip(CircleShape)
                                            .background(NothingRed)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DotMatrixClock(
                    dotSize = 4.dp,
                    dotSpacing = 2.5.dp,
                    onFiveTaps = { showLogsSheet = true }
                )

                Spacer(modifier = Modifier.height(10.dp))

                LiveLessonTimerBanner(
                    lessons = lessons,
                    onJumpToLessons = { viewModel.selectTab(MainTab.LESSONS) }
                )

                if (isSyncing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        color = NothingRed,
                        trackColor = NothingSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }

                if (newYearVibe) {
                    Spacer(modifier = Modifier.height(6.dp))
                    NewYearGarland(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                    )
                }
            }
        },
        bottomBar = {
            NothingBottomBar(
                selectedTab = selectedTab,
                onSelectTab = viewModel::selectTab,
                onAddClick = { showQuickAddSheet = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NothingBlack)
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enterOffset = { width: Int -> if (forward) width / 6 else -width / 6 }
                    val exitOffset = { width: Int -> if (forward) -width / 8 else width / 8 }
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                        initialOffsetX = enterOffset
                    ) + fadeIn(animationSpec = tween(durationMillis = 220))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            targetOffsetX = exitOffset
                        ) + fadeOut(animationSpec = tween(durationMillis = 160)))
                },
                label = "MainTabTransition"
            ) { tab ->
                when (tab) {
                    MainTab.WALL -> WallTabContent(
                        posts = wallPosts,
                        onTogglePinPost = viewModel::toggleWallPostPinned,
                        onDeletePost = viewModel::deleteWallPost
                    )
                    MainTab.HOMEWORK -> HomeworkTabContent(
                        items = homework,
                        selectedDate = selectedHomeworkDate,
                        showAllWeek = showAllHomeworkInWeek,
                        onSelectDate = viewModel::selectHomeworkDate,
                        onToggleShowAllWeek = viewModel::toggleShowAllHomeworkInWeek,
                        onShiftWeek = viewModel::shiftHomeworkWeek,
                        onToggleDone = viewModel::toggleHomework,
                        onDeleteHomework = viewModel::deleteHomework
                    )
                    MainTab.LESSONS -> LessonsTabContent(
                        lessons = lessons,
                        grades = grades,
                        selectedDate = selectedLessonDate,
                        onSelectDate = viewModel::selectLessonDate,
                        onShiftWeek = viewModel::shiftLessonWeek,
                        onLessonClick = viewModel::openLessonDetail
                    )
                    MainTab.GRADES -> GradesTabContent(
                        grades = grades,
                        subjectSummaries = subjectSummaries,
                        selectedDate = selectedGradesDate,
                        showAllWeek = showAllGradesInWeek,
                        onSelectDate = viewModel::selectGradesDate,
                        onToggleShowAllWeek = viewModel::toggleShowAllGradesInWeek,
                        onShiftWeek = viewModel::shiftGradesWeek
                    )
                    MainTab.STAROSTA -> StarostaTabContent(
                        students = starostaStudents,
                        onSetStatus = viewModel::setStarostaStatus,
                        onCycleStatus = viewModel::cycleStarostaStatus,
                        onAddStudents = viewModel::addStarostaStudents,
                        onRemoveStudent = viewModel::removeStarostaStudent,
                        onMarkAllPresent = viewModel::markAllStarostaPresent
                    )
                }
            }
            if (newYearVibe) {
                SnowfallOverlay(modifier = Modifier.fillMaxSize())
            }
        }
    }

    selectedLessonDetail?.let { detail ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissLessonDetail,
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            LessonDetailSheetContent(
                detail = detail,
                isLoading = isLoadingLessonDetail
            )
        }
    }

    if (showLogsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLogsSheet = false },
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            DevLogsSheetContent(
                syncDiagnostics = syncDiagnostics,
                roomStats = "lessons=${lessons.size} | hw=${homework.size} | grades=${grades.size} | subj=${subjectSummaries.size}",
                onClose = { showLogsSheet = false }
            )
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            NotificationsSheetContent(
                items = notifications,
                unreadCount = unreadNotificationsCount,
                isLoading = isLoadingNotifications,
                errorText = notificationsError,
                canLoadMore = canLoadMoreNotifications,
                onRefresh = viewModel::refreshNotifications,
                onLoadMore = viewModel::loadMoreNotifications,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead
            )
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            SettingsSheetContent(
                themeMode = themeMode,
                onSelectTheme = viewModel::setThemeMode,
                newYearVibe = newYearVibe,
                onToggleNewYearVibe = viewModel::setNewYearVibeEnabled,
                onLogoutClick = {
                    showSettingsSheet = false
                    showLogoutConfirm = true
                },
                onClose = { showSettingsSheet = false }
            )
        }
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            containerColor = NothingSurface,
            titleContentColor = NothingWhite,
            textContentColor = NothingOffWhite,
            title = {
                Text(
                    text = "ДИАГНОСТИКА СИНКА",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Text(
                    text = syncDiagnostics,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiagnosticsDialog = false
                        viewModel.sync()
                    }
                ) {
                    Text(
                        text = "ПОВТОРИТЬ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = NothingWhite
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) {
                    Text(
                        text = "ЗАКРЫТЬ",
                        fontFamily = FontFamily.Monospace,
                        color = NothingMuted
                    )
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = NothingSurface,
            titleContentColor = NothingWhite,
            textContentColor = NothingOffWhite,
            title = {
                Text(
                    text = "ВЫЙТИ ИЗ АККАУНТА?",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Text(
                    text = "Сессия Мосрег + Госуслуги (WebView cookies), токены, уведомления и весь локальный кэш будут полностью удалены.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        val nm = appContext.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                        nm?.cancelAll()
                        viewModel.logout(onLoggedOut)
                    }
                ) {
                    Text(
                        text = "ВЫЙТИ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = NothingRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(
                        text = "ОТМЕНА",
                        fontFamily = FontFamily.Monospace,
                        color = NothingMuted
                    )
                }
            }
        )
    }

    if (showQuickAddSheet) {
        val defaultMode = when (selectedTab) {
            MainTab.WALL -> QuickAddMode.WALL
            else -> QuickAddMode.HOMEWORK
        }
        ModalBottomSheet(
            onDismissRequest = { showQuickAddSheet = false },
            containerColor = NothingSurface,
            contentColor = NothingWhite
        ) {
            QuickAddSheetContent(
                initialMode = defaultMode,
                onAddHomework = { subject, task, due ->
                    viewModel.addHomework(subject, task, due)
                    showQuickAddSheet = false
                },
                onAddWallPost = { title, body ->
                    viewModel.addWallPost(title, body)
                    showQuickAddSheet = false
                }
            )
        }
    }
}

@Composable
private fun NothingBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(NothingBlack)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val dotColor = NothingWhite.copy(alpha = 0.06f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 8.dp.toPx()
                    val radius = 0.9.dp.toPx()
                    var x = step * 0.75f
                    while (x < size.width - step * 0.5f) {
                        var y = step * 0.75f
                        while (y < size.height - step * 0.5f) {
                            drawCircle(
                                color = dotColor,
                                radius = radius,
                                center = Offset(x, y)
                            )
                            y += step
                        }
                        x += step
                    }
                }

                val density = LocalDensity.current
                val haptic = LocalHapticFeedback.current
                val currentSelectedTab by rememberUpdatedState(selectedTab)
                var isDragging by remember { mutableStateOf(false) }
                var dragOffsetPx by remember { mutableFloatStateOf(0f) }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                ) {
                    val tabs = remember { MainTab.visibleTabs }
                    val tabWidth = maxWidth / tabs.size
                    val tabWidthPx = with(density) { tabWidth.toPx() }
                    val maxOffsetPx = tabWidthPx * (tabs.size - 1)
                    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

                    val animatedOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "BottomBarPillOffset"
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.05f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "BottomBarPillScale"
                    )
                    val activeOffset = if (isDragging) {
                        with(density) { dragOffsetPx.toDp() }
                    } else {
                        animatedOffset
                    }

                    // Outlined subtle pill behind active tab (tracks finger during drag like iOS)
                    Box(
                        modifier = Modifier
                            .offset(x = activeOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .scale(pillScale)
                            .clip(RoundedCornerShape(26.dp))
                            .background(NothingWhite.copy(alpha = if (isDragging) 0.12f else 0.07f))
                            .border(
                                width = 1.dp,
                                color = NothingWhite.copy(alpha = if (isDragging) 0.28f else 0.16f),
                                shape = RoundedCornerShape(26.dp)
                            )
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(tabs.size, tabWidthPx) {
                                detectHorizontalDragGestures(
                                    onDragStart = { startOffset ->
                                        isDragging = true
                                        dragOffsetPx = (startOffset.x - tabWidthPx / 2f)
                                            .coerceIn(0f, maxOffsetPx)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx = (dragOffsetPx + dragAmount)
                                            .coerceIn(0f, maxOffsetPx)
                                        val hoveredIndex = ((dragOffsetPx + tabWidthPx / 2f) / tabWidthPx)
                                            .toInt()
                                            .coerceIn(0, tabs.lastIndex)
                                        val targetTab = tabs[hoveredIndex]
                                        if (targetTab != currentSelectedTab) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(targetTab)
                                        }
                                    },
                                    onDragEnd = { isDragging = false },
                                    onDragCancel = { isDragging = false }
                                )
                            }
                    ) {
                    tabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) NothingWhite else NothingMuted,
                            animationSpec = tween(durationMillis = 200),
                            label = "TabContentColor"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "TabIconScale"
                        )
                        val icon: ImageVector = when (tab) {
                            MainTab.WALL -> Icons.Default.Forum
                            MainTab.HOMEWORK -> Icons.Default.Checklist
                            MainTab.LESSONS -> Icons.Default.Schedule
                            MainTab.GRADES -> Icons.Default.Grade
                            MainTab.STAROSTA -> Icons.Default.Groups
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(iconScale)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.shortLabel,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                fontSize = if (tabs.size > 4) 9.sp else 10.sp,
                                letterSpacing = if (tabs.size > 4) 0.3.sp else 0.6.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = contentColor
                            )
                        }
                    }
                }
            }
            }
        }

        // Accent '+' button
        Surface(
            color = NothingWhite,
            shape = CircleShape,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(onClick = onAddClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Добавить",
                    tint = NothingBlack,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAddSheetContent(
    initialMode: QuickAddMode,
    onAddHomework: (subject: String, task: String, dueDate: String) -> Unit,
    onAddWallPost: (title: String, body: String) -> Unit
) {
    var mode by remember { mutableStateOf(initialMode) }
    var firstField by remember { mutableStateOf("") }
    var secondField by remember { mutableStateOf("") }
    var thirdField by remember { mutableStateOf("ЗАВТРА") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "БЫСТРОЕ ДОБАВЛЕНИЕ // ROOM",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.5.sp,
            color = NothingWhite
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuickAddMode.entries.forEach { item ->
                SheetModeChip(
                    label = item.label,
                    selected = mode == item,
                    onClick = {
                        mode = item
                        thirdField = if (item == QuickAddMode.HOMEWORK) "ЗАВТРА" else ""
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = firstField,
            onValueChange = { firstField = it },
            singleLine = true,
            label = {
                Text(
                    when (mode) {
                        QuickAddMode.HOMEWORK -> "Предмет (напр. ФИЗИКА)"
                        QuickAddMode.WALL -> "Заголовок поста"
                    },
                    color = NothingMuted
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = NothingWhite,
                unfocusedTextColor = NothingOffWhite,
                focusedBorderColor = NothingWhite,
                unfocusedBorderColor = NothingBorder,
                cursorColor = NothingRed
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = secondField,
            onValueChange = { secondField = it },
            minLines = 2,
            label = {
                Text(
                    when (mode) {
                        QuickAddMode.HOMEWORK -> "Задание"
                        QuickAddMode.WALL -> "Текст заметки"
                    },
                    color = NothingMuted
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = NothingWhite,
                unfocusedTextColor = NothingOffWhite,
                focusedBorderColor = NothingWhite,
                unfocusedBorderColor = NothingBorder,
                cursorColor = NothingRed
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (mode == QuickAddMode.HOMEWORK) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = thirdField,
                onValueChange = { thirdField = it },
                singleLine = true,
                label = {
                    Text(
                        "Срок (напр. ПЯТНИЦА)",
                        color = NothingMuted
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NothingWhite,
                    unfocusedTextColor = NothingOffWhite,
                    focusedBorderColor = NothingWhite,
                    unfocusedBorderColor = NothingBorder,
                    cursorColor = NothingRed
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                when (mode) {
                    QuickAddMode.HOMEWORK -> onAddHomework(firstField, secondField, thirdField)
                    QuickAddMode.WALL -> onAddWallPost(firstField, secondField)
                }
            },
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NothingWhite,
                contentColor = NothingBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = "СОХРАНИТЬ В КЭШ",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun SheetModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NothingWhite else NothingSurfaceElevated)
            .border(1.dp, if (selected) NothingWhite else NothingBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (selected) NothingBlack else NothingMuted
        )
    }
}

@Composable
private fun DevLogsSheetContent(
    syncDiagnostics: String,
    roomStats: String,
    onClose: () -> Unit
) {
    val logs by AppLogger.logs.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NothingRed)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ARHIPLAB // DEV LOGS · v${BuildConfig.VERSION_NAME}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp,
                    color = NothingWhite
                )
            }
            TextButton(onClick = onClose) {
                Text(
                    text = "ЗАКРЫТЬ",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingMuted
                )
            }
        }

        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "ROOM: $roomStats",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = NothingWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = syncDiagnostics,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = NothingMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = NothingWhite,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val dump = "ROOM: $roomStats\n$syncDiagnostics\n---\n${AppLogger.exportText()}"
                        clipboard.setText(AnnotatedString(dump))
                        Toast.makeText(context, "Логи скопированы", Toast.LENGTH_SHORT).show()
                    }
            ) {
                Text(
                    text = "КОПИРОВАТЬ (${logs.size})",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = NothingBlack,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                )
            }
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { AppLogger.clear() }
            ) {
                Text(
                    text = "ОЧИСТИТЬ",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = NothingRed,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(NothingSurface)
                .border(1.dp, NothingBorder, RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            if (logs.isEmpty()) {
                item {
                    Text(
                        text = "// Логов пока нет. Нажми обновить или потыкай синк.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = NothingMuted
                    )
                }
            } else {
                items(logs) { entry ->
                    Text(
                        text = "[${entry.time}] [${entry.tag}] ${entry.message}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = if (entry.isError) NothingRed else NothingOffWhite
                    )
                }
            }
        }
    }
}

private data class TimerBannerState(
    val text: String,
    val rightBadge: String,
    val isLiveLesson: Boolean,
    val progress: Float? = null
)

@Composable
private fun LiveLessonTimerBanner(
    lessons: List<LessonEntity>,
    onJumpToLessons: () -> Unit
) {
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            today = LocalDate.now()
            delay(5_000L)
        }
    }

    val banner = remember(lessons, nowTime, today) {
        val todayIso = today.toString()
        val todayLessons = lessons
            .filter { it.dateIso == todayIso && !it.teacher.startsWith("ОТМЕНЁН") }
            .mapNotNull { l ->
                val s = runCatching { LocalTime.parse(l.startTime) }.getOrNull() ?: return@mapNotNull null
                val e = runCatching { LocalTime.parse(l.endTime) }.getOrNull() ?: return@mapNotNull null
                Triple(l, s, e)
            }
            .sortedBy { it.second }

        if (todayLessons.isEmpty()) {
            val nextLesson = lessons
                .filter { it.dateIso > todayIso && !it.teacher.startsWith("ОТМЕНЁН") }
                .minWithOrNull(compareBy<LessonEntity> { it.dateIso }.thenBy { it.orderIndex })
            if (nextLesson != null) {
                val nextDate = runCatching { LocalDate.parse(nextLesson.dateIso) }.getOrNull()
                val dayLabel = nextDate?.let {
                    when (it.dayOfWeek.value) {
                        1 -> "ПН"
                        2 -> "ВТ"
                        3 -> "СР"
                        4 -> "ЧТ"
                        5 -> "ПТ"
                        6 -> "СБ"
                        else -> "ВС"
                    }
                } ?: nextLesson.dateIso
                TimerBannerState(
                    text = "СЕГОДНЯ ВЫХОДНОЙ // СЛЕД.: $dayLabel ${nextLesson.startTime}",
                    rightBadge = nextLesson.subject,
                    isLiveLesson = false
                )
            } else {
                TimerBannerState(
                    text = "СЕГОДНЯ УРОКОВ НЕТ",
                    rightBadge = "ARHIPLAB",
                    isLiveLesson = false
                )
            }
        } else {
            val active = todayLessons.firstOrNull { (_, s, e) ->
                !nowTime.isBefore(s) && nowTime.isBefore(e)
            }
            if (active != null) {
                val (lesson, s, e) = active
                val totalSec = ChronoUnit.SECONDS.between(s, e).coerceAtLeast(1)
                val elapsedSec = ChronoUnit.SECONDS.between(s, nowTime).coerceIn(0, totalSec)
                val remainMin = ChronoUnit.MINUTES.between(nowTime, e) + 1
                TimerBannerState(
                    text = "${lesson.subject} · КАБ. ${lesson.room}",
                    rightBadge = "ЗВОНОК ЧЕРЕЗ $remainMin МИН",
                    isLiveLesson = true,
                    progress = elapsedSec.toFloat() / totalSec.toFloat()
                )
            } else {
                val upcoming = todayLessons.firstOrNull { (_, s, _) -> nowTime.isBefore(s) }
                if (upcoming != null) {
                    val (nextLesson, s, _) = upcoming
                    val waitMin = ChronoUnit.MINUTES.between(nowTime, s).coerceAtLeast(1)
                    val isBreak = todayLessons.any { (_, _, e) -> !nowTime.isBefore(e) }
                    val prefix = if (isBreak) "ПЕРЕМЕНА $waitMin МИН" else "ДО 1-ГО УРОКА $waitMin МИН"
                    TimerBannerState(
                        text = "$prefix · ${nextLesson.subject}",
                        rightBadge = "${nextLesson.startTime} (${nextLesson.room})",
                        isLiveLesson = false
                    )
                } else {
                    TimerBannerState(
                        text = "УРОКИ НА СЕГОДНЯ ОКОНЧЕНЫ",
                        rightBadge = "СВОБОДА",
                        isLiveLesson = false
                    )
                }
            }
        }
    }

    Surface(
        color = if (banner.isLiveLesson) NothingWhite else NothingSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (banner.isLiveLesson) NothingWhite else NothingBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onJumpToLessons)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (banner.isLiveLesson) NothingRed else NothingMuted)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = banner.text,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        color = if (banner.isLiveLesson) NothingBlack else NothingWhite
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = banner.rightBadge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    color = if (banner.isLiveLesson) NothingRed else NothingMuted
                )
            }
            if (banner.progress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { banner.progress },
                    color = NothingRed,
                    trackColor = NothingBlack.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun LessonDetailSheetContent(
    detail: LessonDetailInfo,
    isLoading: Boolean
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "УРОК №${detail.lesson.orderIndex} · ${detail.lesson.startTime}–${detail.lesson.endTime}",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            color = NothingMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = detail.lesson.subject,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            color = NothingWhite
        )

        if (isLoading) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                color = NothingRed,
                trackColor = NothingSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "УЧИТЕЛЬ // КАБИНЕТ",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.3.sp,
                    color = NothingMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = detail.teacherFullName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = NothingWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = detail.roomFull,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingMuted
                )
            }
        }

        if (detail.topic.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = NothingWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ТЕМА УРОКА",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = NothingBlack.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = detail.topic,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = NothingBlack
                    )
                }
            }
        }

        if (detail.homeworks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ДОМАШНЕЕ ЗАДАНИЕ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = NothingRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    detail.homeworks.forEachIndexed { idx, hwText ->
                        if (idx > 0) Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = hwText,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = NothingOffWhite
                        )
                    }
                }
            }
        }

        if (detail.materials.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "МАТЕРИАЛЫ / ССЫЛКИ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = NothingMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    detail.materials.forEach { mat ->
                        Surface(
                            color = NothingBlack,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NothingBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !mat.url.isNullOrBlank()) {
                                    mat.url?.let { runCatching { uriHandler.openUri(it) } }
                                }
                        ) {
                            Text(
                                text = if (!mat.url.isNullOrBlank()) "↗ ${mat.label}" else mat.label,
                                fontSize = 12.sp,
                                color = if (!mat.url.isNullOrBlank()) NothingWhite else NothingOffWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (detail.lessonGrades.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ОЦЕНКИ ЗА УРОК",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = NothingMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    detail.lessonGrades.forEachIndexed { idx, grade ->
                        if (idx > 0) Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradeBadge(grade = grade, size = 48.dp, scoreFontSize = 21.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = grade.score.toString() + " · " + grade.subject,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = NothingWhite
                                )
                                if (grade.comment.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = grade.comment,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = NothingOffWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (detail.marks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ОЦЕНКИ ЗА УРОК",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = NothingMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    detail.marks.forEach { markStr ->
                        Text(
                            text = "• $markStr",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = NothingWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSheetContent(
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    newYearVibe: Boolean,
    onToggleNewYearVibe: (Boolean) -> Unit,
    onLogoutClick: () -> Unit,
    onClose: () -> Unit
) {
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NothingRed)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ARHIPLAB // НАСТРОЙКИ",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp,
                    color = NothingWhite
                )
            }
            TextButton(onClick = onClose) {
                Text(
                    text = "ГОТОВО",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "ТЕМА ОФОРМЛЕНИЯ",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            color = NothingMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AppThemeMode.entries.forEach { item ->
                val selected = item == themeMode
                val cardBg by animateColorAsState(
                    targetValue = if (selected) NothingWhite else NothingSurface,
                    animationSpec = tween(180),
                    label = "SettingsThemeBg"
                )
                val cardBorder by animateColorAsState(
                    targetValue = if (selected) NothingWhite else NothingBorder,
                    animationSpec = tween(180),
                    label = "SettingsThemeBorder"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) NothingBlack else NothingWhite,
                    animationSpec = tween(180),
                    label = "SettingsThemeLabel"
                )
                val subColor by animateColorAsState(
                    targetValue = if (selected) NothingBlack.copy(alpha = 0.6f) else NothingMuted,
                    animationSpec = tween(180),
                    label = "SettingsThemeSub"
                )

                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectTheme(item) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                    ) {
                        val previewBg = when (item) {
                            AppThemeMode.DARK -> com.nothing.diary.ui.theme.NothingDarkColors.Black
                            AppThemeMode.LIGHT -> com.nothing.diary.ui.theme.NothingLightColors.Background
                            AppThemeMode.SYSTEM -> NothingSurfaceElevated
                        }
                        val previewAccent = when (item) {
                            AppThemeMode.DARK -> com.nothing.diary.ui.theme.NothingDarkColors.White
                            AppThemeMode.LIGHT -> com.nothing.diary.ui.theme.NothingLightColors.Ink
                            AppThemeMode.SYSTEM -> NothingRed
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(previewBg)
                                .border(1.dp, NothingBorder, CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(previewAccent)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.label,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = labelColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (item) {
                                AppThemeMode.DARK -> "AMOLED"
                                AppThemeMode.LIGHT -> "NOTHING"
                                AppThemeMode.SYSTEM -> "АВТО"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = subColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val nyBg by animateColorAsState(
            targetValue = if (newYearVibe) NothingWhite else NothingSurface,
            animationSpec = tween(180),
            label = "SettingsNewYearBg"
        )
        val nyBorder by animateColorAsState(
            targetValue = if (newYearVibe) NothingWhite else NothingBorder,
            animationSpec = tween(180),
            label = "SettingsNewYearBorder"
        )
        val nyTitle by animateColorAsState(
            targetValue = if (newYearVibe) NothingBlack else NothingWhite,
            animationSpec = tween(180),
            label = "SettingsNewYearTitle"
        )
        val nySub by animateColorAsState(
            targetValue = if (newYearVibe) NothingBlack.copy(alpha = 0.6f) else NothingMuted,
            animationSpec = tween(180),
            label = "SettingsNewYearSub"
        )
        Surface(
            color = nyBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, nyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onToggleNewYearVibe(!newYearVibe) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "НОВОГОДНИЙ ВАЙБ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = nyTitle
                    )
                    Text(
                        text = "СНЕГ И МИНИ-ГИРЛЯНДА",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = nySub
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                val thumbOffset by animateDpAsState(
                    targetValue = if (newYearVibe) 20.dp else 0.dp,
                    animationSpec = tween(180),
                    label = "SettingsNewYearThumb"
                )
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .width(44.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (newYearVibe) NothingRed else NothingSurfaceElevated)
                        .border(1.dp, if (newYearVibe) NothingRed else NothingBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = thumbOffset)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(NothingWhite)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val uriHandler = LocalUriHandler.current
        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    runCatching {
                        uriHandler.openUri("https://www.donationalerts.com/r/arhiplab")
                    }
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NothingRed)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ПОДДЕРЖАТЬ ПРОЕКТ",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = NothingWhite
                        )
                        Text(
                            text = "DONATIONALERTS // СБП · КРИПТА",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = NothingMuted
                        )
                    }
                }
                Text(
                    text = "↗",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = NothingMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "ДОКУМЕНТЫ",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            color = NothingMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LegalDocType.entries.forEach { docType ->
                Surface(
                    color = NothingSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NothingBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activeLegalDoc = docType }
                ) {
                    Text(
                        text = if (docType == LegalDocType.TERMS) "УСЛОВИЯ" else "ПРИВАТНОСТЬ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = NothingWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NothingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "ARHIPLAB // DIARY",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = NothingWhite
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = NothingSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onLogoutClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Выйти",
                    tint = NothingRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ВЫЙТИ ИЗ АККАУНТА",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                    color = NothingRed
                )
            }
        }
    }

    activeLegalDoc?.let { docType ->
        LegalDocDialog(
            docType = docType,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
private fun NotificationsSheetContent(
    items: List<NotificationEventEntity>,
    unreadCount: Int,
    isLoading: Boolean,
    errorText: String?,
    canLoadMore: Boolean,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit
) {
    // 0 = ВСЕ, 1 = ЛЕНТА (портал), 2 = ИЗМЕНЕНИЯ (локальный diff)
    var filterMode by remember { mutableStateOf(0) }
    val diffCount = remember(items) { items.count { it.icon.startsWith("diff_") } }
    val filteredItems = remember(items, filterMode) {
        when (filterMode) {
            1 -> items.filter { !it.icon.startsWith("diff_") }
            2 -> items.filter { it.icon.startsWith("diff_") }
            else -> items
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (unreadCount > 0) NothingRed else NothingMuted)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ЛЕНТА СОБЫТИЙ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.6.sp,
                        color = NothingWhite
                    )
                    Text(
                        text = if (unreadCount > 0) {
                            "НОВЫХ: $unreadCount · ВСЕГО: ${items.size}"
                        } else {
                            "ВСЕ ПРОЧИТАНЫ · ${items.size}"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = NothingMuted
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (unreadCount > 0) {
                    IconButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "Прочитать всё",
                            tint = NothingWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Обновить уведомления",
                        tint = NothingWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val chips = listOf(
                0 to "ВСЕ",
                1 to "ЛЕНТА",
                2 to if (diffCount > 0) "ИЗМЕНЕНИЯ ($diffCount)" else "ИЗМЕНЕНИЯ"
            )
            chips.forEach { (mode, label) ->
                val selected = filterMode == mode
                Surface(
                    color = if (selected) NothingWhite else NothingSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) NothingWhite else NothingBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { filterMode = mode }
                ) {
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = if (selected) NothingBlack else NothingMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (isLoading) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                color = NothingRed,
                trackColor = NothingSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Ошибка загрузки: $errorText",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingRed,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredItems.isEmpty() && !isLoading) {
            Surface(
                color = NothingSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = NothingMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (filterMode == 2) "ИЗМЕНЕНИЙ ПОКА НЕТ" else "СОБЫТИЙ ПОКА НЕТ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = NothingWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (filterMode == 2) {
                            "Когда добавят, изменят или удалят оценку/ДЗ/урок — покажется здесь."
                        } else {
                            "Как только прилетят оценки или ДЗ — появятся здесь."
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = NothingMuted
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                items(filteredItems, key = { it.id }) { event ->
                    NotificationEventCard(
                        event = event,
                        onClick = { if (!event.isReadLocal) onMarkRead(event.id) }
                    )
                }

                if (canLoadMore && filterMode != 2 && items.isNotEmpty()) {
                    item(key = "load_more_notifications") {
                        Surface(
                            color = NothingSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NothingBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isLoading, onClick = onLoadMore)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (isLoading) "ЗАГРУЗКА..." else "ЗАГРУЗИТЬ ЕЩЁ",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp,
                                    color = NothingWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationEventCard(
    event: NotificationEventEntity,
    onClick: () -> Unit
) {
    val isUnread = !event.isReadLocal
    val accentColor = when (event.icon) {
        "diff_added" -> Color(0xFF4ADE80)
        "diff_changed" -> Color(0xFFFACC15)
        "diff_removed" -> NothingRed
        else -> NothingRed
    }
    val isDiffEvent = event.icon.startsWith("diff_")
    val borderColor = when {
        isUnread -> accentColor.copy(alpha = 0.65f)
        isDiffEvent -> accentColor.copy(alpha = 0.28f)
        else -> NothingBorder
    }
    val bgColor = if (isUnread) NothingSurfaceElevated else NothingSurface
    val isGradesEvent = event.title.contains("оцен", ignoreCase = true)

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isUnread || isDiffEvent) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isUnread) accentColor else accentColor.copy(alpha = 0.55f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = event.title.uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp,
                        color = if (isDiffEvent) accentColor else if (isUnread) NothingWhite else NothingOffWhite
                    )
                }

                if (event.createdAt.isNotBlank()) {
                    Text(
                        text = formatNotificationDate(event.createdAt),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = NothingMuted
                    )
                }
            }

            if (event.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val formatted = remember(event.description, isGradesEvent, NothingOffWhite, NothingRed) {
                    formatNotificationDescription(
                        description = event.description,
                        highlightGrades = isGradesEvent,
                        baseColor = NothingOffWhite,
                        badGradeColor = NothingRed
                    )
                }
                Text(
                    text = formatted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

private fun formatNotificationDate(raw: String): String {
    // Server format example: "2026.12.18 17:05:17" -> "18.12 · 17:05"
    val match = Regex("^(\\d{4})\\.(\\d{2})\\.(\\d{2})\\s+(\\d{2}:\\d{2})").find(raw.trim())
    return if (match != null) {
        val (_, month, day, time) = match.destructured
        "$day.$month · $time"
    } else {
        raw.trim()
    }
}

private fun formatNotificationDescription(
    description: String,
    highlightGrades: Boolean,
    baseColor: Color,
    badGradeColor: Color
) = buildAnnotatedString {
    val lines = description.split("\n")
    val gradeLineRegex = Regex("^(.*?\\s[-–—]\\s*)([2-5](?:,\\s*[2-5])*)(.*)$")

    lines.forEachIndexed { idx, line ->
        val trimmed = line.trim()
        val match = if (highlightGrades) gradeLineRegex.find(trimmed) else null
        if (match != null) {
            val prefix = match.groupValues[1]
            val gradesStr = match.groupValues[2]
            val suffix = match.groupValues[3]
            withStyle(SpanStyle(color = baseColor)) { append(prefix) }
            val parts = gradesStr.split(",")
            parts.forEachIndexed { gIdx, part ->
                val g = part.trim()
                val gColor = when (g) {
                    "5" -> Color(0xFF4ADE80)
                    "4" -> Color(0xFF60A5FA)
                    "3", "2", "1" -> badGradeColor
                    else -> baseColor
                }
                withStyle(SpanStyle(color = gColor, fontWeight = FontWeight.Bold)) {
                    append(g)
                }
                if (gIdx < parts.lastIndex) {
                    withStyle(SpanStyle(color = baseColor)) { append(", ") }
                }
            }
            if (suffix.isNotEmpty()) {
                withStyle(SpanStyle(color = baseColor.copy(alpha = 0.72f))) { append(suffix) }
            }
        } else {
            withStyle(SpanStyle(color = baseColor)) { append(trimmed) }
        }
        if (idx < lines.lastIndex) append("\n")
    }
}
