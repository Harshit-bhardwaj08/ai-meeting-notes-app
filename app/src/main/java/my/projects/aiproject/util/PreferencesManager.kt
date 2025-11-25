package my.projects.aiproject.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PreferencesManager(private val context: Context) {
    
    companion object {
        private const val PREFERENCES_NAME = "ai_meeting_notes_prefs"
        private const val ENCRYPTED_PREFS_NAME = "ai_meeting_notes_secure_prefs"
        
        // Preference keys
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_OFFLINE_MODE = "offline_mode"
        private const val KEY_SUMMARIZATION_LEVEL = "summarization_level"
        private const val KEY_AUTO_EXPORT = "auto_export"
        private const val KEY_SELECTED_LANGUAGE = "selected_language"
        private const val KEY_SPEECH_RECOGNITION_ENGINE = "speech_recognition_engine"
        
        // Secure preference keys
        private const val KEY_HUGGING_FACE_API_KEY = "hugging_face_api_key"
    }
    
    // Regular preferences for non-sensitive data
    private val preferences: SharedPreferences by lazy {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    
    // Encrypted preferences for sensitive data like API keys
    private val encryptedPreferences: SharedPreferences by lazy {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        
        EncryptedSharedPreferences.create(
            ENCRYPTED_PREFS_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    // Theme settings
    var darkTheme: Boolean
        get() = preferences.getBoolean(KEY_DARK_THEME, false)
        set(value) = preferences.edit().putBoolean(KEY_DARK_THEME, value).apply()
    
    // Summarization level (1-3)
    var summarizationLevel: Int
        get() = preferences.getInt(KEY_SUMMARIZATION_LEVEL, 2)
        set(value) = preferences.edit().putInt(KEY_SUMMARIZATION_LEVEL, value).apply()
    
    // Auto export
    var autoExport: Boolean
        get() = preferences.getBoolean(KEY_AUTO_EXPORT, false)
        set(value) = preferences.edit().putBoolean(KEY_AUTO_EXPORT, value).apply()
    
    // Selected language
    var selectedLanguage: String
        get() = preferences.getString(KEY_SELECTED_LANGUAGE, "English") ?: "English"
        set(value) = preferences.edit().putString(KEY_SELECTED_LANGUAGE, value).apply()
    
    // Hugging Face API key (securely stored)
    var huggingFaceApiKey: String
        get() = encryptedPreferences.getString(KEY_HUGGING_FACE_API_KEY, "") ?: ""
        set(value) = encryptedPreferences.edit().putString(KEY_HUGGING_FACE_API_KEY, value).apply()
    
    // Initialize with default API key if provided
    suspend fun initializeWithApiKey(apiKey: String) = withContext(Dispatchers.IO) {
        if (apiKey.isNotEmpty()) {
            huggingFaceApiKey = apiKey
        }
    }
    
    // Clear all preferences
    suspend fun clearAllPreferences() = withContext(Dispatchers.IO) {
        preferences.edit().clear().apply()
        // Don't clear encrypted preferences by default to keep API keys
    }
    
    // Clear secure preferences (API keys) - use with caution
    suspend fun clearSecurePreferences() = withContext(Dispatchers.IO) {
        encryptedPreferences.edit().clear().apply()
    }
} 