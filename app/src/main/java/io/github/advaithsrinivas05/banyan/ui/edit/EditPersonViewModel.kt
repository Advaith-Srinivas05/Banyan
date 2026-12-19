package io.github.advaithsrinivas05.banyan.ui.edit

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.db.newId
import io.github.advaithsrinivas05.banyan.data.repo.CONTACT_PREFIX
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.data.repo.toSend
import io.github.advaithsrinivas05.banyan.data.system.ContactAccount
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.isValidDate
import io.github.advaithsrinivas05.banyan.ui.nav.EditPersonRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel(assistedFactory = EditPersonViewModel.Factory::class)
class EditPersonViewModel
@AssistedInject
constructor(
    @Assisted private val route: EditPersonRoute,
    private val people: PersonRepository,
    private val relationships: RelationshipRepository,
    private val tagDao: TagDao,
    private val photos: PhotoStore,
    private val sync: PhoneSync,
    private val settings: AppSettings,
    private val sender: CalendarSender
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: EditPersonRoute): EditPersonViewModel
    }

    val isNew = route.id == null

    // A phone contact not yet in Banyan: the form starts from its details and saving adds them, linked to it.
    private val contactKey = route.id?.takeIf { it.startsWith(CONTACT_PREFIX) }?.removePrefix(CONTACT_PREFIX)

    /** Whether edits go back to the phone contact, so rows copied from it can be changed here too. */
    var writes by mutableStateOf(route.id == null && sync.canChangeContacts())
        private set

    /** The new-person card: whether to also make a phone contact, and in which account. */
    var saveToPhone by mutableStateOf(settings.saveNewToContacts)
    var account by mutableStateOf(settings.contactsAccount.value)
    var accounts by mutableStateOf(emptyList<ContactAccount>())
        private set

    /** The phone's calendars while dates are added to them, else null. */
    var calendars by mutableStateOf<List<PhoneCalendar>?>(null)
        private set
    private var inContacts = emptySet<String>()
    private var fromCalendar = emptySet<String>()

    /** Null until an existing person has loaded. */
    var form by mutableStateOf<PersonDetails?>(null)
        private set
    private var original: PersonDetails? = null

    /** Whether anything differs from what was loaded, or from the blank form for a new person. */
    val changed get() = form != original || newPhoto != null || photoRemoved

    var nameError by mutableStateOf(false)
        private set
    var dateError by mutableStateOf(false)
        private set

    /** A cropped photo not yet written to disk; it is saved with the person so cancelling leaves no files behind. */
    var newPhoto by mutableStateOf<Bitmap?>(null)
        private set
    var photoRemoved by mutableStateOf(false)
        private set

    val cameraFile get() = photos.cameraFile

    /** Decodes a picked or captured image, or null if it can't be read. */
    suspend fun loadPhoto(uri: Uri): Bitmap? = withContext(Dispatchers.IO) { runCatching { photos.load(uri) }.getOrNull() }

    fun setPhoto(square: Bitmap?) {
        newPhoto = square
        photoRemoved = square == null
    }

    val tags = tagDao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        if (sender.isOn()) {
            viewModelScope.launch {
                inContacts = sender.inContacts()
                fromCalendar = sender.fromCalendar()
                calendars = sender.calendars()
            }
        }
        if (route.id == null) {
            val p = Person(isMe = route.asMe, sex = route.link?.sex)
            form =
                PersonDetails(
                    p,
                    tags = listOfNotNull(route.tagId?.let { PersonTag(p.id, it) }),
                    dates = if (route.asMe) {
                        listOf(
                            ImportantDate(personId = p.id, type = DateType.BIRTHDAY, day = 0, month = 0)
                        )
                    } else {
                        emptyList()
                    }
                )
            original = form
            if (writes && !route.asMe) viewModelScope.launch { accounts = sync.contactAccounts() }
        } else if (contactKey != null) {
            viewModelScope.launch {
                writes = sync.canChangeContacts() && sync.canWrite(contactKey)
                form = sync.draft(contactKey)?.asNew().also { original = it }
            }
        } else {
            viewModelScope.launch {
                writes = sync.writesFor(route.id)
                val d = people.details(route.id).first()
                // With contacts off nothing keeps a copied row up to date, so an edit makes it Banyan's own.
                form = (if (sync.contactsOn()) d else d?.unmarked()).also { original = it }
            }
        }
    }

    fun update(change: (PersonDetails) -> PersonDetails) {
        form = form?.let(change)
        nameError = false
        dateError = false
    }

    // A new person saved to the phone's contacts too will have their birthday there.
    private fun ImportantDate.toSend(f: PersonDetails) =
        toSend(f.person, f.person.id in inContacts || (isNew && writes && saveToPhone && !route.asMe), id in fromCalendar)

    /** The key of the calendar [d] is added to, or null. */
    fun calendarOf(d: ImportantDate): String? = form?.let { sender.rules().calendarOf(d.toSend(it)) }

    val usualCalendar get() = sender.rules().usual

    fun setCalendar(d: ImportantDate, key: String?) = update { f ->
        f.copy(dates = f.dates.map { if (it.id == d.id) it.copy(calendar = sender.rules().pin(it.toSend(f), key)) else it })
    }

    fun updatePerson(change: (Person) -> Person) = update { it.copy(person = change(it.person)) }

    fun toggleTag(tagId: String) = update { f ->
        val has = f.tags.any { it.tagId == tagId }
        f.copy(tags = if (has) f.tags.filterNot { it.tagId == tagId } else f.tags + PersonTag(f.person.id, tagId))
    }

    fun createTag(name: String, color: Int, parentId: String?) {
        val tag = Tag(name = name.trim(), color = color, parentTagId = parentId)
        viewModelScope.launch {
            tagDao.upsert(tag)
            toggleTag(tag.id)
        }
    }

    /** Saves and returns the person's id, or null when the form needs fixing first. */
    suspend fun save(): String? {
        val f = form ?: return null
        val p = f.person
        val cleaned =
            f.copy(
                person = p.copy(
                    firstName = p.firstName.clean(),
                    lastName = p.lastName.clean(),
                    nicknames = p.nicknames.clean(),
                    notes = p.notes.clean()
                ),
                phones = f.phones.filter {
                    it.number.isNotBlank()
                }.map { it.copy(number = it.number.trim(), label = it.label.clean()) },
                emails = f.emails.filter {
                    it.address.isNotBlank()
                }.map { it.copy(address = it.address.trim(), label = it.label.clean()) },
                addresses = f.addresses.filter {
                    it.value.isNotBlank()
                }.map { it.copy(value = it.value.trim(), label = it.label.clean()) },
                handles = f.handles.filter { it.handle.isNotBlank() }.map { it.copy(handle = it.handle.trim(), url = it.url.clean()) },
                customFields = f.customFields.filter { it.label.isNotBlank() || it.value.isNotBlank() },
                dates = f.dates.filterNot { it.day == 0 && it.month == 0 && it.year == null }
            )
        nameError = listOf(cleaned.person.firstName, cleaned.person.lastName, cleaned.person.nicknames).all { it == null }
        dateError = cleaned.dates.any { !isValidDate(it.day, it.month, it.year) }
        if (nameError || dateError) return null
        // The phone's photo shown on a contact's form isn't a Banyan file; linking copies it in.
        val oldPhoto = p.photoPath?.takeUnless { contactKey != null }
        val photoPath = newPhoto?.let { withContext(Dispatchers.IO) { photos.save(it) } } ?: oldPhoto.takeUnless { photoRemoved }
        // A photo changed in Banyan is no longer the linked contact's, so syncing leaves it alone. One removed keeps
        // its mark, so the removal reaches the contact.
        val contactPhoto = cleaned.person.contactPhoto.takeIf { photoPath == oldPhoto || photoPath == null }
        people.save(cleaned.copy(person = cleaned.person.copy(photoPath = photoPath, contactPhoto = contactPhoto)))
        // A brand-new person has no other links, so this can't clash.
        route.link?.let { link ->
            relationships.save(Relationship(personA = p.id, personB = link.to, type = link.type, status = link.status))
            // Follow-on links were checked against existing ones when offered; a clash now just skips that link.
            link.also.forEach { l ->
                relationships.save(Relationship(personA = l.from.orNew(p.id), personB = l.to.orNew(p.id), type = l.type))
            }
        }
        if (photoPath != oldPhoto) photos.delete(oldPhoto)
        if (isNew && writes && !route.asMe) {
            settings.setSaveNewToContacts(saveToPhone)
            if (saveToPhone) sync.createContact(p.id, account)
        } else if (contactKey != null) {
            sync.link(p.id, contactKey)
        } else if (!isNew) {
            sync.saved(p.id)
        }
        return p.id
    }

    private fun String.orNew(id: String) = if (this == NEW_PERSON) id else this

    private fun PersonDetails.asNew(): PersonDetails {
        val id = newId()
        return copy(
            person = person.copy(id = id),
            phones = phones.map { it.copy(personId = id) },
            emails = emails.map { it.copy(personId = id) },
            addresses = addresses.map { it.copy(personId = id) },
            dates = dates.map { it.copy(personId = id) }
        )
    }

    private fun PersonDetails.unmarked() = copy(
        person = person.copy(contactPhoto = null),
        phones = phones.map { it.copy(contactKey = null) },
        emails = emails.map { it.copy(contactKey = null) },
        addresses = addresses.map { it.copy(contactKey = null) },
        dates = dates.map { it.copy(contactKey = null) }
    )

    private fun String?.clean() = this?.trim()?.ifBlank { null }
}
