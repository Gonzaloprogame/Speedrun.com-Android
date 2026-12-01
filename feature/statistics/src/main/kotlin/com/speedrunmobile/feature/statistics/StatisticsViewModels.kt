package com.speedrunmobile.feature.statistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.repository.UserRepository
import com.speedrunmobile.core.domain.stats.RunnerStatistics
import com.speedrunmobile.core.domain.stats.RunnerStats
import com.speedrunmobile.core.domain.stats.SplitSetStats
import com.speedrunmobile.core.domain.stats.SplitStatistics
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.navigation.SplitStatsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GroupStats(val game: String, val category: String, val sets: List<SplitSet>, val attempts: Int, val bestPb: Long?)

@HiltViewModel
class StatisticsOverviewViewModel @Inject constructor(
    splits: SplitsRepository,
    private val account: AccountRepository,
    private val users: UserRepository,
) : ViewModel() {
    /** Local statistics grouped by game and category (from the user's split sets). */
    val groups: StateFlow<List<GroupStats>> = splits.observeSplitSets().map { sets ->
        sets.groupBy { it.gameName.trim().lowercase() to it.categoryName.trim().lowercase() }.map { (_, list) ->
            GroupStats(
                list.first().gameName.ifBlank { "—" }, list.first().categoryName.ifBlank { "—" }, list,
                list.sumOf { it.attemptCount }, list.mapNotNull { it.pbNanos }.minOrNull(),
            )
        }.sortedBy { it.game.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _official = MutableStateFlow<RunnerStats?>(null)
    val official: StateFlow<RunnerStats?> = _official.asStateFlow()

    init {
        viewModelScope.launch {
            account.hasApiKey.collectLatest { linked ->
                _official.value = if (!linked) null else runCatching {
                    val me = account.getProfile().data
                    RunnerStatistics.fromPersonalBests(users.getPersonalBests(me.id).data)
                }.getOrNull()
            }
        }
    }
}

data class SplitStatsUi(val set: SplitSet, val attempts: List<Attempt>, val stats: SplitSetStats)

@HiltViewModel
class SplitStatsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val splits: SplitsRepository,
) : ViewModel() {
    private val setId = savedStateHandle.toRoute<SplitStatsRoute>().splitSetId

    val ui: StateFlow<SplitStatsUi?> = combine(splits.observeSplitSet(setId), splits.observeAttempts(setId)) { set, attempts ->
        set?.let { SplitStatsUi(it, attempts, SplitStatistics.compute(it, attempts)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _compare = MutableStateFlow<Pair<Long?, Long?>>(null to null)
    val compare: StateFlow<Pair<Long?, Long?>> = _compare.asStateFlow()

    fun selectA(id: Long) { _compare.value = id to _compare.value.second }
    fun selectB(id: Long) { _compare.value = _compare.value.first to id }
}
