package com.speedrunmobile.core.database.di

import android.content.Context
import androidx.room.Room
import com.speedrunmobile.core.database.SpeedrunDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): SpeedrunDatabase =
        Room.databaseBuilder(context, SpeedrunDatabase::class.java, "speedrun-mobile.db").build()

    @Provides fun cacheDao(db: SpeedrunDatabase) = db.cacheDao()
    @Provides fun favoriteDao(db: SpeedrunDatabase) = db.favoriteDao()
    @Provides fun trackingDao(db: SpeedrunDatabase) = db.trackingDao()
    @Provides fun historyDao(db: SpeedrunDatabase) = db.historyDao()
    @Provides fun splitsDao(db: SpeedrunDatabase) = db.splitsDao()
    @Provides fun timerSessionDao(db: SpeedrunDatabase) = db.timerSessionDao()
    @Provides fun challengeDao(db: SpeedrunDatabase) = db.challengeDao()
    @Provides fun raceDao(db: SpeedrunDatabase) = db.raceDao()
    @Provides fun alertDao(db: SpeedrunDatabase) = db.alertDao()
}
