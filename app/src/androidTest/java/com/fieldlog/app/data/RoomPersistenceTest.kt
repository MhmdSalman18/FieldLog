package com.fieldlog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomPersistenceTest {
    @Test fun visitSurvivesDatabaseCloseAndReopenAndSyncOnlyUpdatesStatus() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "persistence-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, FieldLogDatabase::class.java, name).build()
        val original = VisitEntity(UUID.randomUUID().toString(), "Offline shop", "Successful", "Saved offline", 123L)
        var database = open()
        try {
            database.visitDao().insert(original)
            database.close()
            database = open()
            assertEquals(original, database.visitDao().find(original.id))
            assertEquals(1, database.visitDao().observePendingCount().first())
            database.visitDao().markSynced(original.id)
            assertEquals(original.copy(syncStatus = SyncStatus.SYNCED), database.visitDao().find(original.id))
            assertEquals(1, database.visitDao().observeDay(0, 200).first().size)
            assertEquals(0, database.visitDao().observePendingCount().first())
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun dateQueryUsesExclusiveEndAndReturnsNewestFirst() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, FieldLogDatabase::class.java).build()
        try {
            val dao = database.visitDao()
            for (time in listOf(99L, 100L, 150L, 199L, 200L)) {
                dao.insert(VisitEntity("id-$time", "Shop", "Successful", "", time))
            }
            assertEquals(listOf(199L, 150L, 100L), dao.observeDay(100, 200).first().map { it.createdAt })
        } finally { database.close() }
    }
}
