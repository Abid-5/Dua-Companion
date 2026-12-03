package com.abid.duacompanion.data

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
import com.abid.duacompanion.data.seed.SeedData
import com.abid.duacompanion.domain.ActivityItem
import com.abid.duacompanion.domain.AppSettings
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.domain.DuaDraft
import com.abid.duacompanion.domain.LibrarySnapshot
import com.abid.duacompanion.domain.TagItem
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.storage.ImageStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

class DuaRepository(
    private val database: DuaDatabase,
    private val imageStore: ImageStore,
    scope: CoroutineScope,
) {
    private val seedMutex = Mutex()

    private val duaDao = database.duaDao()
    private val activityDao = database.activityDao()
    private val tagDao = database.tagDao()
    private val mediaDao = database.mediaDao()
    private val crossRefDao = database.crossRefDao()
    private val settingDao = database.settingDao()

    private data class CoreTables(
        val duas: List<DuaEntity>,
        val activities: List<ActivityEntity>,
        val tags: List<TagEntity>,
        val media: List<MediaAttachmentEntity>,
    )

    private data class RelationTables(
        val duaActivities: List<DuaActivityCrossRef>,
        val duaTags: List<DuaTagCrossRef>,
        val duaSlots: List<DuaTimeSlotCrossRef>,
        val settings: List<SettingEntity>,
    )

    val snapshot: StateFlow<LibrarySnapshot> = combine(
        combine(
            duaDao.observeAllDuas(),
            activityDao.observeAllActivities(),
            tagDao.observeAllTags(),
            mediaDao.observeAllMedia(),
        ) { duas, activities, tags, media ->
            CoreTables(duas, activities, tags, media)
        },
        combine(
            crossRefDao.observeDuaActivities(),
            crossRefDao.observeDuaTags(),
            crossRefDao.observeDuaTimeSlots(),
            settingDao.observeSettings(),
        ) { duaActs, duaTags, duaSlots, settings ->
            RelationTables(duaActs, duaTags, duaSlots, settings)
        },
    ) { core, rel ->
        buildSnapshot(core, rel)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = LibrarySnapshot(),
    )

    private fun buildSnapshot(core: CoreTables, rel: RelationTables): LibrarySnapshot {
        val actMap = rel.duaActivities.groupBy({ it.duaId }, { it.activityId })
        val tagMap = rel.duaTags.groupBy({ it.duaId }, { it.tagId })
        val slotMap = rel.duaSlots.groupBy({ it.duaId }) { TimeSlot.fromStorageKey(it.timeSlot) }
        val mediaMap = core.media.groupBy({ it.duaId }, { it.localPath })

        val duaIdSet = core.duas.mapTo(HashSet()) { it.id }
        val activityCounts = HashMap<Long, Int>()
        for (ref in rel.duaActivities) {
            if (ref.duaId in duaIdSet) {
                activityCounts[ref.activityId] = (activityCounts[ref.activityId] ?: 0) + 1
            }
        }
        val tagCounts = HashMap<Long, Int>()
        for (ref in rel.duaTags) {
            if (ref.duaId in duaIdSet) {
                tagCounts[ref.tagId] = (tagCounts[ref.tagId] ?: 0) + 1
            }
        }

        val duas = core.duas.map { entity ->
            Dua(
                id = entity.id,
                title = entity.title,
                arabicText = entity.arabicText,
                transliteration = entity.transliteration,
                translation = entity.translation,
                reference = entity.reference,
                isPreloaded = entity.isPreloaded,
                isBookmarked = entity.isBookmarked,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                activityIds = actMap[entity.id].orEmpty(),
                tagIds = tagMap[entity.id].orEmpty(),
                timeSlots = slotMap[entity.id].orEmpty().filterNotNull().distinct(),
                imagePaths = mediaMap[entity.id].orEmpty(),
            )
        }

        val activities = core.activities
            .sortedWith(compareBy<ActivityEntity> { it.sortOrder }.thenBy { it.id })
            .map { entity ->
                ActivityItem(
                    id = entity.id,
                    name = entity.name,
                    description = entity.description,
                    isDefault = entity.isDefault,
                    isSelected = entity.isSelected,
                    cardImagePath = entity.cardImagePath,
                    defaultCoverKey = entity.defaultCoverKey,
                    timeSlot = TimeSlot.fromStorageKey(entity.timeSlot),
                    sortOrder = entity.sortOrder,
                    duaCount = activityCounts[entity.id] ?: 0,
                )
            }

        val tags = core.tags.map { entity ->
            TagItem(
                id = entity.id,
                name = entity.name,
                isCustom = entity.isCustom,
                duaCount = tagCounts[entity.id] ?: 0,
            )
        }

        val settingsMap = rel.settings.associate { it.key to it.value }
        val arabicSize = settingsMap["arabic_font_size"]?.toFloatOrNull()?.coerceIn(18f, 40f) ?: 26f
        val translationSize = settingsMap["translation_font_size"]?.toFloatOrNull()?.coerceIn(12f, 24f) ?: 16f
        val slotStarts = TimeSlot.entries.associateWith { slot ->
            settingsMap["slot_${slot.name}"]?.toIntOrNull()?.coerceIn(0, 23 * 60 + 59)
                ?: slot.defaultMinutes
        }

        return LibrarySnapshot(
            duas = duas,
            activities = activities,
            tags = tags,
            settings = AppSettings(
                arabicFontSize = arabicSize,
                translationFontSize = translationSize,
                slotStarts = slotStarts,
            ),
            isLoaded = true,
        )
    }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            val seedVersion = settingDao.getValue("seed_version")
            if (seedVersion != null) return
            val existingDuas = duaDao.getAllDuas()
            val existingActivities = activityDao.getAllActivities()
            if (existingDuas.isNotEmpty() || existingActivities.isNotEmpty()) {
                settingDao.upsertSetting(SettingEntity("seed_version", "1"))
                return
            }
            val now = Clock.System.now().toEpochMilliseconds()
            val bundle = SeedData.create(now)
            database.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    activityDao.insertActivities(bundle.activities)
                    tagDao.insertTags(bundle.tags)
                    duaDao.insertDuas(bundle.duas)
                    crossRefDao.insertDuaActivities(bundle.duaActivities)
                    crossRefDao.insertDuaTags(bundle.duaTags)
                    crossRefDao.insertDuaTimeSlots(bundle.duaSlots)
                    settingDao.upsertSetting(SettingEntity("seed_version", "1"))
                }
            }
        }
    }

    suspend fun toggleBookmark(duaId: Long, currentValue: Boolean) {
        val now = Clock.System.now().toEpochMilliseconds()
        duaDao.setBookmarked(duaId, !currentValue, now)
    }

    suspend fun saveDua(draft: DuaDraft): Long {
        val now = Clock.System.now().toEpochMilliseconds()
        var savedId = draft.id
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val existing = if (draft.id > 0L) duaDao.getDuaById(draft.id) else null
                val entity = DuaEntity(
                    id = if (existing != null) existing.id else 0L,
                    title = draft.title.trim(),
                    arabicText = draft.arabicText?.trim()?.ifEmpty { null },
                    transliteration = draft.transliteration?.trim()?.ifEmpty { null },
                    translation = draft.translation?.trim()?.ifEmpty { null },
                    reference = draft.reference?.trim()?.ifEmpty { null },
                    isPreloaded = existing?.isPreloaded ?: draft.isPreloaded,
                    isBookmarked = existing?.isBookmarked ?: draft.isBookmarked,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                )
                savedId = if (existing != null) {
                    duaDao.upsertDua(entity)
                    existing.id
                } else {
                    duaDao.insertDua(entity)
                }

                crossRefDao.deleteActivitiesForDua(savedId)
                crossRefDao.insertDuaActivities(
                    draft.activityIds.distinct().map { DuaActivityCrossRef(savedId, it) },
                )

                crossRefDao.deleteTagsForDua(savedId)
                crossRefDao.insertDuaTags(
                    draft.tagIds.distinct().map { DuaTagCrossRef(savedId, it) },
                )

                crossRefDao.deleteTimeSlotsForDua(savedId)
                crossRefDao.insertDuaTimeSlots(
                    draft.timeSlots.distinct().map { DuaTimeSlotCrossRef(savedId, it.name) },
                )

                mediaDao.deleteMediaForDua(savedId)
                mediaDao.insertMedia(
                    draft.imagePaths.distinct().map { path ->
                        MediaAttachmentEntity(
                            duaId = savedId,
                            mediaType = "IMAGE",
                            localPath = path,
                            createdAt = now,
                        )
                    },
                )
            }
        }
        cleanupOrphanImages()
        return savedId
    }

    suspend fun deleteDua(duaId: Long) {
        duaDao.deleteDuaById(duaId)
        cleanupOrphanImages()
    }

    suspend fun setDuaActivityLinked(duaId: Long, activityId: Long, linked: Boolean) {
        if (linked) {
            crossRefDao.insertDuaActivity(DuaActivityCrossRef(duaId, activityId))
        } else {
            crossRefDao.deleteDuaActivity(duaId, activityId)
        }
    }

    suspend fun setDuaSlotLinked(duaId: Long, slot: TimeSlot, linked: Boolean) {
        if (linked) {
            crossRefDao.insertDuaTimeSlot(DuaTimeSlotCrossRef(duaId, slot.name))
        } else {
            crossRefDao.deleteDuaTimeSlot(duaId, slot.name)
        }
    }

    suspend fun createOrGetTag(name: String): Long {
        val clean = name.trim()
        require(clean.isNotEmpty())
        val existing = tagDao.findByName(clean)
        if (existing != null) return existing.id
        val inserted = tagDao.insertTag(TagEntity(name = clean, isCustom = true))
        if (inserted > 0L) return inserted
        return tagDao.findByName(clean)?.id ?: inserted
    }

    suspend fun renameTag(tagId: Long, newName: String): Boolean {
        val clean = newName.trim()
        if (clean.isEmpty()) return false
        val conflict = tagDao.findByName(clean)
        if (conflict != null && conflict.id != tagId) {
            return false
        }
        tagDao.renameTag(tagId, clean)
        return true
    }

    suspend fun mergeTag(sourceTagId: Long, targetTagId: Long) {
        if (sourceTagId == targetTagId) return
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val duaIds = crossRefDao.getDuaIdsForTag(sourceTagId)
                if (duaIds.isNotEmpty()) {
                    crossRefDao.insertDuaTags(duaIds.map { DuaTagCrossRef(it, targetTagId) })
                }
                crossRefDao.deleteTagRefsForTag(sourceTagId)
                tagDao.deleteTagById(sourceTagId)
            }
        }
    }

    suspend fun deleteTag(tagId: Long) {
        tagDao.deleteTagById(tagId)
    }

    suspend fun saveActivity(
        id: Long = 0L,
        name: String,
        description: String?,
        timeSlot: TimeSlot?,
        cardImagePath: String?,
        isDefault: Boolean = false,
        isSelected: Boolean = true,
        defaultCoverKey: String? = null,
        sortOrder: Int? = null,
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty())
        val existingList = activityDao.getAllActivities()
        val existing = existingList.firstOrNull { it.id == id }
        val order = sortOrder ?: existing?.sortOrder ?: ((existingList.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val entity = ActivityEntity(
            id = existing?.id ?: 0L,
            name = cleanName,
            description = description?.trim()?.ifEmpty { null } ?: existing?.description,
            isDefault = existing?.isDefault ?: isDefault,
            isSelected = existing?.isSelected ?: isSelected,
            cardImagePath = cardImagePath,
            defaultCoverKey = existing?.defaultCoverKey ?: defaultCoverKey,
            timeSlot = timeSlot?.name,
            sortOrder = order,
        )
        val savedId = if (existing != null) {
            activityDao.upsertActivity(entity)
            existing.id
        } else {
            activityDao.insertActivity(entity)
        }
        cleanupOrphanImages()
        return savedId
    }

    suspend fun deleteActivity(activityId: Long) {
        val existing = activityDao.getAllActivities().firstOrNull { it.id == activityId } ?: return
        if (existing.isDefault) return
        activityDao.deleteActivityById(activityId)
        cleanupOrphanImages()
    }

    suspend fun setActivitySelected(activityId: Long, selected: Boolean) {
        activityDao.setSelected(activityId, selected)
    }

    suspend fun reorderActivities(orderedIds: List<Long>) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                orderedIds.forEachIndexed { index, id ->
                    activityDao.setSortOrder(id, index)
                }
            }
        }
    }

    suspend fun updateFontSizes(arabicSize: Float, translationSize: Float) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                settingDao.upsertSetting(SettingEntity("arabic_font_size", arabicSize.toString()))
                settingDao.upsertSetting(SettingEntity("translation_font_size", translationSize.toString()))
            }
        }
    }

    suspend fun updateSlotStart(slot: TimeSlot, minutesOfDay: Int) {
        settingDao.upsertSetting(SettingEntity("slot_${slot.name}", minutesOfDay.toString()))
    }

    suspend fun cleanupOrphanImages() {
        val mediaPaths = mediaDao.getAllMedia().map { it.localPath }
        val coverPaths = activityDao.getAllActivities().mapNotNull { it.cardImagePath }
        val referenced = (mediaPaths + coverPaths).toSet()
        for (file in imageStore.listImages()) {
            if (file !in referenced) {
                imageStore.delete(file)
            }
        }
    }
}
