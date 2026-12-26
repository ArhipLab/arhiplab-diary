package com.nothing.diary.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.nothing.diary.data.local.GradeEntity
import com.nothing.diary.data.local.HomeworkEntity
import com.nothing.diary.data.local.LessonEntity
import com.nothing.diary.data.local.SubjectSummaryEntity
import com.nothing.diary.data.local.WallPostEntity
import com.nothing.diary.ui.common.buildHomeworkShareText
import com.nothing.diary.ui.common.buildLessonsShareText
import com.nothing.diary.ui.common.sharePlainText
import com.nothing.diary.ui.theme.NothingBlack
import com.nothing.diary.ui.theme.NothingBorder
import com.nothing.diary.ui.theme.NothingMuted
import com.nothing.diary.ui.theme.NothingOffWhite
import com.nothing.diary.ui.theme.NothingRed
import com.nothing.diary.ui.theme.NothingSurface
import com.nothing.diary.ui.theme.NothingSurfaceElevated
import com.nothing.diary.ui.theme.NothingWhite

private fun directionalSlideTransition(forward: Boolean): ContentTransform {
    val enterOffset = { width: Int -> if (forward) width / 4 else -width / 4 }
    val exitOffset = { width: Int -> if (forward) -width / 5 else width / 5 }
    return (slideInHorizontally(
        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
        initialOffsetX = enterOffset
    ) + fadeIn(animationSpec = tween(durationMillis = 180))) togetherWith
        (slideOutHorizontally(
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            targetOffsetX = exitOffset
        ) + fadeOut(animationSpec = tween(durationMillis = 130)))
}

