package com.thecutestgirl.app.ui.event

import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import com.thecutestgirl.app.ui.components.ArtworkIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thecutestgirl.app.data.EVENT_TYPE_ANNIVERSARY
import com.thecutestgirl.app.data.EVENT_TYPE_MOMENT
import com.thecutestgirl.app.data.EventRecord
import com.thecutestgirl.app.data.PhotoStore
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.data.parseRecordDate
import com.thecutestgirl.app.sync.SyncManager
import com.thecutestgirl.app.sync.SyncPhase
import com.thecutestgirl.app.sync.SyncStatusStore
import com.thecutestgirl.app.ui.components.AddRecordSheet
import com.thecutestgirl.app.ui.components.AppDatePickerDialog
import com.thecutestgirl.app.ui.components.EmptyHint
import com.thecutestgirl.app.ui.components.FloatingTopBar
import com.thecutestgirl.app.ui.components.SheetDateRow
import com.thecutestgirl.app.ui.components.SheetPhotoPicker
import com.thecutestgirl.app.ui.components.SheetSegmented
import com.thecutestgirl.app.ui.components.SheetTextField
import com.thecutestgirl.app.ui.components.photoFrame
import com.thecutestgirl.app.ui.components.photoShape
import com.thecutestgirl.app.ui.components.LocalAppBottomInset
import com.thecutestgirl.app.ui.components.PageHeader
import com.thecutestgirl.app.ui.components.PartnerMark
import com.thecutestgirl.app.ui.components.PhotoImage
import com.thecutestgirl.app.ui.components.rememberToday
import com.thecutestgirl.app.ui.components.solidCard
import com.thecutestgirl.app.ui.components.PhotoSyncPlaceholder
import com.thecutestgirl.app.ui.components.toCnFull
import com.thecutestgirl.app.ui.components.toCnShort
import com.thecutestgirl.app.ui.components.toWeekday
import com.thecutestgirl.app.ui.theme.BigNumeralStyle
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.background

