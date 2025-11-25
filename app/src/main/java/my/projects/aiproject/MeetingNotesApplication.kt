package my.projects.aiproject

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import my.projects.aiproject.data.AppDatabase
import my.projects.aiproject.data.MeetingNoteRepository
import my.projects.aiproject.util.PreferencesManager

class MeetingNotesApplication : Application() {
    // Define migrations between database versions
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Example migration if we need to add a column in the future
            // database.execSQL("ALTER TABLE meeting_notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
        }
    }
    
    // Application scope for coroutines
    private val applicationScope = CoroutineScope(Dispatchers.IO)
    
    // Lazy initialize the database with migration strategy
    val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "meeting_notes_database"
        )
        .addMigrations(MIGRATION_1_2)
        // Fallback to destructive migration only in development
        .fallbackToDestructiveMigration()
        .build()
    }

    // Lazy initialize the repository
    val repository by lazy {
        MeetingNoteRepository(database.meetingNoteDao())
    }
    
    // Lazy initialize the preferences manager
    val preferencesManager by lazy {
        PreferencesManager(applicationContext)
    }
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize the API key
        // preferencesManager.initializeWithApiKey("") // User must provide their own Hugging Face API key here
        applicationScope.launch {
            preferencesManager.initializeWithApiKey("REDACTED_HF_KEY")
        }
    }
} 