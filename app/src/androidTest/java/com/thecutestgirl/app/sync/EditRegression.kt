package com.thecutestgirl.app.sync

import android.app.Application
import android.content.Context
import android.os.Parcel
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thecutestgirl.app.data.AppDatabase
import com.thecutestgirl.app.data.EVENT_TYPE_ANNIVERSARY
import com.thecutestgirl.app.data.EVENT_TYPE_MOMENT
import com.thecutestgirl.app.data.EventRecord
import com.thecutestgirl.app.data.MealRecord
import com.thecutestgirl.app.data.OutfitRecord
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.ui.event.EventEditViewModel
import com.thecutestgirl.app.ui.meal.MealEditViewModel
import com.thecutestgirl.app.ui.outfit.OutfitEditViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.time.LocalDate

private val recordDate = LocalDate.parse("2026-10-26")

internal suspend fun uploaderEditsPreserveSyncedReplies(context: Context, dav: WebDavClient) {
    val db = AppDatabase.getInstance(context)
    val app = context.applicationContext as Application
    val device = SettingsStore.deviceId(context)
    val at = System.currentTimeMillis() - 120_000
    val outfit = OutfitRecord(
        id = "editor-outfit", date = recordDate.toString(), photoPath = "editor-fixture.jpg",
        note = "original", reply = "old reply", replyName = "Bob",
        replyUpdatedAt = at, createdAt = at, updatedAt = at, origin = device, dirty = false
    )
    val meal = MealRecord(
        id = "editor-meal", date = recordDate.toString(), mealType = 1, note = "original",
        reply = "old reply", replyName = "Bob",
        replyUpdatedAt = at, createdAt = at, updatedAt = at, origin = device, dirty = false
    )
    val event = EventRecord(
        id = "editor-moment", type = EVENT_TYPE_MOMENT, title = "Title",
        date = recordDate.toString(), description = "original", reply = "old reply", replyName = "Bob",
        replyUpdatedAt = at, createdAt = at, updatedAt = at, origin = device, dirty = false
    )
    db.outfitDao().insert(outfit)
    db.mealDao().insert(meal)
    db.eventDao().insert(event)

    lateinit var outfitEditor: OutfitEditViewModel
    lateinit var mealEditor: MealEditViewModel
    lateinit var eventEditor: EventEditViewModel
    withContext(Dispatchers.Main) {
        outfitEditor = OutfitEditViewModel(app).also { it.load(outfit.id) }
        mealEditor = MealEditViewModel(app).also { it.load(meal.id) }
        eventEditor = EventEditViewModel(app).also { it.load(event.id) }
        awaitEditorState { outfitEditor.canSave && mealEditor.canSave && eventEditor.canSave }
        outfitEditor.note = "edited outfit"
        mealEditor.note = "edited meal"
        eventEditor.description = "edited moment"
    }

    // 同步先把评论写入数据库，三个打开的编辑器仍持有加载时的副本。
    val reply = "new partner reply"
    val replyName = "Partner nickname"
    val replyAt = at + 1
    val remoteRecords = mapOf(
        outfit.id to outfit.copy(reply = reply, replyName = replyName, replyUpdatedAt = replyAt, updatedAt = replyAt).toJson(),
        meal.id to meal.copy(reply = reply, replyName = replyName, replyUpdatedAt = replyAt, updatedAt = replyAt).toJson(),
        event.id to event.copy(reply = reply, replyName = replyName, replyUpdatedAt = replyAt, updatedAt = replyAt).toJson()
    )
    for ((id, json) in remoteRecords) {
        check(dav.putBytes("thecutestgirl/records/$id.json", json.toByteArray(), WebDavClient.jsonType()) is DavResult.Ok)
    }
    val sync = SyncEngine(context).syncOnce()
    check(sync.ok) { "Sync failed: ${sync.error}" }
    check(db.outfitDao().getById(outfit.id)?.reply == reply)
    check(db.mealDao().getById(meal.id)?.reply == reply)
    check(db.eventDao().getById(event.id)?.reply == reply)

    // 保存之后无需自动启动另一轮同步，直接检查三条本地记录。
    SettingsStore.saveDavConfig(context, SettingsStore.webdavUrl(context), "", "")
    withContext(Dispatchers.Main) {
        check(listOf(outfitEditor.reply, mealEditor.reply, eventEditor.reply).all { it == "old reply" })
        awaitSave(outfitEditor::save)
        awaitSave { onDone -> mealEditor.save(recordDate, meal.mealType, onDone) }
        awaitSave(eventEditor::save)
    }

    val savedOutfit = checkNotNull(db.outfitDao().getById(outfit.id))
    val savedMeal = checkNotNull(db.mealDao().getById(meal.id))
    val savedEvent = checkNotNull(db.eventDao().getById(event.id))
    check(savedOutfit.note == "edited outfit")
    check(savedMeal.note == "edited meal")
    check(savedEvent.description == "edited moment")
    val expected = Triple(reply, replyName, replyAt)
    check(Triple(savedOutfit.reply, savedOutfit.replyName, savedOutfit.replyUpdatedAt) == expected)
    check(Triple(savedMeal.reply, savedMeal.replyName, savedMeal.replyUpdatedAt) == expected)
    check(Triple(savedEvent.reply, savedEvent.replyName, savedEvent.replyUpdatedAt) == expected)
}

