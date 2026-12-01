package com.thecutestgirl.app.ui.meal

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.thecutestgirl.app.data.AppDatabase
import com.thecutestgirl.app.data.MealRecord
import com.thecutestgirl.app.data.PhotoStore
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.sync.SyncManager
import com.thecutestgirl.app.ui.EditRecordBaseline
import com.thecutestgirl.app.ui.EditRecordState
import com.thecutestgirl.app.ui.isRecordUploader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.thecutestgirl.app.ui.savedDate
import com.thecutestgirl.app.ui.savedInt
import com.thecutestgirl.app.ui.savedNullableString
import com.thecutestgirl.app.ui.savedString
import java.time.LocalDate
import java.util.UUID

/** 饮食页：按天查看三餐 */
class MealViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).mealDao()

    private val _date = MutableStateFlow(LocalDate.now())
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val meals = _date
        .flatMapLatest { day -> dao.observeByDate(day.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setDate(date: LocalDate) {
        _date.value = date
    }

    fun previousDay() {
        _date.value = _date.value.minusDays(1)
    }

    fun nextDay() {
        _date.value = _date.value.plusDays(1)
    }
}

/** 记录某一餐 */
class MealEditViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {
    /** 兼容设备回归里 `MealEditViewModel(app)` 的直接构造 */
    constructor(app: Application) : this(app, SavedStateHandle())

    private val database = AppDatabase.getInstance(app)
    private val dao = database.mealDao()

    var note by savedString(state, "note")
    var photoPath by savedNullableString(state, "photoPath")
    var addSheetMealType by savedInt(state, "addSheetMealType", -1)
    var addSheetDate by savedDate(state, "addSheetDate")
    var savingAddSheet by mutableStateOf(false)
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
            if (amUploader) photoPath != null || note.isNotBlank() else reply != editor.originalReply
    val canDelete: Boolean get() = amUploader && !editor.saving

    fun load(id: String) {
        editor.load(id, dao::getById) { record, initializeForm ->
            if (initializeForm) {
                note = record.note
                photoPath = record.photoPath
                reply = record.reply
            }
            EditRecordBaseline(
                record.id, record.origin, record.originName, record.photoPath,
                record.reply, record.replyName
            )
        }
    }

    /** 上传人保存内容，对方只更新评论。 */
    fun save(date: LocalDate, mealType: Int, onDone: () -> Unit) {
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

                val finalPhoto = if (latest != null && useLatestPhoto) latest.photoPath else promotedPhoto
                val noteChanged = newNote != latest?.note.orEmpty()
                val record = MealRecord(
                    id = id ?: UUID.randomUUID().toString(),
                    date = selectedDate,
                    mealType = mealType,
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
        // 第二道门：对方不能删上传人的记录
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
                database.deleteMealWithTombstone(record)
                withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), record.photoPath) }
            }
            SyncManager.enqueueNow(getApplication())
            onDone()
        }
    }
}
