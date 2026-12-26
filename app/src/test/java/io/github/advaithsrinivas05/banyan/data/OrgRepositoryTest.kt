package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.OrgMember
import io.github.advaithsrinivas05.banyan.data.db.OrgUnit
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.repo.OrgRepository
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.STARTING_ROLES
import io.github.advaithsrinivas05.banyan.testDb
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OrgRepositoryTest {
    private val db = testDb()
    private val orgs = OrgRepository(db)
    private val people = PersonRepository(db.personDao())

    @After fun close() = db.close()

    private suspend fun now() = orgs.all().first()

    private suspend fun unit(id: String, parent: String? = null) = orgs.create(OrgUnit(id, id, "Team", 1, parent))

    private suspend fun acme() {
        unit("acme")
        unit("eng", "acme")
        unit("platform", "eng")
        listOf("ravi", "mia").forEach { people.save(PersonDetails(Person(it, it))) }
        orgs.addMembers("platform", listOf("ravi", "mia"))
    }

    @Test
    fun anOrganisationStartsWithRolesAndAUnitInOneDoesNot() = runBlocking {
        acme()
        assertEquals(STARTING_ROLES, now().rolesOf("acme").map { it.name })
        assertTrue(now().rolesOf("eng").isEmpty())
        assertEquals(listOf("acme", "eng", "platform"), now().path("platform").map { it.id })
    }

    @Test
    fun deletingARoleKeepsItsPeopleAndReorderingChangesWhoIsAbove() = runBlocking {
        acme()
        val roles = now().rolesOf("acme")
        orgs.save(OrgMember("platform", "ravi", roles[2].id, "Boss", null))
        orgs.save(OrgMember("platform", "mia", roles[3].id, reportsTo = null))
        suspend fun miasBosses() = now().run { chart("platform").bosses(seat(members.first { it.personId == "mia" })) }
        assertEquals(listOf("ravi"), miasBosses())
        orgs.setRoles("acme", roles.reversed())
        assertTrue(miasBosses().isEmpty())
        orgs.setRoles("acme", roles - roles[2])
        val ravi = now().members.first { it.personId == "ravi" }
        assertNull(ravi.roleId)
        assertEquals("Boss", ravi.title)
        // Added again, he stays as he is.
        orgs.addMembers("platform", listOf("ravi"))
        assertEquals("Boss", now().members.first { it.personId == "ravi" }.title)
    }

    @Test
    fun aUnitMovesButNeverIntoItselfOrAnotherOrganisation() = runBlocking {
        acme()
        unit("other")
        orgs.move("eng", "platform")
        orgs.move("eng", "other")
        orgs.move("acme", "other")
        assertEquals(listOf("acme", "eng", "platform"), now().path("platform").map { it.id })
        orgs.move("platform", "acme")
        assertEquals(listOf("acme", "platform"), now().path("platform").map { it.id })
    }

    @Test
    fun deletingAUnitTakesWhatIsInsideButNoPeople() = runBlocking {
        acme()
        orgs.save(OrgMember("platform", "mia", reportsTo = "ravi"))
        people.delete("ravi")
        assertEquals(listOf(OrgMember("platform", "mia")), now().members)
        orgs.delete("eng")
        assertEquals(listOf("acme"), now().units.map { it.id })
        assertTrue(now().members.isEmpty())
        assertEquals(1, people.people().first().size)
    }

    @Test
    fun aDatabaseFromBeforeOrganisationsOpensWithEveryoneInIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath("old.db").apply { parentFile!!.mkdirs() }
        val schema = File("schemas/io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase/13.json").readText()
        val old = Json.parseToJsonElement(schema).jsonObject.getValue("database").jsonObject
        SQLiteDatabase.openOrCreateDatabase(file, null).use { d ->
            old.getValue("entities").jsonArray.map { it.jsonObject }.forEach { e ->
                val table = e.getValue("tableName").jsonPrimitive.content
                val sql = listOf(e) + e["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                sql.forEach { d.execSQL(it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
            }
            old.getValue("setupQueries").jsonArray.forEach { d.execSQL(it.jsonPrimitive.content) }
            d.execSQL("INSERT INTO person (id, firstName, isMe, isDeceased, createdAt, updatedAt) VALUES ('me', 'Asha', 1, 0, 1, 1)")
            d.version = 13
        }
        val opened = Room.databaseBuilder(context, BanyanDatabase::class.java, "old.db").build()
        try {
            assertEquals("Asha", PersonRepository(opened.personDao()).me().first()!!.firstName)
            OrgRepository(opened).run {
                create(OrgUnit("acme", "Acme", "Company", 1))
                addMembers("acme", listOf("me"))
                assertEquals(1, all().first().members.size)
            }
        } finally {
            opened.close()
        }
    }
}
