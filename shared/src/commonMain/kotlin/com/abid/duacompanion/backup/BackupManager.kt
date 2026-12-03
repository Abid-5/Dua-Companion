package com.abid.duacompanion.backup

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.abid.duacompanion.data.db.ActivityEntity
import com.abid.duacompanion.data.db.DuaActivityCrossRef
import com.abid.duacompanion.data.db.DuaDatabase
import com.abid.duacompanion.data.db.DuaEntity
import com.abid.duacompanion.data.db.DuaTagCrossRef
import com.abid.duacompanion.data.db.DuaTimeSlotCrossRef
import com.abid.duacompanion.data.db.MediaAttachmentEntity
import com.abid.duacompanion.data.db.SettingEntity
import com.abid.duacompanion.data.db.TagEntity
import com.abid.duacompanion.storage.ImageStore
import kotlinx.serialization.json.Json
import kotlin.time.Clock

class BackupManager(
    private val database: DuaDatabase,
    private val imageStore: ImageStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    suspend fun exportZip(): ByteArray {
        val duas = database.duaDao().getAllDuas()
        val activities = database.activityDao().getAllActivities()
        val tags = database.tagDao().getAllTags()
        val media = database.mediaDao().getAllMedia()
        val duaActivities = database.crossRefDao().getAllDuaActivities()
        val duaTags = database.crossRefDao().getAllDuaTags()
        val duaSlots = database.crossRefDao().getAllDuaTimeSlots()
        val settings = database.settingDao().getAllSettings()

        val payload = BackupData(
            formatVersion = 1,
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            duas = duas.map {
                BackupDua(
                    id = it.id,
                    title = it.title,
                    arabicText = it.arabicText,
                    transliteration = it.transliteration,
                    translation = it.translation,
                    reference = it.reference,
                    isPreloaded = it.isPreloaded,
                    isBookmarked = it.isBookmarked,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                )
            },
            activities = activities.map {
                BackupActivity(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    isDefault = it.isDefault,
                    isSelected = it.isSelected,
                    cardImagePath = it.cardImagePath,
                    defaultCoverKey = it.defaultCoverKey,
                    timeSlot = it.timeSlot,
                    sortOrder = it.sortOrder,
                )
            },
            tags = tags.map { BackupTag(it.id, it.name, it.isCustom) },
            media = media.map { BackupMedia(it.id, it.duaId, it.mediaType, it.localPath, it.createdAt) },
            duaActivities = duaActivities.map { BackupDuaActivity(it.duaId, it.activityId) },
            duaTags = duaTags.map { BackupDuaTag(it.duaId, it.tagId) },
            duaSlots = duaSlots.map { BackupDuaSlot(it.duaId, it.timeSlot) },
            settings = settings.map { BackupSetting(it.key, it.value) },
        )

        val entries = mutableListOf<Pair<String, ByteArray>>()
        entries.add("backup.json" to json.encodeToString(BackupData.serializer(), payload).encodeToByteArray())

        val referencedImages = (media.map { it.localPath } + activities.mapNotNull { it.cardImagePath })
            .distinct()
        for (rel in referencedImages) {
            val bytes = imageStore.readBytes(rel) ?: continue
            val clean = rel.trimStart('/')
            entries.add(clean to bytes)
        }

        return ZipCodec.write(entries)
    }

    suspend fun importZip(zipBytes: ByteArray): Result<Int> = runCatching {
        val entries = ZipCodec.read(zipBytes)
        val jsonBytes = entries["backup.json"]
            ?: throw IllegalArgumentException("Backup archive missing backup.json")
        val data = json.decodeFromString(BackupData.serializer(), jsonBytes.decodeToString())
        if (data.formatVersion != 1) {
            throw IllegalArgumentException("Unsupported backup version: ${data.formatVersion}")
        }

        for ((name, fileBytes) in entries) {
            if (name.startsWith("images/") && !name.endsWith("/")) {
                imageStore.writeRelative(name, fileBytes)
            }
        }

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val crossRefDao = database.crossRefDao()
                val mediaDao = database.mediaDao()
                val duaDao = database.duaDao()
                val activityDao = database.activityDao()
                val tagDao = database.tagDao()
                val settingDao = database.settingDao()

                crossRefDao.deleteAllDuaActivities()
                crossRefDao.deleteAllDuaTags()
                crossRefDao.deleteAllDuaTimeSlots()
                mediaDao.deleteAllMedia()
                duaDao.deleteAllDuas()
                activityDao.deleteAllActivities()
                tagDao.deleteAllTags()
                settingDao.deleteAllSettings()

                duaDao.insertDuas(
                    data.duas.map {
                        DuaEntity(
                            id = it.id,
                            title = it.title,
                            arabicText = it.arabicText,
                            transliteration = it.transliteration,
                            translation = it.translation,
                            reference = it.reference,
                            isPreloaded = it.isPreloaded,
                            isBookmarked = it.isBookmarked,
                            createdAt = it.createdAt,
                            updatedAt = it.updatedAt,
                        )
                    },
                )
                activityDao.insertActivities(
                    data.activities.map {
                        ActivityEntity(
                            id = it.id,
                            name = it.name,
                            description = it.description,
                            isDefault = it.isDefault,
                            isSelected = it.isSelected,
                            cardImagePath = it.cardImagePath,
                            defaultCoverKey = it.defaultCoverKey,
                            timeSlot = it.timeSlot,
                            sortOrder = it.sortOrder,
                        )
                    },
                )
                tagDao.insertTags(data.tags.map { TagEntity(it.id, it.name, it.isCustom) })
                mediaDao.insertMedia(
                    data.media.map {
                        MediaAttachmentEntity(it.id, it.duaId, it.mediaType, it.localPath, it.createdAt)
                    },
                )
                crossRefDao.insertDuaActivities(data.duaActivities.map { DuaActivityCrossRef(it.duaId, it.activityId) })
                crossRefDao.insertDuaTags(data.duaTags.map { DuaTagCrossRef(it.duaId, it.tagId) })
                crossRefDao.insertDuaTimeSlots(data.duaSlots.map { DuaTimeSlotCrossRef(it.duaId, it.timeSlot) })

                val settingsToInsert = if (data.settings.any { it.key == "seed_version" }) {
                    data.settings
                } else {
                    data.settings + BackupSetting("seed_version", "1")
                }
                settingDao.insertSettings(settingsToInsert.map { SettingEntity(it.key, it.value) })
            }
        }

        val referenced = (data.media.map { it.localPath } + data.activities.mapNotNull { it.cardImagePath }).toSet()
        for (existing in imageStore.listImages()) {
            if (existing !in referenced) {
                imageStore.delete(existing)
            }
        }
        data.duas.size
    }
}
