package com.thecutestgirl.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thecutestgirl.app.ui.theme.Pink
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** 周一为首列，只为实际需要的周分配空间。 */
internal fun calendarWeeks(month: YearMonth): List<List<LocalDate?>> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val count = month.lengthOfMonth()
    return List(((offset + count + 6) / 7) * 7) { index ->
        val day = index - offset + 1
        if (day in 1..count) month.atDay(day) else null
    }.chunked(7)
}

/** 浮窗直接锚定日期行，退出动效结束后再销毁窗口。 */
@Composable
internal fun HomeCalendarPopup(
    expanded: Boolean,
    anchor: Rect,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    if (anchor.isEmpty || (!expanded && visible.isIdle)) return

    val density = LocalDensity.current
    val safeBottom = WindowInsets.safeDrawing.getBottom(density)
    val remaining = LocalView.current.rootView.height - anchor.bottom - safeBottom
    val width = with(density) { minOf(352.dp, anchor.width.toDp()) }
    // 普通短屏给底栏让位。极矮窗口至少留三周可滚动区域，绝不越过系统导航栏。
    val bottomBar = LocalAppBottomInset.current
    val height = with(density) {
        val safe = (remaining.toDp() - 24.dp).coerceAtLeast(0.dp)
        val aboveBar = safe - (bottomBar - safeBottom.toDp()).coerceAtLeast(0.dp)
        minOf(safe, aboveBar.coerceAtLeast(224.dp))
    }
    val rise = with(density) { 8.dp.roundToPx() }
    val origin = TransformOrigin(0.5f, 0f)
    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, anchor.height.roundToInt()),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { -rise } +
                scaleIn(tween(200), initialScale = 0.96f, transformOrigin = origin),
            exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -rise } +
                scaleOut(tween(150), targetScale = 0.96f, transformOrigin = origin)
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    .width(width).heightIn(max = height),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun CalendarPanel(
    initialMonth: YearMonth,
    monthly: Boolean,
    grid: @Composable (YearMonth) -> Unit
) {
    var month by remember { mutableStateOf(initialMonth) }
    val step = if (monthly) 12L else 1L
    var showYears by remember { mutableStateOf(false) }
    val years = minOf(1900, initialMonth.year)..maxOf(2100, initialMonth.year)
    val titleSize = with(LocalDensity.current) { 17.sp.toDp().coerceAtMost(22.dp).toSp() }
    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (!showYears) {
                IconButton(
                    onClick = { month = month.minusMonths(step) },
                    enabled = month.year > years.first || (!monthly && month.monthValue > 1)
                ) { Icon(Icons.Outlined.ChevronLeft, if (monthly) "上一年" else "上个月") }
            }
            Row(
                Modifier.weight(1f).height(48.dp).clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = if (showYears) "返回" else "选择年份") {
                        showYears = !showYears
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when {
                        showYears -> "选择年份"
                        monthly -> "${month.year}年"
                        else -> "${month.year}年${month.monthValue}月"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = titleSize, lineHeight = titleSize * 1.25f, maxLines = 1
                )
                Icon(Icons.Outlined.ExpandMore, null, Modifier.size(20.dp).rotate(if (showYears) 180f else 0f))
            }
            if (!showYears) {
                IconButton(
                    onClick = { month = month.plusMonths(step) },
                    enabled = month.year < years.last || (!monthly && month.monthValue < 12)
                ) { Icon(Icons.Outlined.ChevronRight, if (monthly) "下一年" else "下个月") }
            }
        }
        if (showYears) {
            val firstRow = ((month.year - years.first) / 3 - 2).coerceAtLeast(0)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = rememberLazyGridState(initialFirstVisibleItemIndex = firstRow * 3),
                modifier = Modifier.height(240.dp)
            ) {
                items(years.last - years.first + 1) { index ->
                    val year = years.first + index
                    val active = year == month.year
                    Box(
                        Modifier.height(48.dp).clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable(role = Role.Button) {
                                month = month.withYear(year)
                                showYears = false
                            }.semantics { selected = active },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${year}年", fontSize = titleSize, lineHeight = titleSize * 1.25f)
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = month,
                modifier = Modifier.weight(1f, fill = false),
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    val enter = slideInHorizontally(tween(180)) { direction * it / 4 } + fadeIn(tween(180))
                    val exit = slideOutHorizontally(tween(180)) { -direction * it / 4 } + fadeOut(tween(180))
                    (enter togetherWith exit).using(SizeTransform { _, _ -> tween(180) })
                },
                label = "calendarMonth"
            ) { page ->
                grid(page)
            }
        }
    }
}

