package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.accounts.AccountManager
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.ContactKind
import io.github.advaithsrinivas05.banyan.domain.ExistingRow
import io.github.advaithsrinivas05.banyan.domain.Wanted
import io.github.advaithsrinivas05.banyan.domain.planWrite
import javax.inject.Inject
import javax.inject.Singleton

/** An account phone contacts can live in. [type] and [name] are both null for this phone's own storage on stock Android. */
data class ContactAccount(val type: String?, val name: String?, val label: String, val detail: String? = null) {
    val id get() = "${type.orEmpty()}/${name.orEmpty()}"

    fun matches(id: String?) = id == this.id
}

/** An event's label as Banyan compares it: fixed words, not the phone's language, for the built-in types. */
fun eventLabel(type: Int?, label: String?) = when (type) {
    Event.TYPE_ANNIVERSARY -> "Anniversary"
    Event.TYPE_CUSTOM -> label?.takeIf { it.isNotBlank() } ?: "Other"
    else -> "Other"
}

// Phone-only storage on phones whose makers give it an account type of its own.
private val LOCAL_TYPES = setOf("vnd.sec.contact.phone", "com.android.localphone", "com.android.huawei.phone", "com.oppo.contacts.device")

/**
 * Writes linked people back to their phone contacts, only to raw contacts whose account can take changes (never
 * WhatsApp, Signal or SIM copies). Every call needs the write permission; callers check [allowed] first.
 */
