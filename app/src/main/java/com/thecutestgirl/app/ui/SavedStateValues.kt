package com.thecutestgirl.app.ui

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import com.thecutestgirl.app.data.SettingsStore
import com.thecutestgirl.app.data.parseRecordDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * P2-7：Compose 可变状态 + SavedStateHandle 双写。
 *
 * 普通字段用 `mutableStateOf` 就能重组，但进程被杀后会丢；直接用 SavedStateHandle
 * 又不会触发重组。这个委托同时做两件事，表单里照常 `var note by savedString(...)`。
 */
internal class SavedStateValue<T>(
    private val handle: SavedStateHandle,
    private val key: String,
    initial: T,
    private val encode: (T) -> Any?,
    private val decode: (Any?) -> T
) : ReadWriteProperty<Any?, T> {

    private var current: T by mutableStateOf(initial)

    override fun getValue(thisRef: Any?, property: KProperty<*>): T = current

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        current = value
        handle[key] = encode(value)
    }
}

internal fun savedString(
    handle: SavedStateHandle,
    key: String,
    default: String = ""
): ReadWriteProperty<Any?, String> = SavedStateValue(
    handle, key,
    handle.get<String>(key) ?: default,
    { it },
    { it as? String ?: default }
)

internal fun savedNullableString(
    handle: SavedStateHandle,
    key: String
): ReadWriteProperty<Any?, String?> = SavedStateValue<String?>(
    handle, key,
    handle.get<String>(key),
    { it },
    { it as? String }
)

internal fun savedInt(
    handle: SavedStateHandle,
    key: String,
    default: Int
): ReadWriteProperty<Any?, Int> = SavedStateValue(
    handle, key,
    handle.get<Int>(key) ?: default,
    { it },
    { it as? Int ?: default }
)

internal fun savedBoolean(
    handle: SavedStateHandle,
    key: String
): ReadWriteProperty<Any?, Boolean> = SavedStateValue(
    handle, key,
    handle.get<Boolean>(key) ?: false,
    { it },
    { it as? Boolean ?: false }
)

internal fun savedDate(
    handle: SavedStateHandle,
    key: String,
    default: LocalDate = LocalDate.now()
): ReadWriteProperty<Any?, LocalDate> = SavedStateValue(
    handle, key,
    parseRecordDate(handle.get<String>(key) ?: "") ?: default,
    { it.toString() },
    { parseRecordDate(it as? String ?: "") ?: default }
)

@Suppress("UNCHECKED_CAST")
internal fun savedStringList(
    handle: SavedStateHandle,
    key: String
): ReadWriteProperty<Any?, List<String>> = SavedStateValue(
    handle, key,
    handle.get<ArrayList<String>>(key) ?: emptyList(),
    { ArrayList(it) },
    { (it as? ArrayList<String>) ?: emptyList() }
)

internal fun isRecordUploader(origin: String, deviceId: String): Boolean =
    origin.isBlank() || origin == "local" || origin == deviceId

internal data class EditRecordBaseline(
    val id: String,
    val origin: String,
    val originName: String,
    val photoPath: String?,
    val reply: String,
    val replyName: String
) {
    fun toBundle(): Bundle = bundleOf(
        "id" to id,
        "origin" to origin,
        "originName" to originName,
        "photoPath" to photoPath,
        "reply" to reply,
        "replyName" to replyName
    )

    companion object {
        fun fromBundle(bundle: Bundle): EditRecordBaseline? {
            val id = bundle.getString("id") ?: return null
            return EditRecordBaseline(
                id,
                bundle.getString("origin").orEmpty(),
                bundle.getString("originName").orEmpty(),
                bundle.getString("photoPath"),
                bundle.getString("reply").orEmpty(),
                bundle.getString("replyName").orEmpty()
            )
        }
    }
}

/** 编辑基线和正在填写的表单分别保存，重建时通过记录 ID 关联。 */
internal class EditRecordState(
    private val app: Application,
    private val state: SavedStateHandle,
    private val scope: CoroutineScope
) {
    private val routeId = state.get<String>("id")?.takeIf { it.isNotBlank() }
    private var baseline by mutableStateOf(state.get<Bundle>(BASELINE_KEY)?.let(EditRecordBaseline::fromBundle))
    private val legacyDraftId = routeId?.takeIf { baseline == null && state.contains("reply") }
    private var deviceId by mutableStateOf(SettingsStore.deviceId(app))
    private var loadJob: Job? = null

    var id by mutableStateOf(routeId ?: baseline?.id)
        private set
    var saving by mutableStateOf(false)
        private set

    private val loaded get() = baseline?.takeIf { it.id == id }
    val ready get() = id == null || loaded != null
    val amUploader get() = id == null || loaded?.let { isRecordUploader(it.origin, deviceId) } == true
    val noteAuthorName get() = if (amUploader) "" else loaded?.originName?.ifBlank { "ta" }.orEmpty()
    val replyAuthorName get() = loaded?.replyName.orEmpty()
    val originalPhoto get() = loaded?.photoPath
    val originalReply get() = loaded?.reply.orEmpty()

    fun <T> load(
        recordId: String,
        getRecord: suspend (String) -> T?,
        bind: (record: T, initializeForm: Boolean) -> EditRecordBaseline
    ) {
        deviceId = SettingsStore.deviceId(app)
        if (id == recordId && (loaded != null || loadJob?.isActive == true)) return
        loadJob?.cancel()
        id = recordId
        loadJob = scope.launch {
            val record = getRecord(recordId) ?: return@launch
            val original = bind(record, legacyDraftId != recordId)
            state[BASELINE_KEY] = original.toBundle()
            baseline = original
        }
    }

    fun save(action: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                action()
            } finally {
                saving = false
            }
        }
    }

    private companion object {
        const val BASELINE_KEY = "editRecordBaseline"
    }
}
