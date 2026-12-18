package com.mega.blackoutbuddy.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Minimal Claude Messages API client over OkHttp (raw HTTP). Key comes from BuildConfig, never committed. */
class AnthropicClient(private val apiKey: String, private val model: String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    val hasKey: Boolean get() = apiKey.isNotBlank()

    sealed interface Result {
        data class Text(val text: String, val raw: String) : Result
        data class Failed(val why: String, val raw: String) : Result
    }

    suspend fun complete(system: String, user: String, schema: JSONObject): Result = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 4000)
            .put("system", system)
            .put("output_config", JSONObject()
                .put("effort", "low")
                .put("format", JSONObject().put("type", "json_schema").put("schema", schema)))
            .put("fallbacks", "default")
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))

        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2026-10-21")
            .header("anthropic-beta", "server-side-fallback-2026-07-01")
            .header("content-type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        try {
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.Failed("HTTP ${resp.code}", raw)
                val json = JSONObject(raw)
                if (json.optString("stop_reason") == "refusal") return@withContext Result.Failed("refusal", raw)
                val content = json.optJSONArray("content") ?: JSONArray()
                val text = buildString {
                    for (i in 0 until content.length()) {
                        val block = content.getJSONObject(i)
                        if (block.optString("type") == "text") append(block.optString("text"))
                    }
                }
                if (text.isBlank()) Result.Failed("empty answer", raw) else Result.Text(text, raw)
            }
        } catch (e: Exception) {
            Result.Failed(e.javaClass.simpleName + ": " + (e.message ?: ""), "")
        }
    }
}
