package com.fieldlog.app.sync

import android.content.Context
import com.fieldlog.app.data.VisitEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException

class DemoSettings(context: Context) {
    private val preferences = context.getSharedPreferences("sync_demo", Context.MODE_PRIVATE)
    private val mutableFailure = MutableStateFlow(preferences.getBoolean("fail", false))
    val failureEnabled = mutableFailure.asStateFlow()

    suspend fun setFailure(enabled: Boolean) = withContext(Dispatchers.IO) {
        check(preferences.edit().putBoolean("fail", enabled).commit()) { "Could not save demo setting" }
        mutableFailure.value = enabled
    }
}

/** Local simulation only. No network request or production server exists. */
class FakeVisitSyncService(private val settings: DemoSettings) : VisitSyncService {
    override suspend fun upload(visit: VisitEntity, idempotencyKey: String) {
        require(idempotencyKey == visit.id)
        delay(600)
        if (settings.failureEnabled.value) throw IOException("Simulated service failure")
        // Simulated acknowledgement. A real server must enforce UUID idempotency.
    }
}
