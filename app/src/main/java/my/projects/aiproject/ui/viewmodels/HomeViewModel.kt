package my.projects.aiproject.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import my.projects.aiproject.data.MeetingNote
import my.projects.aiproject.data.MeetingNoteRepository

class HomeViewModel(private val repository: MeetingNoteRepository) : ViewModel() {
    
    private val _notes = MutableStateFlow<List<MeetingNote>>(emptyList())
    val notes: StateFlow<List<MeetingNote>> = _notes.asStateFlow()

    fun loadNotes() {
        viewModelScope.launch {
            _notes.value = repository.getAllNotes()
        }
    }
    
    fun deleteNote(note: MeetingNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
            // Refresh the list after deletion
            loadNotes()
        }
    }
}

class HomeViewModelFactory(private val repository: MeetingNoteRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 