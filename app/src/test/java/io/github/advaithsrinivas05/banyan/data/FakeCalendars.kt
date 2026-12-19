package io.github.advaithsrinivas05.banyan.data

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/** The phone's calendar store, as two plain tables, so Banyan's own queries run against it. */
class FakeCalendars : ContentProvider() {
    val db: SQLiteDatabase = SQLiteDatabase.create(null).apply {
        execSQL(
            "CREATE TABLE calendars (_id INTEGER PRIMARY KEY, calendar_displayName, account_name, account_type, ownerAccount, " +
                "calendar_color, calendar_access_level)"
        )
        execSQL(
            "CREATE TABLE events (_id INTEGER PRIMARY KEY, _sync_id, calendar_id, title, description, dtstart INTEGER, duration, allDay, " +
                "eventTimezone, rrule, availability, deleted DEFAULT 0)"
        )
    }

    override fun onCreate() = true

    override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?) =
        db.query(uri.pathSegments[0], columns, where, args, null, null, order)

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        ContentUris.withAppendedId(uri, db.insert(uri.pathSegments[0], null, values))

    // The real one ignores a selection sent with an id, so callers can't lean on it.
    override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?) =
        db.update(uri.pathSegments[0], values, "_id = ${ContentUris.parseId(uri)}", null)

    override fun delete(uri: Uri, where: String?, args: Array<String>?) =
        db.delete(uri.pathSegments[0], "_id = ${ContentUris.parseId(uri)}", null)

    override fun getType(uri: Uri) = null

    fun calendar(id: Long, name: String, account: String = "asha@example.com", type: String = "com.google", access: Int = 700) =
        db.execSQL("INSERT INTO calendars VALUES (?, ?, ?, ?, ?, 0, ?)", arrayOf<Any?>(id, name, account, type, "$name@group", access))

    /** An event the person made: yearly, with no notes unless given. */
    fun event(id: Long, calendar: Long, title: String, notes: String? = null) = db.execSQL(
        "INSERT INTO events (_id, calendar_id, title, description, dtstart, allDay, rrule) VALUES (?, ?, ?, ?, 0, 1, 'FREQ=YEARLY')",
        arrayOf<Any?>(id, calendar, title, notes)
    )

    fun events(): List<Triple<Long, String, Long>> =
        db.rawQuery("SELECT calendar_id, title, _id FROM events ORDER BY title", null).use { c ->
            buildList { while (c.moveToNext()) add(Triple(c.getLong(0), c.getString(1), c.getLong(2))) }
        }

    companion object {
        /** Puts one on the phone, with or without Android's leave to use it. */
        fun install(allowed: Boolean = true): FakeCalendars {
            if (allowed) {
                shadowOf(ApplicationProvider.getApplicationContext<Application>())
                    .grantPermissions(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
            }
            return Robolectric.setupContentProvider(FakeCalendars::class.java, CalendarContract.AUTHORITY)
        }
    }
}
