package com.abid.duacompanion.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [
        DuaEntity::class,
        ActivityEntity::class,
        TagEntity::class,
        MediaAttachmentEntity::class,
        DuaActivityCrossRef::class,
        DuaTagCrossRef::class,
        DuaTimeSlotCrossRef::class,
        SettingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(DuaDatabaseConstructor::class)
abstract class DuaDatabase : RoomDatabase() {
    abstract fun duaDao(): DuaDao
    abstract fun activityDao(): ActivityDao
    abstract fun tagDao(): TagDao
    abstract fun mediaDao(): MediaDao
    abstract fun crossRefDao(): CrossRefDao
    abstract fun settingDao(): SettingDao
}

@Suppress("KotlinNoActualForExpect")
expect object DuaDatabaseConstructor : RoomDatabaseConstructor<DuaDatabase>

expect fun createDatabaseBuilder(): RoomDatabase.Builder<DuaDatabase>

fun buildDuaDatabase(): DuaDatabase =
    createDatabaseBuilder()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addCallback(object : RoomDatabase.Callback() {
            override fun onOpen(connection: SQLiteConnection) {
                super.onOpen(connection)
                connection.execSQL("PRAGMA foreign_keys = ON")
            }
        })
        .build()
