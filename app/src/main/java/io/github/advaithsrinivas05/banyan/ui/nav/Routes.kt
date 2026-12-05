package io.github.advaithsrinivas05.banyan.ui.nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute : NavKey

@Serializable data object TreeRoute : NavKey

@Serializable data object GroupsRoute : NavKey

@Serializable data object PeopleRoute : NavKey

@Serializable data object SearchRoute : NavKey

@Serializable data object SettingsRoute : NavKey

@Serializable data class PersonRoute(val id: String) : NavKey

/** Adds a person when [id] is null. [tagId] pre-selects a tag on a new person; [asMe] is the first-run "about you" form. */
@Serializable data class EditPersonRoute(val id: String? = null, val tagId: String? = null, val asMe: Boolean = false) : NavKey

val tabRoutes = listOf(HomeRoute, TreeRoute, GroupsRoute, PeopleRoute)
