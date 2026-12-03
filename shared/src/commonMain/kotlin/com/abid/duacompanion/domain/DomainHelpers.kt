package com.abid.duacompanion.domain

val HIJRI_MONTH_NAMES = listOf(
    "Muharram",
    "Safar",
    "Rabi' al-Awwal",
    "Rabi' al-Thani",
    "Jumada al-Ula",
    "Jumada al-Akhirah",
    "Rajab",
    "Sha'ban",
    "Ramadan",
    "Shawwal",
    "Dhu al-Qi'dah",
    "Dhu al-Hijjah",
)

fun currentSlot(minutesOfDay: Int, starts: Map<TimeSlot, Int>): TimeSlot {
    val ordered = TimeSlot.entries.sortedBy { starts[it] ?: it.defaultMinutes }
    var active: TimeSlot? = null
    for (slot in ordered) {
        val start = starts[slot] ?: slot.defaultMinutes
        if (start <= minutesOfDay) {
            active = slot
        }
    }
    return active ?: ordered.last()
}

fun slotOrderFrom(current: TimeSlot): List<TimeSlot> {
    val all = TimeSlot.entries
    val idx = all.indexOf(current).coerceAtLeast(0)
    return (0 until all.size).map { offset -> all[(idx + offset) % all.size] }
}

fun formatTime(minutesOfDay: Int): String {
    val clamped = ((minutesOfDay % (24 * 60)) + (24 * 60)) % (24 * 60)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val minStr = minute.toString().padStart(2, '0')
    return "$hour12:$minStr $amPm"
}

fun validateSlotOrder(starts: Map<TimeSlot, Int>): Boolean {
    val fajr = starts[TimeSlot.FAJR] ?: TimeSlot.FAJR.defaultMinutes
    val dhuhr = starts[TimeSlot.DHUHR] ?: TimeSlot.DHUHR.defaultMinutes
    val asr = starts[TimeSlot.ASR] ?: TimeSlot.ASR.defaultMinutes
    val maghrib = starts[TimeSlot.MAGHRIB] ?: TimeSlot.MAGHRIB.defaultMinutes
    val isha = starts[TimeSlot.ISHA] ?: TimeSlot.ISHA.defaultMinutes
    return fajr < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha
}

fun normalizeForSearch(input: String): String {
    if (input.isEmpty()) return ""
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val code = ch.code
        val isArabicDiacritic =
            (code in 0x064B..0x065F) ||
                code == 0x0670 ||
                (code in 0x06D6..0x06ED) ||
                code == 0x0640
        if (!isArabicDiacritic) {
            sb.append(ch.lowercaseChar())
        }
    }
    return sb.toString().trim()
}

fun matchesSearch(dua: Dua, query: String, tagNames: List<String>): Boolean {
    val normalizedQuery = normalizeForSearch(query)
    if (normalizedQuery.isEmpty()) return true
    val fields = sequenceOf(
        dua.title,
        dua.arabicText.orEmpty(),
        dua.transliteration.orEmpty(),
        dua.translation.orEmpty(),
        dua.reference.orEmpty(),
    ) + tagNames.asSequence()
    return fields.any { normalizeForSearch(it).contains(normalizedQuery) }
}

fun greetingForHour(hour24: Int): String = when (hour24) {
    in 4..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

fun formatCityFromTimeZone(tzId: String): String {
    val segment = tzId.substringAfterLast('/').replace('_', ' ').trim()
    return segment.ifEmpty { "Local" }
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) {
        val rounded = ((kb * 10.0).toLong()) / 10.0
        return "$rounded KB"
    }
    val mb = kb / 1024.0
    val rounded = ((mb * 10.0).toLong()) / 10.0
    return "$rounded MB"
}
