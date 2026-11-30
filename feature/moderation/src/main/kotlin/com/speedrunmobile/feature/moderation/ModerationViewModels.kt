package com.speedrunmobile.feature.moderation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.repository.ModeratedGame
import com.speedrunmobile.core.domain.repository.ModerationRepository
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.core.domain.repository.RunRepository
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.navigation.ModerationRoute
import com.speedrunmobile.core.navigation.ReviewRunRoute
import com.speedrunmobile.core.ui.Freshness
import com.speedrunmobile.core.ui.LoadState
import com.speedrunmobile.core.ui.PagedState
import com.speedrunmobile.core.ui.toContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ModerationGate {
    data object Loading : ModerationGate
    data object NeedsKey : ModerationGate
    data object NoGames : ModerationGate
    data class Error(val error: AppError) : ModerationGate
    data class Ready(val games: List<ModeratedGame>) : ModerationGate
}

@HiltViewModel
class ModerationQueueViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val account: AccountRepository,
    private val preferences: PreferencesRepository,
    private val moderation: ModerationRepository,
) : ViewModel() {
    private val requestedGame = savedStateHandle.toRoute<ModerationRoute>().gameId

    private val _gate = MutableStateFlow<ModerationGate>(ModerationGate.Loading)
    val gate: StateFlow<ModerationGate> = _gate.asStateFlow()

    private val _selectedGame = MutableStateFlow<String?>(null)
    val selectedGame: StateFlow<String?> = _selectedGame.asStateFlow()

    private val _queue = MutableStateFlow(PagedState<RunDetail>())

    private val _category = MutableStateFlow<String?>(null)
    val category: StateFlow<String?> = _category.asStateFlow()

    /** Queue filtered by the selected category (client side; the API filters by game). */
    val queue: StateFlow<PagedState<RunDetail>> = combine(_queue, _category) { q, cat ->
        if (cat == null) q else q.copy(items = q.items.filter { it.run.categoryId == cat })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PagedState())

    /** Categories present in the loaded queue, for filter chips (id -> name). */
    val categories: StateFlow<List<Pair<String, String>>> = combine(_queue, _selectedGame) { q, _ ->
        q.items.mapNotNull { d -> d.category?.let { it.id to it.name } }.distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var queueJob: Job? = null

    init { load(false) }

    fun refresh() = load(true)

    /** Called when the screen becomes visible again (e.g. after reviewing a run). */
    fun onResume() {
        if (_gate.value is ModerationGate.Ready) _selectedGame.value?.let { loadQueue(it, offset = 0, force = false) }
    }

    private fun load(force: Boolean) = viewModelScope.launch {
        if (_gate.value !is ModerationGate.Ready) _gate.value = ModerationGate.Loading
        if (!account.hasApiKey.first()) { _gate.value = ModerationGate.NeedsKey; return@launch }
        try {
            val userId = preferences.preferences.first().linkedUserId ?: account.getProfile().data.id
            val games = moderation.getModeratedGames(userId, force).data
            if (games.isEmpty()) { _gate.value = ModerationGate.NoGames; return@launch }
            _gate.value = ModerationGate.Ready(games)
            val selected = _selectedGame.value?.takeIf { id -> games.any { it.game.id == id } }
                ?: requestedGame?.takeIf { id -> games.any { it.game.id == id } }
                ?: games.first().game.id
            _selectedGame.value = selected
            loadQueue(selected, 0, force)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            val err = e.toAppError()
            _gate.value = if (err == AppError.Unauthorized) ModerationGate.NeedsKey else ModerationGate.Error(err)
        }
    }

    fun selectGame(gameId: String) {
        if (gameId == _selectedGame.value) return
        _selectedGame.value = gameId
        _category.value = null
        loadQueue(gameId, 0, false)
    }

    fun selectCategory(categoryId: String?) { _category.value = categoryId }

    fun loadMore() {
        val q = _queue.value
        val game = _selectedGame.value ?: return
        if (q.loadingInitial || q.loadingMore || q.endReached) return
        loadQueue(game, q.items.size, false)
    }

    private fun loadQueue(gameId: String, offset: Int, force: Boolean) {
        queueJob?.cancel()
        queueJob = viewModelScope.launch {
            _queue.update { if (offset == 0) it.copy(loadingInitial = it.items.isEmpty() || force, error = null) else it.copy(loadingMore = true, error = null) }
            try {
                val res = moderation.getPendingRuns(gameId, offset, force)
                _queue.update {
                    it.copy(
                        // Defensive: only runs still awaiting verification belong in the queue.
                        items = (if (offset == 0) emptyList() else it.items) + res.data.items.filter { d -> d.run.status.type == RunStatusType.NEW },
                        loadingInitial = false, loadingMore = false, endReached = !res.data.hasNext,
                        freshness = Freshness(res.origin, res.fetchedAtMillis, res.isStale, res.refreshError),
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _queue.update { it.copy(loadingInitial = false, loadingMore = false, error = e.toAppError()) }
            }
        }
    }
}

sealed interface ReviewAction {
    data object Idle : ReviewAction
    data object Sending : ReviewAction
    data class Done(val verified: Boolean) : ReviewAction
    data class Failed(val error: AppError) : ReviewAction
}

@HiltViewModel
class ReviewRunViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val runs: RunRepository,
    private val moderation: ModerationRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    private val runId = savedStateHandle.toRoute<ReviewRunRoute>().runId

    private val _run = MutableStateFlow<LoadState<RunDetail>>(LoadState.Loading)
    val run: StateFlow<LoadState<RunDetail>> = _run.asStateFlow()

    private val _action = MutableStateFlow<ReviewAction>(ReviewAction.Idle)
    val action: StateFlow<ReviewAction> = _action.asStateFlow()

    private val _isOwnRun = MutableStateFlow(false)
    val isOwnRun: StateFlow<Boolean> = _isOwnRun.asStateFlow()

    init { load() }

    /** Always fetched fresh: another moderator may have reviewed it meanwhile. */
    fun load() = viewModelScope.launch {
        _run.value = LoadState.Loading
        _run.value = try {
            val res = runs.getRun(runId, forceRefresh = true)
            val me = preferences.preferences.first().linkedUserId
            _isOwnRun.value = me != null && res.data.run.players.any { it is PlayerRef.UserRef && it.id == me }
            res.toContent()
        } catch (e: Exception) {
            LoadState.Error(e.toAppError())
        }
    }

    fun verify() = submit(verified = true) { gameId -> moderation.verifyRun(runId, gameId) }

    fun reject(reason: String) = submit(verified = false) { gameId -> moderation.rejectRun(runId, gameId, reason) }

    private fun submit(verified: Boolean, call: suspend (String) -> Outcome<Unit>) {
        if (_action.value == ReviewAction.Sending || _action.value is ReviewAction.Done) return
        val detail = (_run.value as? LoadState.Content)?.data ?: return
        _action.value = ReviewAction.Sending
        viewModelScope.launch {
            _action.value = when (val r = call(detail.run.gameId)) {
                is Outcome.Success -> ReviewAction.Done(verified)
                is Outcome.Failure -> ReviewAction.Failed(r.error)
            }
        }
    }

    fun dismissError() { if (_action.value is ReviewAction.Failed) _action.value = ReviewAction.Idle }
}
