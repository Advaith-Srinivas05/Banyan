package io.github.advaithsrinivas05.banyan.data

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowContentResolver

/**
 * The phone's contacts store, so Banyan's own queries and writes run against it. Like the real one, a contact is made of
 * copies, one per account, and is gone once every copy is.
 */
class FakeContacts : ContentProvider() {
    private val db = SQLiteDatabase.create(null).apply {
        execSQL("CREATE TABLE person (_id INTEGER PRIMARY KEY, lookup, starred DEFAULT 0, updated INTEGER)")
        execSQL("CREATE TABLE raw_contacts (_id INTEGER PRIMARY KEY, contact_id INTEGER, account_type, account_name, deleted DEFAULT 0)")
        execSQL(
            "CREATE TABLE rows (_id INTEGER PRIMARY KEY, raw_contact_id INTEGER, mimetype, data1, data2, data3, data15, is_super_primary DEFAULT 0)"
        )
        execSQL(
            "CREATE VIEW contacts AS SELECT _id, lookup, starred, updated AS contact_last_updated_timestamp, NULL AS photo_uri, " +
                "NULL AS photo_thumb_uri, (SELECT data1 FROM rows JOIN raw_contacts r ON r._id = raw_contact_id " +
                "WHERE contact_id = person._id AND deleted = 0 AND mimetype = '${StructuredName.CONTENT_ITEM_TYPE}') AS display_name " +
                "FROM person WHERE _id IN (SELECT contact_id FROM raw_contacts WHERE deleted = 0)"
        )
        execSQL(
            "CREATE VIEW data AS SELECT rows.*, contact_id, lookup, display_name, NULL AS photo_id, NULL AS photo_file_id FROM rows " +
                "JOIN raw_contacts r ON r._id = raw_contact_id JOIN contacts c ON c._id = contact_id WHERE deleted = 0"
        )
    }

    override fun onCreate() = true

    override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?): Cursor {
        val path = uri.pathSegments
        return when {
            path.getOrNull(1) == "lookup" -> db.query("contacts", columns, "lookup = ?", arrayOf(path[2]), null, null, null)
            uri == Phone.CONTENT_URI ->
                db.query("data", columns, "mimetype = '${Phone.CONTENT_ITEM_TYPE}'", null, null, null, order)
            path.getOrNull(2) == "data" -> db.query("data", columns, "raw_contact_id = ?", arrayOf(path[1]), null, null, null)
            else -> db.query(path[0], columns, where, args, null, null, order)
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri {
        if (uri.pathSegments[0] == "data") {
            val id = db.insertOrThrow("rows", null, values)
            touch(values!!.getAsLong("raw_contact_id"))
            return ContentUris.withAppendedId(uri, id)
        }
        val contact = db.insertOrThrow("person", null, ContentValues().apply { put("updated", System.currentTimeMillis()) })
        db.execSQL("UPDATE person SET lookup = 'key' || _id WHERE _id = $contact")
        return ContentUris.withAppendedId(
            uri,
            db.insertOrThrow("raw_contacts", null, ContentValues(values).apply { put("contact_id", contact) })
        )
    }

    override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?): Int {
        if (uri.pathSegments.getOrNull(1) == "lookup") return db.update("person", values, "lookup = ?", arrayOf(uri.pathSegments[2]))
        val id = ContentUris.parseId(uri)
        return db.update("rows", values, "_id = $id", null).also { touch(rawOf(id)) }
    }

    override fun delete(uri: Uri, where: String?, args: Array<String>?): Int {
        val id = ContentUris.parseId(uri)
        if (uri.pathSegments[0] == "raw_contacts") {
            return db.update("raw_contacts", ContentValues().apply { put("deleted", 1) }, "_id = $id", null)
        }
        val raw = rawOf(id)
        return db.delete("rows", "_id = $id", null).also { touch(raw) }
    }

    override fun getType(uri: Uri) = null

    private fun rawOf(row: Long) = db.compileStatement("SELECT raw_contact_id FROM rows WHERE _id = $row").simpleQueryForLong()

    private fun touch(raw: Long) = db.execSQL(
        "UPDATE person SET updated = ${System.currentTimeMillis()} WHERE _id = (SELECT contact_id FROM raw_contacts WHERE _id = $raw)"
    )

    private fun row(raw: Long, type: String, vararg data: String?) = db.execSQL(
        "INSERT INTO rows (raw_contact_id, mimetype, data1, data2, data3) VALUES (?, ?, ?, ?, ?)",
        arrayOf<Any?>(raw, type, data.getOrNull(0), data.getOrNull(1), data.getOrNull(2))
    )

    /** A contact as if typed in on the phone long ago, kept in [account]; returns its key. */
    fun contact(name: String, vararg numbers: String, birthday: String? = null, account: String? = null): String {
        val raw = ContentUris.parseId(
            insert(
                ContactsContract.RawContacts.CONTENT_URI,
                ContentValues().apply {
                    put("account_type", account)
                }
            )
        )
        row(raw, StructuredName.CONTENT_ITEM_TYPE, name, name)
        numbers.forEach { row(raw, Phone.CONTENT_ITEM_TYPE, it, "${Phone.TYPE_MOBILE}") }
        birthday?.let { row(raw, Event.CONTENT_ITEM_TYPE, it, null, "${Event.TYPE_BIRTHDAY}") }
        db.execSQL("UPDATE rows SET data2 = data3, data3 = NULL WHERE mimetype = '${Event.CONTENT_ITEM_TYPE}'")
        db.execSQL("UPDATE person SET updated = 1000 WHERE _id = $raw")
        return "key$raw"
    }

    /** Another copy of contact [key], in an account only its own app can change, such as WhatsApp's. */
    fun readOnlyCopy(key: String, number: String) {
        val contact = key.removePrefix("key").toLong()
        db.execSQL("INSERT INTO raw_contacts (contact_id, account_type) VALUES ($contact, 'com.whatsapp')")
        row(db.compileStatement("SELECT MAX(_id) FROM raw_contacts").simpleQueryForLong(), Phone.CONTENT_ITEM_TYPE, number, "2")
    }

    /** Everything contact [key] holds, sorted; empty once it's gone. */
    fun rows(key: String): List<String> = db.rawQuery("SELECT data1 FROM data WHERE lookup = ? ORDER BY data1", arrayOf(key)).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0)) }
    }

    fun keys(): List<String> = db.rawQuery("SELECT lookup FROM contacts ORDER BY _id", null).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0)) }
    }

    fun starred(key: String) = db.compileStatement("SELECT starred FROM person WHERE lookup = '$key'").simpleQueryForLong() == 1L

    companion object {
        /** Puts one on the phone, with Android's leave to read it, and to change it when [writing]. */
        fun install(writing: Boolean = true): FakeContacts {
            shadowOf(ApplicationProvider.getApplicationContext<Application>()).run {
                grantPermissions(Manifest.permission.READ_CONTACTS)
                if (writing) grantPermissions(Manifest.permission.WRITE_CONTACTS)
            }
            // No app syncs contacts here, so only the phone's own storage can be written.
            ShadowContentResolver.setSyncAdapterTypes(emptyArray())
            return Robolectric.setupContentProvider(FakeContacts::class.java, ContactsContract.AUTHORITY)
        }
    }
}
