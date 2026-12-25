package com.fieldlog.app

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import com.fieldlog.app.data.FieldLogDatabase
import com.fieldlog.app.data.VisitRepository
import com.fieldlog.app.sync.*
import kotlinx.coroutines.*

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = Room.databaseBuilder(appContext, FieldLogDatabase::class.java, "fieldlog.db").build()
    val repository = VisitRepository(database.visitDao())
    val demoSettings = DemoSettings(appContext)
    val scheduler = SyncScheduler(appContext)
    val syncVisits = SyncVisits(repository, FakeVisitSyncService(demoSettings))
}

class FieldLogApplication : Application() {
    lateinit var container: AppContainer
        private set
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applicationScope.launch {
            try {
                if (container.repository.pending().isNotEmpty()) container.scheduler.request()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("FieldLog", "Launch sync could not be scheduled; data remains local", error)
            }
        }
    }
}
