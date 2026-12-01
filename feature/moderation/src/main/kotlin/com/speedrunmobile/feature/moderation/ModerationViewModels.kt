package com.speedrunmobile.feature.moderation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.AccountRepository
import com.speedrunmobile.core.domain.moderation.ReviewAssignment
import com.speedrunmobile.core.domain.repository.GameModerator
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

enum class ModerationTab { PENDING, REVIEWED }

/** Special moderator filter value: runs assigned to the linked user. */
const val FILTER_MINE = "__mine__"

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

    private val _tab = MutableStateFlow(ModerationTab.PENDING)
    val tab: StateFlow<ModerationTab> = _tab.asStateFlow()

    private val _moderators = MutableStateFlow<List<GameModerator>>(emptyList())
    val moderators: StateFlow<List<GameModerator>> = _moderators.asStateFlow()

    private val _myId = MutableStateFlow<String?>(null)
    val myId: StateFlow<String?> = _myId.asStateFlow()

    private val _moderatorFilter = MutableStateFlow<String?>(null)
    val moderatorFilter: StateFlow<String?> = _moderatorFilter.asStateFlow()

    private val _reviewed = MutableStateFlow<LoadState<List<RunDetail>>?>(null)
    val reviewed: StateFlow<LoadState<List<RunDetail>>?> = _reviewed.asStateFlow()

    /**
     * Suggested assignment runId -> moderatorId, computed on-device (speedrun.com has no
     * assignments). Same input on every device gives the same result.
     */
    val assignment: StateFlow<Map<String, String>> = combine(_queue, _moderators) { q, mods ->
        ReviewAssignment.assign(q.items.map { it.run.id }, mods.map { it.user.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Pending runs per moderator for the current category filter. */
    val assignedCounts: StateFlow<Map<String, Int>> = combine(_queue, _category, assignment, _moderators) { q, cat, a, mods ->
        val ids = q.items.filter { cat == null || it.run.categoryId == cat }.map { it.run.id }.toSet()
        ReviewAssignment.countByModerator(a.filterKeys { it in ids }, mods.map { it.user.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Queue filtered by category and by assigned moderator (client side; the API filters by game). */
    val queue: StateFlow<PagedState<RunDetail>> = combine(_queue, _category, _moderatorFilter, assignment, _myId) { q, cat, mod, a, me ->
        val target = if (mod == FILTER_MINE) me else mod
        q.copy(
            items = q.items.filter { d ->
                (cat == null || d.run.categoryId == cat) && (target == null || a[d.run.id] == target)
            },
        )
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
            _myId.value = userId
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
        _moderatorFilter.value = null
        _moderators.value = emptyList()
        _reviewed.value = null
        loadQueue(gameId, 0, false)
        if (_tab.value == ModerationTab.REVIEWED) loadReviewed(false)
    }

    fun selectCategory(categoryId: String?) { _category.value = categoryId }

    /** null = everyone, [FILTER_MINE] = runs assigned to me, otherwise a moderator id. */
    fun selectModerator(filter: String?) { _moderatorFilter.value = filter }

    fun selectTab(tab: ModerationTab) {
        _tab.value = tab
        if (tab == ModerationTab.REVIEWED && _reviewed.value !is LoadState.Content) loadReviewed(false)
    }

    fun loadReviewed(force: Boolean) {
        val game = _selectedGame.value ?: return
        viewModelScope.launch {
            if (_reviewed.value !is LoadState.Content || force) _reviewed.value = LoadState.Loading
            _reviewed.value = try { moderation.getRecentlyReviewed(game, force).toContent() } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                LoadState.Error(e.toAppError())
            }
        }
    }

    private fun loadModerators(gameId: String, force: Boolean) = viewModelScope.launch {
        // Without the team we simply show no assignment; the queue still works.
        runCatching { moderation.getModerators(gameId, force).data }.onSuccess { if (_selectedGame.value == gameId) _moderators.value = it }
    }

    fun loadMore() {
        val q = _queue.value
        val game = _selectedGame.value ?: return
        if (q.loadingInitial || q.loadingMore || q.endReached) return
        loadQueue(game, q.items.size, false)
    }

    private fun loadQueue(gameId: String, offset: Int, force: Boolean) {
        if (offset == 0 && (_moderators.value.isEmpty() || force)) loadModerators(gameId, force)
        if (offset == 0 && force && _tab.value == ModerationTab.REVIEWED) loadReviewed(true)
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

    /** Suggested assignee (same rendezvous hashing as the queue) and whether it is the linked user. */
    private val _assignee = MutableStateFlow<Pair<GameModerator, Boolean>?>(null)
    val assignee: StateFlow<Pair<GameModerator, Boolean>?> = _assignee.asStateFlow()

    init { load() }

    /** Always fetched fresh: another moderator may have reviewed it meanwhile. */
    fun load() = viewModelScope.launch {
        _run.value = LoadState.Loading
        _run.value = try {
            val res = runs.getRun(runId, forceRefresh = true)
            val me = preferences.preferences.first().linkedUserId
            _isOwnRun.value = me != null && res.data.run.players.any { it is PlayerRef.UserRef && it.id == me }
            launch {
                runCatching { moderation.getModerators(res.data.run.gameId).data }.getOrNull()?.let { team ->
                    val assignedId = ReviewAssignment.assign(listOf(runId), team.map { it.user.id })[runId]
                    _assignee.value = team.firstOrNull { it.user.id == assignedId }?.let { it to (it.user.id == me) }
                }
            }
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
