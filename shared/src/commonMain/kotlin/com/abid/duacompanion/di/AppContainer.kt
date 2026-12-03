package com.abid.duacompanion.di

import com.abid.duacompanion.backup.BackupManager
import com.abid.duacompanion.data.DuaRepository
import com.abid.duacompanion.data.db.DuaDatabase
import com.abid.duacompanion.data.db.buildDuaDatabase
import com.abid.duacompanion.storage.ImageStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object AppContainer {
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val imageStore: ImageStore by lazy { ImageStore() }

    val database: DuaDatabase by lazy { buildDuaDatabase() }

    val repository: DuaRepository by lazy {
        DuaRepository(
            database = database,
            imageStore = imageStore,
            scope = appScope,
        )
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            database = database,
            imageStore = imageStore,
        )
    }

    private var initialized = false

    fun ensureInitialized() {
        if (initialized) return
        initialized = true
        appScope.launch {
            repository.ensureSeeded()
            repository.cleanupOrphanImages()
        }
    }
}
