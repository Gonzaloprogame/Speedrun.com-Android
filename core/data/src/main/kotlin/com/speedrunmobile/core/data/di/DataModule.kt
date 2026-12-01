package com.speedrunmobile.core.data.di

import android.os.SystemClock
import com.speedrunmobile.core.common.ApplicationScope
import com.speedrunmobile.core.common.Dispatcher
import com.speedrunmobile.core.common.MonotonicClock
import com.speedrunmobile.core.common.SrDispatchers
import com.speedrunmobile.core.common.SystemWallClock
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.data.repository.AccountRepositoryImpl
import com.speedrunmobile.core.data.repository.AlertRepositoryImpl
import com.speedrunmobile.core.data.repository.ApiKeyHolder
import com.speedrunmobile.core.data.repository.CacheRepositoryImpl
import com.speedrunmobile.core.data.repository.ChallengeRepositoryImpl
import com.speedrunmobile.core.data.repository.FavoritesRepositoryImpl
import com.speedrunmobile.core.data.repository.GameRepositoryImpl
import com.speedrunmobile.core.data.repository.HistoryRepositoryImpl
import com.speedrunmobile.core.data.repository.LeaderboardRepositoryImpl
import com.speedrunmobile.core.data.repository.ModerationRepositoryImpl
import com.speedrunmobile.core.data.repository.PreferencesRepositoryImpl
import com.speedrunmobile.core.data.repository.RaceRepositoryImpl
import com.speedrunmobile.core.data.repository.RunRepositoryImpl
import com.speedrunmobile.core.data.repository.SplitsRepositoryImpl
import com.speedrunmobile.core.data.repository.TimerSessionRepositoryImpl
import com.speedrunmobile.core.data.repository.UserRepositoryImpl
import com.speedrunmobile.core.data.tracking.FollowTrackerImpl
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.AlertRepository
import com.speedrunmobile.core.domain.repository.CacheRepository
import com.speedrunmobile.core.domain.repository.ChallengeRepository
import com.speedrunmobile.core.domain.repository.FavoritesRepository
import com.speedrunmobile.core.domain.repository.FollowTracker
import com.speedrunmobile.core.domain.repository.GameRepository
import com.speedrunmobile.core.domain.repository.HistoryRepository
import com.speedrunmobile.core.domain.repository.LeaderboardRepository
import com.speedrunmobile.core.domain.repository.ModerationRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.domain.repository.RaceRepository
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.repository.TimerSessionRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.network.interceptor.ApiKeyProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun games(impl: GameRepositoryImpl): GameRepository
    @Binds abstract fun leaderboards(impl: LeaderboardRepositoryImpl): LeaderboardRepository
    @Binds abstract fun runs(impl: RunRepositoryImpl): RunRepository
    @Binds abstract fun users(impl: UserRepositoryImpl): UserRepository
    @Binds abstract fun account(impl: AccountRepositoryImpl): AccountRepository
    @Binds abstract fun cache(impl: CacheRepositoryImpl): CacheRepository
    @Binds abstract fun favorites(impl: FavoritesRepositoryImpl): FavoritesRepository
    @Binds abstract fun history(impl: HistoryRepositoryImpl): HistoryRepository
    @Binds abstract fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository
    @Binds abstract fun splits(impl: SplitsRepositoryImpl): SplitsRepository
    @Binds abstract fun timerSession(impl: TimerSessionRepositoryImpl): TimerSessionRepository
    @Binds abstract fun challenges(impl: ChallengeRepositoryImpl): ChallengeRepository
    @Binds abstract fun races(impl: RaceRepositoryImpl): RaceRepository
    @Binds abstract fun alerts(impl: AlertRepositoryImpl): AlertRepository
    @Binds abstract fun tracker(impl: FollowTrackerImpl): FollowTracker
    @Binds abstract fun moderation(impl: ModerationRepositoryImpl): ModerationRepository
    @Binds abstract fun apiKeyProvider(impl: ApiKeyHolder): ApiKeyProvider
}

@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {
    @Provides @Dispatcher(SrDispatchers.IO) fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO
    @Provides @Dispatcher(SrDispatchers.Default) fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    @ApplicationScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides fun wallClock(): WallClock = SystemWallClock

    /** elapsedRealtimeNanos: monotonic, includes deep sleep, unaffected by clock changes. */
    @Provides fun monotonicClock(): MonotonicClock = MonotonicClock { SystemClock.elapsedRealtimeNanos() }
}
