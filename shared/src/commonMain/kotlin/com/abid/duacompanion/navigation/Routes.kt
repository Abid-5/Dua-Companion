package com.abid.duacompanion.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object LibraryRoute

@Serializable
data object SettingsRoute

@Serializable
data class DetailRoute(val id: Long)

@Serializable
data class EditRoute(val id: Long = -1L, val activityId: Long = -1L)

@Serializable
data class ActivityCollectionRoute(val activityId: Long)

@Serializable
data class SlotCollectionRoute(val slot: String)

@Serializable
data object CustomizeRoute
