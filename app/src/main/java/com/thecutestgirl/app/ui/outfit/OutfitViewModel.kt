package com.thecutestgirl.app.ui.outfit

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.thecutestgirl.app.data.AppDatabase
import com.thecutestgirl.app.data.OutfitRecord
import com.thecutestgirl.app.data.PhotoStore
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.data.parseRecordDate
import com.thecutestgirl.app.sync.SyncManager
import com.thecutestgirl.app.ui.EditRecordBaseline
import com.thecutestgirl.app.ui.EditRecordState
import com.thecutestgirl.app.ui.isRecordUploader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.thecutestgirl.app.ui.savedBoolean
import com.thecutestgirl.app.ui.savedDate
import com.thecutestgirl.app.ui.savedNullableString
import com.thecutestgirl.app.ui.savedString
import com.thecutestgirl.app.ui.savedStringList
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** 某一天的穿搭聚合：日期 + 这一天的全部照片记录（新的在前） */
data class OutfitDayGroup(
    val date: LocalDate,
    val records: List<OutfitRecord>
)

/**
 * 穿搭列表页：按月确定浏览范围，列表内**按天聚合**展示；
 * 另外维护一个「当前选中日期」，作为「记穿搭」上传入口的目标日期。
 */
class OutfitViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).outfitDao()

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    /** 当前选中日期：上传入口把它带到上传页，照片统一归到这一天 */
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val outfits = _month
        .flatMapLatest { month -> dao.observeByMonth(month.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 当月记录按日期分组：日期新的在前，同一天内按创建时间新的在前 */
    val dayGroups: StateFlow<List<OutfitDayGroup>> = outfits
        .map { list ->
            list.groupBy { it.date }
                // 日期非法的记录（云端脏数据）跳过分组，不能让它把整页崩在 LocalDate.parse 上
                .mapNotNull { (date, records) ->
                    parseRecordDate(date)?.let { parsed ->
                        OutfitDayGroup(
                            date = parsed,
                            records = records.sortedByDescending { it.createdAt }
                        )
                    }
                }
                .sortedByDescending { it.date }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 哪些日期已经有照片（日期条上的小圆点用它） */
    val daysWithPhotos: StateFlow<Set<LocalDate>> = dayGroups
        .map { groups -> groups.map { it.date }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun previousMonth() = applyMonth(_month.value.minusMonths(1))

    fun nextMonth() = applyMonth(_month.value.plusMonths(1))

    /** 月份弹窗选完直接跳到指定年月，省掉连点箭头 */
    fun setMonth(year: Int, month: Int) = applyMonth(YearMonth.of(year, month))

    /** 「回到本月」 */
    fun toCurrentMonth() = applyMonth(YearMonth.now())

    /** 日期条 / 分组头点选某一天 */
    fun setDate(date: LocalDate) {
        _selectedDate.value = date
    }

    /**
     * 从通知点进来时跳到某一天：**月份和选中日期一起改**。
     *
     * 只调 [setDate] 是不够的：列表按月订阅（`observeByMonth`），月份没变的话，
     * 十月的记录根本不在查询结果里，页面停在当月、选中日期也画不出来，
     * 用户点完通知看到的还是「今天」。这条路径必须两个状态一起落。
     */
    fun jumpToDate(date: LocalDate) {
        _month.value = YearMonth.from(date)
        _selectedDate.value = date
    }

    private fun applyMonth(target: YearMonth) {
        _month.value = target
        // 选中日期要落回这个月：今天在当月就用今天，否则用该月 1 号，避免上传页拿到月份外的日期
        if (YearMonth.from(_selectedDate.value) != target) {
            _selectedDate.value = if (YearMonth.now() == target) LocalDate.now() else target.atDay(1)
        }
    }
}

/** 添加 / 编辑单条穿搭（点列表里某张照片进来） */
class OutfitEditViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {
    /** 兼容设备回归里 `OutfitEditViewModel(app)` 的直接构造 */
    constructor(app: Application) : this(app, SavedStateHandle())

    private val database = AppDatabase.getInstance(app)
    private val dao = database.outfitDao()

    var photoPath by savedNullableString(state, "photoPath")
    var date by savedDate(state, "date")
    var note by savedString(state, "note")
    /** 对方写的评论：上传人只读 */
    var reply by savedString(state, "reply")

    private val editor = EditRecordState(app, state, viewModelScope)

    /** 备注和照片归上传人，评论归对方。 */
    val amUploader: Boolean get() = editor.amUploader
    val replyEditable: Boolean get() = editor.ready && !amUploader
    val noteAuthorName: String get() = editor.noteAuthorName
    val replyAuthorName: String get() = editor.replyAuthorName
    val canSave: Boolean
        get() = editor.ready && !editor.saving &&
            if (amUploader) photoPath != null else reply != editor.originalReply
    val canDelete: Boolean get() = amUploader && !editor.saving

    fun load(id: String) {
        editor.load(id, dao::getById) { record, initializeForm ->
            if (initializeForm) {
                photoPath = record.photoPath
                date = parseRecordDate(record.date) ?: LocalDate.now()
                note = record.note
                reply = record.reply
            }
            EditRecordBaseline(
                record.id, record.origin, record.originName, record.photoPath,
                record.reply, record.replyName
            )
        }
    }

    /** 上传人保存内容，对方只更新评论。 */
    fun save(onDone: () -> Unit) {
        if (!canSave) return
        editor.save {
            val app = getApplication<Application>()
            val id = editor.id
            val uploader = amUploader
            val myDevice = SettingsStore.deviceId(app)
            val myName = SettingsStore.myName(app)
            val selectedPhoto = photoPath
            val originalPhoto = editor.originalPhoto
            val selectedDate = date.toString()
            val newNote = note.trim()
            val newReply = reply.trim()
            val promotedPhoto = if (uploader) {
                withContext(Dispatchers.IO) { PhotoStore.promoteDraft(app, selectedPhoto) }
            } else null
            val useLatestPhoto = selectedPhoto == originalPhoto && promotedPhoto == selectedPhoto

            var replacedPhoto: String? = null
            // 和同步写库共用 Room 事务，保留提交时数据库里最新的评论及其作者、时间。
            val changed = database.withTransaction {
                val latest = id?.let { dao.getById(it) }
                if (id != null && latest == null) return@withTransaction false
                if (latest != null && uploader != isRecordUploader(latest.origin, myDevice)) {
                    return@withTransaction false
                }
                val now = maxOf(System.currentTimeMillis(), (latest?.updatedAt ?: 0L) + 1)
                if (latest != null && !uploader) {
                    if (newReply == latest.reply) return@withTransaction false
                    dao.setReply(latest.id, newReply, myName, now)
                    return@withTransaction true
                }

                val finalPhoto = (if (latest != null && useLatestPhoto) latest.photoPath else promotedPhoto)
                    ?: return@withTransaction false
                val noteChanged = newNote != latest?.note.orEmpty()
                val record = OutfitRecord(
                    id = id ?: UUID.randomUUID().toString(),
                    date = selectedDate,
                    photoPath = finalPhoto,
                    note = newNote,
                    noteDevice = if (noteChanged) myDevice else latest?.noteDevice.orEmpty(),
                    noteName = if (noteChanged) myName else latest?.noteName.orEmpty(),
                    noteUpdatedAt = if (noteChanged) now else latest?.noteUpdatedAt ?: 0L,
                    reply = latest?.reply.orEmpty(),
                    replyName = latest?.replyName.orEmpty(),
                    replyUpdatedAt = latest?.replyUpdatedAt ?: 0L,
                    createdAt = latest?.createdAt?.takeIf { it > 0 } ?: now,
                    updatedAt = now,
                    origin = myDevice,
                    originName = myName,
                    dirty = true
                )
                if (latest == null) {
                    dao.insert(record)
                } else {
                    dao.update(record)
                    if (latest.photoPath != finalPhoto) replacedPhoto = latest.photoPath
                }
                true
            }
            replacedPhoto?.let { name ->
                withContext(Dispatchers.IO) { PhotoStore.delete(app, name) }
            }
            if (changed) SyncManager.enqueueNow(app)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        // 第二道门：对方不能删上传人的记录，不写墓碑
        if (!canDelete) {
            onDone()
            return
        }
        val id = editor.id
        if (id == null) {
            onDone()
            return
        }
        viewModelScope.launch {
            dao.getById(id)?.let { record ->
                // 删除 + 墓碑同一事务，避免「记录没了、墓碑没写」-> 云端重新下载复活
                database.deleteOutfitWithTombstone(record)
                // 照片不参与事务；删失败不影响记录删除
                withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), record.photoPath) }
            }
            SyncManager.enqueueNow(getApplication())
            onDone()
        }
    }
}

/**
 * 指定某一天的穿搭上传页（v2.4.4）：
 * - [existing] 实时观察这一天的已有记录，展示并支持删除（删除立即生效并同步墓碑）
 * - [newPhotos] 本次新选的照片，点保存时为每张照片各建一条记录，统一归到 [date] 下
 */
class OutfitUploadViewModel(app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    /** 兼容设备回归里 `OutfitUploadViewModel(app)` 的直接构造 */
    constructor(app: Application) : this(app, SavedStateHandle())

    private val database = AppDatabase.getInstance(app)
    private val dao = database.outfitDao()

    private val _date = MutableStateFlow(
        parseRecordDate(state.get<String>("date") ?: "") ?: LocalDate.now()
    )
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    /** 本次待保存的新照片文件名（草稿照片，保存时晋级为正式文件） */
    var newPhotos by savedStringList(state, "newPhotos")
    var note by savedString(state, "note")
    var addSheetOpen by savedBoolean(state, "addSheetOpen")
    var savingAddSheet by mutableStateOf(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val existing = _date
        .flatMapLatest { day -> dao.observeByDate(day.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val canSave: Boolean get() = newPhotos.isNotEmpty()

    private var dateInitialized = false

    /**
     * 只在首次进入页面时用路由带来的日期初始化。
     * 之后用户在页面内改过日期，即使发生旋转重建也不能把它打回初始值。
     */
    fun ensureDate(dateArg: String) {
        if (dateInitialized) return
        dateInitialized = true
        runCatching { LocalDate.parse(dateArg) }
            .getOrNull()
            ?.let { _date.value = it }
    }

    fun setDate(date: LocalDate) {
        _date.value = date
        state["date"] = date.toString()
    }

    fun addPhotos(names: List<String>) {
        newPhotos = (newPhotos + names)
    }

    /** 还没保存的新照片，从列表里去掉并删掉已复制进私有目录的文件 */
    fun removeNew(name: String) {
        newPhotos = newPhotos - name
        PhotoStore.delete(getApplication(), name)
    }

    /** 删除这一天已有的某条记录：删库 + 墓碑 + 删文件 + 触发同步 */
    fun deleteExisting(record: OutfitRecord) {
        // 只能删自己上传的；对方上传的照片只读（origin "local"/空视为本机旧数据）
        val myDevice = SettingsStore.deviceId(getApplication())
        if (record.origin.isNotBlank() && record.origin != "local" && record.origin != myDevice) return
        viewModelScope.launch {
            database.deleteOutfitWithTombstone(record)
            withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), record.photoPath) }
            SyncManager.enqueueNow(getApplication())
        }
    }

    /** 保存：每张新照片一条记录，共享同一日期与备注 */
    fun save(onDone: () -> Unit) {
        val photos = newPhotos
        if (photos.isEmpty()) {
            onDone()
            return
        }
        viewModelScope.launch {
            val day = _date.value
            val base = System.currentTimeMillis()
            val myDevice = SettingsStore.deviceId(getApplication())
            val myName = SettingsStore.myName(getApplication())
            // 草稿照片晋级为正式文件，再写库；进程被杀留下的 draft_ 由启动清理兜底
            val finalPhotos = withContext(Dispatchers.IO) {
                photos.mapNotNull { PhotoStore.promoteDraft(getApplication(), it) }
            }
            finalPhotos.forEachIndexed { index, path ->
                dao.insert(
                    OutfitRecord(
                        id = UUID.randomUUID().toString(),
                        date = day.toString(),
                        photoPath = path,
                        note = note.trim(),
                        // 新建时备注就是这一刻写的；评论还没人写，留 0
                        noteUpdatedAt = base + index,
                        createdAt = base + index,
                        updatedAt = base + index,
                        origin = myDevice,
                        originName = myName,
                        dirty = true
                    )
                )
            }
            newPhotos = emptyList()
            note = ""
            SyncManager.enqueueNow(getApplication())
            onDone()
        }
    }
}
