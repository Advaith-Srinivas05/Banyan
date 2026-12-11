package io.github.advaithsrinivas05.banyan.data.db

import android.content.Context
import androidx.room3.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): BanyanDatabase = openDatabase(context)

    @Provides fun personDao(db: BanyanDatabase) = db.personDao()

    @Provides fun relationshipDao(db: BanyanDatabase) = db.relationshipDao()

    @Provides fun tagDao(db: BanyanDatabase) = db.tagDao()

    @Provides fun interactionDao(db: BanyanDatabase) = db.interactionDao()

    @Provides fun nudgeRuleDao(db: BanyanDatabase) = db.nudgeRuleDao()

    @Provides fun contactLinkDao(db: BanyanDatabase) = db.contactLinkDao()

    @Provides fun layoutPositionDao(db: BanyanDatabase) = db.layoutPositionDao()

    @Provides fun phoneSyncDao(db: BanyanDatabase) = db.phoneSyncDao()
}

/** Opens the encrypted app database. */
fun openDatabase(context: Context): BanyanDatabase {
    System.loadLibrary("sqlcipher")
    return Room
        .databaseBuilder(context, BanyanDatabase::class.java, "banyan.db")
        .setDriver(SQLCipherDriver(DatabaseKey.get(context), null, null))
        .addCallback(SeedFamilyTag)
        .build()
}
