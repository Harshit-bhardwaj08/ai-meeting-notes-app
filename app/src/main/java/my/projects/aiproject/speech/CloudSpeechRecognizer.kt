package my.projects.aiproject.speech

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.*
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import java.security.Signature
import java.security.interfaces.RSAPrivateKey
import java.text.SimpleDateFormat

class CloudSpeechRecognizer(private val context: Context) {
    private val TAG = "CloudSpeechRecognizer"
    private val client = OkHttpClient()

    suspend fun recognizeAudio(audioData: ByteArray): String? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Sending audio data of size: ${audioData.size}")
            // 1. Read service account JSON
            val credentialsStream = context.assets.open("speech-to-text-key.json")
            val credentialsJson = credentialsStream.bufferedReader().use { it.readText() }
            val credentials = JSONObject(credentialsJson)
            val clientEmail = credentials.getString("client_email")
            val privateKeyPem = credentials.getString("private_key")
            val projectId = credentials.getString("project_id")

            // 2. Generate JWT
            val jwt = createJwt(clientEmail, privateKeyPem)
            // 3. Exchange JWT for access token
            val accessToken = fetchAccessToken(jwt)
            if (accessToken == null) {
                Log.e(TAG, "Failed to fetch access token")
                return@withContext null
            }

            // 4. Prepare REST API request for longrunningrecognize
            val audioBase64 = Base64.encodeToString(audioData, Base64.NO_WRAP)
            val json = JSONObject().apply {
                put("config", JSONObject().apply {
                    put("encoding", "LINEAR16")
                    put("sampleRateHertz", 16000)
                    put("languageCode", "en-US")
                })
                put("audio", JSONObject().apply {
                    put("content", audioBase64)
                })
            }
            val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
            val request = Request.Builder()
                .url("https://speech.googleapis.com/v1/speech:longrunningrecognize")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(requestBody)
                .build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                Log.e(TAG, "API request failed: ${response.code}\n$responseBody")
                return@withContext null
            }
            val operationName = JSONObject(responseBody).optString("name")
            if (operationName.isBlank()) {
                Log.e(TAG, "No operation name returned from longrunningrecognize")
                return@withContext null
            }

            // 5. Poll for the result
            var isDone = false
            var transcript: String? = null
            while (!isDone) {
                Thread.sleep(2000) // Wait 2 seconds between polls
                val pollRequest = Request.Builder()
                    .url("https://speech.googleapis.com/v1/operations/$operationName")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                val pollResponse = client.newCall(pollRequest).execute()
                val pollBody = pollResponse.body?.string() ?: ""
                val pollJson = JSONObject(pollBody)
                isDone = pollJson.optBoolean("done", false)
                if (isDone) {
                    val results = pollJson.optJSONObject("response")
                        ?.optJSONArray("results") ?: JSONArray()
                    val fullTranscript = StringBuilder()
                    for (i in 0 until results.length()) {
                        val alternatives = results.getJSONObject(i).optJSONArray("alternatives") ?: JSONArray()
                        if (alternatives.length() > 0) {
                            val t = alternatives.getJSONObject(0).optString("transcript", "")
                            if (t.isNotBlank()) {
                                if (fullTranscript.isNotEmpty()) fullTranscript.append(" ")
                                fullTranscript.append(t)
                            }
                        }
                    }
                    transcript = fullTranscript.toString().trim()
                }
            }
            if (transcript.isNullOrBlank()) return@withContext null
            Log.d(TAG, "Transcription result: $transcript")
            transcript
        } catch (e: Exception) {
            Log.e(TAG, "Recognition failed: ${e.message}", e)
            null
        }
    }

    // Helper: Create JWT for Google OAuth2 Service Account
    private fun createJwt(clientEmail: String, privateKeyPem: String): String {
        val header = JSONObject().apply {
            put("alg", "RS256")
            put("typ", "JWT")
        }
        val now = System.currentTimeMillis() / 1000
        val claimSet = JSONObject().apply {
            put("iss", clientEmail)
            put("scope", "https://www.googleapis.com/auth/cloud-platform")
            put("aud", "https://oauth2.googleapis.com/token")
            put("iat", now)
            put("exp", now + 3600)
        }
        val headerBase64 = Base64.encodeToString(header.toString().toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val claimSetBase64 = Base64.encodeToString(claimSet.toString().toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val signatureInput = "$headerBase64.$claimSetBase64"
        val signature = signWithRsa(privateKeyPem, signatureInput)
        val signatureBase64 = Base64.encodeToString(signature, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$headerBase64.$claimSetBase64.$signatureBase64"
    }

    // Helper: Sign JWT with RSA private key
    private fun signWithRsa(privateKeyPem: String, data: String): ByteArray {
        val privateKey = getPrivateKeyFromPem(privateKeyPem)
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(privateKey)
        signature.update(data.toByteArray())
        return signature.sign()
    }

    // Helper: Parse PEM to PrivateKey
    private fun getPrivateKeyFromPem(pem: String): PrivateKey {
        val privateKeyPEM = pem.replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\n", "")
            .replace("\r", "")
        val encoded = Base64.decode(privateKeyPEM, Base64.DEFAULT)
        val keySpec = PKCS8EncodedKeySpec(encoded)
        val kf = KeyFactory.getInstance("RSA")
        return kf.generatePrivate(keySpec)
    }

    // Helper: Exchange JWT for access token
    private fun fetchAccessToken(jwt: String): String? {
        val client = OkHttpClient()
        val body = "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=$jwt"
            .toRequestBody("application/x-www-form-urlencoded".toMediaTypeOrNull())
        val request = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string() ?: return null
            if (!response.isSuccessful) return null
            val json = JSONObject(responseBody)
            return json.optString("access_token", null)
        }
    }
} 