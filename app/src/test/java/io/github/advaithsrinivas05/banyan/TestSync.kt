package io.github.advaithsrinivas05.banyan

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.SeedFamilyTag
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.system.CalendarReader
import io.github.advaithsrinivas05.banyan.data.system.CalendarWriter
import io.github.advaithsrinivas05.banyan.data.system.ContactsReader
import io.github.advaithsrinivas05.banyan.data.system.ContactsWriter

/** An empty in-memory database, with its Family group. */
fun testDb(): BanyanDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BanyanDatabase::class.java).addCallback(SeedFamilyTag).build()

/** A [PhoneSync] on [db], with nothing turned on unless [settings] has it on. */
fun testSync(db: BanyanDatabase, settings: AppSettings = AppSettings(ApplicationProvider.getApplicationContext())): PhoneSync {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    return PhoneSync(
        db,
        settings,
        ContactsReader(context),
        CalendarReader(context),
        logReader(context),
        PhotoStore(context),
        PersonRepository(db.personDao()),
        ContactsWriter(context)
    )
}

/** A [CalendarSender] on [db] with [settings], writing to whatever calendars the test has installed. */
fun testSender(db: BanyanDatabase, settings: AppSettings = AppSettings(ApplicationProvider.getApplicationContext())): CalendarSender {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    return CalendarSender(db, settings, CalendarReader(context), CalendarWriter(context), testSync(db))
}