@Composable
internal fun YearGrid(
    year: Int,
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    recordedMonths: (Int) -> Flow<List<String>>,
    onSelect: (YearMonth) -> Unit
) {
    val marked by remember(year, recordedMonths) { recordedMonths(year) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scheme = MaterialTheme.colorScheme
    val size = with(LocalDensity.current) { 17.sp.toDp().coerceAtMost(22.dp).toSp() }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        repeat(4) { row ->
            Row {
                repeat(3) { column ->
                    val month = YearMonth.of(year, row * 3 + column + 1)
                    val active = month == selectedMonth
                    val current = month == currentMonth
                    val recorded = month.toString() in marked
                    val label = "${month.year}年${month.monthValue}月" +
                        (if (current) "，本月" else "") + (if (recorded) "，有记录" else "")
                    Box(Modifier.weight(1f).height(56.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier.width(80.dp).height(48.dp).clip(CircleShape)
                                .background(if (active) Pink else Color.Transparent)
                                .then(if (current && !active) Modifier.border(1.dp, scheme.primary, CircleShape) else Modifier)
                                .clickable(role = Role.Button) { onSelect(month) }
                                .semantics { selected = active; contentDescription = label },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${month.monthValue}月",
                                modifier = Modifier.padding(bottom = 3.dp).clearAndSetSemantics {},
                                color = if (active) Color.White else scheme.onSurface,
                                fontSize = size, lineHeight = size * 1.2f
                            )
                            if (recorded) {
                                RecordDot(active, Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordDot(active: Boolean, modifier: Modifier) {
    val color = if (active) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
    Box(modifier.size(4.dp).background(color, CircleShape))
}

@Composable
internal fun MonthGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    recordedDates: (YearMonth) -> Flow<List<String>>,
    onSelect: (LocalDate) -> Unit
) {
    // 翻月动效中的两页各自读取所属月份，Room 返回结果后只更新对应网格。
    val dates by remember(month, recordedDates) { recordedDates(month) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val marked = remember(dates) { dates.toSet() }
    val scheme = MaterialTheme.colorScheme
    // 窄屏也保持七列。按格子大小限制双位数字的字号，给下方记录标记留出空间。
    val daySize = with(LocalDensity.current) { 16.sp.toDp().coerceAtMost(21.dp).toSp() }
    val weekSize = with(LocalDensity.current) { 13.sp.toDp().coerceAtMost(18.dp).toSp() }
    Column {
        Row {
            "一二三四五六日".forEach { label ->
                Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                    Text(label.toString(), color = scheme.onSurfaceVariant, fontSize = weekSize, lineHeight = weekSize)
                }
            }
        }
        val weeks = remember(month) { calendarWeeks(month) }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            weeks.forEach { week ->
                Row {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                            if (day != null) {
                                val active = day == selectedDate
                                val recorded = day.toString() in marked
                                val description = day.toCnFull() + (if (day == today) "，今天" else "") +
                                    (if (recorded) "，有记录" else "")
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .background(if (active) Pink else Color.Transparent)
                                        .then(if (day == today && !active) Modifier.border(1.dp, scheme.primary, CircleShape) else Modifier)
                                        .clickable(role = Role.Button) { onSelect(day) }
                                        .semantics { selected = active; contentDescription = description },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        day.dayOfMonth.toString(),
                                        modifier = Modifier.padding(bottom = 3.dp).clearAndSetSemantics {},
                                        color = if (active) Color.White else scheme.onSurface,
                                        fontSize = daySize, lineHeight = daySize * 1.15f
                                    )
                                    if (recorded) {
                                        RecordDot(active, Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp))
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
