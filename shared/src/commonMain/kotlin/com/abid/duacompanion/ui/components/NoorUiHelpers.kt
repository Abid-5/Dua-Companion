package com.abid.duacompanion.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.abid.duacompanion.domain.ActivityItem
import com.abid.duacompanion.domain.TimeSlot
import com.abid.duacompanion.ui.icons.NoorIcons

fun TimeSlot.icon(): ImageVector = when (this) {
    TimeSlot.FAJR -> NoorIcons.WbSunny
    TimeSlot.DHUHR -> NoorIcons.LightMode
    TimeSlot.ASR -> NoorIcons.Sunny
    TimeSlot.MAGHRIB -> NoorIcons.WbTwilight
    TimeSlot.ISHA -> NoorIcons.Bedtime
}

fun ActivityItem.icon(): ImageVector = when (defaultCoverKey) {
    "eating" -> NoorIcons.Restaurant
    "prayer" -> NoorIcons.Mosque
    "walking" -> NoorIcons.DirectionsWalk
    "travelling" -> NoorIcons.DirectionsCar
    "sleeping" -> NoorIcons.Bedtime
    else -> timeSlot?.icon() ?: NoorIcons.MenuBook
}
