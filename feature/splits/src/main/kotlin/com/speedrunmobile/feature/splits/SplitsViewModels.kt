package com.speedrunmobile.feature.splits

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.speedrunmobile.core.common.InputValidation
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.domain.repository.SplitsRepository
import com.speedrunmobile.core.domain.splits.LiveSplitCodec
import com.speedrunmobile.core.domain.splits.SplitsDocument
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.navigation.SplitEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import javax.inject.Inject

sealed interface SplitsEvent {
    data class Imported(val name: String, val attempts: Int) : SplitsEvent
    data object Exported : SplitsEvent
    data class Error(val message: String?) : SplitsEvent
    data object TooBig : SplitsEvent
}

@HiltViewModel
class SplitsListViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: SplitsRepository,
    private val clock: WallClock,
) : ViewModel() {
    val sets = repo.observeSplitSets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _events = MutableSharedFlow<SplitsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SplitsEvent> = _events.asSharedFlow()

    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }

    /** Reads a user-picked file through the Storage Access Framework (no storage permission needed). */
    fun import(uri: Uri) = viewModelScope.launch {
        try {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = input.readNBytesCompat(MAX_FILE_BYTES + 1)
                    buffer
                } ?: error("Cannot open file")
            }
            if (bytes.size > MAX_FILE_BYTES) { _events.emit(SplitsEvent.TooBig); return@launch }
            val doc = withContext(Dispatchers.Default) { LiveSplitCodec.read(ByteArrayInputStream(bytes), clock.nowMillis()) }
            repo.import(doc.splitSet, doc.attempts)
            _events.emit(SplitsEvent.Imported(doc.splitSet.name, doc.attempts.size))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _events.emit(SplitsEvent.Error(e.message?.take(160)))
        }
    }

    fun export(setId: Long, uri: Uri) = viewModelScope.launch {
        try {
            val set = repo.getSplitSet(setId) ?: return@launch
            val attempts = repo.getAttempts(setId)
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri, "wt")?.use { LiveSplitCodec.write(SplitsDocument(set, attempts), it) } ?: error("Cannot write file")
            }
            _events.emit(SplitsEvent.Exported)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _events.emit(SplitsEvent.Error(e.message?.take(160)))
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < limit) {
            val n = read(buf, 0, minOf(buf.size, limit - total))
            if (n < 0) break
            out.write(buf, 0, n); total += n
        }
        return out.toByteArray()
    }

    companion object { const val MAX_FILE_BYTES = 5 * 1024 * 1024 }
}

data class EditableSegment(val key: Long, val id: Long, val name: String, val pbText: String, val bestText: String)

data class EditorState(
    val loaded: Boolean = false,
    val name: String = "",
    val gameName: String = "",
    val categoryName: String = "",
    val offsetText: String = "",
    val segments: List<EditableSegment> = emptyList(),
    val showErrors: Boolean = false,
    val saved: Boolean = false,
)

enum class EditorError { NAME, SEGMENTS, PB_ORDER }

@HiltViewModel
class SplitEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: SplitsRepository,
    private val clock: WallClock,
) : ViewModel() {
    private val setId = savedStateHandle.toRoute<SplitEditorRoute>().splitSetId
    val isNew = setId == 0L
    private var original: SplitSet? = null
    private var nextKey = 1L

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val set = if (setId > 0) repo.getSplitSet(setId) else null
            original = set
            _state.value = if (set == null) {
                EditorState(loaded = true, segments = listOf(newSegment()))
            } else {
                EditorState(
                    loaded = true, name = set.name, gameName = set.gameName, categoryName = set.categoryName,
                    offsetText = if (set.offsetNanos == 0L) "" else TimeFormat.formatDelta(set.offsetNanos, 2).removePrefix("+"),
                    segments = set.segments.map { EditableSegment(nextKey++, it.id, it.name, it.pbSplitNanos.fmt(), it.bestSegmentNanos.fmt()) },
                )
            }
        }
    }

    private fun Long?.fmt() = this?.let { TimeFormat.formatTimer(it, 3) }.orEmpty()
    private fun newSegment() = EditableSegment(nextKey++, 0, "", "", "")

    fun setName(v: String) = _state.update { it.copy(name = v.take(80)) }
    fun setGame(v: String) = _state.update { it.copy(gameName = v.take(120)) }
    fun setCategory(v: String) = _state.update { it.copy(categoryName = v.take(120)) }
    fun setOffset(v: String) = _state.update { it.copy(offsetText = v.take(16)) }
    fun addSegment() = _state.update { it.copy(segments = it.segments + newSegment()) }
    fun removeSegment(key: Long) = _state.update { it.copy(segments = it.segments.filterNot { s -> s.key == key }) }
    fun updateSegment(key: Long, transform: (EditableSegment) -> EditableSegment) =
        _state.update { it.copy(segments = it.segments.map { s -> if (s.key == key) transform(s) else s }) }

    fun move(key: Long, delta: Int) = _state.update { st ->
        val i = st.segments.indexOfFirst { it.key == key }
        val j = i + delta
        if (i < 0 || j !in st.segments.indices) return@update st
        val list = st.segments.toMutableList()
        list.add(j, list.removeAt(i))
        st.copy(segments = list)
    }

    fun isTimeValid(text: String) = text.isBlank() || TimeFormat.parseToNanos(text) != null

    fun parseOffset(text: String): Long? {
        val t = text.trim()
        if (t.isEmpty()) return 0L
        val negative = t.startsWith("-")
        val v = TimeFormat.parseToNanos(t.removePrefix("-").removePrefix("+")) ?: return null
        return if (negative) -v else v
    }

    fun errors(st: EditorState = _state.value): Set<EditorError> {
        val e = mutableSetOf<EditorError>()
        if (st.name.isBlank()) e += EditorError.NAME
        if (st.segments.isEmpty() || st.segments.any { it.name.isBlank() }) e += EditorError.SEGMENTS
        val pbs = st.segments.mapNotNull { TimeFormat.parseToNanos(it.pbText) }
        if (pbs.zipWithNext().any { (a, b) -> b <= a }) e += EditorError.PB_ORDER
        return e
    }

    fun save() = viewModelScope.launch {
        val st = _state.value
        val timesValid = st.segments.all { isTimeValid(it.pbText) && isTimeValid(it.bestText) }
        val offset = parseOffset(st.offsetText)
        if (errors(st).isNotEmpty() || !timesValid || offset == null) {
            _state.update { it.copy(showErrors = true) }
            return@launch
        }
        val now = clock.nowMillis()
        val base = original
        val set = SplitSet(
            id = base?.id ?: 0,
            name = InputValidation.sanitizeName(st.name),
            gameName = InputValidation.sanitizeName(st.gameName, 120),
            categoryName = InputValidation.sanitizeName(st.categoryName, 120),
            gameId = base?.gameId, categoryId = base?.categoryId,
            offsetNanos = offset,
            attemptCount = base?.attemptCount ?: 0,
            segments = st.segments.mapIndexed { i, s ->
                Segment(s.id, InputValidation.sanitizeName(s.name), i, TimeFormat.parseToNanos(s.pbText), TimeFormat.parseToNanos(s.bestText))
            },
            createdAtMillis = base?.createdAtMillis ?: now,
            updatedAtMillis = now,
        )
        repo.save(set)
        _state.update { it.copy(saved = true) }
    }
}
