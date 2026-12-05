package io.github.advaithsrinivas05.banyan.data

import androidx.room3.withWriteTransaction
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.RelationType.COLLEAGUE
import io.github.advaithsrinivas05.banyan.domain.RelationType.FRIEND
import io.github.advaithsrinivas05.banyan.domain.RelationType.INTRODUCER
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import javax.inject.Inject

/** Debug builds only: replaces all data with a small made-up family for trying the app. */
class SampleFamily
@Inject
constructor(private val db: BanyanDatabase, private val photos: PhotoStore) {
    suspend fun load() {
        val people = PersonRepository(db.personDao())
        val links = RelationshipRepository(db)
        val tags = db.tagDao()
        // One transaction so the app never sees an empty database and drops into onboarding.
        db.withWriteTransaction {
            db.personDao().deleteAll()
            tags.deleteCustom()
            val friends = Tag(name = "Friends", color = 0xFF5C8D89.toInt())
            val college = Tag(name = "College", color = 0xFF7E57C2.toInt(), parentTagId = friends.id)
            val work = Tag(name = "Work", color = 0xFF4E7AC7.toInt())
            val inLaws = Tag(name = "In-laws", color = 0xFFC48A3A.toInt(), parentTagId = FAMILY_TAG_ID)
            listOf(friends, college, work, inLaws).forEach { tags.upsert(it) }

            suspend fun add(
                first: String,
                last: String,
                tagIds: List<String>,
                birthday: Triple<Int, Int, Int?>? = null,
                phone: String? = null,
                isMe: Boolean = false,
                isDeceased: Boolean = false
            ): String {
                val p = Person(firstName = first, lastName = last, isMe = isMe, isDeceased = isDeceased)
                people.save(
                    PersonDetails(
                        person = p,
                        phones = listOfNotNull(phone?.let { Phone(personId = p.id, number = it, label = "Mobile") }),
                        dates =
                        listOfNotNull(
                            birthday?.let { (d, m, y) ->
                                ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = d, month = m, year = y)
                            }
                        ),
                        tags = tagIds.map { PersonTag(p.id, it) }
                    )
                )
                return p.id
            }

            val family = listOf(FAMILY_TAG_ID)
            val me = add("Arjun", "Rao", family, Triple(14, 3, 1994), "+91 98450 11111", isMe = true)
            val dad = add("Ravi", "Rao", family, Triple(2, 7, 1962), "+91 98450 22222")
            val mum = add("Lakshmi", "Rao", family, Triple(19, 11, 1966), "+91 98450 33333")
            val grandma = add("Kamala", "Rao", family, Triple(5, 1, 1938), isDeceased = true)
            val sister = add("Meera", "Rao", family, Triple(23, 8, 1998), "+91 98450 44444")
            val wife = add("Priya", "Rao", family, Triple(9, 12, 1995), "+91 98450 55555")
            val daughter = add("Anika", "Rao", family, Triple(30, 4, 2023))
            val fatherInLaw = add("Suresh", "Iyer", family + inLaws.id, Triple(17, 6, 1960), "+91 98450 66666")
            val kabir = add("Kabir", "Shah", listOf(friends.id, college.id), Triple(1, 10, 1994), "+91 98450 77777")
            val sam = add("Sam", "Thomas", listOf(friends.id), phone = "+91 98450 88888")
            val neha = add("Neha", "Gupta", listOf(work.id), Triple(11, 2, null), "+91 98450 99999")

            listOf(
                Triple(dad, mum, SPOUSE),
                Triple(dad, me, PARENT),
                Triple(mum, me, PARENT),
                Triple(dad, sister, PARENT),
                Triple(mum, sister, PARENT),
                Triple(me, sister, SIBLING),
                Triple(grandma, dad, PARENT),
                Triple(me, wife, SPOUSE),
                Triple(me, daughter, PARENT),
                Triple(wife, daughter, PARENT),
                Triple(fatherInLaw, wife, PARENT),
                Triple(me, kabir, FRIEND),
                Triple(kabir, sam, INTRODUCER),
                Triple(me, sam, FRIEND),
                Triple(me, neha, COLLEAGUE)
            ).forEach { (a, b, type: RelationType) ->
                check(links.save(Relationship(personA = a, personB = b, type = type)) == null) { "Bad sample link $a $type $b" }
            }
        }
        photos.deleteAll()
    }
}
