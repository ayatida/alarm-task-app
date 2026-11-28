package com.adishra.alarmtask.verify

import android.util.Base64
import com.adishra.alarmtask.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class VerifyResult(val performed: Boolean, val confidence: Double, val reason: String)

/** Talks to your own small backend (see /backend). The AI key never lives inside the app. */
object VerifyApi {
    val isConfigured: Boolean get() = BuildConfig.VERIFY_API_URL.isNotBlank()

    suspend fun verify(task: String, references: List<ByteArray>, frames: List<ByteArray>): VerifyResult? =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("task", task)
                .put("references", JSONArray(references.map { b64(it) }))
                .put("frames", JSONArray(frames.map { b64(it) }))
            val (code, text) = post("/verify", body) ?: return@withContext null
            if (code !in 200..299) return@withContext null
            try {
                val j = JSONObject(text)
                VerifyResult(j.getBoolean("performed"), j.optDouble("confidence", 0.0), j.optString("reason", ""))
            } catch (e: Exception) {
                null
            }
        }

    suspend fun notify(toEmail: String, toName: String, subject: String, message: String): Boolean =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("to_email", toEmail).put("to_name", toName).put("subject", subject).put("message", message)
            (post("/notify", body)?.first ?: 0) in 200..299
        }

    private fun b64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun post(path: String, body: JSONObject): Pair<Int, String>? = try {
        val conn = (URL(BuildConfig.VERIFY_API_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-App-Token", BuildConfig.APP_TOKEN)
        }
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        code to text
    } catch (e: Exception) {
        null
    }
}
