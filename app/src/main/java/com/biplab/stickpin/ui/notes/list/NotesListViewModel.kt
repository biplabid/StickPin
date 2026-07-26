package com.biplab.stickpin.ui.notes.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.biplab.stickpin.data.NotesRepository
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.domain.NoteSortOrder
import com.biplab.stickpin.ui.theme.NoteColor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesListUiState(
    val notes: List<Note> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: NoteSortOrder = NoteSortOrder.MODIFIED_DESC,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotesListViewModel @Inject constructor(
    private val repository: NotesRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(NoteSortOrder.MODIFIED_DESC)

    val uiState: StateFlow<NotesListUiState> =
        combine(searchQuery, sortOrder) { query, sort -> query to sort }
            .flatMapLatest { (query, sort) ->
                repository.observeActiveNotes(sort, query).map { notes ->
                    NotesListUiState(notes = notes, searchQuery = query, sortOrder = sort)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesListUiState())

    init {
        // Sweep notes past the 30-day trash retention window on every list open.
        viewModelScope.launch { repository.purgeExpiredTrash() }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onSortOrderChange(order: NoteSortOrder) {
        sortOrder.value = order
    }

    fun createNote(color: NoteColor = NoteColor.Default, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.createNote(color)
            onCreated(id)
        }
    }

    fun togglePinned(note: Note) {
        viewModelScope.launch { repository.setPinned(note.id, !note.isPinned) }
    }

    fun archiveNote(note: Note) {
        viewModelScope.launch { repository.setArchived(note.id, true) }
    }

    fun moveToTrash(note: Note) {
        viewModelScope.launch { repository.moveToTrash(note.id) }
    }
}
