package io.github.advaithsrinivas05.banyan.ui.orgs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgRole
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.OrgRepository
import io.github.advaithsrinivas05.banyan.data.repo.Orgs
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.domain.ChartRow
import io.github.advaithsrinivas05.banyan.domain.OrgChart
import io.github.advaithsrinivas05.banyan.ui.nav.OrgRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Someone in the open unit, their [role]'s name, and who they report to. */
data class MemberRow(val member: OrgMember, val person: Person, val role: String?, val bosses: List<Person>)

/** A unit inside the open one, with how many people and units are in it at any depth. */
data class UnitRow(val unit: OrgUnit, val people: Int, val units: Int)

/**
 * An organisation or a unit in one. [path] runs from the organisation to [unit]; [members] are the people directly in it,
 * most senior first, and [chart] everyone under it by who they report to. [places] are the units it can move into.
 */
data class OrgPage(
    val unit: OrgUnit,
    val path: List<OrgUnit>,
    val units: List<UnitRow>,
    val members: List<MemberRow>,
    val total: Int,
    val chart: List<ChartRow>,
    val roles: List<OrgRole>,
    val people: Map<String, Person>,
    val allUnits: Map<String, OrgUnit>,
    val places: List<OrgUnit>,
    internal val orgs: Orgs = Orgs(),
    internal val reporting: OrgChart = OrgChart(emptyMap(), emptyList())
) {
    val org get() = path.first()

    /** Who [person] can be set to report to: everyone in the organisation but themselves and the people under them. */
    fun possibleBosses(person: String): List<Person> {
        val not = reporting.below(person) + person
        return reporting.peopleUnder(org.id).filter { it !in not }.mapNotNull(people::get)
    }

    /** The name of the role that put [row] on the chart. */
    fun roleOn(row: ChartRow) = orgs.members.firstOrNull { it.unitId == row.seat.unit && it.personId == row.seat.person }?.let(::describe)

    fun describe(m: OrgMember) = listOfNotNull(orgs.roles[m.roleId]?.name, m.title).joinToString(", ").ifEmpty { null }
}

/** Null when [unit] is gone. */
internal fun orgPage(unit: String, orgs: Orgs, people: List<Person>): OrgPage? {
    val here = orgs.byId[unit] ?: return null
    val path = orgs.path(unit)
    val byId = people.associateBy { it.id }
    val order = people.withIndex().associate { (i, p) -> p.id to i }
    val chart = orgs.chart(unit)
    val inside = chart.under(unit)
    return OrgPage(
        here,
        path,
        orgs.units.filter { it.parentId == unit }.map { UnitRow(it, chart.peopleUnder(it.id).size, chart.under(it.id).size - 1) },
        orgs.members.filter { it.unitId == unit }
            .mapNotNull { m ->
                val seat = orgs.seat(m)
                byId[m.personId]?.let { seat to MemberRow(m, it, orgs.roles[m.roleId]?.name, chart.bosses(seat).mapNotNull(byId::get)) }
            }
            .sortedWith(compareBy({ it.first.rank ?: Int.MAX_VALUE }, { order[it.first.person] }))
            .map { it.second },
        chart.peopleUnder(unit).size,
        chart.rows(unit),
        orgs.rolesOf(path.first().id),
        byId,
        orgs.byId,
        orgs.units.filter { it.id !in inside && it.id != here.parentId && it.id in chart.under(path.first().id) },
        orgs,
        chart
    )
}

@HiltViewModel(assistedFactory = OrgViewModel.Factory::class)
class OrgViewModel
@AssistedInject
constructor(
    @Assisted private val route: OrgRoute,
    people: PersonRepository,
    private val orgs: OrgRepository
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: OrgRoute): OrgViewModel
    }

    /** [page] is null once the unit has been deleted. */
    class Loaded(val page: OrgPage?)

    /** Null while loading. */
    val state = combine(orgs.all(), people.people()) { o, p -> Loaded(orgPage(route.id, o, p)) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun act(what: suspend () -> Unit) {
        viewModelScope.launch { what() }
    }

    fun addUnit(name: String, kind: String, color: Int) = act {
        orgs.create(OrgUnit(name = name, kind = kind, color = color, parentId = route.id))
    }

    fun edit(name: String, kind: String, color: Int) = act { orgs.rename(route.id, name, kind, color) }

    fun move(parent: String) = act { orgs.move(route.id, parent) }

    fun delete() = act { orgs.delete(route.id) }

    fun addPeople(ids: List<String>) = act { orgs.addMembers(route.id, ids) }

    fun save(member: OrgMember) = act { orgs.save(member) }

    fun remove(person: String) = act { orgs.removeMember(route.id, person) }

    fun setRoles(org: String, roles: List<OrgRole>) = act { orgs.setRoles(org, roles) }
}
