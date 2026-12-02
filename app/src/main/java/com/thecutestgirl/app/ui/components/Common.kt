package com.thecutestgirl.app.ui.components

import com.thecutestgirl.app.ui.theme.appPalette
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.layout.Layout
import android.content.ActivityNotFoundException
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.thecutestgirl.app.data.PhotoStore
import com.thecutestgirl.app.ui.theme.DateNumberStyle
import com.thecutestgirl.app.ui.theme.EmptyTitleStyle
import com.thecutestgirl.app.ui.theme.SuccessGreen
import com.thecutestgirl.app.ui.theme.WarningAmber
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// ---------- 日期格式化 ----------
private val CN_FULL = DateTimeFormatter.ofPattern("yyyy年M月d日")
private val CN_SHORT = DateTimeFormatter.ofPattern("M月d日")

fun LocalDate.toCnFull(): String = format(CN_FULL)
fun LocalDate.toCnShort(): String = format(CN_SHORT)
fun LocalDate.toWeekday(): String = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINESE)

/**
 * 计算新的照片列表，并返回「需要删除的孤儿文件」。
 *
 * - 单图（maxPhotos == 1）：新选的图替换旧图；旧图进入孤儿列表（是否真删由调用方决定，
 *   编辑已有记录时旧图仍被数据库引用，要等保存成功后才由 ViewModel 删除）。
 * - 多图：保留前 maxPhotos 张，超出部分进入孤儿列表（这些是刚从相册复制进来的多余文件）。
 */
internal fun nextPhotoList(
    current: List<String>,
    added: List<String>,
    maxPhotos: Int
): Pair<List<String>, List<String>> {
    require(maxPhotos > 0) { "maxPhotos must be > 0" }
    if (added.isEmpty()) return current to emptyList()
    return if (maxPhotos == 1) {
        val result = added.takeLast(1)
        val replaced = current.filter { it !in result }
        result to replaced
    } else {
        val merged = current + added
        merged.take(maxPhotos) to merged.drop(maxPhotos)
    }
}

/** 二级页面顶栏：返回与操作分居两侧，标题保持视觉居中。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    icon: ImageVector,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    // 先测量两侧操作区，再对称为标题留宽，保存按钮变宽时标题仍居中。
    Layout(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        content = {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                ArtworkIcon(Icons.Outlined.ChevronLeft, contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val navigation = measurables[0].measure(loose)
        val actionArea = measurables[2].measure(loose)
        val sideWidth = maxOf(navigation.width, actionArea.width)
        val heading = measurables[1].measure(loose.copy(
            maxWidth = (constraints.maxWidth - sideWidth * 2).coerceAtLeast(0)))
        val barHeight = maxOf(56.dp.roundToPx(), navigation.height, actionArea.height, heading.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, barHeight) {
            navigation.placeRelative(0, (barHeight - navigation.height) / 2)
            heading.placeRelative((constraints.maxWidth - heading.width) / 2, (barHeight - heading.height) / 2)
            actionArea.placeRelative(constraints.maxWidth - actionArea.width, (barHeight - actionArea.height) / 2)
        }
    }
}

/** 破坏性操作行：48dp、错误色文字、无系统 ripple（只在允许删除时显示）。 */
@Composable
fun DestructiveAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = MaterialTheme.colorScheme.error
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

/**
 * 「今天」：跨午夜自动刷新，回到前台也会刷新。
 * 不要再用 `remember { LocalDate.now() }`（App 挂一夜后会停在昨天）。
 */
@Composable
fun rememberToday(): LocalDate {
    val lifecycleOwner = LocalLifecycleOwner.current
    var today by remember { mutableStateOf(LocalDate.now()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) today = LocalDate.now()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(today) {
        val now = LocalDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
        val waitMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
        delay(waitMs)
        today = LocalDate.now()
    }
    return today
}

// ---------- 空状态：模块图标和实际记录状态 ----------
@Composable
fun EmptyHint(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.FavoriteBorder
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArtworkIcon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text,
            color = scheme.onBackground,
            style = EmptyTitleStyle,
            textAlign = TextAlign.Center
        )
    }
}

