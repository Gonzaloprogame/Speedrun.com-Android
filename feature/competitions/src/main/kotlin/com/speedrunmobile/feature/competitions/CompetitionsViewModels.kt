package com.speedrunmobile.feature.competitions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.domain.repository.ChallengeRepository
import com.speedrunmobile.core.domain.repository.RaceRepository
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.stats.ChallengeEvaluator
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.navigation.RaceResultRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CompetitionsViewModel @Inject constructor(
    private val challenges: ChallengeRepository,
    private val races: RaceRepository,
    splits: SplitsRepository,
    private val clock: WallClock,
) : ViewModel() {
    val challengeList = challenges.observeChallenges().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val raceList = races.observeRaces().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val splitSets = splits.observeSplitSets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun now() = clock.nowMillis()

    /** Returns false when input is invalid. */
    fun createChallenge(title: String, targetText: String, splitSetId: Long?, game: String, category: String, deadlineDays: Int?): Boolean {
        val target = TimeFormat.parseToNanos(targetText) ?: return false
        if (target <= 0 || title.isBlank()) return false
        val set = splitSets.value.firstOrNull { it.id == splitSetId }
        val now = clock.nowMillis()
        val challenge = Challenge(
            id = 0,
            title = InputValidation.sanitizeName(title),
            splitSetId = set?.id,
            gameName = set?.gameName ?: InputValidation.sanitizeName(game, 120),
            categoryName = set?.categoryName ?: InputValidation.sanitizeName(category, 120),
            targetNanos = target,
            deadlineMillis = deadlineDays?.takeIf { it in 1..3650 }?.let { now + it * 86_400_000L },
            createdAtMillis = now,
            completedAtMillis = null,
            // A linked set may already beat the goal.
            bestAttemptNanos = null,
        ).let { c -> set?.pbNanos?.let { ChallengeEvaluator.applyResult(c, it, now) } ?: c }
        viewModelScope.launch { challenges.save(challenge) }
        return true
    }

    fun recordResult(challenge: Challenge, timeText: String): Boolean {
        val time = TimeFormat.parseToNanos(timeText) ?: return false
        viewModelScope.launch { challenges.save(ChallengeEvaluator.applyResult(challenge, time, clock.nowMillis())) }
        return true
    }

    fun deleteChallenge(id: Long) = viewModelScope.launch { challenges.delete(id) }
    fun deleteRace(id: Long) = viewModelScope.launch { races.delete(id) }
}

@HiltViewModel
class RaceResultViewModel @Inject constructor(savedStateHandle: SavedStateHandle, races: RaceRepository) : ViewModel() {
    private val raceId = savedStateHandle.toRoute<RaceResultRoute>().raceId
    val race = races.observeRace(raceId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
