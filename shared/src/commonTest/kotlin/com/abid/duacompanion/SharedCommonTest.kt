package com.abid.duacompanion

import com.abid.duacompanion.backup.BackupActivity
import com.abid.duacompanion.backup.BackupData
import com.abid.duacompanion.backup.BackupDua
import com.abid.duacompanion.backup.BackupDuaActivity
import com.abid.duacompanion.backup.BackupDuaSlot
import com.abid.duacompanion.backup.BackupDuaTag
import com.abid.duacompanion.backup.BackupMedia
import com.abid.duacompanion.backup.BackupSetting
import com.abid.duacompanion.backup.BackupTag
import com.abid.duacompanion.backup.Crc32
import com.abid.duacompanion.backup.ZipCodec
import com.abid.duacompanion.domain.Dua
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.domain.currentSlot
import com.abid.duacompanion.domain.formatTime
import com.abid.duacompanion.domain.matchesSearch
import com.abid.duacompanion.domain.normalizeForSearch
import com.abid.duacompanion.domain.slotOrderFrom
import com.abid.duacompanion.domain.validateSlotOrder
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedCommonTest {

    @Test
    fun crc32MatchesStandardVector() {
        val crc = Crc32.compute("123456789".encodeToByteArray())
        assertEquals(0xCBF43926u, crc)
    }

    @Test
    fun zipCodecRoundTripSupportsBinaryAndUtf8() {
        val binary = ByteArray(512) { i -> ((i * 31) xor 0x5A).toByte() }
        val entries = listOf(
            "backup.json" to "{\"ok\":true}".encodeToByteArray(),
            "images/صورة-دعاء.jpg" to binary,
            "images/empty.bin" to ByteArray(0),
        )
        val zip = ZipCodec.write(entries)
        val decoded = ZipCodec.read(zip)
        assertEquals(3, decoded.size)
        assertContentEquals("{\"ok\":true}".encodeToByteArray(), decoded["backup.json"])
        assertContentEquals(binary, decoded["images/صورة-دعاء.jpg"])
        assertContentEquals(ByteArray(0), decoded["images/empty.bin"])
    }

    @Test
    fun currentSlotEdgeCases() {
        val starts = TimeSlot.defaultStarts()
        // Before Fajr (04:59 -> ISHA)
        assertEquals(TimeSlot.ISHA, currentSlot(4 * 60 + 59, starts))
        // Exactly at Fajr (05:00 -> FAJR)
        assertEquals(TimeSlot.FAJR, currentSlot(5 * 60, starts))
        // Between Dhuhr (12:15) and Asr (15:45)
        assertEquals(TimeSlot.DHUHR, currentSlot(13 * 60 + 30, starts))
        // Exactly at Maghrib (17:20)
        assertEquals(TimeSlot.MAGHRIB, currentSlot(17 * 60 + 20, starts))
        // Late night (23:55 -> ISHA)
        assertEquals(TimeSlot.ISHA, currentSlot(23 * 60 + 55, starts))

        assertEquals(
            listOf(TimeSlot.MAGHRIB, TimeSlot.ISHA, TimeSlot.FAJR, TimeSlot.DHUHR, TimeSlot.ASR),
            slotOrderFrom(TimeSlot.MAGHRIB),
        )
        assertEquals("5:20 PM", formatTime(17 * 60 + 20))
        assertTrue(validateSlotOrder(starts))
        assertFalse(validateSlotOrder(starts + (TimeSlot.DHUHR to 4 * 60)))
    }

    @Test
    fun normalizeForSearchStripsArabicDiacritics() {
        val vowelled = "بِسْمِ اللَّهِ الرَّحْمَـٰنِ"
        val unvowelledQuery = "بسم الله الرحمن"
        assertEquals(normalizeForSearch(unvowelledQuery), normalizeForSearch(vowelled))

        val dua = Dua(
            id = 1L,
            title = "Before Eating",
            arabicText = "بِسْمِ اللَّهِ",
            transliteration = "Bismillah",
            translation = "In the name of Allah",
            reference = null,
            isPreloaded = true,
            isBookmarked = false,
            createdAt = 1L,
            updatedAt = 1L,
            activityIds = emptyList(),
            tagIds = emptyList(),
            timeSlots = emptyList(),
            imagePaths = emptyList(),
        )
        assertTrue(matchesSearch(dua, "بسم الله", emptyList()))
        assertTrue(matchesSearch(dua, "bismillah", emptyList()))
        assertTrue(matchesSearch(dua, "Protection", listOf("Protection")))
        assertFalse(matchesSearch(dua, "nonexistent", listOf("Daily")))
    }

    @Test
    fun backupDataJsonRoundTrip() {
        val original = BackupData(
            formatVersion = 1,
            exportedAt = 1760000000000L,
            duas = listOf(
                BackupDua(
                    id = 10L,
                    title = "Dhaka Commute",
                    arabicText = "اللَّهُمَّ لَا سَهْلَ",
                    transliteration = "Allahumma la sahla",
                    translation = "O Allah, make it easy",
                    reference = "Note",
                    isPreloaded = false,
                    isBookmarked = true,
                    createdAt = 100L,
                    updatedAt = 200L,
                ),
            ),
            activities = listOf(
                BackupActivity(
                    id = 1L,
                    name = "Travelling",
                    description = "Daily commute",
                    isDefault = true,
                    isSelected = true,
                    cardImagePath = "images/a.jpg",
                    defaultCoverKey = "travelling",
                    timeSlot = "MAGHRIB",
                    sortOrder = 0,
                ),
            ),
            tags = listOf(BackupTag(id = 2L, name = "Patience", isCustom = true)),
            media = listOf(BackupMedia(id = 3L, duaId = 10L, mediaType = "IMAGE", localPath = "images/b.jpg", createdAt = 150L)),
            duaActivities = listOf(BackupDuaActivity(duaId = 10L, activityId = 1L)),
            duaTags = listOf(BackupDuaTag(duaId = 10L, tagId = 2L)),
            duaSlots = listOf(BackupDuaSlot(duaId = 10L, timeSlot = "MAGHRIB")),
            settings = listOf(BackupSetting(key = "arabic_font_size", value = "28.0")),
        )
        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(BackupData.serializer(), original)
        val decoded = json.decodeFromString(BackupData.serializer(), encoded)
        assertEquals(original, decoded)
    }
}