@Singleton
class ContactsWriter
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val resolver get() = context.contentResolver

    fun allowed() = context.checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    private val uploading by lazy {
        ContentResolver.getSyncAdapterTypes()
            .filter { it.authority == ContactsContract.AUTHORITY && it.supportsUploading() }
            .map { it.accountType }
            .toSet()
    }

    private fun writable(type: String?) = type == null || type in uploading || type in LOCAL_TYPES

    private fun local(type: String?) = type == null || type in LOCAL_TYPES

    private fun found(): Set<Pair<String?, String?>> {
        val found = LinkedHashSet<Pair<String?, String?>>()
        val columns = arrayOf(RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME)
        resolver.query(RawContacts.CONTENT_URI, columns, "${RawContacts.DELETED} = 0", null, null)
            ?.use { c -> while (c.moveToNext()) found += c.getString(0) to c.getString(1) }
        return found
    }

    private fun label(type: String?): String = when {
        local(type) -> "This phone only"
        type == "com.google" -> "Google account"
        else -> AccountManager.get(context).authenticatorTypes.firstOrNull { it.type == type }?.let {
            runCatching { context.packageManager.getResourcesForApplication(it.packageName).getString(it.labelId) }.getOrNull()
        } ?: "Other account"
    }

    /** Writable accounts that already hold contacts, plus this phone's own storage, labelled for people. */
    fun accounts(): List<ContactAccount> {
        val kept = found().filter { writable(it.first) }.toMutableList()
        if (kept.none { local(it.first) }) kept += null to null
        return kept.map { (t, n) -> ContactAccount(t, n, label(t), n.takeUnless { local(t) }) }
            .sortedBy {
                when {
                    it.type == "com.google" -> 0
                    local(it.type) -> 2
                    else -> 1
                }
            }
    }

    /** Labels of accounts holding contacts that Banyan can only read, such as WhatsApp's. */
    fun readOnly(): List<String> = found().map { it.first }.filterNot(::writable).distinct().map(::label).distinct()

    /** Creates a contact in [account] holding [wanted] and [photo]; returns its lookup key, or null if it couldn't. */
    fun create(wanted: List<Wanted>, photo: ByteArray?, account: ContactAccount?): String? {
        val ops = arrayListOf(
            ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                .withValue(RawContacts.ACCOUNT_TYPE, account?.type)
                .withValue(RawContacts.ACCOUNT_NAME, account?.name)
                .build()
        )
        planWrite(wanted, emptyList()).insert.forEach { w ->
            ops += ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                .withValues(values(w))
                .build()
        }
        photo?.let {
            ops += ContentProviderOperation.newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, 0)
                .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, it).build()
        }
        val raw = resolver.applyBatch(ContactsContract.AUTHORITY, ops).first().uri ?: return null
        return RawContacts.getContactLookupUri(resolver, raw)?.pathSegments?.let { it.getOrNull(it.size - 2) }
    }

    private fun contactId(key: String) = resolver.query(
        Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(key).build(),
        arrayOf(Contacts._ID),
        null,
        null,
        null
    )?.use { if (it.moveToFirst()) it.getLong(0) else null }

    private class Raw(val id: Long, val type: String?, val name: String?)

    private fun raws(contact: Long) = resolver.query(
        RawContacts.CONTENT_URI,
        arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME),
        "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0",
        arrayOf(contact.toString()),
        null
    )?.use { c -> buildList { while (c.moveToNext()) add(Raw(c.getLong(0), c.getString(1), c.getString(2))) } }.orEmpty()

    /**
     * Makes contact [key] hold [wanted], and [photo] when given, writing new rows to its raw contact in [account] or
     * else the first writable one. [removePhoto] deletes the photo from every writable copy. One batch, so a failure
     * changes nothing. Returns whether anything was written.
     */
    fun update(key: String, wanted: List<Wanted>, photo: ByteArray?, account: String?, removePhoto: Boolean = false): Boolean {
        val contact = contactId(key) ?: return false
        val raws = raws(contact)
        val writableIds = raws.filter { writable(it.type) }.map { it.id }.toSet()
        val target = raws.firstOrNull { it.id in writableIds && "${it.type.orEmpty()}/${it.name.orEmpty()}" == account }?.id
            ?: writableIds.firstOrNull()
            ?: return false
        val kinds = mapOf(
            StructuredName.CONTENT_ITEM_TYPE to ContactKind.NAME,
            Phone.CONTENT_ITEM_TYPE to ContactKind.PHONE,
            Email.CONTENT_ITEM_TYPE to ContactKind.EMAIL,
            Event.CONTENT_ITEM_TYPE to ContactKind.BIRTHDAY,
            StructuredPostal.CONTENT_ITEM_TYPE to ContactKind.ADDRESS,
            Nickname.CONTENT_ITEM_TYPE to ContactKind.NICKNAME,
            Note.CONTENT_ITEM_TYPE to ContactKind.NOTE
        )
        val rows = mutableListOf<ExistingRow>()
        var photoRow: Long? = null
        val photoRows = mutableListOf<Long>()
        resolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID, Data.RAW_CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3),
            "${Data.CONTACT_ID} = ?",
            arrayOf(contact.toString()),
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val mime = c.getString(2)
                val raw = c.getLong(1)
                if (mime == Photo.CONTENT_ITEM_TYPE && raw == target) photoRow = c.getLong(0)
                if (mime == Photo.CONTENT_ITEM_TYPE && raw in writableIds) photoRows += c.getLong(0)
                var kind = kinds[mime] ?: continue
                val type = c.getString(4)?.toIntOrNull()
                if (kind == ContactKind.BIRTHDAY && type != Event.TYPE_BIRTHDAY) kind = ContactKind.EVENT
                val value = when (kind) {
                    ContactKind.NAME -> "${c.getString(4).orEmpty()}\n${c.getString(5).orEmpty()}"
                    ContactKind.EVENT -> "${eventLabel(type, c.getString(5))}\n${c.getString(3) ?: continue}"
                    else -> c.getString(3) ?: continue
                }
                rows += ExistingRow(c.getLong(0), kind, value, raw in writableIds)
            }
        }
        val plan = planWrite(wanted, rows)
        val ops = arrayListOf<ContentProviderOperation>()
        plan.delete.forEach { ops += ContentProviderOperation.newDelete(ContentUris.withAppendedId(Data.CONTENT_URI, it)).build() }
        plan.update.forEach { (id, w) ->
            ops += ContentProviderOperation.newUpdate(ContentUris.withAppendedId(Data.CONTENT_URI, id)).withValues(values(w)).build()
        }
        plan.insert.forEach { w ->
            ops += ContentProviderOperation.newInsert(Data.CONTENT_URI).withValue(Data.RAW_CONTACT_ID, target).withValues(values(w)).build()
        }
        if (removePhoto) {
            photoRows.forEach { ops += ContentProviderOperation.newDelete(ContentUris.withAppendedId(Data.CONTENT_URI, it)).build() }
        }
        photo?.let { bytes ->
            ops += photoRow?.let { ContentProviderOperation.newUpdate(ContentUris.withAppendedId(Data.CONTENT_URI, it)) }
                ?.withValue(Photo.PHOTO, bytes)?.build()
                ?: ContentProviderOperation.newInsert(Data.CONTENT_URI).withValue(Data.RAW_CONTACT_ID, target)
                    .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, bytes).build()
        }
        if (ops.isEmpty()) return false
        resolver.applyBatch(ContactsContract.AUTHORITY, ops)
        return true
    }

    /** Whether contact [key] has a copy Banyan can change, rather than only read-only ones such as WhatsApp's. */
    fun canWrite(key: String): Boolean = contactId(key)?.let { id -> raws(id).any { writable(it.type) } } == true

    /** Deletes contact [key]'s writable raw contacts; copies in read-only accounts stay. */
    fun delete(key: String) {
        val contact = contactId(key) ?: return
        val ops = raws(contact).filter { writable(it.type) }
            .map { ContentProviderOperation.newDelete(ContentUris.withAppendedId(RawContacts.CONTENT_URI, it.id)).build() }
        if (ops.isNotEmpty()) resolver.applyBatch(ContactsContract.AUTHORITY, ArrayList(ops))
    }

    fun star(key: String, on: Boolean) {
        val values = ContentValues().apply { put(Contacts.STARRED, if (on) 1 else 0) }
        resolver.update(Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(key).build(), values, null, null)
    }

    private fun values(w: Wanted) = ContentValues().apply {
        when (w.kind) {
            ContactKind.NAME -> {
                val (given, family) = w.value.split('\n', limit = 2).map { it.ifBlank { null } } + listOf(null)
                put(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                put(StructuredName.GIVEN_NAME, given)
                put(StructuredName.FAMILY_NAME, family)
                put(StructuredName.DISPLAY_NAME, listOfNotNull(given, family).joinToString(" "))
            }
            ContactKind.PHONE -> {
                put(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                put(Phone.NUMBER, w.value)
                val known = mapOf("mobile" to Phone.TYPE_MOBILE, "home" to Phone.TYPE_HOME, "work" to Phone.TYPE_WORK)
                typed(w.label, Phone.TYPE, Phone.LABEL, Phone.TYPE_OTHER, known)
            }
            ContactKind.EMAIL -> {
                put(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                put(Email.ADDRESS, w.value)
                val known = mapOf("personal" to Email.TYPE_HOME, "home" to Email.TYPE_HOME, "work" to Email.TYPE_WORK)
                typed(w.label, Email.TYPE, Email.LABEL, Email.TYPE_OTHER, known)
            }
            ContactKind.BIRTHDAY -> {
                put(Data.MIMETYPE, Event.CONTENT_ITEM_TYPE)
                put(Event.START_DATE, w.value)
                put(Event.TYPE, Event.TYPE_BIRTHDAY)
            }
            ContactKind.NICKNAME -> {
                put(Data.MIMETYPE, Nickname.CONTENT_ITEM_TYPE)
                put(Nickname.NAME, w.value)
            }
            ContactKind.NOTE -> {
                put(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE)
                put(Note.NOTE, w.value)
            }
            ContactKind.EVENT -> {
                put(Data.MIMETYPE, Event.CONTENT_ITEM_TYPE)
                put(Event.START_DATE, w.value.substringAfter('\n'))
                val known = mapOf("anniversary" to Event.TYPE_ANNIVERSARY, "other" to Event.TYPE_OTHER)
                typed(w.label, Event.TYPE, Event.LABEL, Event.TYPE_OTHER, known)
            }
            ContactKind.ADDRESS -> {
                put(Data.MIMETYPE, StructuredPostal.CONTENT_ITEM_TYPE)
                put(StructuredPostal.FORMATTED_ADDRESS, w.value)
                typed(
                    w.label,
                    StructuredPostal.TYPE,
                    StructuredPostal.LABEL,
                    StructuredPostal.TYPE_OTHER,
                    mapOf("home" to StructuredPostal.TYPE_HOME, "work" to StructuredPostal.TYPE_WORK)
                )
            }
        }
    }

    // A known label becomes its type; any other is a custom label, and none is "other".
    private fun ContentValues.typed(label: String?, typeColumn: String, labelColumn: String, other: Int, known: Map<String, Int>) {
        val type = label?.lowercase()?.let(known::get)
        when {
            type != null -> put(typeColumn, type)
            label.isNullOrBlank() -> put(typeColumn, other)
            else -> {
                put(typeColumn, ContactsContract.CommonDataKinds.BaseTypes.TYPE_CUSTOM)
                put(labelColumn, label)
            }
        }
    }
}
