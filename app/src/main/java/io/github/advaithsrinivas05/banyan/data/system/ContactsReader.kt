package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.PhoneEvent
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import io.github.advaithsrinivas05.banyan.domain.parseContactDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** A phone contact as Banyan uses it. Numbers and emails come with their label ("Mobile", "Work"); [updated] is its last edit, in millis. */
data class PhoneContact(
    val key: String,
    val id: Long,
    val name: String,
    val given: String?,
    val family: String?,
    val phones: List<Pair<String, String?>>,
    val emails: List<Pair<String, String?>>,
    val birthday: YearlyDay?,
    val photoVersion: String?,
    val updated: Long = 0,
    val starred: Boolean = false,
    val photoUri: String? = null,
    val nickname: String? = null,
    val note: String? = null,
    val addresses: List<Pair<String, String?>> = emptyList(),
    val events: List<PhoneEvent> = emptyList()
)

/** One phonebook entry for lists: just enough to show and find it. [number] is its main or first number. */
data class ContactRow(val key: String, val name: String, val photo: String?, val starred: Boolean, val number: String?)

/** Reads the phonebook; [ContactsWriter] does the writing. Every call returns nothing without the permission. */
class ContactsReader
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val resolver get() = context.contentResolver

    fun allowed() = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** Every contact with a name, in the phonebook's order. */
    fun all(): List<PhoneContact> = if (allowed()) read(null, null) else emptyList()

    /** Every contact with a name, light enough to list a whole phonebook: two queries, no per-contact reads. */
    fun list(): List<ContactRow> {
        if (!allowed()) return emptyList()
        val numbers = HashMap<Long, String>()
        val phoneCols = arrayOf(Phone.CONTACT_ID, Phone.NUMBER)
        // Super-primary first, so it's the one kept for each contact.
        resolver.query(Phone.CONTENT_URI, phoneCols, null, null, "${Phone.IS_SUPER_PRIMARY} DESC")?.use { c ->
            while (c.moveToNext()) numbers.putIfAbsent(c.getLong(0), c.getString(1) ?: continue)
        }
        val cols = arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY, Contacts.PHOTO_THUMBNAIL_URI, Contacts.STARRED)
        val rows = mutableListOf<ContactRow>()
        resolver.query(Contacts.CONTENT_URI, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(2)?.takeIf { it.isNotBlank() } ?: continue
                rows += ContactRow(c.getString(1) ?: continue, name, c.getString(3), c.getInt(4) == 1, numbers[c.getLong(0)])
            }
        }
        return rows
    }

    /** [list] at once, then again whenever the phonebook changes. Only the changes wait out the debounce. */
    @OptIn(FlowPreview::class)
    fun observe(): Flow<List<ContactRow>> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(Contacts.CONTENT_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate().debounce(300).map { list() }.onStart { emit(list()) }.flowOn(Dispatchers.IO)

    /**
     * The contact [key] points to, or null if it's gone. Lookup keys survive the contact being edited or merged, but
     * the key can change; the result carries the current one.
     */
    fun byKey(key: String): PhoneContact? {
        if (!allowed()) return null
        val uri = Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(key).build()
        val cols = arrayOf(Contacts._ID, Contacts.CONTACT_LAST_UPDATED_TIMESTAMP, Contacts.STARRED, Contacts.PHOTO_URI, Contacts.LOOKUP_KEY)
        return resolver.query(uri, cols, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return null
            read("${Data.CONTACT_ID} = ?", arrayOf(c.getLong(0).toString())).firstOrNull()
                ?.copy(key = c.getString(4) ?: key, updated = c.getLong(1), starred = c.getInt(2) == 1, photoUri = c.getString(3))
        }
    }

    /** The lookup key of a contact the system picker returned. */
    fun lookupKey(uri: Uri): String? = if (!allowed()) {
        null
    } else {
        resolver.query(uri, arrayOf(Contacts.LOOKUP_KEY), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }

    /** The contact's largest photo, or null. */
    fun photo(id: Long): Bitmap? {
        if (!allowed()) return null
        val uri = ContentUris.withAppendedId(Contacts.CONTENT_URI, id)
        return Contacts.openContactPhotoInputStream(resolver, uri, true)?.use(BitmapFactory::decodeStream)
    }

    private fun event(type: Int?, label: String?, date: String): PhoneEvent? {
        val day = parseContactDate(date) ?: return null
        return when (type) {
            Event.TYPE_BIRTHDAY -> null
            Event.TYPE_ANNIVERSARY -> PhoneEvent(DateType.ANNIVERSARY, null, day)
            else -> PhoneEvent(DateType.CUSTOM, eventLabel(type, label), day)
        }
    }

    // One row of the Data table; data2 and data3 mean different things per kind (phone type and label, given and family name).
    private class Row(
        val key: String,
        val name: String?,
        val kind: String,
        val data1: String?,
        val data2: String?,
        val data3: String?,
        val photo: Long?
    )

    private fun read(selection: String?, args: Array<String>?): List<PhoneContact> {
        val kinds = listOf(
            Phone.CONTENT_ITEM_TYPE,
            Email.CONTENT_ITEM_TYPE,
            Event.CONTENT_ITEM_TYPE,
            StructuredName.CONTENT_ITEM_TYPE,
            Nickname.CONTENT_ITEM_TYPE,
            Note.CONTENT_ITEM_TYPE,
            StructuredPostal.CONTENT_ITEM_TYPE
        )
        val where = "${Data.MIMETYPE} IN (${kinds.joinToString { "?" }})" + (selection?.let { " AND $it" } ?: "")
        val columns = arrayOf(
            Data.CONTACT_ID, Data.LOOKUP_KEY, Data.DISPLAY_NAME_PRIMARY, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3,
            Data.PHOTO_FILE_ID, Data.PHOTO_ID
        )
        val rows = LinkedHashMap<Long, MutableList<Row>>()
        resolver.query(Data.CONTENT_URI, columns, where, (kinds + args.orEmpty()).toTypedArray(), Data.DISPLAY_NAME_PRIMARY)?.use { c ->
            fun long(i: Int) = if (c.isNull(i)) null else c.getLong(i)
            while (c.moveToNext()) {
                rows.getOrPut(c.getLong(0)) { mutableListOf() } +=
                    Row(c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), long(7) ?: long(8))
            }
        }
        val res = context.resources
        return rows.mapNotNull { (id, list) ->
            val name = list.firstNotNullOfOrNull { it.name } ?: return@mapNotNull null
            fun of(kind: String) = list.filter { it.kind == kind && !it.data1.isNullOrBlank() }
            val structured = list.firstOrNull { it.kind == StructuredName.CONTENT_ITEM_TYPE }
            PhoneContact(
                key = list.first().key,
                id = id,
                name = name,
                given = structured?.data2,
                family = structured?.data3,
                phones = of(Phone.CONTENT_ITEM_TYPE).map { r ->
                    r.data1!! to Phone.getTypeLabel(res, r.data2?.toIntOrNull() ?: Phone.TYPE_OTHER, r.data3).toString()
                },
                emails = of(Email.CONTENT_ITEM_TYPE).map { r ->
                    r.data1!! to Email.getTypeLabel(res, r.data2?.toIntOrNull() ?: Email.TYPE_OTHER, r.data3).toString()
                },
                birthday = of(Event.CONTENT_ITEM_TYPE)
                    .firstOrNull { it.data2?.toIntOrNull() == Event.TYPE_BIRTHDAY }
                    ?.let { parseContactDate(it.data1!!) },
                photoVersion = list.firstNotNullOfOrNull { it.photo }?.toString(),
                nickname = of(Nickname.CONTENT_ITEM_TYPE).firstOrNull()?.data1,
                note = of(Note.CONTENT_ITEM_TYPE).firstOrNull()?.data1,
                addresses = of(StructuredPostal.CONTENT_ITEM_TYPE).map { r ->
                    val type = r.data2?.toIntOrNull() ?: StructuredPostal.TYPE_OTHER
                    r.data1!! to StructuredPostal.getTypeLabel(res, type, r.data3).toString()
                },
                events = of(Event.CONTENT_ITEM_TYPE).mapNotNull { r -> event(r.data2?.toIntOrNull(), r.data3, r.data1!!) }
            )
        }
    }
}
