package com.abid.duacompanion.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import com.abid.duacompanion.platform.AndroidAppContext

actual fun createDatabaseBuilder(): RoomDatabase.Builder<DuaDatabase> {
    val ctx = AndroidAppContext.applicationContext
    val dbFile = ctx.getDatabasePath("dua_companion.db")
    return Room.databaseBuilder<DuaDatabase>(
        context = ctx,
        name = dbFile.absolutePath,
    )
}
