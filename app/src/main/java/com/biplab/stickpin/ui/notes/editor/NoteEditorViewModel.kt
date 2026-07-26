package com.biplab.stickpin.ui.notes.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.biplab.stickpin.data.NotesRepository
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.ui.theme.NoteColor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

data class NoteEditorUiState(
    val note: Note? = null,
    val isLoading: Boolean = true,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    private val repository: NotesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val noteId: Long = checkNotNull(savedStateHandle["noteId"]) { "NoteEditor requires a noteId argument" }

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    // Debounced so rapid keystrokes don't hit Room on every character; flushSave() covers exit paths.
    private val pendingSave = MutableStateFlow<Note?>(null)

    init {
        viewModelScope.launch {
            val note = repository.getNote(noteId)
            _uiState.value = NoteEditorUiState(note = note, isLoading = false)
        }
        viewModelScope.launch {
            pendingSave.filterNotNull().debounce(500).collect { note ->
                repository.updateNote(note)
            }
        }
    }

    fun onTitleChange(title: String) = applyEdit { it.copy(title = title) }

    fun onContentChange(content: String) = applyEdit { it.copy(content = content) }

    fun onColorChange(color: NoteColor) = applyEdit { it.copy(color = color) }

    fun togglePinned() = applyEdit { it.copy(isPinned = !it.isPinned) }

    fun archiveNote(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.setArchived(noteId, true)
            onDone()
        }
    }

    fun moveToTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.moveToTrash(noteId)
            onDone()
        }
    }

    /** Forces any unsaved edits to persist immediately; call before leaving the editor. */
    fun flushSave() {
        val note = _uiState.value.note ?: return
        viewModelScope.launch { repository.updateNote(note) }
    }

    private fun applyEdit(transform: (Note) -> Note) {
        val current = _uiState.value.note ?: return
        val updated = transform(current)
        _uiState.value = _uiState.value.copy(note = updated)
        pendingSave.value = updated
    }
}
