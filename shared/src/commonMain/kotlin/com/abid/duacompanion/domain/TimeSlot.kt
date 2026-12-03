package com.abid.duacompanion.domain

enum class TimeSlot(
    val label: String,
    val defaultMinutes: Int,
) {
    FAJR("Fajr", 5 * 60),
    DHUHR("Dhuhr", 12 * 60 + 15),
    ASR("Asr", 15 * 60 + 45),
    MAGHRIB("Maghrib", 17 * 60 + 20),
    ISHA("Isha", 18 * 60 + 45);

    companion object {
        fun defaultStarts(): Map<TimeSlot, Int> = entries.associateWith { it.defaultMinutes }

        fun fromStorageKey(key: String?): TimeSlot? =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
    }
}
