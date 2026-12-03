package com.abid.duacompanion.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val formatVersion: Int = 1,
    val exportedAt: Long,
    val duas: List<BackupDua>,
    val activities: List<BackupActivity>,
    val tags: List<BackupTag>,
    val media: List<BackupMedia>,
    val duaActivities: List<BackupDuaActivity>,
    val duaTags: List<BackupDuaTag>,
    val duaSlots: List<BackupDuaSlot>,
    val settings: List<BackupSetting>,
)

@Serializable
data class BackupDua(
    val id: Long,
    val title: String,
    val arabicText: String? = null,
    val transliteration: String? = null,
    val translation: String? = null,
    val reference: String? = null,
    val isPreloaded: Boolean,
    val isBookmarked: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupActivity(
    val id: Long,
    val name: String,
    val description: String? = null,
    val isDefault: Boolean,
    val isSelected: Boolean,
    val cardImagePath: String? = null,
    val defaultCoverKey: String? = null,
    val timeSlot: String? = null,
    val sortOrder: Int,
)

@Serializable
data class BackupTag(
    val id: Long,
    val name: String,
    val isCustom: Boolean,
)

@Serializable
data class BackupMedia(
    val id: Long,
    val duaId: Long,
    val mediaType: String,
    val localPath: String,
    val createdAt: Long,
)

@Serializable
data class BackupDuaActivity(
    val duaId: Long,
    val activityId: Long,
)

@Serializable
data class BackupDuaTag(
    val duaId: Long,
    val tagId: Long,
)

@Serializable
data class BackupDuaSlot(
    val duaId: Long,
    val timeSlot: String,
)

@Serializable
data class BackupSetting(
    val key: String,
    val value: String,
)
