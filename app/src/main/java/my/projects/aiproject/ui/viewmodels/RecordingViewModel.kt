package my.projects.aiproject.ui.viewmodels

import android.Manifest
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import my.projects.aiproject.speech.CloudSpeechRecognizer
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import my.projects.aiproject.util.NetworkUtil
import android.widget.Toast
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class RecordingViewModel(private val context: Context) : ViewModel() {
    private val cloudSpeechRecognizer = CloudSpeechRecognizer(context)

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _elapsedTime = MutableStateFlow(0L)
    val elapsedTime: StateFlow<Long> = _elapsedTime.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _transcription = MutableStateFlow("")
    val displayTranscription: StateFlow<String> = _transcription.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var recordingJob: kotlinx.coroutines.Job? = null
    private val sampleRate = 16000
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startRecording() {
        // Check permission before starting
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            Log.e("RecordingViewModel", "RECORD_AUDIO permission not granted!")
            Toast.makeText(context, "Microphone permission not granted!", Toast.LENGTH_LONG).show()
            _error.value = "Microphone permission not granted!"
            return
        }
        Log.d("RecordingViewModel", "Starting recording...")
        Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
        _recordingState.value = RecordingState.Recording
        resetTimer()
        startTimer()
        _transcription.value = ""
        _error.value = null
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        Log.d("RecordingViewModel", "AudioRecord state: ${audioRecord?.state}")
        audioRecord?.startRecording()
        recordingJob = viewModelScope.launch(Dispatchers.IO) {
            val audioData = mutableListOf<Byte>()
            val buffer = ByteArray(bufferSize)
            try {
                while (_recordingState.value == RecordingState.Recording) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        audioData.addAll(buffer.take(read))
                    }
                }
                try {
                    if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord?.stop()
                    }
                } catch (e: Exception) {
                    Log.e("RecordingViewModel", "Error stopping AudioRecord: ", e)
                }
                try {
                    audioRecord?.release()
                } catch (e: Exception) {
                    Log.e("RecordingViewModel", "Error releasing AudioRecord: ", e)
                }
                audioRecord = null
                if (audioData.isEmpty()) {
                    Log.e("RecordingViewModel", "No audio data recorded!")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Audio data size: 0", Toast.LENGTH_LONG).show()
                        _error.value = "No audio data recorded. Please try again."
                        _recordingState.value = RecordingState.Finished
                    }
                    return@launch
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Audio data size: ${audioData.size}", Toast.LENGTH_LONG).show()
                }
                if (!NetworkUtil.isNetworkAvailable(context)) {
                    withContext(Dispatchers.Main) {
                        _error.value = "No internet connection. Please connect to the internet to use cloud speech recognition."
                        Toast.makeText(context, "No internet connection!", Toast.LENGTH_LONG).show()
                        _recordingState.value = RecordingState.Finished
                    }
                    return@launch
                }
                val audioBytes = audioData.toByteArray()
                Log.d("RecordingViewModel", "Total audio bytes recorded: ${audioBytes.size}")
                withContext(Dispatchers.Main) {
                    _transcription.value = "Transcribing..."
                }
                val result = cloudSpeechRecognizer.recognizeAudio(audioBytes)
                withContext(Dispatchers.Main) {
                    Log.d("RecordingViewModel", "Transcription result: $result")
                    if (result != null && result.isNotBlank()) {
                        _transcription.value = result
                        Toast.makeText(context, "Transcription: $result", Toast.LENGTH_LONG).show()
                        if (result.length < 100) {
                            _error.value = "Transcription is too short for summarization. Please record a longer message."
                            Toast.makeText(context, "Transcription is too short for summarization. Please record a longer message.", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        _error.value = "Cloud recognition failed or returned blank."
                        _transcription.value = ""
                        Toast.makeText(context, "Cloud recognition failed or returned blank.", Toast.LENGTH_LONG).show()
                    }
                    _recordingState.value = RecordingState.Finished
                }
            } catch (e: Exception) {
                Log.e("RecordingViewModel", "Error during recording: ", e)
                withContext(Dispatchers.Main) {
                    _error.value = "Recording failed: ${e.localizedMessage}"
                    Toast.makeText(context, "Recording failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    _recordingState.value = RecordingState.Finished
                }
            }
        }
    }

    fun stopRecording() {
        _recordingState.value = RecordingState.Finished
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord?.stop()
                }
            } catch (e: Exception) {
                Log.e("RecordingViewModel", "Error stopping AudioRecord: ", e)
            }
            try {
                audioRecord?.release()
            } catch (e: Exception) {
                Log.e("RecordingViewModel", "Error releasing AudioRecord: ", e)
            }
            audioRecord = null
        }
    }

    private fun startTimer() = viewModelScope.launch {
        while (recordingState.value == RecordingState.Recording) {
            delay(1000)
            _elapsedTime.update { it + 1 }
        }
    }

    private fun resetTimer() { _elapsedTime.value = 0 }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecordingViewModel(context) as T
        }
    }

    sealed class RecordingState {
        object Idle : RecordingState()
        object Recording : RecordingState()
        object Finished : RecordingState()
    }
}