/**
 * 纪念日突出天数，日常点滴保持清晰的日期与内容关系；页头大小固定。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    initialDate: LocalDate? = null,
    initialRecordId: String? = null,
    onInitialTargetConsumed: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val vm: EventViewModel = viewModel()
    val events by vm.events.collectAsStateWithLifecycle()
    // 上次同步失败时，照片占位显示「同步不了」而不是「还在路上」
    val context = LocalContext.current
    val syncStatus by SyncStatusStore.status.collectAsStateWithLifecycle()
    val syncFailed = syncStatus.phase == SyncPhase.Failure
    val retrySync = {
        // 没填坚果云账号时不能承诺"已经开始同步"，否则点了什么也不会发生
        if (SettingsStore.isSyncConfigured(context)) {
            SyncManager.enqueueNow(context)
            Toast.makeText(context, "已开始同步，照片稍后出现", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "还没开启同步，去设置里填坚果云账号", Toast.LENGTH_SHORT).show()
        }
    }

    // 日期非法的记录直接挡在列表之外：它进不了日历，也不该让整页崩在 LocalDate.parse 上
    val anniversaries = remember(events) {
        events.filter { it.type == EVENT_TYPE_ANNIVERSARY && parseRecordDate(it.date) != null }
    }
    val moments = remember(events) {
        events.filter { it.type == EVENT_TYPE_MOMENT && parseRecordDate(it.date) != null }
            .sortedWith(
                compareByDescending<EventRecord> { it.date }
                    .thenByDescending { it.createdAt }
            )
    }

    // 滚动状态仅控制点击标题回到顶部，不再改变页头大小。
    val listState = rememberLazyListState()
    val topBarScope = rememberCoroutineScope()
    val scrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 16
        }
    }
    // 顶栏 / FAB 共用的模糊采样源已移除：底栏的采样源在 AppRoot，页面内再挂一份是纯开销

    // 新增记录抽屉：统一 AddRecordSheet，写入复用现有 EventEditViewModel
    val addVm: EventEditViewModel = viewModel()
    var showSheetDatePicker by rememberSaveable { mutableStateOf(false) }

    fun openAddSheet() {
        addVm.type = EVENT_TYPE_MOMENT
        addVm.title = ""
        addVm.description = ""
        addVm.photoPath = null
        addVm.date = LocalDate.now()
        addVm.reply = ""
        addVm.addSheetOpen = true
    }

    if (showSheetDatePicker) {
        AppDatePickerDialog(
            initial = addVm.date,
            onPick = { addVm.date = it; showSheetDatePicker = false },
            onDismiss = { showSheetDatePicker = false }
        )
    }

    // 始终按固定页头的实测高度为列表让位。
    var headerHeightPx by rememberSaveable { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val topArea = with(density) { headerHeightPx.toDp() } + 10.dp

    // 通知落点：滚动到对应点滴；找不到就退回该日期附近。消费一次后清空。
    var consumedTargetKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(initialRecordId, initialDate, moments, anniversaries.size) {
        if (initialRecordId == null && initialDate == null) return@LaunchedEffect
        val key = "${initialRecordId.orEmpty()}|${initialDate?.toString().orEmpty()}"
        if (consumedTargetKey == key) return@LaunchedEffect
        // 数据还没从 Room 回来：先不消费，等 moments/anniversaries 到达后重跑
        if (moments.isEmpty() && anniversaries.isEmpty()) return@LaunchedEffect
        val byId = initialRecordId?.let { id -> moments.indexOfFirst { it.id == id } } ?: -1
        val byDate = if (byId < 0 && initialDate != null) {
            moments.indexOfFirst { record ->
                runCatching { LocalDate.parse(record.date) }
                    .getOrNull()
                    ?.let { !it.isAfter(initialDate) } == true
            }
        } else -1
        val indexInMoments = if (byId >= 0) byId else byDate
        if (indexInMoments >= 0) {
            val momentsStart = (if (anniversaries.isNotEmpty()) 2 else 0) + 1
            listState.scrollToItem(momentsStart + indexInMoments)
        } else if (initialRecordId != null && anniversaries.any { it.id == initialRecordId }) {
            // 目标是纪念日：滚到纪念日分组
            listState.scrollToItem(0)
        }
        consumedTargetKey = key
        onInitialTargetConsumed()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ---------- 内容区（模糊采样源，只服务底部液态玻璃导航栏）----------
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        // 顶部让出实测顶栏高度，首张卡片不会被它挡住
                        top = topArea,
                        // 底部留出玻璃导航栏的高度，最后一张卡片能完整滚出玻璃区域
                        bottom = LocalAppBottomInset.current + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (anniversaries.isNotEmpty()) {
                        item {
                            SectionLabel("纪念日")
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(anniversaries, key = { it.id }) { record ->
                                    AnniversaryCard(record, onClick = { onOpen(record.id) })
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("日常点滴")
                    }

                    if (moments.isEmpty()) {
                        item {
                            EmptyHint(
                                text = "暂无点滴",
                                icon = Icons.Outlined.FavoriteBorder
                            )
                        }
                    } else {
                        items(moments, key = { it.id }) { record ->
                            MomentCard(
                                record,
                                syncFailed = syncFailed,
                                onRetry = retrySync,
                                onClick = { onOpen(record.id) },
                                // 同步把对方的记录合并进来时，卡片淡入 + 让位，而不是硬跳
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }

            // ---------- 悬浮顶栏（事件是时间线，只有标题行） ----------
            FloatingTopBar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerHeightPx = it.height }
            ) {
                PageHeader(
                    title = "点滴",
                    onOpenSettings = onOpenSettings,
                    onAdd = ::openAddSheet,
                    // 点标题回到顶部，右侧保留设置与新增。
                    onClick = if (scrolled) ({
                        topBarScope.launch { listState.animateScrollToItem(0) }
                    }) else null
                )
            }

        }
    }

    // ---------- 新增记录抽屉（半屏） ----------
    if (addVm.addSheetOpen) {
        val dismissSheet = {
            addVm.photoPath?.let { PhotoStore.delete(context, it) }
            addVm.photoPath = null
            addVm.title = ""
            addVm.description = ""
            addVm.addSheetOpen = false
        }
        val isMoment = addVm.type == EVENT_TYPE_MOMENT
        AddRecordSheet(
            title = if (isMoment) "记一条点滴" else "记一个纪念日",

            onDismiss = dismissSheet,
            primaryEnabled = addVm.canSave,
            saving = addVm.savingAddSheet,
            hasUnsavedChanges = addVm.title.isNotBlank() ||
                addVm.description.isNotBlank() || addVm.photoPath != null,
            onPrimary = {
                if (!addVm.savingAddSheet && addVm.canSave) {
                    addVm.savingAddSheet = true
                    addVm.save {
                        addVm.addSheetOpen = false
                        addVm.savingAddSheet = false
                    }
                }
            }
        ) {
            SheetSegmented(
                options = listOf("日常点滴", "纪念日"),
                selectedIndex = if (isMoment) 0 else 1,
                onSelect = {
                    addVm.type = if (it == 0) EVENT_TYPE_MOMENT else EVENT_TYPE_ANNIVERSARY
                }
            )
            SheetTextField(
                value = addVm.title,
                onValueChange = { addVm.title = it },
                label = if (isMoment) "标题" else "名称"
            )
            SheetDateRow(
                label = if (isMoment) "发生日期" else "开始日期",
                value = "${addVm.date.toCnFull()} ${addVm.date.toWeekday()}",
                onClick = { showSheetDatePicker = true }
            )
            if (isMoment) {
                SheetPhotoPicker(
                    photos = listOfNotNull(addVm.photoPath),
                    maxPhotos = 1,
                    onAdd = { addVm.photoPath = it.firstOrNull() },
                    onRemove = {
                        addVm.photoPath = null
                        PhotoStore.delete(context, it)
                    }
                )
            }
            SheetTextField(
                value = addVm.description,
                onValueChange = { addVm.description = it },
                label = "内容",
                singleLine = false,
                minLines = 3
            )
        }
    }
}

/** 分组标题：左侧一条 4dp 余烬橙短竖条 + 小号文字，给分组一个视觉锚点 */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

