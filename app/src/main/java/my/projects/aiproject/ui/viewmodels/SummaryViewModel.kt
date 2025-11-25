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
import my.projects.aiproject.ai.SummarizationService
import my.projects.aiproject.data.MeetingNote
import my.projects.aiproject.data.MeetingNoteRepository
import my.projects.aiproject.util.PdfExportUtil
import java.util.*

class SummaryViewModel(
    private val repository: MeetingNoteRepository,
    private val transcription: String,
    private val context: Context
) : ViewModel() {

    private val _meetingTitle = MutableStateFlow("Team Meeting")
    val meetingTitle: StateFlow<String> = _meetingTitle.asStateFlow()

    private val _participants = MutableStateFlow("John, Sarah, Mike, Alex")
    val participants: StateFlow<String> = _participants.asStateFlow()

    private val _summary = MutableStateFlow<String>("")
    val summary: StateFlow<String> = _summary.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()
    
    private val _isGeneratingSummary = MutableStateFlow(false)
    val isGeneratingSummary: StateFlow<Boolean> = _isGeneratingSummary.asStateFlow()
    
    private val _currentNote = MutableStateFlow<MeetingNote?>(null)
    
    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()
    
    // Services
    private val pdfExportUtil by lazy { PdfExportUtil(context) }
    private val summarizationService by lazy { SummarizationService(context) }

    init {
        // Generate AI summary from the transcription
        generateSummaryFromTranscription(transcription)
    }

    fun setMeetingTitle(title: String) {
        _meetingTitle.value = title
    }

    fun setParticipants(participants: String) {
        _participants.value = participants
    }

    private fun generateSummaryFromTranscription(text: String) {
        if (text.isEmpty()) {
            // Use a placeholder if no transcription is provided
            _summary.value = "• No transcription provided"
            return
        }
        
        viewModelScope.launch {
            _isGeneratingSummary.value = true
            
            try {
                // Call AI summarization service
                val result = summarizationService.generateSummary(text)
                
                result.fold(
                    onSuccess = { aiSummary ->
                        _summary.value = aiSummary
                    },
                    onFailure = { error ->
                        // Show the actual error message from the summarizer
                        _summary.value = "• Failed to generate AI summary: ${error.message}"
                    }
                )
            } catch (e: Exception) {
                _summary.value = "• Error generating summary\n• Please try again later"
            } finally {
                _isGeneratingSummary.value = false
            }
        }
    }

    fun saveNote(navigateToHome: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val newNote = MeetingNote(
                    title = _meetingTitle.value,
                    summary = _summary.value,
                    fullTranscription = transcription,
                    date = Date(),
                    duration = (transcription.length / 150).coerceAtLeast(5), // Estimate duration based on text length
                    participants = _participants.value.split(",").map { it.trim() }
                )
                
                _currentNote.value = newNote
                repository.saveNote(newNote)
                navigateToHome()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isSaving.value = false
            }
        }
    }
    
    /**
     * Creates a temporary note for export without saving to database
     */
    private fun createTempNote(): MeetingNote {
        return MeetingNote(
            title = _meetingTitle.value,
            summary = _summary.value,
            fullTranscription = transcription,
            date = Date(),
            duration = (transcription.length / 150).coerceAtLeast(5),
            participants = _participants.value.split(",").map { it.trim() }
        )
    }
    
    /**
     * Export the current meeting note to PDF without saving to database
     */
    fun exportToPdf() {
        viewModelScope.launch {
            _exportState.value = ExportState.Exporting
            
            try {
                val tempNote = _currentNote.value ?: createTempNote()
                val result = pdfExportUtil.exportNoteToPdf(tempNote)
                
                result.fold(
                    onSuccess = { uri ->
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
    }
    
    /**
     * Share the exported PDF
     */
    fun sharePdf(uri: Uri) {
        pdfExportUtil.sharePdf(uri)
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
        private val transcription: String,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SummaryViewModel::class.java)) {
                return SummaryViewModel(repository, transcription, context) as T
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