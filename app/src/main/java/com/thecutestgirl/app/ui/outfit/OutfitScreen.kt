package com.thecutestgirl.app.ui.outfit

import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import com.thecutestgirl.app.ui.components.ArtworkIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thecutestgirl.app.data.OutfitRecord
import com.thecutestgirl.app.data.PhotoStore
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.sync.SyncManager
import com.thecutestgirl.app.sync.SyncPhase
import com.thecutestgirl.app.sync.SyncStatusStore
import com.thecutestgirl.app.ui.components.AddRecordSheet
import com.thecutestgirl.app.ui.components.MatchDialogSystemBars
import com.thecutestgirl.app.ui.components.AppDatePickerDialog
import com.thecutestgirl.app.ui.components.MonthNavRow
import com.thecutestgirl.app.ui.components.rememberToday
import com.thecutestgirl.app.ui.components.PeriodContent
import com.thecutestgirl.app.ui.components.periodRecords
import com.thecutestgirl.app.ui.components.EmptyHint
import com.thecutestgirl.app.ui.components.FloatingTopBar
import com.thecutestgirl.app.ui.components.LocalAppBottomInset
import com.thecutestgirl.app.ui.components.PhotoImage
import com.thecutestgirl.app.ui.components.PhotoSyncPlaceholder
import com.thecutestgirl.app.ui.components.SheetDateRow
import com.thecutestgirl.app.ui.components.SheetPhotoPicker
import com.thecutestgirl.app.ui.components.SheetTextField
import com.thecutestgirl.app.ui.components.SoftCapsuleButton
import com.thecutestgirl.app.ui.components.solidCard
import com.thecutestgirl.app.ui.components.toCnShort
import com.thecutestgirl.app.ui.components.toWeekday
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.outlined.ChatBubbleOutline

