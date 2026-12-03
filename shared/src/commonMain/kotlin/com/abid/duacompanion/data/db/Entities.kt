package com.abid.duacompanion.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "duas")
data class DuaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "arabic_text")
    val arabicText: String? = null,
    val transliteration: String? = null,
    val translation: String? = null,
    val reference: String? = null,
    @ColumnInfo(name = "is_preloaded")
    val isPreloaded: Boolean = false,
    @ColumnInfo(name = "is_bookmarked")
    val isBookmarked: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
)

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String? = null,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean = false,
    @ColumnInfo(name = "is_selected")
    val isSelected: Boolean = true,
    @ColumnInfo(name = "card_image_path")
    val cardImagePath: String? = null,
    @ColumnInfo(name = "default_cover_key")
    val defaultCoverKey: String? = null,
    @ColumnInfo(name = "time_slot")
    val timeSlot: String? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "is_custom")
    val isCustom: Boolean = true,
)

@Entity(
    tableName = "media_attachments",
    foreignKeys = [
        ForeignKey(
            entity = DuaEntity::class,
            parentColumns = ["id"],
            childColumns = ["dua_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["dua_id"])],
)
data class MediaAttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "dua_id")
    val duaId: Long,
    @ColumnInfo(name = "media_type")
    val mediaType: String = "IMAGE",
    @ColumnInfo(name = "local_path")
    val localPath: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = 0L,
)

@Entity(
    tableName = "dua_activities",
    primaryKeys = ["dua_id", "activity_id"],
    foreignKeys = [
        ForeignKey(
            entity = DuaEntity::class,
            parentColumns = ["id"],
            childColumns = ["dua_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activity_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["activity_id"])],
)
data class DuaActivityCrossRef(
    @ColumnInfo(name = "dua_id")
    val duaId: Long,
    @ColumnInfo(name = "activity_id")
    val activityId: Long,
)

@Entity(
    tableName = "dua_tags",
    primaryKeys = ["dua_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = DuaEntity::class,
            parentColumns = ["id"],
            childColumns = ["dua_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tag_id"])],
)
data class DuaTagCrossRef(
    @ColumnInfo(name = "dua_id")
    val duaId: Long,
    @ColumnInfo(name = "tag_id")
    val tagId: Long,
)

@Entity(
    tableName = "dua_time_slots",
    primaryKeys = ["dua_id", "time_slot"],
    foreignKeys = [
        ForeignKey(
            entity = DuaEntity::class,
            parentColumns = ["id"],
            childColumns = ["dua_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DuaTimeSlotCrossRef(
    @ColumnInfo(name = "dua_id")
    val duaId: Long,
    @ColumnInfo(name = "time_slot")
    val timeSlot: String,
)

@Entity(tableName = "app_settings")
data class SettingEntity(
    @PrimaryKey
    val key: String,
    val value: String,
)