private fun Modifier.horizontalSwipeAction(
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit
): Modifier = composed {
    val currentNext by rememberUpdatedState(onSwipeNext)
    val currentPrev by rememberUpdatedState(onSwipePrev)
    val thresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    pointerInput(thresholdPx) {
        var totalDragX = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDragX = 0f },
            onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
            onDragEnd = {
                when {
                    totalDragX < -thresholdPx -> currentNext()
                    totalDragX > thresholdPx -> currentPrev()
                }
                totalDragX = 0f
            },
            onDragCancel = { totalDragX = 0f }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WallTabContent(
    posts: List<WallPostEntity>,
    onTogglePinPost: (WallPostEntity) -> Unit,
    onDeletePost: (Long) -> Unit
) {
    var actionPost by remember { mutableStateOf<WallPostEntity?>(null) }
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (posts.isEmpty()) {
            item {
                Surface(
                    color = NothingSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NothingBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    ) {
                        Text(
                            text = "СТЕНА // ПУСТО :D",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.4.sp,
                            color = NothingWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Здесь пока пусто — нажми на «+» внизу и добавь заметку или объявление.",
                            fontSize = 13.sp,
                            color = NothingMuted
                        )
                    }
                }
            }
        }
        items(posts, key = { it.id }) { post ->
            if (post.isPinned) {
                // High-contrast white accent card for pinned announcements
                Surface(
                    color = NothingWhite,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actionPost = post
                            }
                        )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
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
                                    text = "PIN · ${post.roleTag} // ${post.author}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp,
                                    color = NothingBlack
                                )
                            }
                            Text(
                                text = post.timestampLabel,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = NothingBlack.copy(alpha = 0.6f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = post.title,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = NothingBlack
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = post.body,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = NothingBlack.copy(alpha = 0.84f)
                        )
                    }
                }
            } else {
                Surface(
                    color = NothingSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NothingBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actionPost = post
                            }
                        )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${post.roleTag} · ${post.author}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp,
                                color = NothingMuted
                            )
                            Text(
                                text = post.timestampLabel,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = NothingMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = post.title,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NothingWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = post.body,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = NothingOffWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    actionPost?.let { post ->
        AlertDialog(
            onDismissRequest = { actionPost = null },
            containerColor = NothingSurface,
            titleContentColor = NothingWhite,
            textContentColor = NothingOffWhite,
            title = {
                Text(
                    text = post.title,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Text(
                    text = post.body,
                    fontSize = 13.sp,
                    color = NothingMuted
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onTogglePinPost(post)
                            actionPost = null
                        }
                    ) {
                        Text(
                            text = if (post.isPinned) "ОТКРЕПИТЬ" else "PIN",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NothingWhite
                        )
                    }
                    TextButton(
                        onClick = {
                            onDeletePost(post.id)
                            actionPost = null
                        }
                    ) {
                        Text(
                            text = "УДАЛИТЬ",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NothingRed
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { actionPost = null }) {
                    Text(
                        text = "ОТМЕНА",
                        fontFamily = FontFamily.Monospace,
                        color = NothingMuted
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeworkTabContent(
    items: List<HomeworkEntity>,
    selectedDate: java.time.LocalDate,
    showAllWeek: Boolean,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onToggleShowAllWeek: () -> Unit,
    onShiftWeek: (Long) -> Unit,
    onToggleDone: (HomeworkEntity) -> Unit,
    onDeleteHomework: (Long) -> Unit
) {
    val monday = remember(selectedDate) {
        selectedDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    }
    val weekStartIso = monday.toString()
    val weekEndIso = monday.plusDays(6).toString()
    val selectedIso = selectedDate.toString()

    val filteredItems = remember(items, selectedIso, weekStartIso, weekEndIso, showAllWeek) {
        if (showAllWeek) {
            items.filter { it.dueDateIso.isBlank() || (it.dueDateIso >= weekStartIso && it.dueDateIso <= weekEndIso) }
        } else {
            items.filter { it.dueDateIso == selectedIso || (it.dueDateIso.isBlank() && selectedDate == java.time.LocalDate.now()) }
        }
    }
    val datesWithHomework = remember(items) {
        items.filter { !it.isDone && it.dueDateIso.isNotBlank() }.map { it.dueDateIso }.toSet()
    }

    val activeCount = filteredItems.count { !it.isDone }
    var deletingHw by remember { mutableStateOf<HomeworkEntity?>(null) }
    var detailHw by remember { mutableStateOf<HomeworkEntity?>(null) }
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        WeekDayStrip(
            selectedDate = selectedDate,
            datesWithItems = datesWithHomework,
            onSelectDate = onSelectDate,
            onShiftWeek = onShiftWeek,
            showAllWeek = showAllWeek,
            onToggleShowAllWeek = onToggleShowAllWeek
        )

        val hwPageKey = Triple(selectedDate, monday, showAllWeek)
        AnimatedContent(
            targetState = hwPageKey,
            transitionSpec = {
                val forward = if (targetState.second != initialState.second) {
                    targetState.second >= initialState.second
                } else {
                    targetState.first >= initialState.first
                }
                directionalSlideTransition(forward)
            },
            label = "HomeworkDayWeekTransition",
            modifier = Modifier
                .weight(1f)
                .horizontalSwipeAction(
                    onSwipeNext = {
                        if (showAllWeek) onShiftWeek(1) else onSelectDate(selectedDate.plusDays(1))
                    },
                    onSwipePrev = {
                        if (showAllWeek) onShiftWeek(-1) else onSelectDate(selectedDate.minusDays(1))
                    }
                )
        ) { (animDate, animMonday, animShowAll) ->
            val animWeekStartIso = animMonday.toString()
            val animWeekEndIso = animMonday.plusDays(6).toString()
            val animSelectedIso = animDate.toString()
            val pageItems = remember(items, animSelectedIso, animWeekStartIso, animWeekEndIso, animShowAll) {
                if (animShowAll) {
                    items.filter { it.dueDateIso.isBlank() || (it.dueDateIso >= animWeekStartIso && it.dueDateIso <= animWeekEndIso) }
                } else {
                    items.filter { it.dueDateIso == animSelectedIso || (it.dueDateIso.isBlank() && animDate == java.time.LocalDate.now()) }
                }
            }
            val pageActiveCount = pageItems.count { !it.isDone }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    val context = LocalContext.current
                    Surface(
                        color = NothingWhite,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (animShowAll) "ДЗ // ВСЯ НЕДЕЛЯ" else "ДЗ // $animSelectedIso",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.5.sp,
                                    color = NothingBlack.copy(alpha = 0.65f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        pageItems.isEmpty() -> "ЗАДАНИЙ НЕТ"
                                        pageActiveCount == 0 -> "ВСЁ ВЫПОЛНЕНО"
                                        else -> "ОСТАЛОСЬ: $pageActiveCount"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = NothingBlack
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (pageItems.isNotEmpty()) {
                                    Surface(
                                        color = NothingBlack,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                val text = buildHomeworkShareText(animDate, animShowAll, pageItems)
                                                sharePlainText(context, "Домашнее задание", text)
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Поделиться ДЗ",
                                                tint = NothingWhite,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (pageActiveCount > 0) NothingRed else NothingBlack)
                                )
                            }
                        }
                    }
                }

                items(pageItems, key = { it.id }) { hw ->
                    Surface(
                        color = if (hw.isDone) NothingBlack else NothingSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hw.isPriority && !hw.isDone) NothingWhite.copy(alpha = 0.35f) else NothingBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .combinedClickable(
                                onClick = { detailHw = hw },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    deletingHw = hw
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (hw.isDone) NothingWhite else NothingSurfaceElevated)
                                    .border(
                                        width = 1.dp,
                                        color = if (hw.isDone) NothingWhite else NothingMuted,
                                        shape = CircleShape
                                    )
                                    .clickable { onToggleDone(hw) }
                            ) {
                                if (hw.isDone) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Выполнено",
                                        tint = NothingBlack,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = hw.subject,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        letterSpacing = 1.3.sp,
                                        color = if (hw.isDone) NothingMuted else NothingWhite
                                    )
                                    Text(
                                        text = hw.dueDate,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = if (hw.isPriority && !hw.isDone) NothingRed else NothingMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = hw.task,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    textDecoration = if (hw.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (hw.isDone) NothingMuted else NothingOffWhite
                                )
                                if (hw.materialsText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "МАТЕРИАЛЫ / ТЕСТЫ +",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.0.sp,
                                        color = NothingRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailHw?.let { currentHw ->
        val latestHw = items.firstOrNull { it.id == currentHw.id } ?: currentHw
        var copied by remember(latestHw.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { detailHw = null },
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "ДЗ // ${latestHw.dueDateIso.ifBlank { latestHw.dueDate }}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = NothingMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = latestHw.subject,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = NothingWhite
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = NothingSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NothingBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = latestHw.task,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = NothingOffWhite,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                if (latestHw.materialsText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "МАТЕРИАЛЫ И ТЕСТЫ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = NothingRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = NothingSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = latestHw.materialsText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = NothingWhite,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${latestHw.subject}: ${latestHw.task}"))
                            copied = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (copied) "СКОПИРОВАНО" else "КОПИРОВАТЬ",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NothingWhite
                        )
                    }

                    Button(
                        onClick = {
                            onToggleDone(latestHw)
                            detailHw = null
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NothingWhite,
                            contentColor = NothingBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (latestHw.isDone) "В РАБОТУ" else "СДЕЛАНО",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    deletingHw?.let { hw ->
        DeleteConfirmDialog(
            title = "УДАЛИТЬ ДЗ?",
            message = "${hw.subject}: ${hw.task}",
            onConfirm = {
                onDeleteHomework(hw.id)
                deletingHw = null
            },
            onDismiss = { deletingHw = null }
        )
    }
}

@Composable
private fun WeekDayStrip(
    selectedDate: java.time.LocalDate,
    datesWithItems: Set<String>,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    showAllWeek: Boolean? = null,
    onToggleShowAllWeek: (() -> Unit)? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp
) {
    val monday = remember(selectedDate) {
        selectedDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    }
    val dayShortLabels = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
    val monthFmt = remember {
        java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale("ru"))
    }

    Surface(
        color = NothingSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, NothingBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { onShiftWeek(-1L) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Предыдущая неделя",
                        tint = NothingWhite
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(
                        targetState = monday,
                        transitionSpec = { directionalSlideTransition(targetState >= initialState) },
                        label = "WeekRangeText"
                    ) { animMonday ->
                        val weekRangeText = remember(animMonday) {
                            "${animMonday.format(monthFmt)} – ${animMonday.plusDays(6).format(monthFmt)}"
                                .uppercase()
                                .replace(".", "")
                        }
                        Text(
                            text = weekRangeText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp,
                            color = NothingWhite
                        )
                    }
                    if (showAllWeek != null && onToggleShowAllWeek != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val allBg by animateColorAsState(
                            targetValue = if (showAllWeek) NothingWhite else NothingBlack,
                            animationSpec = tween(180),
                            label = "AllWeekBg"
                        )
                        val allBorder by animateColorAsState(
                            targetValue = if (showAllWeek) NothingWhite else NothingBorder,
                            animationSpec = tween(180),
                            label = "AllWeekBorder"
                        )
                        val allText by animateColorAsState(
                            targetValue = if (showAllWeek) NothingBlack else NothingMuted,
                            animationSpec = tween(180),
                            label = "AllWeekText"
                        )
                        Surface(
                            color = allBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, allBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleShowAllWeek)
                        ) {
                            Text(
                                text = "ВСЯ НЕД.",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = allText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onShiftWeek(1L) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Следующая неделя",
                        tint = NothingWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = monday,
                transitionSpec = { directionalSlideTransition(targetState >= initialState) },
                label = "WeekDaysRow"
            ) { animMonday ->
                val weekDays = remember(animMonday) {
                    (0L..6L).map { animMonday.plusDays(it) }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    weekDays.forEachIndexed { idx, day ->
                        val isSelected = showAllWeek != true && day == selectedDate
                        val hasItems = datesWithItems.contains(day.toString())
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) NothingWhite else NothingBlack,
                            animationSpec = tween(180),
                            label = "DayPillBg"
                        )
                        val pillBorder by animateColorAsState(
                            targetValue = if (isSelected) NothingWhite else NothingBorder,
                            animationSpec = tween(180),
                            label = "DayPillBorder"
                        )
                        val dayTextColor by animateColorAsState(
                            targetValue = when {
                                isSelected -> NothingBlack
                                hasItems -> NothingOffWhite
                                else -> NothingMuted
                            },
                            animationSpec = tween(180),
                            label = "DayLabelColor"
                        )
                        val numTextColor by animateColorAsState(
                            targetValue = when {
                                isSelected -> NothingBlack
                                hasItems -> NothingWhite
                                else -> NothingMuted
                            },
                            animationSpec = tween(180),
                            label = "DayNumColor"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillBg)
                                .border(
                                    width = 1.dp,
                                    color = pillBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectDate(day) }
                        ) {
                            Text(
                                text = dayShortLabels[idx],
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = dayTextColor
                            )
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = numTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NothingSurface,
        titleContentColor = NothingWhite,
        textContentColor = NothingOffWhite,
        title = {
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Text(text = message, fontSize = 14.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "УДАЛИТЬ",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = NothingRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "ОТМЕНА",
                    fontFamily = FontFamily.Monospace,
                    color = NothingMuted
                )
            }
        }
    )
}

@Composable
fun GradeBadge(
    grade: GradeEntity,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    scoreFontSize: androidx.compose.ui.unit.TextUnit = 19.sp,
    weightFontSize: androidx.compose.ui.unit.TextUnit = 9.sp
) {
    val isBad = grade.score <= 3
    val bg = if (isBad) NothingRed else NothingBlack
    val border = if (isBad) NothingRed.copy(alpha = 0.85f) else NothingWhite.copy(alpha = 0.28f)
    val content = if (isBad) NothingWhite else NothingWhite
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
    ) {
        Text(
            text = grade.score.toString(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = scoreFontSize,
            lineHeight = scoreFontSize,
            color = content
        )
        val weightText = grade.weight.trim()
        if (weightText.isNotEmpty()) {
            Text(
                text = weightText.removePrefix("x").removePrefix("X"),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = weightFontSize,
                lineHeight = weightFontSize,
                color = content.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 2.dp)
            )
        }
    }
}

internal fun List<GradeEntity>.gradesForLesson(lesson: LessonEntity): List<GradeEntity> =
    filter { it.matchesLesson(lesson) }

@Composable
fun LessonsTabContent(
    lessons: List<LessonEntity>,
    grades: List<GradeEntity>,
    selectedDate: java.time.LocalDate,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onLessonClick: (LessonEntity) -> Unit
) {
    var nowTime by remember { mutableStateOf(java.time.LocalTime.now()) }
    var todayIso by remember { mutableStateOf(java.time.LocalDate.now().toString()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowTime = java.time.LocalTime.now()
            todayIso = java.time.LocalDate.now().toString()
            delay(15_000L)
        }
    }

    val datesWithLessons = remember(lessons) {
        lessons.mapNotNull { it.dateIso.takeIf { d -> d.isNotBlank() } }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WeekDayStrip(
            selectedDate = selectedDate,
            datesWithItems = datesWithLessons,
            onSelectDate = onSelectDate,
            onShiftWeek = onShiftWeek
        )

        AnimatedContent(
            targetState = selectedDate,
            transitionSpec = { directionalSlideTransition(targetState >= initialState) },
            label = "LessonsDayTransition",
            modifier = Modifier
                .weight(1f)
                .horizontalSwipeAction(
                    onSwipeNext = { onSelectDate(selectedDate.plusDays(1)) },
                    onSwipePrev = { onSelectDate(selectedDate.minusDays(1)) }
                )
        ) { animDate ->
            val animIso = animDate.toString()
            val pageLessons = remember(lessons, animIso) {
                lessons.filter { it.dateIso == animIso }
                    .sortedBy { it.orderIndex }
            }

            if (pageLessons.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                ) {
                    Surface(
                        color = NothingSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "УРОКОВ НЕТ",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 1.5.sp,
                                color = NothingWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Выходной, каникулы или расписание на этот день ещё не загружено.",
                                fontSize = 13.sp,
                                color = NothingMuted
                            )
                        }
                    }
                }
            } else {
                val context = LocalContext.current
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "РАСПИСАНИЕ · ${pageLessons.size} УР.",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.3.sp,
                                color = NothingMuted
                            )
                            Surface(
                                color = NothingSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NothingBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val text = buildLessonsShareText(animDate, pageLessons)
                                        sharePlainText(context, "Расписание уроков", text)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Поделиться расписанием",
                                        tint = NothingWhite,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "ПОДЕЛИТЬСЯ",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = NothingWhite
                                    )
                                }
                            }
                        }
                    }

                    items(pageLessons, key = { it.id }) { lesson ->
                        val startParsed = remember(lesson.startTime) {
                            runCatching { java.time.LocalTime.parse(lesson.startTime) }.getOrNull()
                        }
                        val endParsed = remember(lesson.endTime) {
                            runCatching { java.time.LocalTime.parse(lesson.endTime) }.getOrNull()
                        }
                        val isActiveNow = lesson.dateIso == todayIso &&
                            startParsed != null &&
                            endParsed != null &&
                            !lesson.teacher.startsWith("ОТМЕНЁН") &&
                            !nowTime.isBefore(startParsed) &&
                            nowTime.isBefore(endParsed)

                        val lessonGrades = remember(grades, lesson.dateIso, lesson.subject) {
                            grades.gradesForLesson(lesson)
                        }

                        val cardTextPrimary = if (isActiveNow) NothingBlack else NothingWhite
                        val cardTextSecondary = if (isActiveNow) NothingBlack.copy(alpha = 0.7f) else NothingMuted
                        val cardTextTime = if (isActiveNow) NothingBlack else NothingOffWhite
                        val cardTextHw = if (isActiveNow) NothingBlack.copy(alpha = 0.8f) else NothingOffWhite.copy(alpha = 0.78f)
                        val cardNumberColor = if (isActiveNow) NothingBlack.copy(alpha = 0.65f) else NothingMuted

                        Surface(
                            color = if (isActiveNow) NothingWhite else NothingSurface,
                            shape = RoundedCornerShape(if (isActiveNow) 24.dp else 20.dp),
                            border = if (isActiveNow) null else BorderStroke(1.dp, NothingBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (isActiveNow) 24.dp else 20.dp))
                                .clickable { onLessonClick(lesson) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (isActiveNow) 20.dp else 18.dp,
                                        vertical = if (isActiveNow) 20.dp else 16.dp
                                    )
                            ) {
                                Text(
                                    text = "%02d".format(lesson.orderIndex),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = cardNumberColor,
                                    modifier = Modifier.padding(end = 14.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    if (isActiveNow) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(NothingRed)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "СЕЙЧАС · УРОК №${lesson.orderIndex}",
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.4.sp,
                                                color = NothingBlack
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    Text(
                                        text = lesson.subject,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isActiveNow) 18.sp else 15.sp,
                                        color = cardTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${lesson.teacher} · КАБ. ${lesson.room}",
                                        fontSize = 12.sp,
                                        color = cardTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${lesson.startTime}–${lesson.endTime}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = cardTextTime
                                    )
                                    if (lesson.homeworkText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "ДЗ: ${lesson.homeworkText}",
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = cardTextHw
                                        )
                                    }
                                }

                                if (lessonGrades.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        lessonGrades.forEach { grade ->
                                            GradeBadge(grade = grade)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class GradesViewMode(val label: String) {
    ALL_MARKS("ЛЕНТА"),
    FIRST_TRIMESTER("1 ТРИМ."),
    SECOND_TRIMESTER("2 ТРИМ."),
    THIRD_TRIMESTER("3 ТРИМ.")
}

private fun GradeEntity.numericWeight(): Int =
    weight.removePrefix("x").toIntOrNull()?.coerceAtLeast(1) ?: 1

private fun List<GradeEntity>.weightedAverage(): Double {
    if (isEmpty()) return 0.0
    var weightedSum = 0.0
    var totalWeight = 0
    forEach { g ->
        val w = g.numericWeight()
        weightedSum += g.score * w
        totalWeight += w
    }
    return if (totalWeight == 0) 0.0 else weightedSum / totalWeight
}

private fun GradeEntity.resolvedIsoDate(): String {
    if (dateIso.isNotBlank()) return dateIso
    val parts = dateLabel.trim().uppercase().split(" ")
    if (parts.size < 2) return ""
    val day = parts[0].toIntOrNull() ?: return ""
    val month = when {
        parts[1].startsWith("ЯНВ") -> 1
        parts[1].startsWith("ФЕВ") -> 2
        parts[1].startsWith("МАР") -> 3
        parts[1].startsWith("АПР") -> 4
        parts[1].startsWith("МА") -> 5
        parts[1].startsWith("ИЮН") -> 6
        parts[1].startsWith("ИЮЛ") -> 7
        parts[1].startsWith("АВГ") -> 8
        parts[1].startsWith("СЕН") -> 9
        parts[1].startsWith("ОКТ") -> 10
        parts[1].startsWith("НОЯ") -> 11
        parts[1].startsWith("ДЕК") -> 12
        else -> return ""
    }
    val today = java.time.LocalDate.now()
    val year = if (month > today.monthValue + 1) today.year - 1 else today.year
    return runCatching { java.time.LocalDate.of(year, month, day).toString() }.getOrDefault("")
}

private data class GradeCalcTarget(
    val subjectName: String,
    val periodLabel: String,
    val existingMarks: List<Pair<Int, Int>>,
    val officialAverage: Double?
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GradesTabContent(
    grades: List<GradeEntity>,
    subjectSummaries: List<SubjectSummaryEntity>,
    selectedDate: java.time.LocalDate,
    showAllWeek: Boolean,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onToggleShowAllWeek: () -> Unit,
    onShiftWeek: (Long) -> Unit
) {
    var mode by remember { mutableStateOf(GradesViewMode.ALL_MARKS) }
    var calcTarget by remember { mutableStateOf<GradeCalcTarget?>(null) }

    val gradesMonday = remember(selectedDate) {
        selectedDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    }
    val gradesWeekStartIso = gradesMonday.toString()
    val gradesWeekEndIso = gradesMonday.plusDays(6).toString()
    val selectedGradeIso = selectedDate.toString()

    val gradesWithIso = remember(grades) {
        grades.map { it to it.resolvedIsoDate() }
    }
    val datesWithGrades = remember(gradesWithIso) {
        gradesWithIso.mapNotNull { (_, iso) -> iso.takeIf { it.isNotBlank() } }.toSet()
    }
    val filteredFeedGrades = remember(gradesWithIso, selectedGradeIso, gradesWeekStartIso, gradesWeekEndIso, showAllWeek) {
        if (showAllWeek) {
            gradesWithIso.filter { (_, iso) ->
                iso.isNotBlank() && iso >= gradesWeekStartIso && iso <= gradesWeekEndIso
            }.map { it.first }
        } else {
            gradesWithIso.filter { (_, iso) ->
                iso == selectedGradeIso
            }.map { it.first }
        }
    }

    val currentTrimesterGrades = remember(grades) {
        grades.filter { it.isCurrentPeriod }
    }

    val firstTrimesterGrades = remember(grades) {
        grades.filter { !it.isCurrentPeriod && !it.periodTitle.contains("3") }
    }

    val thirdTrimesterGrades = remember(grades) {
        grades.filter { it.periodTitle.contains("3") }
    }

    val thirdTrimesterBySubject = remember(thirdTrimesterGrades) {
        thirdTrimesterGrades.groupBy { it.subject }
            .toSortedMap()
    }

    val currentTrimesterAvg = remember(subjectSummaries, currentTrimesterGrades) {
        val fromSubjects = subjectSummaries
            .mapNotNull { it.currentAverage.replace(",", ".").toDoubleOrNull() }
        if (fromSubjects.isNotEmpty()) {
            fromSubjects.average()
        } else {
            currentTrimesterGrades.weightedAverage()
        }
    }

    val firstTrimesterAvg = remember(subjectSummaries) {
        val finals = subjectSummaries.mapNotNull {
            it.latestFinalMark.replace(",", ".").toDoubleOrNull()
                ?: it.period1Average.replace(",", ".").toDoubleOrNull()
        }
        if (finals.isEmpty()) null else finals.average()
    }

    val thirdTrimesterAvg = remember(thirdTrimesterGrades) {
        if (thirdTrimesterGrades.isEmpty()) null else thirdTrimesterGrades.weightedAverage()
    }

    val sortedCurrentSubjects = remember(subjectSummaries) {
        subjectSummaries.sortedWith(
            compareByDescending<SubjectSummaryEntity> { it.currentMarksCsv.isNotBlank() }
                .thenBy { it.subjectName }
        )
    }

    val finalSummaries = remember(subjectSummaries) {
        subjectSummaries.filter {
            it.finalMarksSummary.isNotBlank() || it.period1MarksCsv.isNotBlank() || it.latestFinalMark.isNotBlank()
        }
    }

    val firstTrimesterMarksCount = remember(firstTrimesterGrades, finalSummaries) {
        val csvTotal = finalSummaries.sumOf { summary ->
            summary.period1MarksCsv.split(",").count { it.isNotBlank() }
        }
        maxOf(firstTrimesterGrades.size, csvTotal)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = NothingWhite,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        directionalSlideTransition(targetState.ordinal >= initialState.ordinal)
                    },
                    label = "GradesSummaryHeaderTransition"
                ) { animMode ->
                    val headerTitle = when (animMode) {
                        GradesViewMode.ALL_MARKS -> "ОБЩИЙ БАЛЛ // 2 ТРИМ."
                        GradesViewMode.FIRST_TRIMESTER -> "ОБЩИЙ БАЛЛ // 1 ТРИМ."
                        GradesViewMode.SECOND_TRIMESTER -> "ОБЩИЙ БАЛЛ // 2 ТРИМ."
                        GradesViewMode.THIRD_TRIMESTER -> "ОБЩИЙ БАЛЛ // 3 ТРИМ."
                    }
                    val displayScore: Double? = when (animMode) {
                        GradesViewMode.ALL_MARKS, GradesViewMode.SECOND_TRIMESTER ->
                            if (currentTrimesterAvg == 0.0 && currentTrimesterGrades.isEmpty()) null else currentTrimesterAvg
                        GradesViewMode.FIRST_TRIMESTER -> firstTrimesterAvg
                        GradesViewMode.THIRD_TRIMESTER -> thirdTrimesterAvg
                    }
                    val badgeText = when (animMode) {
                        GradesViewMode.ALL_MARKS -> "${filteredFeedGrades.size} ИЗ ${grades.size} ОЦ."
                        GradesViewMode.FIRST_TRIMESTER -> "$firstTrimesterMarksCount ОЦ."
                        GradesViewMode.SECOND_TRIMESTER -> "${currentTrimesterGrades.size} ОЦ."
                        GradesViewMode.THIRD_TRIMESTER -> "${thirdTrimesterGrades.size} ОЦ."
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(
                                text = headerTitle,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.4.sp,
                                color = NothingBlack.copy(alpha = 0.65f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = displayScore?.let { "%.2f".format(it) } ?: "—",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                                color = NothingBlack
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                color = NothingBlack,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.0.sp,
                                    color = NothingWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            if (animMode == GradesViewMode.FIRST_TRIMESTER) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${finalSummaries.size} ПРЕДМ.",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NothingBlack.copy(alpha = 0.65f)
                                )
                            } else if (firstTrimesterAvg != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "1 ТРИМ.: %.2f".format(firstTrimesterAvg),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NothingBlack.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GradesViewMode.entries.forEach { itemMode ->
                    val selected = itemMode == mode
                    val tabBg by animateColorAsState(
                        targetValue = if (selected) NothingWhite else NothingSurface,
                        animationSpec = tween(180),
                        label = "GradesModeBg"
                    )
                    val tabBorder by animateColorAsState(
                        targetValue = if (selected) NothingWhite else NothingBorder,
                        animationSpec = tween(180),
                        label = "GradesModeBorder"
                    )
                    val tabText by animateColorAsState(
                        targetValue = if (selected) NothingBlack else NothingMuted,
                        animationSpec = tween(180),
                        label = "GradesModeText"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tabBg)
                            .border(
                                width = 1.dp,
                                color = tabBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { mode = itemMode }
                    ) {
                        Text(
                            text = itemMode.label,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = tabText
                        )
                    }
                }
            }
        }

        item {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    directionalSlideTransition(targetState.ordinal >= initialState.ordinal)
                },
                label = "GradesModeContentTransition"
            ) { animMode ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val analyticsScores = when (animMode) {
                        GradesViewMode.ALL_MARKS -> grades.map { it.score }.reversed()
                        GradesViewMode.FIRST_TRIMESTER -> firstTrimesterGrades.map { it.score }.reversed()
                        GradesViewMode.SECOND_TRIMESTER -> currentTrimesterGrades.map { it.score }.reversed()
                        GradesViewMode.THIRD_TRIMESTER -> thirdTrimesterGrades.map { it.score }.reversed()
                    }
                    if (analyticsScores.isNotEmpty()) {
                        GradesDotAnalyticsCard(
                            scores = analyticsScores,
                            periodTag = animMode.label
                        )
                    }

                    when (animMode) {
                        GradesViewMode.ALL_MARKS -> {
                            WeekDayStrip(
                                selectedDate = selectedDate,
                                datesWithItems = datesWithGrades,
                                onSelectDate = onSelectDate,
                                onShiftWeek = onShiftWeek,
                                showAllWeek = showAllWeek,
                                onToggleShowAllWeek = onToggleShowAllWeek,
                                horizontalPadding = 0.dp
                            )

                            val gradesPageKey = Triple(selectedDate, gradesMonday, showAllWeek)
                    AnimatedContent(
                        targetState = gradesPageKey,
                        transitionSpec = {
                            val forward = if (targetState.second != initialState.second) {
                                targetState.second >= initialState.second
                            } else {
                                targetState.first >= initialState.first
                            }
                            directionalSlideTransition(forward)
                        },
                        label = "GradesFeedDayWeekTransition"
                    ) { (animDate, animMonday, animShowAll) ->
                        val animWeekStartIso = animMonday.toString()
                        val animWeekEndIso = animMonday.plusDays(6).toString()
                        val animSelectedIso = animDate.toString()
                        val pageGrades = remember(gradesWithIso, animSelectedIso, animWeekStartIso, animWeekEndIso, animShowAll) {
                            if (animShowAll) {
                                gradesWithIso.filter { (_, iso) ->
                                    iso.isNotBlank() && iso >= animWeekStartIso && iso <= animWeekEndIso
                                }.map { it.first }
                            } else {
                                gradesWithIso.filter { (_, iso) ->
                                    iso == animSelectedIso
                                }.map { it.first }
                            }
                        }

                        if (pageGrades.isEmpty()) {
                            Surface(
                                color = NothingSurface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, NothingBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Text(
                                        text = "ОЦЕНОК НЕТ",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        letterSpacing = 1.4.sp,
                                        color = NothingWhite
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (animShowAll) {
                                            "За эту неделю оценок нет — переключи неделю стрелками выше."
                                        } else {
                                            "За $animSelectedIso оценок нет — нажми «ВСЯ НЕД.» или выбери подсвеченный день."
                                        },
                                        fontSize = 13.sp,
                                        color = NothingMuted
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                pageGrades.forEach { grade ->
                                    Surface(
                                        color = NothingSurface,
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, NothingBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(18.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(if (grade.score == 5) NothingWhite else NothingSurfaceElevated)
                                                    .border(1.dp, NothingBorder, CircleShape)
                                            ) {
                                                Text(
                                                    text = grade.score.toString(),
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 20.sp,
                                                    color = if (grade.score == 5) NothingBlack else NothingWhite
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(14.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = grade.subject,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = NothingWhite,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "${grade.dateLabel} · ${grade.weight}",
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 11.sp,
                                                        color = NothingMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                val subtitle = buildString {
                                                    append(grade.comment)
                                                    if (grade.periodTitle.isNotBlank()) {
                                                        if (isNotEmpty()) append(" · ")
                                                        append(grade.periodTitle.replace("Аттестационный период", "Триместр"))
                                                    }
                                                }
                                                Text(
                                                    text = subtitle,
                                                    fontSize = 12.sp,
                                                    color = NothingMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

            GradesViewMode.FIRST_TRIMESTER -> {
                finalSummaries.forEach { summary ->
                    val isFive = summary.latestFinalMark == "5"
                    val p1Marks = remember(summary.period1MarksCsv) {
                        summary.period1MarksCsv.split(",").filter { it.isNotBlank() }
                    }
                    Surface(
                        color = NothingSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                val matching = grades
                                    .filter { it.subject == summary.subjectName && !it.isCurrentPeriod }
                                    .map { it.score to it.numericWeight() }
                                val marksWithWeights = if (matching.isNotEmpty()) {
                                    matching
                                } else {
                                    p1Marks.mapNotNull { it.toIntOrNull()?.let { s -> s to 1 } }
                                }
                                calcTarget = GradeCalcTarget(
                                    subjectName = summary.subjectName,
                                    periodLabel = "1 ТРИМЕСТР",
                                    existingMarks = marksWithWeights,
                                    officialAverage = summary.period1Average.replace(",", ".").toDoubleOrNull()
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = summary.subjectName,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = NothingWhite
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val subLine = buildString {
                                        if (summary.period1Average.isNotBlank()) {
                                            append("Ср. балл: ${summary.period1Average}")
                                        }
                                        if (summary.finalMarksSummary.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(summary.finalMarksSummary)
                                        }
                                    }
                                    Text(
                                        text = subLine,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = NothingMuted
                                    )
                                }
                                if (summary.latestFinalMark.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isFive) NothingWhite else NothingSurfaceElevated)
                                            .border(1.dp, NothingBorder, CircleShape)
                                    ) {
                                        Text(
                                            text = summary.latestFinalMark,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = if (isFive) NothingBlack else NothingWhite
                                        )
                                    }
                                }
                            }
                            if (p1Marks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    p1Marks.forEach { scoreStr ->
                                        val isFiveMark = scoreStr == "5"
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(if (isFiveMark) NothingWhite else NothingSurfaceElevated)
                                                .border(1.dp, NothingBorder, CircleShape)
                                        ) {
                                            Text(
                                                text = scoreStr,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = if (isFiveMark) NothingBlack else NothingWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GradesViewMode.SECOND_TRIMESTER -> {
                sortedCurrentSubjects.forEach { summary ->
                    val avgNumeric = summary.currentAverage.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val marks = remember(summary.currentMarksCsv) {
                        summary.currentMarksCsv.split(",").filter { it.isNotBlank() }
                    }
                    val trendSymbol = when (summary.dynamic.uppercase()) {
                        "UP" -> " ↑"
                        "DOWN" -> " ↓"
                        else -> ""
                    }

                    Surface(
                        color = NothingSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                val matching = grades
                                    .filter { it.subject == summary.subjectName && it.isCurrentPeriod }
                                    .map { it.score to it.numericWeight() }
                                val marksWithWeights = if (matching.isNotEmpty()) {
                                    matching
                                } else {
                                    marks.mapNotNull { it.toIntOrNull()?.let { s -> s to 1 } }
                                }
                                calcTarget = GradeCalcTarget(
                                    subjectName = summary.subjectName,
                                    periodLabel = "2 ТРИМЕСТР · КАЛЬКУЛЯТОР",
                                    existingMarks = marksWithWeights,
                                    officialAverage = summary.currentAverage.replace(",", ".").toDoubleOrNull()
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = summary.subjectName,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = NothingWhite
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = summary.currentPeriodTitle,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = NothingMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = if (avgNumeric >= 4.51) NothingWhite else NothingSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NothingBorder)
                                ) {
                                    Text(
                                        text = "${summary.currentAverage}$trendSymbol",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = when {
                                            summary.dynamic.equals("DOWN", true) && avgNumeric in 0.1..4.50 -> NothingRed
                                            avgNumeric >= 4.51 -> NothingBlack
                                            else -> NothingWhite
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (marks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    marks.forEach { scoreStr ->
                                        val isFive = scoreStr == "5"
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isFive) NothingWhite else NothingSurfaceElevated)
                                                .border(1.dp, NothingBorder, CircleShape)
                                        ) {
                                            Text(
                                                text = scoreStr,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isFive) NothingBlack else NothingWhite
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Во 2-м триместре оценок пока нет · тапни для расчёта",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = NothingMuted
                                )
                            }

                            if (summary.targetHint.isNotBlank() || summary.finalMarksSummary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = summary.finalMarksSummary.ifBlank { "ОБЩ.: ${summary.averageByAll}" }.uppercase(),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = NothingMuted
                                    )
                                    if (summary.targetHint.isNotBlank()) {
                                        Text(
                                            text = summary.targetHint.uppercase(),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = NothingRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GradesViewMode.THIRD_TRIMESTER -> {
                if (thirdTrimesterBySubject.isEmpty()) {
                    Surface(
                        color = NothingSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, NothingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Text(
                                text = "3 ТРИМЕСТР // ПУСТО",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 1.4.sp,
                                color = NothingWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "3-й триместр ещё не начался — оценки появятся здесь автоматически.",
                                fontSize = 13.sp,
                                color = NothingMuted
                            )
                        }
                    }
                } else {
                    thirdTrimesterBySubject.entries.forEach { (subj, subjGrades) ->
                        val avg = subjGrades.weightedAverage()
                        Surface(
                            color = NothingSurface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, NothingBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    calcTarget = GradeCalcTarget(
                                        subjectName = subj,
                                        periodLabel = "3 ТРИМЕСТР · КАЛЬКУЛЯТОР",
                                        existingMarks = subjGrades.map { it.score to it.numericWeight() },
                                        officialAverage = avg
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = subj,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = NothingWhite
                                    )
                                    Surface(
                                        color = if (avg >= 4.51) NothingWhite else NothingSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, NothingBorder)
                                    ) {
                                        Text(
                                            text = "%.2f".format(avg),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (avg >= 4.51) NothingBlack else NothingWhite,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjGrades.forEach { g ->
                                        val isFive = g.score == 5
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isFive) NothingWhite else NothingSurfaceElevated)
                                                .border(1.dp, NothingBorder, CircleShape)
                                        ) {
                                            Text(
                                                text = g.score.toString(),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isFive) NothingBlack else NothingWhite
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                    }
                }
            }
        }
    }

    calcTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { calcTarget = null },
            sheetState = sheetState,
            containerColor = NothingBlack,
            contentColor = NothingWhite
        ) {
            GradeCalculatorSheetContent(target = target)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GradeCalculatorSheetContent(target: GradeCalcTarget) {
    val simulated = remember(target) { mutableStateListOf<Pair<Int, Int>>() }
    var selectedWeight by remember(target) { mutableIntStateOf(1) }

    val baseSum = remember(target) { target.existingMarks.sumOf { (s, w) -> s * w } }
    val baseWeight = remember(target) { target.existingMarks.sumOf { (_, w) -> w } }
    val simSum = simulated.sumOf { (s, w) -> s * w }
    val simWeight = simulated.sumOf { (_, w) -> w }

    val totalWeight = baseWeight + simWeight
    val baseAvg = target.officialAverage
        ?: if (baseWeight > 0) baseSum.toDouble() / baseWeight else null
    val newAvg = if (totalWeight > 0) (baseSum + simSum).toDouble() / totalWeight else null
    val delta = if (baseAvg != null && newAvg != null) newAvg - baseAvg else null

    val neededFivesFor5 = remember(baseSum, baseWeight, simSum, simWeight) {
        val curS = baseSum + simSum
        val curW = baseWeight + simWeight
        if (curW > 0 && curS.toDouble() / curW >= 4.51) {
            0
        } else {
            var extra = 1
            while (extra <= 20 && (curS + extra * 5).toDouble() / (curW + extra) < 4.51) {
                extra++
            }
            if (extra > 20) null else extra
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Text(
            text = "КАЛЬКУЛЯТОР // ${target.periodLabel}",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            color = NothingMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = target.subjectName,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = NothingWhite
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = NothingWhite,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(18.dp)
            ) {
                Column {
                    Text(
                        text = if (simulated.isEmpty()) "ТЕКУЩИЙ БАЛЛ" else "ПРОГНОЗ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = NothingBlack.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = newAvg?.let { "%.2f".format(it) } ?: "—",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            color = NothingBlack
                        )
                        if (delta != null && simulated.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            val sign = if (delta >= 0) "+" else ""
                            Text(
                                text = "$sign${"%.2f".format(delta)}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (delta >= 0) NothingBlack else NothingRed,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = NothingBlack,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    val hint = when {
                        neededFivesFor5 == 0 -> "ВЫХОДИТ 5 ✓"
                        neededFivesFor5 != null -> "ДО 5: ЕЩЁ $neededFivesFor5×5"
                        else -> "ВЕС: $totalWeight"
                    }
                    Text(
                        text = hint,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = NothingWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "ОЦЕНКИ (${target.existingMarks.size} + ${simulated.size} ВИРТ. · ТАП УДАЛЯЕТ)",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            color = NothingMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (target.existingMarks.isEmpty() && simulated.isEmpty()) {
            Text(
                text = "Пока нет оценок — жми +5/+4/+3/+2 ниже для симуляции.",
                fontSize = 12.sp,
                color = NothingMuted
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 132.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    target.existingMarks.forEach { (s, w) ->
                        Surface(
                            color = if (s == 5) NothingWhite else NothingSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, NothingBorder)
                        ) {
                            Text(
                                text = if (w > 1) "$s×$w" else "$s",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (s == 5) NothingBlack else NothingWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    simulated.forEachIndexed { idx, (s, w) ->
                        Surface(
                            color = NothingSurfaceElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, NothingRed),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { simulated.removeAt(idx) }
                        ) {
                            Text(
                                text = if (w > 1) "+$s×$w" else "+$s",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = NothingWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ВЕС ОЦЕНКИ",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = NothingMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 3).forEach { w ->
                    val sel = selectedWeight == w
                    Surface(
                        color = if (sel) NothingWhite else NothingSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (sel) NothingWhite else NothingBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedWeight = w }
                    ) {
                        Text(
                            text = "x$w",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (sel) NothingBlack else NothingWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(5, 4, 3, 2).forEach { score ->
                Button(
                    onClick = { simulated.add(score to selectedWeight) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (score == 5) NothingWhite else NothingSurface,
                        contentColor = if (score == 5) NothingBlack else NothingWhite
                    ),
                    border = if (score == 5) null else BorderStroke(1.dp, NothingBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = "+$score",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        if (simulated.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { simulated.clear() },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "СБРОСИТЬ ВИРТУАЛЬНЫЕ",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = NothingMuted
                )
            }
        }
    }
}

@Composable
private fun GradesDotAnalyticsCard(
    scores: List<Int>,
    periodTag: String
) {
    var expanded by remember { mutableStateOf(true) }

    val counts = remember(scores) {
        mapOf(
            5 to scores.count { it == 5 },
            4 to scores.count { it == 4 },
            3 to scores.count { it == 3 },
            2 to scores.count { it <= 2 }
        )
    }
    val total = scores.size.coerceAtLeast(1)
    val runningAvgs = remember(scores) {
        val recent = scores.takeLast(20)
        var sum = 0.0
        recent.mapIndexed { idx, s ->
            sum += s
            (sum / (idx + 1)).toFloat()
        }
    }

    Surface(
        color = NothingSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NothingBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NothingRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "АНАЛИТИКА // MATRIX ($periodTag)",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = NothingWhite
                    )
                }
                Text(
                    text = if (expanded) "СКРЫТЬ ▴" else "5×${counts[5]} · 4×${counts[4]} ▾",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = NothingMuted
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))

                // Dot-matrix sparkline of running average across recent marks
                if (runningAvgs.size >= 2) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                    ) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val padX = 10.dp.toPx()
                        val padY = 8.dp.toPx()
                        val w = (size.width - padX * 2).coerceAtLeast(1f)
                        val h = (size.height - padY * 2).coerceAtLeast(1f)

                        // Horizontal reference guides for 5.0 and 4.0 and 3.0
                        listOf(5f, 4f, 3f).forEach { level ->
                            val y = padY + ((5f - level) / 3f) * h
                            drawLine(
                                color = NothingBorder,
                                start = Offset(padX, y),
                                end = Offset(size.width - padX, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dash
                            )
                        }

                        val pts = runningAvgs.mapIndexed { idx, avg ->
                            val x = padX + (idx.toFloat() / (runningAvgs.size - 1)) * w
                            val clamped = avg.coerceIn(2f, 5f)
                            val y = padY + ((5f - clamped) / 3f) * h
                            Offset(x, y)
                        }

                        for (i in 0 until pts.size - 1) {
                            drawLine(
                                color = NothingWhite.copy(alpha = 0.35f),
                                start = pts[i],
                                end = pts[i + 1],
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }

                        pts.forEachIndexed { idx, pt ->
                            val isLast = idx == pts.lastIndex
                            drawCircle(
                                color = if (isLast) NothingRed else NothingWhite,
                                radius = if (isLast) 4.2.dp.toPx() else 2.6.dp.toPx(),
                                center = pt
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 5 / 4 / 3 / 2 dot-matrix frequency bars
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(5, 4, 3, 2).forEach { score ->
                        val cnt = counts[score] ?: 0
                        val pct = (cnt * 100) / total
                        val maxDots = 12
                        val filledDots = ((cnt.toFloat() / total) * maxDots)
                            .let { kotlin.math.round(it).toInt() }
                            .coerceIn(if (cnt > 0) 1 else 0, maxDots)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (score == 2) "≤2" else " $score",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (score == 5) NothingWhite else NothingMuted,
                                modifier = Modifier.width(24.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                repeat(maxDots) { idx ->
                                    val filled = idx < filledDots
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    !filled -> NothingBlack
                                                    score <= 3 -> NothingRed
                                                    score == 5 -> NothingWhite
                                                    else -> NothingOffWhite.copy(alpha = 0.72f)
                                                }
                                            )
                                            .border(
                                                width = if (filled) 0.dp else 1.dp,
                                                color = NothingBorder,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                            Text(
                                text = "$cnt ($pct%)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = NothingMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