// ---------- 「来自对方」标记：描边心形 + 昵称，弱化为辅助信息 ----------
@Composable
fun PartnerMark(name: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(name.ifBlank { "来自对方" }, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 144.dp))
    }
}

/** 固定大标题与右侧设置、新增操作。 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp)
            .padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                .then(if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, role = Role.Button, onClick = onClick) else Modifier),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp, lineHeight = 38.4.sp,
                    fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        if (onOpenSettings != null) {
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                ArtworkIcon(Icons.Outlined.Settings, contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
            }
        }
        if (onAdd != null) {
            IconButton(onClick = onAdd, modifier = Modifier.size(48.dp)) {
                ArtworkIcon(Icons.Outlined.Add, contentDescription = "新增记录",
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** 日期或月份选择、前后切换及可选的返回操作。 */
@Composable
fun DateNavRow(
    label: String,
    pickerActionLabel: String,
    onLabelClick: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    prevContentDescription: String,
    nextContentDescription: String,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    onSubLabelClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                ArtworkIcon(Icons.Outlined.ChevronLeft, contentDescription = prevContentDescription,
                    modifier = Modifier.size(20.dp))
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceVariant)
                        .clickable(role = Role.Button, onClickLabel = pickerActionLabel, onClick = onLabelClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        modifier = Modifier.weight(1f, fill = false),
                        style = DateNumberStyle,
                        color = scheme.onSurface,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                    ArtworkIcon(Icons.Outlined.ExpandMore, contentDescription = null,
                        tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                ArtworkIcon(Icons.Outlined.ChevronRight, contentDescription = nextContentDescription,
                    modifier = Modifier.size(20.dp))
            }
        }
        if (!subLabel.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            if (onSubLabelClick != null) {
                SoftCapsuleButton(onClick = onSubLabelClick) {
                    Text(subLabel, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                }
            } else {
                Box(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(subLabel, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * 横向日期条：一个月里的每一天一个 chip，可横向滚动切换、点击选中。
 * - 选中：玫瑰色底 + 对应高对比文字
 * - 今天：未选中时给一圈主色描边
 * - 有记录：数字下方一个主色小圆点（一眼看出哪天记过）
 * 选中项已完整可见时保持当前位置。
 */
@Composable
fun DayStrip(
    month: YearMonth,
    daysWithPhotos: Set<LocalDate>,
    selected: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val days = remember(month) { (1..month.lengthOfMonth()).map { month.atDay(it) } }
    val listState = rememberLazyListState()
    val dayShape = RoundedCornerShape(12.dp)

    LaunchedEffect(month, selected) {
        val index = days.indexOf(selected)
        if (index < 0) return@LaunchedEffect

        val layout = listState.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.key == selected.toString() }
        when {
            item == null -> listState.animateScrollToItem(index)
            item.offset < layout.viewportStartOffset ->
                listState.animateScrollBy((item.offset - layout.viewportStartOffset).toFloat())
            item.offset + item.size > layout.viewportEndOffset ->
                listState.animateScrollBy((item.offset + item.size - layout.viewportEndOffset).toFloat())
            else -> Unit
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = days, key = { it.toString() }) { day ->
            val isSelected = day == selected
            val isToday = day == today
            val hasPhoto = day in daysWithPhotos
            val textColor = when {
                isSelected -> scheme.onPrimaryContainer
                isToday -> scheme.primary
                else -> scheme.onSurface
            }
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .clip(dayShape)
                    .background(
                        if (isSelected) scheme.primaryContainer else Color.Transparent
                    )
                    .then(
                        if (isToday && !isSelected) {
                            Modifier.border(
                                width = 1.dp,
                                color = scheme.primary.copy(alpha = 0.55f),
                                shape = dayShape
                            )
                        } else Modifier
                    )
                    .selectable(
                        selected = isSelected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(day) },
                        role = Role.Tab
                    )
                    .semantics {
                        contentDescription = day.toCnFull()
                        stateDescription = buildList {
                            if (isToday) add("今天")
                            if (hasPhoto) add("有记录")
                        }.joinToString("，")
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${day.dayOfMonth}",
                    style = DateNumberStyle,
                    color = textColor
                )
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.CHINESE),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasPhoto) {
                                (if (isSelected) scheme.onPrimaryContainer else scheme.primary).copy(alpha = 0.7f)
                            } else Color.Transparent
                        )
                )
            }
        }
    }
}

