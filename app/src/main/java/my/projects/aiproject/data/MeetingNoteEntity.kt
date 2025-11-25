package my.projects.aiproject.data

import androidx.room.*
import java.util.Date

// Define the Room Entity
@Entity(tableName = "meeting_notes")
data class MeetingNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val summary: String,
    val fullTranscription: String,
    val date: Date,
    val duration: Int, // in minutes
    val participants: String // Comma-separated list of participants
)

// Data Access Object (DAO)
@Dao
interface MeetingNoteDao {
    @Query("SELECT * FROM meeting_notes ORDER BY date DESC")
    suspend fun getAllNotes(): List<MeetingNoteEntity>

    @Query("SELECT * FROM meeting_notes WHERE id = :id")
    suspend fun getNoteById(id: Int): MeetingNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: MeetingNoteEntity): Long

    @Update
    suspend fun updateNote(note: MeetingNoteEntity)

    @Delete
    suspend fun deleteNote(note: MeetingNoteEntity)
}