internal suspend fun editorsRestoreSavedDrafts(context: Context) {
    val db = AppDatabase.getInstance(context)
    val app = context.applicationContext as Application
    val device = SettingsStore.deviceId(context)
    val outfit = OutfitRecord(
        id = "draft-outfit", date = recordDate.toString(), photoPath = "original-outfit.jpg",
        note = "original outfit", reply = "original comment", replyName = "Bob", origin = device
    )
    val meal = MealRecord(
        id = "draft-meal", date = recordDate.toString(), mealType = 1,
        origin = "device-B", originName = "Bob"
    )
    val event = EventRecord(
        id = "draft-moment", type = EVENT_TYPE_MOMENT, title = "Original title",
        description = "Original description", date = recordDate.toString(), origin = device
    )
    db.outfitDao().insert(outfit)
    db.mealDao().insert(meal)
    db.eventDao().insert(event)

    withContext(Dispatchers.Main) {
        val outfitState = SavedStateHandle(mapOf("id" to outfit.id))
        val mealState = SavedStateHandle(mapOf("id" to meal.id))
        val eventState = SavedStateHandle(mapOf("id" to event.id))
        val outfitEditor = OutfitEditViewModel(app, outfitState)
        val mealEditor = MealEditViewModel(app, mealState)
        val eventEditor = EventEditViewModel(app, eventState)
        check(!mealEditor.replyEditable && !mealEditor.canDelete)

        outfitEditor.load(outfit.id)
        mealEditor.load(meal.id)
        eventEditor.load(event.id)
        // 饮食记录的所有初始表单值都与默认值相同，权限和作者仍应触发更新。
        awaitEditorState { outfitEditor.canSave && mealEditor.replyEditable && eventEditor.canSave }
        check(mealEditor.noteAuthorName == "Bob" && !mealEditor.canSave && !mealEditor.canDelete)

        val draftDate = recordDate.plusDays(3)
        outfitEditor.note = "unsaved outfit"
        outfitEditor.photoPath = "draft_outfit.jpg"
        outfitEditor.date = draftDate
        mealEditor.reply = "unsaved meal reply"
        eventEditor.title = "Unsaved title"
        eventEditor.description = "Unsaved description"
        eventEditor.date = draftDate
        eventEditor.type = EVENT_TYPE_ANNIVERSARY
        eventEditor.photoPath = "draft_moment.jpg"

        outfitEditor.viewModelScope.cancel()
        mealEditor.viewModelScope.cancel()
        eventEditor.viewModelScope.cancel()
        val restoredOutfit = OutfitEditViewModel(app, outfitState.recreated()).apply { load(outfit.id) }
        val restoredMeal = MealEditViewModel(app, mealState.recreated()).apply { load(meal.id) }
        val restoredEvent = EventEditViewModel(app, eventState.recreated()).apply { load(event.id) }

        awaitEditorState { restoredOutfit.canDelete && restoredMeal.replyEditable && restoredEvent.canDelete }
        check(restoredOutfit.amUploader && !restoredOutfit.replyEditable && restoredOutfit.canSave)
        check(restoredOutfit.note == "unsaved outfit" && restoredOutfit.photoPath == "draft_outfit.jpg")
        check(restoredOutfit.date == draftDate && restoredOutfit.replyAuthorName == "Bob")
        check(!restoredMeal.amUploader && !restoredMeal.canDelete && restoredMeal.canSave)
        check(restoredMeal.reply == "unsaved meal reply" && restoredMeal.noteAuthorName == "Bob")
        restoredMeal.reply = ""
        check(!restoredMeal.canSave)
        check(restoredEvent.amUploader && restoredEvent.canSave)
        check(restoredEvent.title == "Unsaved title" && restoredEvent.description == "Unsaved description")
        check(restoredEvent.date == draftDate && restoredEvent.type == EVENT_TYPE_ANNIVERSARY)
        check(restoredEvent.photoPath == "draft_moment.jpg")
    }
}

private suspend fun awaitEditorState(condition: () -> Boolean) = withTimeout(10_000) {
    coroutineScope {
        val observed = async(start = CoroutineStart.UNDISPATCHED) { snapshotFlow(condition).first { it } }
        while (!observed.isCompleted) {
            // Instrumentation doesn't require an active Recomposer to dispatch snapshot changes.
            Snapshot.sendApplyNotifications()
            delay(20)
        }
        observed.await()
    }
}

private suspend fun awaitSave(save: (() -> Unit) -> Unit) {
    val completion = CompletableDeferred<Unit>()
    save { completion.complete(Unit) }
    withTimeout(10_000) { completion.await() }
}

@Suppress("DEPRECATION")
private fun SavedStateHandle.recreated(): SavedStateHandle {
    val before = bundleOf(*keys().map { it to get<Any?>(it) }.toTypedArray())
    val parcel = Parcel.obtain()
    return try {
        parcel.writeBundle(before)
        parcel.setDataPosition(0)
        val after = checkNotNull(parcel.readBundle(SavedStateHandle::class.java.classLoader))
        SavedStateHandle(after.keySet().associateWith { after.get(it) })
    } finally {
        parcel.recycle()
    }
}