/** 纪念日用独立的数字与文字区，长标题和大字体不会互相挤压。 */
@Composable
private fun AnniversaryCard(record: EventRecord, onClick: () -> Unit) {
    val today = rememberToday()
    val start = remember(record.date) { parseRecordDate(record.date) } ?: today
    val isFuture = start.isAfter(today)
    val days = if (isFuture) {
        ChronoUnit.DAYS.between(today, start).toInt()
    } else {
        ChronoUnit.DAYS.between(start, today).toInt() + 1
    }
    val cardWidth = (LocalConfiguration.current.screenWidthDp.dp - 40.dp).coerceIn(240.dp, 340.dp)
    Column(
        modifier = Modifier.width(cardWidth).solidCard(cornerRadius = 24.dp)
            .clickable(role = Role.Button, onClick = onClick).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (isFuture) "还有" else "第",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 28.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AnniversaryDayCount(days)
        Spacer(Modifier.height(4.dp))
        Text(record.title, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(
            if (isFuture) "${start.toCnShort()} 见" else "从 ${start.toCnFull()} 开始",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (record.description.isNotBlank()) {
            Text(record.description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (record.reply.isNotBlank()) {
            Text(record.reply, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** 数字与单位共用基线，按系统字体的实际宽度适配整行，避免五位数挤掉「天」。 */
@Composable
private fun AnniversaryDayCount(days: Int) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val availableWidth = (constraints.maxWidth - with(density) { gap.roundToPx() }).coerceAtLeast(1)
        fun numberStyle(size: Float) = BigNumeralStyle.copy(
            fontSize = size.sp, lineHeight = (size * 1.12f).sp
        )
        fun unitStyle(size: Float) = numberStyle(size * 0.75f).copy(letterSpacing = 0.sp)
        val numberSize = remember(days, availableWidth, density, textMeasurer) {
            fun fits(size: Float): Boolean {
                val numberWidth = textMeasurer.measure(
                    AnnotatedString(days.toString()), style = numberStyle(size), maxLines = 1, softWrap = false
                ).size.width
                val unitWidth = textMeasurer.measure(
                    AnnotatedString("天"), style = unitStyle(size), maxLines = 1, softWrap = false
                ).size.width
                return numberWidth + unitWidth <= availableWidth
            }
            if (fits(52f)) 52f else {
                var fitting = 12f
                var tooWide = 52f
                repeat(8) {
                    val candidate = (fitting + tooWide) / 2f
                    if (fits(candidate)) fitting = candidate else tooWide = candidate
                }
                fitting
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Text(days.toString(), style = numberStyle(numberSize),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
            Text("天", style = unitStyle(numberSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
        }
    }
}

/** 日常点滴卡片：照片 + 标题 + 描述 + 日期，层级清晰 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun MomentCard(
    record: EventRecord,
    syncFailed: Boolean,
    onRetry: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val day = remember(record.date) { parseRecordDate(record.date) ?: LocalDate.now() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .solidCard(cornerRadius = 20.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column {
            if (record.photoPath != null) {
                val photoFile = PhotoStore.file(context, record.photoPath!!)
                // 图文容器规范 v4.0：图片内缩 8、比例 3:2、圆角 8、真图无框
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .padding(top = 8.dp, bottom = 16.dp)
                ) {
                    if (photoFile.exists()) {
                        PhotoImage(
                            file = photoFile,
                            contentDescription = "点滴照片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 2f)
                                .photoShape(16.dp)
                        )
                    } else {
                        PhotoSyncPlaceholder(
                            failed = syncFailed,
                            onRetry = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 2f)
                                .photoFrame(16.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    // 有照片时图文间距由图片块的 bottom 16 承担；没有照片时自己补顶部留白
                    top = if (record.photoPath != null) 8.dp else 16.dp,
                    bottom = 16.dp
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        record.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (record.origin.isNotBlank() &&
                        record.origin != com.thecutestgirl.app.data.SettingsStore.deviceId(context)
                    ) {
                        Spacer(Modifier.width(8.dp))
                        PartnerMark(name = record.originName)
                    }
                }
                if (record.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        record.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // 对方的评论（v2.8.0）：与上传人的描述分属两个字段，视觉上也分开——
                // 缩进 + 左侧一条主色细线 + 小标签，一眼看出是「另一个人说的话」
                if (record.reply.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    RoundedCornerShape(1.dp)
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                // 署名用 replyName（见 MealScreen 里的说明）
                                record.replyName.ifBlank { "评论" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                record.reply,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${day.toCnFull()} ${day.toWeekday()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
