package com.abid.duacompanion.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DuaDao {
    @Query("SELECT * FROM duas ORDER BY created_at DESC, id DESC")
    fun observeAllDuas(): Flow<List<DuaEntity>>

    @Query("SELECT * FROM duas")
    suspend fun getAllDuas(): List<DuaEntity>

    @Query("SELECT * FROM duas WHERE id = :id")
    suspend fun getDuaById(id: Long): DuaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDua(dua: DuaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuas(duas: List<DuaEntity>)

    @Upsert
    suspend fun upsertDua(dua: DuaEntity): Long

    @Query("UPDATE duas SET is_bookmarked = :bookmarked, updated_at = :updatedAt WHERE id = :id")
    suspend fun setBookmarked(id: Long, bookmarked: Boolean, updatedAt: Long)

    @Query("DELETE FROM duas WHERE id = :id")
    suspend fun deleteDuaById(id: Long)

    @Query("DELETE FROM duas")
    suspend fun deleteAllDuas()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY sort_order ASC, id ASC")
    fun observeAllActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY sort_order ASC, id ASC")
    suspend fun getAllActivities(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<ActivityEntity>)

    @Upsert
    suspend fun upsertActivity(activity: ActivityEntity): Long

    @Query("UPDATE activities SET is_selected = :selected WHERE id = :id")
    suspend fun setSelected(id: Long, selected: Boolean)

    @Query("UPDATE activities SET sort_order = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: Long, sortOrder: Int)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("DELETE FROM activities")
    suspend fun deleteAllActivities()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<TagEntity>)

    @Query("UPDATE tags SET name = :name WHERE id = :id")
    suspend fun renameTag(id: Long, name: String)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_attachments ORDER BY id ASC")
    fun observeAllMedia(): Flow<List<MediaAttachmentEntity>>

    @Query("SELECT * FROM media_attachments")
    suspend fun getAllMedia(): List<MediaAttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(items: List<MediaAttachmentEntity>)

    @Query("DELETE FROM media_attachments WHERE dua_id = :duaId")
    suspend fun deleteMediaForDua(duaId: Long)

    @Query("DELETE FROM media_attachments")
    suspend fun deleteAllMedia()
}

@Dao
interface CrossRefDao {
    @Query("SELECT * FROM dua_activities")
    fun observeDuaActivities(): Flow<List<DuaActivityCrossRef>>

    @Query("SELECT * FROM dua_activities")
    suspend fun getAllDuaActivities(): List<DuaActivityCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaActivity(ref: DuaActivityCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaActivities(refs: List<DuaActivityCrossRef>)

    @Query("DELETE FROM dua_activities WHERE dua_id = :duaId")
    suspend fun deleteActivitiesForDua(duaId: Long)

    @Query("DELETE FROM dua_activities WHERE dua_id = :duaId AND activity_id = :activityId")
    suspend fun deleteDuaActivity(duaId: Long, activityId: Long)

    @Query("DELETE FROM dua_activities")
    suspend fun deleteAllDuaActivities()

    @Query("SELECT * FROM dua_tags")
    fun observeDuaTags(): Flow<List<DuaTagCrossRef>>

    @Query("SELECT * FROM dua_tags")
    suspend fun getAllDuaTags(): List<DuaTagCrossRef>

    @Query("SELECT dua_id FROM dua_tags WHERE tag_id = :tagId")
    suspend fun getDuaIdsForTag(tagId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaTag(ref: DuaTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaTags(refs: List<DuaTagCrossRef>)

    @Query("DELETE FROM dua_tags WHERE dua_id = :duaId")
    suspend fun deleteTagsForDua(duaId: Long)

    @Query("DELETE FROM dua_tags WHERE tag_id = :tagId")
    suspend fun deleteTagRefsForTag(tagId: Long)

    @Query("DELETE FROM dua_tags")
    suspend fun deleteAllDuaTags()

    @Query("SELECT * FROM dua_time_slots")
    fun observeDuaTimeSlots(): Flow<List<DuaTimeSlotCrossRef>>

    @Query("SELECT * FROM dua_time_slots")
    suspend fun getAllDuaTimeSlots(): List<DuaTimeSlotCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaTimeSlot(ref: DuaTimeSlotCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDuaTimeSlots(refs: List<DuaTimeSlotCrossRef>)

    @Query("DELETE FROM dua_time_slots WHERE dua_id = :duaId")
    suspend fun deleteTimeSlotsForDua(duaId: Long)

    @Query("DELETE FROM dua_time_slots WHERE dua_id = :duaId AND time_slot = :timeSlot")
    suspend fun deleteDuaTimeSlot(duaId: Long, timeSlot: String)

    @Query("DELETE FROM dua_time_slots")
    suspend fun deleteAllDuaTimeSlots()
}

@Dao
interface SettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeSettings(): Flow<List<SettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAllSettings(): List<SettingEntity>

    @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Upsert
    suspend fun upsertSetting(setting: SettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: List<SettingEntity>)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAllSettings()
}
