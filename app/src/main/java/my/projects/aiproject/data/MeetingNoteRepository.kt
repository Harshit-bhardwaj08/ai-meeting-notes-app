package my.projects.aiproject.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

// Domain model - to separate UI model from database entity
data class MeetingNote(
    val id: Int = 0,
    val title: String,
    val summary: String,
    val fullTranscription: String = "",
    val date: Date,
    val duration: Int, // in minutes
    val participants: List<String> = emptyList()
) {
    // Convert domain model to database entity
    fun toEntity(): MeetingNoteEntity {
        return MeetingNoteEntity(
            id = id,
            title = title,
            summary = summary,
            fullTranscription = fullTranscription,
            date = date,
            duration = duration,
            participants = participants.joinToString(", ")
        )
    }
}

// Extension function to convert entity to domain model
fun MeetingNoteEntity.toDomainModel(): MeetingNote {
    return MeetingNote(
        id = id,
        title = title,
        summary = summary,
        fullTranscription = fullTranscription,
        date = date,
        duration = duration,
        participants = participants.split(", ").filter { it.isNotBlank() }
    )
}

class MeetingNoteRepository(private val meetingNoteDao: MeetingNoteDao) {

    suspend fun getAllNotes(): List<MeetingNote> = withContext(Dispatchers.IO) {
        meetingNoteDao.getAllNotes().map { it.toDomainModel() }
    }

    suspend fun getNoteById(id: Int): MeetingNote? = withContext(Dispatchers.IO) {
        meetingNoteDao.getNoteById(id)?.toDomainModel()
    }

    suspend fun saveNote(note: MeetingNote): Long = withContext(Dispatchers.IO) {
        meetingNoteDao.insertNote(note.toEntity())
    }

    suspend fun updateNote(note: MeetingNote) = withContext(Dispatchers.IO) {
        meetingNoteDao.updateNote(note.toEntity())
    }

    suspend fun deleteNote(note: MeetingNote) = withContext(Dispatchers.IO) {
        meetingNoteDao.deleteNote(note.toEntity())
    }
}