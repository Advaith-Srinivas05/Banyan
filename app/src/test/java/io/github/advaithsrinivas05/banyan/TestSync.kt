package io.github.advaithsrinivas05.banyan

import androidx.test.core.app.ApplicationProvider
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.repo.CalendarSender
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.PhoneSync
import io.github.advaithsrinivas05.banyan.data.system.CalendarReader
import io.github.advaithsrinivas05.banyan.data.system.CalendarWriter
import io.github.advaithsrinivas05.banyan.data.system.ContactsReader
import io.github.advaithsrinivas05.banyan.data.system.ContactsWriter

/** A [PhoneSync] on [db] with nothing turned on, as on a fresh install. */
fun testSync(db: BanyanDatabase): PhoneSync {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    return PhoneSync(
        db,
        AppSettings(context),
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
