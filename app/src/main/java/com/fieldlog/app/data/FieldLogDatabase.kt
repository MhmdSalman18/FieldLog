package com.fieldlog.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [VisitEntity::class], version = 1, exportSchema = true)
abstract class FieldLogDatabase : RoomDatabase() {
    abstract fun visitDao(): VisitDao
}
