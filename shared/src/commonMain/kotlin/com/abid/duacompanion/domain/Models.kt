package com.abid.duacompanion.domain

data class Dua(
    val id: Long,
    val title: String,
    val arabicText: String?,
    val transliteration: String?,
    val translation: String?,
    val reference: String?,
    val isPreloaded: Boolean,
    val isBookmarked: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val activityIds: List<Long>,
    val tagIds: List<Long>,
    val timeSlots: List<TimeSlot>,
    val imagePaths: List<String>,
)

data class DuaDraft(
    val id: Long = 0L,
    val title: String,
    val arabicText: String?,
    val transliteration: String?,
    val translation: String?,
    val reference: String?,
    val isPreloaded: Boolean = false,
    val isBookmarked: Boolean = false,
    val activityIds: List<Long>,
    val tagIds: List<Long>,
    val timeSlots: List<TimeSlot>,
    val imagePaths: List<String>,
)

data class ActivityItem(
    val id: Long,
    val name: String,
    val description: String?,
    val isDefault: Boolean,
    val isSelected: Boolean,
    val cardImagePath: String?,
    val defaultCoverKey: String?,
    val timeSlot: TimeSlot?,
    val sortOrder: Int,
    val duaCount: Int,
)

data class TagItem(
    val id: Long,
    val name: String,
    val isCustom: Boolean,
    val duaCount: Int,
)

data class AppSettings(
    val arabicFontSize: Float = 26f,
    val translationFontSize: Float = 16f,
    val slotStarts: Map<TimeSlot, Int> = TimeSlot.defaultStarts(),
)

data class LibrarySnapshot(
    val duas: List<Dua> = emptyList(),
    val activities: List<ActivityItem> = emptyList(),
    val tags: List<TagItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val isLoaded: Boolean = false,
)
