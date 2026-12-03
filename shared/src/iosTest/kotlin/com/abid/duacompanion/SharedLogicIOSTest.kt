package com.abid.duacompanion

import com.abid.duacompanion.platform.currentHijriDate
import kotlin.test.Test
import kotlin.test.assertTrue

class SharedLogicIOSTest {

    @Test
    fun hijriDateIsValidOnIos() {
        val (day, month, year) = currentHijriDate()
        assertTrue(day in 1..30, "Unexpected Hijri day: $day")
        assertTrue(month in 0..11, "Unexpected Hijri month: $month")
        assertTrue(year >= 1445, "Unexpected Hijri year: $year")
    }
}
