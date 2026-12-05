package io.github.advaithsrinivas05.banyan.data

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SampleFamilyTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java)
            .addCallback(SeedFamilyTag)
            .build()

    @After fun close() = db.close()

    @Test
    fun replacesEverythingWithTheSampleAndKeepsFamily() = runBlocking {
        val people = PersonRepository(db.personDao())
        people.save(PersonDetails(Person(firstName = "Old", isMe = true)))
        db.tagDao().upsert(Tag(name = "Old tag", color = 0))

        val sample = SampleFamily(db, PhotoStore(ApplicationProvider.getApplicationContext()))
        sample.load()
        sample.load()

        assertEquals(11, people.people().first().size)
        assertEquals("Arjun", people.me().first()?.firstName)
        assertEquals(15, db.relationshipDao().observeAll().first().size)
        val tags = db.tagDao().observeAll().first()
        assertEquals(listOf("College", "Family", "Friends", "In-laws", "Work"), tags.map { it.name })
        assertEquals(FAMILY_TAG_ID, tags.single { it.name == "In-laws" }.parentTagId)
    }
}
