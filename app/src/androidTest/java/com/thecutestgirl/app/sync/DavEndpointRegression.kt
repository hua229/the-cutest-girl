package com.thecutestgirl.app.sync

import android.content.Context
import com.thecutestgirl.app.data.EVENT_TYPE_MOMENT
import com.thecutestgirl.app.data.EventRecord
import com.thecutestgirl.app.data.SettingsStore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

internal suspend fun endpointSwitchDuringSync(context: Context, oldDav: WebDavClient) = coroutineScope {
    val now = System.currentTimeMillis()
    val oldRecord = EventRecord(
        id = "endpoint-switch-blocked",
        type = EVENT_TYPE_MOMENT,
        title = "Old endpoint record",
        description = "Downloaded while the configuration change is waiting",
        date = "2026-10-26",
        origin = "device-B",
        originName = "Bob",
        createdAt = now,
        updatedAt = now,
        dirty = false
    )
    val filename = "${oldRecord.id}.json"
    check(oldDav.putBytes(
        "thecutestgirl/records/$filename", oldRecord.toJson().toByteArray(), WebDavClient.jsonType()
    ) is DavResult.Ok)
    val listing = oldDav.listDir("thecutestgirl/records")
    check(listing is DavResult.Ok)
    val entry = listing.value.single { it.name == filename }
    SyncStateStore.saveFileSignatures(context, mapOf(
        filename to SyncStateStore.signatureOf(entry.lastModified, entry.size)
    ))
    SyncStateStore.rememberNotified(context, listOf("${oldRecord.id}@1"))
    SettingsStore.clearFirstSyncDone(context)

    val oldUrl = SettingsStore.webdavUrl(context)
    val newUrl = "http://10.0.2.2:18765/${UUID.randomUUID()}/"
    val newDav = WebDavClient(newUrl, "test", "test")
    check(newDav.mkcol("") is DavResult.Ok)

    val oldRound = async { SyncRunner.runOnce(context) }
    val switching = try {
        // The fixture keeps the old round in its GET until this test releases it.
        withTimeout(10_000) {
            while (oldDav.getString("endpoint-switch-read-started") !is DavResult.Ok) delay(20)
        }
        async {
            SyncEngine.verifyAndApplyDavConfig(context, newUrl, "test", "test")
        }.also {
            check(withTimeoutOrNull(3_000) { it.await() } == null) {
                "Endpoint verification completed while the old sync was still downloading"
            }
            check(SettingsStore.webdavUrl(context) == oldUrl)
        }
    } finally {
        check(oldDav.putBytes(
            "endpoint-switch-read-release", "ready".toByteArray(), "text/plain"
        ) is DavResult.Ok)
    }

    val oldResult = oldRound.await()
    check(oldResult.ok && oldResult.downloaded == 1) { "Old round did not finish: $oldResult" }
    check(switching.await() == SyncEngine.DavTestResult.Ok(changed = true))
    check(SettingsStore.webdavUrl(context) == newUrl)
    check(SyncStateStore.fileSignatures(context).isEmpty()) { "Old signatures survived the endpoint switch" }
    check(SyncStateStore.confirmedFiles(context).isEmpty()) { "Old confirmations survived the endpoint switch" }
    check(SyncStateStore.notifiedIds(context).isEmpty()) { "Old notification keys survived the endpoint switch" }
    check(!SettingsStore.firstSyncDone(context)) { "Old round marked the new endpoint as already synced" }
    check(SyncStateStore.dirsReady(context)) { "New endpoint directories were not marked ready" }
    check(newDav.listDir("thecutestgirl/records") is DavResult.Ok)
    check(newDav.listDir("thecutestgirl/photos") is DavResult.Ok)
    val status = SyncStatusStore.status.value
    check(status.phase == SyncPhase.Success && status.message == "同步已开启") {
        "Old sync result replaced the endpoint verification result: $status"
    }
}
