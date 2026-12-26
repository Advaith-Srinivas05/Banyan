package io.github.advaithsrinivas05.banyan.data.repo

import androidx.room3.withWriteTransaction
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgRole
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.domain.OrgChart
import io.github.advaithsrinivas05.banyan.domain.Seat
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The roles a new organisation starts with, most senior first. They can all be changed. */
val STARTING_ROLES = listOf("Chief executive", "Director", "Head", "Manager", "Line manager", "Team lead", "Member")

/** Every organisation: its units, its roles in order, and who is where. */
class Orgs(val units: List<OrgUnit> = emptyList(), roles: List<OrgRole> = emptyList(), val members: List<OrgMember> = emptyList()) {
    val byId = units.associateBy { it.id }
    val roles = roles.associateBy { it.id }
    private val parentOf = units.associate { it.id to it.parentId }
    private val rank = roles.groupBy {
        it.orgId
    }.values.flatMap { r -> r.sortedBy { it.position }.mapIndexed { i, x -> x.id to i } }.toMap()
    private val everywhere = OrgChart(parentOf, members.map(::seat))

    fun seat(m: OrgMember) = Seat(m.unitId, m.personId, m.roleId?.let(rank::get), m.reportsTo)

    /** What [unit] is inside, from the organisation down to [unit] itself. */
    fun path(unit: String) = everywhere.path(unit).reversed().mapNotNull(byId::get)

    /** The chart of the whole organisation [unit] is in, which leaves other organisations out. */
    fun chart(unit: String): OrgChart {
        val all = everywhere.under(path(unit).firstOrNull()?.id ?: unit)
        return OrgChart(parentOf.filterKeys { it in all }, members.filter { it.unitId in all }.map(::seat))
    }

    /** [org]'s roles, most senior first. */
    fun rolesOf(org: String) = roles.values.filter { it.orgId == org }.sortedBy { it.position }
}

/** Companies and other organisations, made of units inside units. */
class OrgRepository
@Inject
constructor(private val db: BanyanDatabase) {
    private val dao = db.orgDao()

    fun all(): Flow<Orgs> = combine(dao.observeUnits(), dao.observeRoles(), dao.observeMembers(), ::Orgs)

    /** Saves a new unit; one inside nothing is an organisation, and gets the [STARTING_ROLES]. */
    suspend fun create(unit: OrgUnit) = db.withWriteTransaction {
        dao.upsertUnit(unit)
        if (unit.parentId ==
            null
        ) {
            dao.upsertRoles(STARTING_ROLES.mapIndexed { i, name -> OrgRole(orgId = unit.id, name = name, position = i) })
        }
    }

    suspend fun rename(id: String, name: String, kind: String, color: Int) = dao.editUnit(id, name, kind, color)

    /** Puts [id] inside [parent], another unit of the same organisation. Does nothing if that would put it inside itself. */
    suspend fun move(id: String, parent: String) = db.withWriteTransaction {
        val parentOf = dao.units().associate { it.id to it.parentId }
        val above = OrgChart(parentOf, emptyList()).path(parent)
        if (id !in above &&
            parentOf[id] != null &&
            above.last() == OrgChart(parentOf, emptyList()).path(id).last()
        ) {
            dao.moveUnit(id, parent)
        }
    }

    /** Deletes a unit with everything inside it. The people stay in Banyan. */
    suspend fun delete(id: String) = dao.deleteUnit(id)

    /** Adds [people] to [unit]; anyone already in it stays as they are. */
    suspend fun addMembers(unit: String, people: Collection<String>) = dao.addMembers(people.map { OrgMember(unit, it) })

    suspend fun save(member: OrgMember) = dao.upsertMember(member)

    suspend fun removeMember(unit: String, person: String) = dao.removeMember(unit, person)

    /** Makes [org]'s roles these, in this order. Whoever had one that's gone is left without a role. */
    suspend fun setRoles(org: String, roles: List<OrgRole>) = db.withWriteTransaction {
        dao.deleteRolesExcept(org, roles.map { it.id })
        dao.upsertRoles(roles.mapIndexed { i, r -> r.copy(orgId = org, position = i) })
    }
}
