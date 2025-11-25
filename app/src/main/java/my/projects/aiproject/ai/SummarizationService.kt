package my.projects.aiproject.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import my.projects.aiproject.MeetingNotesApplication
import my.projects.aiproject.util.NetworkUtil
import my.projects.aiproject.util.PreferencesManager
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Service for generating AI summaries of meeting transcriptions
 * using Hugging Face Inference API
 */
class SummarizationService(private val context: Context) {
    private val TAG = "SummarizationService"

    // Get preferences manager to access API key
    private val preferencesManager: PreferencesManager by lazy {
        (context.applicationContext as? MeetingNotesApplication)?.preferencesManager
            ?: PreferencesManager(context)
    }

    // OkHttp client for API requests
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // State for the summarization process
    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing = _isSummarizing.asStateFlow()

    private val _currentProgress = MutableStateFlow(0f)
    val currentProgress = _currentProgress.asStateFlow()

    /**
     * Generate a summary from the provided meeting transcription
     * using Hugging Face Inference API.
     */
    suspend fun generateSummary(
        transcription: String,
        apiKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            _isSummarizing.value = true
            _currentProgress.value = 0.1f

            // Use provided API key or get from preferences
            val key = apiKey ?: preferencesManager.huggingFaceApiKey
            Log.d(TAG, "Using Hugging Face API key: $key")
            
            // Check if we should use online services
            val shouldUseOnline = NetworkUtil.isNetworkAvailable(context)
            if (!shouldUseOnline) {
                _isSummarizing.value = false
                return@withContext Result.failure(Exception("No internet connection. Please connect to the internet to use AI summarization."))
            }
            // If no API key is provided or transcription is too short, return error
            if (key.isEmpty()) {
                _isSummarizing.value = false
                return@withContext Result.failure(Exception("No Hugging Face API key provided. Please set your API key in settings."))
            }
            if (transcription.length < 100) {
                _isSummarizing.value = false
                return@withContext Result.failure(Exception("Transcription is too short for summarization. Please record a longer message."))
            }

            // Create the JSON payload
            val jsonRequest = JSONObject().apply {
                put("inputs", transcription)
                put("parameters", JSONObject().apply {
                    put("max_length", 250)
                    put("min_length", 50)
                    put("do_sample", false)
                })
            }.toString()

            _currentProgress.value = 0.3f

            // The Hugging Face model for summarization
            val url = "https://api-inference.huggingface.co/models/facebook/bart-large-cnn"

            val mediaType = "application/json".toMediaTypeOrNull()
            val requestBody = jsonRequest.toRequestBody(mediaType)

            // Create the request with the API key in the header
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Authorization", "Bearer $key")
                .build()

            _currentProgress.value = 0.5f

            try {
                // Execute the request
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "API request failed: ${response.code}")
                        _currentProgress.value = 0.0f
                        _isSummarizing.value = false
                        return@withContext Result.failure(Exception("Failed to get summary from Hugging Face API. Code: ${response.code}"))
                    }

                    _currentProgress.value = 0.8f

                    val responseBody = response.body?.string() ?: ""

                    // Parse the response
                    try {
                        val jsonArray = org.json.JSONArray(responseBody)
                        _currentProgress.value = 1.0f
                        _isSummarizing.value = false

                        // Extract the summary text from the first object in the array
                        val summary = jsonArray.getJSONObject(0)
                            .optString("summary_text", "")
                            .trim()

                        // Format the summary into bullet points
                        val formattedSummary = formatSummaryAsBulletPoints(summary)

                        return@withContext Result.success(formattedSummary)
                    } catch (e: Exception) {
                        _isSummarizing.value = false
                        Log.e(TAG, "Failed to parse API response: ${e.message}")
                        return@withContext Result.failure(Exception("Failed to parse summary from Hugging Face API."))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error calling API: ${e.message}")
                _isSummarizing.value = false
                return@withContext Result.failure(Exception("Error calling Hugging Face API: ${e.message}"))
            }
        } catch (e: Exception) {
            _isSummarizing.value = false
            Log.e(TAG, "Error generating summary: ${e.message}")
            return@withContext Result.failure(e)
        }
    }

    /**
     * Format a paragraph summary as bullet points
     */
    private fun formatSummaryAsBulletPoints(summary: String): String {
        // Split by sentences and format as bullet points
        return summary.split(Regex("[.!?]"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n") { "• $it" }
    }

    /**
     * Generate a cached model for offline use
     * In a real app, this would download and save a TFLite model
     */
    suspend fun cacheModelForOfflineUse(): Boolean = withContext(Dispatchers.IO) {
        // This would download and save a TFLite model for offline summarization
        // For simplicity, we'll just return true in this example
        return@withContext true
    }
}