// ---------- 月份选择弹窗：年份切换 + 3×4 月份网格 ----------
@Composable
fun AppMonthPickerDialog(
    initial: YearMonth,
    minYear: Int,
    maxYear: Int,
    onPick: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var year by remember { mutableStateOf(initial.year) }
    var month by remember { mutableStateOf(initial.monthValue) }
    val scheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            MatchDialogSystemBars()
            Text("选择月份", style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (year > minYear) year-- },
                        enabled = year > minYear
                    ) {
                        ArtworkIcon(Icons.Outlined.ChevronLeft, contentDescription = "上一年")
                    }
                    Text(
                        "${year}年",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { if (year < maxYear) year++ },
                        enabled = year < maxYear
                    ) {
                        ArtworkIcon(Icons.Outlined.ChevronRight, contentDescription = "下一年")
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0..3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (col in 0..2) {
                                val m = row * 3 + col + 1
                                val selected = m == month
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .then(
                                            if (selected) {
                                                Modifier.background(scheme.primary.copy(alpha = 0.18f))
                                            } else Modifier
                                        )
                                        .clickable { month = m }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${m}月",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) scheme.primary else scheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(YearMonth.of(year, month)) }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ---------- 日历选日期弹窗 ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    onPick(java.time.Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                }
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    ) {
        MatchDialogSystemBars()
        DatePicker(state = state)
    }
}

