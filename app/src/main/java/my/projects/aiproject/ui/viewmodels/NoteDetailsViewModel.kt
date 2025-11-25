package my.projects.aiproject.ui.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import my.projects.aiproject.data.MeetingNote
import my.projects.aiproject.data.MeetingNoteRepository
import my.projects.aiproject.util.PdfExportUtil

class NoteDetailsViewModel(
    private val repository: MeetingNoteRepository,
    private val noteId: Int,
    private val context: Context
) : ViewModel() {

    private val _note = MutableStateFlow<MeetingNote?>(null)
    val note: StateFlow<MeetingNote?> = _note.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _pdfUri = MutableStateFlow<Uri?>(null)
    val pdfUri: StateFlow<Uri?> = _pdfUri.asStateFlow()
    
    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()
    
    // Lazy initialize the PDF export util
    private val pdfExportUtil by lazy { PdfExportUtil(context) }

    init {
        loadNote()
    }

    private fun loadNote() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _note.value = repository.getNoteById(noteId)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteNote() {
        _note.value?.let { note ->
            viewModelScope.launch {
                try {
                    repository.deleteNote(note)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
    
    /**
     * Export the current note to PDF
     * @return true if successful, false otherwise
     */
    fun exportToPdf() {
        _note.value?.let { note ->
            viewModelScope.launch {
                _exportState.value = ExportState.Exporting
                
                try {
                    val result = pdfExportUtil.exportNoteToPdf(note)
                    result.fold(
                        onSuccess = { uri ->
                            _pdfUri.value = uri
                            _exportState.value = ExportState.Success(uri)
                        },
                        onFailure = { error ->
                            _exportState.value = ExportState.Error(error.message ?: "PDF export failed")
                        }
                    )
                } catch (e: Exception) {
                    _exportState.value = ExportState.Error(e.message ?: "PDF export failed")
                }
            }
        } ?: run {
            _exportState.value = ExportState.Error("No note available to export")
        }
    }
    
    /**
     * Share the exported PDF
     */
    fun sharePdf() {
        _pdfUri.value?.let { uri ->
            pdfExportUtil.sharePdf(uri)
        }
    }
    
    /**
     * Reset the export state
     */
    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    // Factory for creating the ViewModel with dependencies
    class Factory(
        private val repository: MeetingNoteRepository,
        private val noteId: Int,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NoteDetailsViewModel::class.java)) {
                return NoteDetailsViewModel(repository, noteId, context) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
    
    // Export state sealed class
    sealed class ExportState {
        object Idle : ExportState()
        object Exporting : ExportState()
        data class Success(val uri: Uri) : ExportState()
        data class Error(val message: String) : ExportState()
    }
}