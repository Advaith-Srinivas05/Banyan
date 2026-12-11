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
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.KNOWS
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import io.github.advaithsrinivas05.banyan.domain.Sex
import javax.inject.Inject
import kotlinx.coroutines.flow.first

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
            val friends = Tag(name = "Friends", color = 0xFF2F7A78.toInt())
            val college = Tag(name = "College", color = 0xFF5E548E.toInt(), parentTagId = friends.id)
            val work = Tag(name = "Work", color = 0xFF3D6B8E.toInt())
            val climbing = Tag(name = "Climbing", color = 0xFF4F6B4A.toInt())
            val inLaws = Tag(name = "In-laws", color = 0xFF7A6A2F.toInt(), parentTagId = FAMILY_TAG_ID)
            listOf(friends, college, work, climbing, inLaws).forEach { tags.upsert(it) }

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
            val wife = add("Priya", "Rao", family + friends.id, Triple(9, 12, 1995), "+91 98450 55555")
            val daughter = add("Anika", "Rao", family, Triple(30, 4, 2023))
            val fatherInLaw = add("Suresh", "Iyer", family + inLaws.id, Triple(17, 6, 1960), "+91 98450 66666")
            val kabir = add("Kabir", "Shah", listOf(friends.id, college.id), Triple(1, 10, 1994), "+91 98450 77777")
            val sam = add("Sam", "Thomas", listOf(friends.id), phone = "+91 98450 88888")
            val neha = add("Neha", "Gupta", listOf(work.id), Triple(11, 2, null), "+91 98450 99999")
            // Friends who overlap across groups, so the groups map has something to show.
            add("Rohan", "Mehta", listOf(college.id, work.id))
            add("Isha", "Nair", listOf(work.id, climbing.id))
            add("Tara", "Sen", listOf(friends.id, climbing.id))
            add("Dev", "Kapoor", listOf(climbing.id))
            add("Zara", "Khan", listOf(college.id))
            add("Omar", "Ali", listOf(work.id))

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
                Triple(kabir, sam, KNOWS),
                Triple(sam, neha, KNOWS)
            ).forEach { (a, b, type: RelationType) ->
                check(links.save(Relationship(personA = a, personB = b, type = type)) == null) { "Bad sample link $a $type $b" }
            }
        }
        photos.deleteAll()
    }

    /**
     * Debug builds only: adds about 34 relatives around the family you already have (found through your links),
     * reaching two generations further up plus cousins, an ex-partner, a step-parent and an adopted child.
     * Adds only; running it twice adds a second copy.
     */
    suspend fun grow() {
        val people = PersonRepository(db.personDao())
        val links = RelationshipRepository(db)
        val all = db.personDao().observeAll().first()
        val existing = db.relationshipDao().observeAll().first()
        val me = all.firstOrNull { it.isMe } ?: return
        db.withWriteTransaction {
            val byId = all.associateBy { it.id }
            fun linked(type: RelationType, from: String? = null, to: String? = null) =
                existing.filter { it.type == type && (from == null || it.personA == from) && (to == null || it.personB == to) }
            fun partnerOf(id: String) = linked(SPOUSE).firstNotNullOfOrNull { r ->
                when (id) {
                    r.personA -> r.personB
                    r.personB -> r.personA
                    else -> null
                }?.takeIf { r.status == null }
            }

            suspend fun add(first: String, sex: Sex, year: Int, dead: Boolean = false, phone: String? = null): String {
                val p = Person(firstName = first, sex = sex, isDeceased = dead)
                people.save(
                    PersonDetails(
                        person = p,
                        phones = listOfNotNull(phone?.let { Phone(personId = p.id, number = it, label = "Mobile") }),
                        dates = listOf(
                            ImportantDate(
                                personId = p.id,
                                type = DateType.BIRTHDAY,
                                day = 1 + year % 28,
                                month = 1 + year % 12,
                                year = year
                            )
                        ),
                        tags = listOf(PersonTag(p.id, FAMILY_TAG_ID))
                    )
                )
                return p.id
            }
            suspend fun link(a: String, b: String, type: RelationType, status: RelationStatus? = null) {
                check(links.save(Relationship(personA = a, personB = b, type = type, status = status)) == null) {
                    "Bad test link $a $type $b"
                }
            }
            suspend fun couple(a: String, b: String, vararg kids: String) {
                link(a, b, SPOUSE)
                kids.forEach { k ->
                    link(a, k, PARENT)
                    link(b, k, PARENT)
                }
            }

            val parents = linked(PARENT, to = me.id).map { it.personA }
            val mum = parents.firstOrNull { byId[it]?.sex == Sex.FEMALE } ?: parents.getOrNull(0) ?: add("Lakshmi", Sex.FEMALE, 1966)
            val dad = (parents - mum).firstOrNull() ?: add("Ravi", Sex.MALE, 1962)
            if (mum !in parents) link(mum, me.id, PARENT)
            if (dad !in parents) link(dad, me.id, PARENT)
            if (partnerOf(mum) != dad) link(mum, dad, SPOUSE)
            val partner = partnerOf(me.id) ?: add("Priya", Sex.FEMALE, 1995).also { link(me.id, it, SPOUSE) }
            val sibling = linked(PARENT, from = mum).map { it.personB }.firstOrNull { it != me.id }
                ?: linked(SIBLING).firstNotNullOfOrNull {
                    if (it.personA ==
                        me.id
                    ) {
                        it.personB
                    } else if (it.personB == me.id) {
                        it.personA
                    } else {
                        null
                    }
                }

            // Dad's side, two generations up, with a great-uncle's line beside it.
            val krishna = add("Krishna", Sex.MALE, 1936, dead = true)
            val kamala = add("Kamala", Sex.FEMALE, 1939)
            val venkat = add("Venkat", Sex.MALE, 1912, dead = true)
            val saroja = add("Saroja", Sex.FEMALE, 1916, dead = true)
            couple(saroja, venkat, krishna)
            val sunil = add("Sunil", Sex.MALE, 1965, phone = "+91 98450 10001")
            val geeta = add("Geeta", Sex.FEMALE, 1970, phone = "+91 98450 10002")
            couple(kamala, krishna, dad, sunil, geeta)
            val shankar = add("Shankar", Sex.MALE, 1915, dead = true)
            link(shankar, venkat, SIBLING)
            val kausalya = add("Kausalya", Sex.FEMALE, 1919, dead = true)
            val prakash = add("Prakash", Sex.MALE, 1940)
            couple(kausalya, shankar, prakash)
            val sarala = add("Sarala", Sex.FEMALE, 1944)
            val latha = add("Latha", Sex.FEMALE, 1965)
            couple(sarala, prakash, latha)
            val ajay = add("Ajay", Sex.MALE, 1962)
            val varun = add("Varun", Sex.MALE, 1990)
            couple(latha, ajay, varun)
            val rekha = add("Rekha", Sex.FEMALE, 1967)
            val rohit = add("Rohit", Sex.MALE, 1990, phone = "+91 98450 10003")
            val diya = add("Diya", Sex.FEMALE, 1996)
            couple(rekha, sunil, rohit, diya)
            val sneha = add("Sneha", Sex.FEMALE, 1991)
            couple(sneha, rohit, add("Myra", Sex.FEMALE, 2018), add("Aarav", Sex.MALE, 2021))
            val harish = add("Harish", Sex.MALE, 1968)
            link(geeta, harish, SPOUSE)
            val dev = add("Dev", Sex.MALE, 2001)
            link(geeta, dev, ADOPTIVE_PARENT)
            link(harish, dev, ADOPTIVE_PARENT)

            // Mum's side: an uncle with an ex-partner, a half-sister and a step-mother.
            val gopal = add("Gopal", Sex.MALE, 1940)
            val janaki = add("Janaki", Sex.FEMALE, 1944, phone = "+91 98450 10004")
            val anand = add("Anand", Sex.MALE, 1970)
            couple(janaki, gopal, mum, anand)
            val leela = add("Leela", Sex.FEMALE, 1972)
            link(leela, anand, SPOUSE, RelationStatus.DIVORCED)
            val kiran = add("Kiran", Sex.MALE, 1997)
            link(leela, kiran, PARENT)
            link(anand, kiran, PARENT)
            val asha = add("Asha", Sex.FEMALE, 1975)
            couple(asha, anand, add("Tara", Sex.FEMALE, 2005))
            link(asha, kiran, STEP_PARENT)

            // Partner's family, a sibling's family and one more child.
            val suresh = add("Suresh", Sex.MALE, 1960, phone = "+91 98450 10005")
            val vani = add("Vani", Sex.FEMALE, 1963)
            couple(vani, suresh, partner, add("Karthik", Sex.MALE, 1991))
            if (sibling != null) {
                val inLaw = if (byId[sibling]?.sex == Sex.MALE) add("Nisha", Sex.FEMALE, 1997) else add("Nikhil", Sex.MALE, 1996)
                couple(sibling, inLaw, add("Ishaan", Sex.MALE, 2022))
            }
            val vihaan = add("Vihaan", Sex.MALE, 2025)
            link(me.id, vihaan, PARENT)
            link(partner, vihaan, PARENT)
        }
    }
}
