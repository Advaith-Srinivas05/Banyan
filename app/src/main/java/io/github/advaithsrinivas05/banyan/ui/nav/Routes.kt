package io.github.advaithsrinivas05.banyan.ui.nav

import androidx.navigation3.runtime.NavKey
import io.github.advaithsrinivas05.banyan.data.NotifyKind
import io.github.advaithsrinivas05.banyan.data.backup.WasOn
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.ui.settings.HelpTopic
import io.github.advaithsrinivas05.banyan.ui.settings.Licence
import io.github.advaithsrinivas05.banyan.ui.settings.SettingsPage
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute : NavKey

/** Home, asking whose date to add. Only ever asked for from outside, never on the back stack. */
@Serializable data object PickDateRoute : NavKey

@Serializable data object TreeRoute : NavKey

@Serializable data object GroupsRoute : NavKey

@Serializable data object PeopleRoute : NavKey

/** [pick] returns the chosen person to the tree instead of opening their profile. */
@Serializable data object SearchRoute : NavKey

@Serializable data object SettingsRoute : NavKey

@Serializable data object KeepInTouchRoute : NavKey

@Serializable data class SettingsPageRoute(val page: SettingsPage) : NavKey

/** One kind of notification's page, under Notifications. */
@Serializable data class NotifyKindRoute(val kind: NotifyKind) : NavKey

@Serializable data class HelpTopicRoute(val topic: HelpTopic) : NavKey

@Serializable data class LicenceRoute(val licence: Licence) : NavKey

/** Shown after a restore: what came back, and what was [on] in the backup. */
@Serializable data class RestoredRoute(val people: Int, val groups: Int, val photos: Int, val on: Set<WasOn>) : NavKey

@Serializable data object CalendarsRoute : NavKey

@Serializable data object AddDatesRoute : NavKey

@Serializable data object DatesToMatchRoute : NavKey

/**
 * Opens on [month] ("2027-05"), or this one, with the date whose key is [date] selected. [at] tells apart taps on a
 * widget, so each opens the page afresh.
 */
@Serializable data class UpcomingRoute(val month: String? = null, val date: String? = null, val at: Long = 0) : NavKey

@Serializable data class GroupRoute(val id: String) : NavKey

/** An organisation or any unit in one, by its id. */
@Serializable data class OrgRoute(val id: String) : NavKey

@Serializable data class AddMembersRoute(val tagId: String, val new: Boolean = false) : NavKey

/** [activity] opens the Activity tab; [log] also opens its log sheet. */
@Serializable
data class PersonRoute(val id: String, val activity: Boolean = false, val log: Boolean = false) : NavKey

/**
 * Adds a person when [id] is null. [tagId] pre-selects a tag on a new person; [asMe] is the first-run "about you" form.
 * [link] connects a new person to someone on save, with the new person as the link's `personA`. [unitId] is the unit of an
 * organisation to put a new person in.
 */
@Serializable
data class EditPersonRoute(
    val id: String? = null,
    val tagId: String? = null,
    val asMe: Boolean = false,
    val link: NewLink? = null,
    val unitId: String? = null
) : NavKey

/**
 * "The new person is [type] of [to]", plus their [sex] and the follow-on links ticked in the add sheet,
 * where [NEW_PERSON][io.github.advaithsrinivas05.banyan.domain.NEW_PERSON] stands for the new person.
 */
@Serializable
data class NewLink(
    val to: String,
    val type: RelationType,
    val status: RelationStatus? = null,
    val sex: Sex? = null,
    val also: List<Link> = emptyList()
)
