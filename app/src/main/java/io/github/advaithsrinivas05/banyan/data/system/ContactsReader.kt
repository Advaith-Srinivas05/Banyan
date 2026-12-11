package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import io.github.advaithsrinivas05.banyan.domain.parseContactDate
import javax.inject.Inject

/** A phone contact as Banyan uses it. Numbers and emails come with their label ("Mobile", "Work"). */
data class PhoneContact(
    val key: String,
    val id: Long,
    val name: String,
    val given: String?,
    val family: String?,
    val phones: List<Pair<String, String?>>,
    val emails: List<Pair<String, String?>>,
    val birthday: YearlyDay?,
    val photoVersion: String?
)

/** Reads the phonebook. Read-only: Banyan never writes to contacts. Every call returns nothing without the permission. */
class ContactsReader
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val resolver get() = context.contentResolver

    fun allowed() = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** Every contact with a name, in the phonebook's order. */
    fun all(): List<PhoneContact> = if (allowed()) read(null, null) else emptyList()

    /** The contact [key] points to (lookup keys survive the contact being edited or merged), or null if it's gone. */
    fun byKey(key: String): PhoneContact? {
        if (!allowed()) return null
        val uri = Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(key).build()
        val id = resolver.query(uri, arrayOf(Contacts._ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null }
            ?: return null
        return read("${Data.CONTACT_ID} = ?", arrayOf(id.toString())).firstOrNull()?.copy(key = key)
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
        val kinds = listOf(Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE, Event.CONTENT_ITEM_TYPE, StructuredName.CONTENT_ITEM_TYPE)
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
                photoVersion = list.firstNotNullOfOrNull { it.photo }?.toString()
            )
        }
    }
}