// ---------- 删除确认弹窗 ----------
@Composable
fun ConfirmDeleteDialog(visible: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            MatchDialogSystemBars()
            Text("删除", style = MaterialTheme.typography.titleMedium)
        },
        text = { Text("删除后就找不回来了，确定要删除吗？", style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/**
 * 同步状态：空闲 / 同步中 / 成功 / 部分同步 / 失败。
 */
enum class SyncStatusKind { Idle, Syncing, Success, Partial, Failure }

/**
 * 同步状态条：图标 + 场景化文案 + 可选原因 + 失败重试。
 * - 空闲：灰色小图标「未同步」
 * - 同步中：环形进度 +「同步中…」（调用方同时禁用触发按钮）
 * - 成功：绿色对勾 +「已同步」+ 上次时间
 * - 部分同步：显示待重传记录或本轮跳过的数据
 * - 失败：红色 +「同步失败」+ 简短原因 + 重试按钮
 */
@Composable
fun SyncStatusBar(
    kind: SyncStatusKind,
    subText: String? = null,
    reason: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val title = when (kind) {
        SyncStatusKind.Idle -> "未同步"
        SyncStatusKind.Syncing -> "同步中…"
        SyncStatusKind.Success -> "已同步"
        SyncStatusKind.Partial -> "部分同步"
        SyncStatusKind.Failure -> "同步失败"
    }
    val iconTint = when (kind) {
        SyncStatusKind.Success -> if (appPalette.isDark) Color(0xFF83CAA5) else SuccessGreen
        SyncStatusKind.Partial -> MaterialTheme.colorScheme.tertiary
        SyncStatusKind.Failure -> scheme.error
        SyncStatusKind.Idle -> scheme.onSurfaceVariant
        SyncStatusKind.Syncing -> scheme.secondary
    }
    val titleColor = when (kind) {
        SyncStatusKind.Failure -> scheme.error
        else -> scheme.onSurface
    }

    val retryButton: @Composable () -> Unit = {
        if (onRetry != null) {
            SoftCapsuleButton(onClick = onRetry) {
                Text("重试", style = MaterialTheme.typography.labelLarge, color = iconTint)
            }
        }
    }
    val detail = reason?.takeIf { it.isNotBlank() } ?: subText?.takeIf { it.isNotBlank() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .solidCard(cornerRadius = 16.dp)
            .padding(16.dp)
    ) {
        val stackRetry = onRetry != null && (maxWidth < 260.dp || LocalDensity.current.fontScale > 1.3f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (kind == SyncStatusKind.Syncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = scheme.secondary
                    )
                } else {
                    ArtworkIcon(
                        imageVector = when (kind) {
                            SyncStatusKind.Success -> Icons.Outlined.CheckCircleOutline
                            SyncStatusKind.Partial -> Icons.Outlined.Warning
                            SyncStatusKind.Failure -> Icons.Outlined.CloudOff
                            else -> Icons.Outlined.CloudQueue
                        },
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.labelLarge, color = titleColor)
                    if (detail != null) {
                        Text(detail, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                }
                if (!stackRetry) retryButton()
            }
            if (stackRetry) {
                Box(Modifier.align(Alignment.End)) { retryButton() }
            }
        }
    }
}

/**
 * 照片占位只展示真实状态，有同步回调时整张照片提供重试操作及其语义名称。
 * 高度/比例由调用方通过 [modifier] 决定，组件内部不写死。
 */
@Composable
fun PhotoSyncPlaceholder(
    failed: Boolean,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val status = if (failed) "照片同步失败" else "照片未同步"
    Box(
        modifier = modifier
            .background(scheme.surfaceVariant)
            .then(if (onRetry != null) Modifier.clickable(
                role = Role.Button, onClickLabel = "重新同步", onClick = onRetry
            ) else Modifier)
            .semantics { stateDescription = status },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Text("重试", style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * 本地照片统一入口（P1-PERF-8）：缓存 key 带上文件修改时间。
 * 瘦身会原地覆盖同名文件，不带 lastModified 时 Coil 会继续显示旧图。
 */
@Composable
fun PhotoImage(
    file: File,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(file)
            .memoryCacheKey("${file.name}:${file.lastModified()}")
            .diskCacheKey("${file.name}:${file.lastModified()}")
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

// ---------- 全屏看大图（支持左右滑 / 双指缩放 / 双击放大，单击关闭）----------
@Composable
fun PhotoViewerDialog(
    context: Context,
    photos: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (photos.isEmpty()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val safeIndex = initialIndex.coerceIn(0, photos.lastIndex)
        val pagerState = rememberPagerState(
            initialPage = safeIndex,
            pageCount = { photos.size }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                ZoomablePhoto(
                    file = PhotoStore.file(context, photos[page]),
                    onTap = onDismiss
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(8.dp)
                    .heightIn(min = 48.dp)
            ) {
                if (photos.size > 1) {
                    val page = pagerState.currentPage + 1
                    Text(
                        "$page / ${photos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center).clearAndSetSemantics {
                            contentDescription = "第 $page 张，共 ${photos.size} 张"
                        }
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)
                ) {
                    ArtworkIcon(
                        Icons.Outlined.Close,
                        contentDescription = "关闭",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/** 兼容单图调用 */
@Composable
fun PhotoViewerDialog(context: Context, name: String, onDismiss: () -> Unit) {
    PhotoViewerDialog(context = context, photos = listOf(name), initialIndex = 0, onDismiss = onDismiss)
}

@Composable
private fun ZoomablePhoto(file: File, onTap: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    offset = if (scale <= 1.01f) Offset.Zero else offset + pan
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        PhotoImage(
            file = file,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

/** 照片右上角的小圆底删除键：视觉 32dp，热区 48dp（Android 最小触摸目标）。 */
@Composable
private fun PhotoRemoveButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(scheme.surface.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center
        ) {
            ArtworkIcon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "移除照片",
                tint = scheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** 相机在前台或处理中返回 null，避免覆盖仍待交付的文件名。 */
@Composable
internal fun rememberDraftCameraLauncher(
    photos: List<String>,
    onCaptured: suspend (String) -> Unit
): (() -> Unit)? {
    val context = LocalContext.current
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var capturedPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val currentPhotos by rememberUpdatedState(photos)
    val deliver by rememberUpdatedState(onCaptured)

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        cameraTarget?.let { name ->
            if (ok) capturedPhoto = name else PhotoStore.delete(context, name)
        }
        cameraTarget = null
    }
    LaunchedEffect(capturedPhoto) {
        val name = capturedPhoto ?: return@LaunchedEffect
        val ready = PhotoStore.finishCameraDraft(context, name)
        if (ready != null && ready !in currentPhotos) deliver(ready)
        capturedPhoto = null
    }

    if (cameraTarget != null || capturedPhoto != null) return null
    return {
        if (cameraTarget == null && capturedPhoto == null) {
            val (file, uri) = PhotoStore.newCameraTarget(context, draft = true)
            cameraTarget = file.name
            try {
                takePicture.launch(uri)
            } catch (_: ActivityNotFoundException) {
                cameraTarget = null
                PhotoStore.delete(context, file.name)
            }
        }
    }
}

/**
 * 图文一体卡片（v2.4.4 建立，v2.4.5 玻璃化；v2.8.0 拆出「备注 / 评论」双区）。
 *
 * 层次做法：
 * 1. 卡片本身 = 玻璃面板（[solidCard]：深色底 + 7% 白玻璃 + 1dp 半透边框 + 内发光）
 * 2. 照片 8dp 内缩 + 8dp 圆角（16−8 的嵌套关系），与卡片留白基线一致
 * 3. 各区之间只放一条 1dp 发丝分割线，连而不糊
 * 4. 输入区去掉外框与底色，由卡片充当容器
 *
 * ## 备注区 / 评论区分离
 * 一条记录上有两个「写字的位置」，各有唯一写者：
 * - **备注（note）**：只有上传人能写，对方只读
 * - **评论（reply）**：只有对方能写，上传人只读
 *
 * 两个人各写各的区，谁也不能改对方那句。[SyncEngine] 里按字段时间戳做合并
 * （noteUpdatedAt / replyUpdatedAt），两条线互不覆盖。
 *
 * @param noteEditable 我是不是上传人；false 时备注只读
 * @param noteAuthorName 备注区标签（对方看时是上传人昵称）；空 = 我就是上传人，不贴标签
 * @param onReplyChange 传 null 表示这张卡不显示评论区（列表页缩略场景）
 * @param replyEditable 我是不是对方（评论写者）；false 时评论区只读
 * @param replyAuthorName 评论作者昵称；空表示还没有评论
 * @param photoEditable false 时照片区只保留查看，不出现换图/拍照按钮
 */
@Composable
fun PhotoNoteCard(
    photos: List<String>,
    onPhotosChanged: (List<String>) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    noteLabel: String,
    modifier: Modifier = Modifier,
    allowRemove: Boolean = true,
    maxPhotos: Int = 1,
    photoRatio: Float = 4f / 5f,
    cardCorner: Dp = 20.dp,
    /** 我是不是上传人；false 时备注只读 */
    noteEditable: Boolean = true,
    /** 备注区标签；空 = 我就是上传人，不贴标签 */
    noteAuthorName: String = "",
    /** 对方写的评论 */
    reply: String = "",
    /** null = 不显示评论区（列表缩略场景） */
    onReplyChange: ((String) -> Unit)? = null,
    /** 我是不是对方；false 时评论区只读 */
    replyEditable: Boolean = false,
    /** 评论作者昵称；空表示还没有评论 */
    replyAuthorName: String = "",
    replyLabel: String = "评论",
    /** false 时照片区只保留查看 */
    photoEditable: Boolean = true
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var viewerPhoto by remember { mutableStateOf<String?>(null) }
    val currentPhotos by rememberUpdatedState(photos)
    val updatePhotos by rememberUpdatedState(onPhotosChanged)

    suspend fun deliver(names: List<String>) {
        val (next, orphans) = nextPhotoList(currentPhotos, names, maxPhotos)
        updatePhotos(next)
        // 被替换的旧图仍被数据库引用，保存成功后由 ViewModel 删除。
        withContext(Dispatchers.IO) {
            orphans.filter { it in names }.forEach { PhotoStore.delete(context, it) }
        }
    }

    val launchCamera = rememberDraftCameraLauncher(photos) { deliver(listOf(it)) }
    val pickSingle = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                PhotoStore.saveFromUri(context, uri, draft = true)?.let { deliver(listOf(it)) }
            }
        }
    }
    // 注意：PickMultipleVisualMedia 的构造里有 require(maxItems > 1)，
    // 单图场景（maxPhotos == 1）传 1 会在组合阶段直接抛 IllegalArgumentException。
    // 这里永远构造一个合法的多选合约，实际是否走它由 launchGallery 决定。
    val pickMultiple = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxPhotos.coerceAtLeast(2))
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                // 先按剩余名额截断，再复制进私有目录，避免「复制了又丢弃」产生孤儿文件
                val remaining = (maxPhotos - currentPhotos.size).coerceAtLeast(1)
                val saved = uris.take(remaining).mapNotNull { PhotoStore.saveFromUri(context, it, draft = true) }
                if (saved.isNotEmpty()) deliver(saved)
            }
        }
    }
    val launchGallery: () -> Unit = {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (maxPhotos > 1) {
            // 系统照片选择器可能对可选数量另有限制（createIntent 里还有一条 require），
            // 越界时退回单选，避免直接崩在这句话上
            val launched = runCatching { pickMultiple.launch(request) }.isSuccess
            if (!launched) pickSingle.launch(request)
        } else {
            pickSingle.launch(request)
        }
    }

    if (viewerPhoto != null) {
        val index = photos.indexOf(viewerPhoto).coerceAtLeast(0)
        PhotoViewerDialog(
            context = context,
            photos = photos,
            initialIndex = index,
            onDismiss = { viewerPhoto = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .solidCard(cornerRadius = cardCorner)
    ) {
        // ---------- 照片区 ----------
        when {
            photos.isEmpty() && !photoEditable -> Unit

            photos.isEmpty() -> {
                Row(
                    // v4.0：卡片内边距统一 16dp 基线
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftCapsuleButton(
                        onClick = launchGallery,
                        enabled = launchCamera != null,
                        modifier = Modifier.weight(1f),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        ArtworkIcon(
                            Icons.Outlined.PhotoLibrary, contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (maxPhotos > 1) "选照片" else "从相册选择",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SoftCapsuleButton(
                        onClick = { launchCamera?.invoke() },
                        enabled = launchCamera != null,
                        modifier = Modifier.weight(1f),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        ArtworkIcon(
                            Icons.Outlined.PhotoCamera, contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "拍一张",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            photos.size == 1 -> {
                // v4.0：单图 16dp 缩进 + 8dp 圆角（与卡片 16 形成嵌套关系）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .aspectRatio(photoRatio)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewerPhoto = photos.first() }
                ) {
                    PhotoImage(
                        file = PhotoStore.file(context, photos.first()),
                        contentDescription = "照片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (allowRemove && photoEditable) {
                        PhotoRemoveButton(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            onClick = { onPhotosChanged(emptyList()) }
                        )
                    }
                }
            }

            else -> {
                // 多图：两列网格，每格 4:5，整体与卡片留 16dp 内边距
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    photos.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { name ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(photoRatio)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewerPhoto = name }
                                ) {
                                    PhotoImage(
                                        file = PhotoStore.file(context, name),
                                        contentDescription = "照片",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (allowRemove && photoEditable) {
                                        PhotoRemoveButton(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                            onClick = { onPhotosChanged(photos - name) }
                                        )
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // ---------- 照片操作行（只在有照片且可编辑时出现，卡片轮廓不变） ----------
        if (photos.isNotEmpty() && photoEditable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftCapsuleButton(
                    onClick = launchGallery,
                    enabled = launchCamera != null,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    ArtworkIcon(
                        Icons.Outlined.PhotoLibrary, contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (maxPhotos > 1) "再加" else "换一张",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SoftCapsuleButton(
                    onClick = { launchCamera?.invoke() },
                    enabled = launchCamera != null,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    ArtworkIcon(
                        Icons.Outlined.PhotoCamera, contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "拍一张",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (allowRemove && photos.size == 1) {
                    SoftCapsuleButton(
                        onClick = { onPhotosChanged(emptyList()) },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text(
                            "移除",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // ---------- 备注区（上传人写）+ 评论区（对方写） ----------
        // 两个区各有一条发丝线，但只在「这一区真的会有内容」时才画：
        // 空备注 + 空评论却画两条线，等于把卡片切成三块空白，纯噪声。
        val hasNoteBlock = noteEditable || note.isNotEmpty()
        val hasReplyBlock = onReplyChange != null && (replyEditable || reply.isNotEmpty())

        if (hasNoteBlock) {
            if (note.isNotEmpty()) {
                Hairline(scheme)
            }
            TextNoteBlock(
                label = noteLabel,
                authorName = noteAuthorName,
                value = note,
                onValueChange = onNoteChange,
                editable = noteEditable,
            )
        }

        if (hasReplyBlock) {
            Hairline(scheme)
            TextNoteBlock(
                label = replyLabel,
                authorName = replyAuthorName,
                value = reply,
                onValueChange = { onReplyChange?.invoke(it) },
                editable = replyEditable,
            )
        }
    }
}

/** 卡片内的 1dp 发丝分割线，左右 16dp 与内容基线对齐 */
@Composable
private fun Hairline(scheme: ColorScheme) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(appPalette.hairline)
    )
}

/** 编辑区一直可见，字段名称与语义稳定，避免折叠输入的焦点竞态。 */
@Composable
private fun TextNoteBlock(
    label: String,
    authorName: String,
    value: String,
    onValueChange: (String) -> Unit,
    editable: Boolean
) {
    if (!editable && value.isBlank()) return
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (authorName.isNotBlank()) {
            Text(authorName, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (editable) {
            RecordTextField(label, value, onValueChange, singleLine = false, minLines = 3)
        } else {
            Text(value, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * 只读文字块（v2.8.0）：显示对方写的备注/评论，不带任何输入控件。
 * 用在「纪念日」这种没有 [PhotoNoteCard] 的编辑页上。
 */
@Composable
fun ReadOnlyNote(
    label: String?,
    value: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .solidCard(cornerRadius = 16.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurface
        )
    }
}

/** 评论只有对方可编辑；只读空评论不占页面。 */
@Composable
fun CommentField(
    value: String,
    onValueChange: (String) -> Unit,
    editable: Boolean,
    modifier: Modifier = Modifier,
    authorName: String = ""
) {
    if (!editable && value.isBlank()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editable) {
            if (authorName.isNotBlank()) Text(authorName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            RecordTextField("评论", value, onValueChange, singleLine = false, minLines = 2)
        } else {
            ReadOnlyNote(authorName.takeIf { it.isNotBlank() }, value)
        }
    }
}

/** 新增与编辑共用同一字段：名称常驻，空值和输入后都可被读屏与自动化识别。 */
@Composable
internal fun RecordTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(scheme.surfaceVariant).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        BasicTextField(
            value = value, onValueChange = onValueChange, singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { contentDescription = label }
        )
    }
}

@Composable
fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) = RecordTextField(label, value, onValueChange, modifier, singleLine, minLines, keyboardType)