/** 按月浏览穿搭，照片按归属日期分组。新增和管理仍以天为单位。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutfitScreen(
    onAdd: (LocalDate) -> Unit,
    onOpen: (String) -> Unit,
    onOpenSettings: () -> Unit,
    initialDate: LocalDate? = null,
    onInitialTargetConsumed: () -> Unit = {}
) {
    val vm: OutfitViewModel = viewModel()
    val selectedMonth by vm.selectedMonth.collectAsStateWithLifecycle()
    val today = rememberToday()
    val records = periodRecords(selectedMonth, vm::outfitsIn)
    val listState = key(selectedMonth) { rememberLazyListState() }

    // 通知可以指向月内任意一天。待目标月份加载完成后再定位和消费。
    LaunchedEffect(initialDate, selectedMonth, records) {
        val target = initialDate ?: return@LaunchedEffect
        val targetMonth = YearMonth.from(target)
        if (targetMonth != selectedMonth) {
            vm.setMonth(targetMonth)
        } else if (records != null) {
            listState.scrollToItem(records.headerIndex(target))
            onInitialTargetConsumed()
        }
    }

    // 上次同步失败时，照片占位显示「同步不了」而不是「还在路上」
    val context = LocalContext.current
    val myDeviceId = SettingsStore.deviceId(context)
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

    // 新增记录抽屉：统一 AddRecordSheet，写入复用现有 OutfitUploadViewModel
    val addVm: OutfitUploadViewModel = viewModel()
    var showSheetDatePicker by rememberSaveable { mutableStateOf(false) }
    var pendingManageDate by rememberSaveable { mutableStateOf<String?>(null) }
    val addDate by addVm.date.collectAsStateWithLifecycle()

    fun openAddSheet(date: LocalDate) {
        addVm.setDate(date)
        addVm.newPhotos = emptyList()
        addVm.note = ""
        addVm.addSheetOpen = true
    }
    if (showSheetDatePicker) {
        AppDatePickerDialog(
            initial = addDate,
            onPick = { addVm.setDate(it); showSheetDatePicker = false },
            onDismiss = { showSheetDatePicker = false }
        )
    }

    val topBarScope = rememberCoroutineScope()
    val scrolled by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 16
        }
    }
    val topBarHazeState = remember { HazeState() }

    // 保留实测高度，避免从设置返回时内容起点跳动。
    var headerHeightPx by rememberSaveable { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val topArea = with(density) { headerHeightPx.toDp() } + 10.dp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(topBarHazeState)
            ) {
                PeriodContent(selectedMonth, records) { outfits ->
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp,
                            top = topArea, bottom = LocalAppBottomInset.current + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (outfits.isEmpty()) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    EmptyHint(text = "本月暂无穿搭", icon = Icons.Outlined.Checkroom)
                                    SoftCapsuleButton(onClick = { openAddSheet(selectedMonth.defaultOutfitDate(today)) }) {
                                        Text("＋ 记穿搭", color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        outfits.forEachIndexed { index, day ->
                            item(key = "day-${day.date}") {
                                OutfitDayHeading(day.date, first = index == 0)
                            }
                            items(day.rows, key = { "row-${it.first().id}" }) { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { record ->
                                        key(record.id) {
                                            OutfitThumb(
                                                record = record,
                                                syncFailed = syncFailed,
                                                isPartner = record.origin.isNotBlank() && record.origin != myDeviceId,
                                                onRetry = retrySync,
                                                onClick = { onOpen(record.id) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // ---------- 统一页头与日期导航 ----------
            FloatingTopBar(
                title = "穿搭",
                hazeState = topBarHazeState,
                onOpenSettings = onOpenSettings,
                onAdd = { openAddSheet(selectedMonth.defaultOutfitDate(today)) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { headerHeightPx = it.height },
                // 滚动后点击标题回到顶部。
                onClick = if (scrolled) ({
                    topBarScope.launch { listState.animateScrollToItem(0) }
                }) else null
            ) {
                MonthNavRow(selectedMonth, YearMonth.from(today), vm::setMonth, vm::recordedMonths)
            }
        }
    }

    // ---------- 新增记录抽屉（半屏） ----------
    if (addVm.addSheetOpen) {
        val existing by addVm.existing.collectAsStateWithLifecycle()
        val addDayExistingCount = existing.count { it.date == addDate.toString() }
        val dismissSheet = {
            addVm.newPhotos.forEach { addVm.removeNew(it) }
            addVm.note = ""
            addVm.addSheetOpen = false
        }
        AddRecordSheet(
            title = "记穿搭",
            onDismiss = dismissSheet,
            primaryEnabled = addVm.canSave,
            saving = addVm.savingAddSheet,
            hasUnsavedChanges = addVm.newPhotos.isNotEmpty() || addVm.note.isNotBlank(),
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
            SheetDateRow(
                label = "归到",
                value = "${addDate.toCnShort()} ${addDate.toWeekday()}",
                onClick = { showSheetDatePicker = true }
            )
            SheetPhotoPicker(
                photos = addVm.newPhotos,
                maxPhotos = 9,
                onAdd = { addVm.newPhotos = (addVm.newPhotos + it).take(9) },
                onRemove = { addVm.removeNew(it) }
            )
            SheetTextField(
                value = addVm.note,
                onValueChange = { addVm.note = it },
                label = "备注",
                singleLine = false,
                minLines = 3
            )
            if (addDayExistingCount > 0) {
                SoftCapsuleButton(
                    onClick = {
                        if (!addVm.savingAddSheet) {
                            if (addVm.newPhotos.isNotEmpty() || addVm.note.isNotBlank()) {
                                pendingManageDate = addDate.toString()
                            } else {
                                addVm.addSheetOpen = false
                                onAdd(addDate)
                            }
                        }
                    },
                    enabled = !addVm.savingAddSheet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "管理照片（$addDayExistingCount）",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
    pendingManageDate?.let { dateText ->
        AlertDialog(
            onDismissRequest = { pendingManageDate = null },
            title = {
                MatchDialogSystemBars()
                Text("放弃这次编辑？")
            },
            text = { Text("未保存的照片和备注将被丢弃，然后进入当天的照片管理。") },
            confirmButton = {
                TextButton(onClick = {
                    if (!addVm.savingAddSheet) {
                        // 丢弃表单引用；未保存文件由既有草稿清理回收，避免与异步保存抢文件。
                        addVm.newPhotos = emptyList()
                        addVm.note = ""
                        addVm.addSheetOpen = false
                        pendingManageDate = null
                        onAdd(LocalDate.parse(dateText))
                    }
                }) { Text("放弃并继续", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingManageDate = null }) { Text("继续编辑") }
            }
        )
    }
}

@Composable
private fun OutfitDayHeading(date: LocalDate, first: Boolean) {
    val weekday = MaterialTheme.typography.bodyMedium.toSpanStyle()
        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
        text = buildAnnotatedString {
            append(date.toCnShort())
            withStyle(weekday) {
                append(" ")
                append(date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINESE))
            }
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = if (first) 0.dp else 12.dp).semantics { heading() }
    )
}

/** 单张穿搭缩略图：4:5 竖版，对方的记录右上角挂一颗小爱心做来源标记 */
@Composable
private fun OutfitThumb(
    record: OutfitRecord,
    syncFailed: Boolean,
    isPartner: Boolean,
    onRetry: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .aspectRatio(4f / 5f)
            .solidCard(cornerRadius = 16.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        val photoFile = PhotoStore.file(context, record.photoPath)
        if (photoFile.exists()) {
            PhotoImage(
                file = photoFile,
                contentDescription = "穿搭照片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PhotoSyncPlaceholder(
                failed = syncFailed,
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (isPartner) {
            // 分享标记：❤ 图标 + 上传人昵称，昵称过长用省略号截断（限宽 68dp），不会把照片主体糊住
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.surface.copy(alpha = 0.82f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkIcon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = "来自对方",
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = record.originName.ifBlank { "对方" },
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 68.dp)
                )
            }
        }
        // 对方的评论（v2.8.0）：缩略图上只给一个评论气泡图标，不铺正文——
        // 4:5 的格子塞两行字会把照片主体糊住，进详情页看全文
        if (record.reply.isNotBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.surface.copy(alpha = 0.88f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkIcon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "评论",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = record.reply,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 96.dp)
                )
            }
        }
    }
}
