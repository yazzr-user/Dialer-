package com.example.sonicdialer.ai

import com.example.sonicdialer.data.model.AiProviderOption
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.theme.SonicThemeConfig
import com.example.sonicdialer.theme.ThemeJsonSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

data class AiRequestSpec(
  val endpointUrl: String,
  val headers: Map<String, String>,
  val bodyJson: String
)

data class AiCallResult(
  val success: Boolean,
  val text: String = "",
  val errorMessage: String? = null,
  val httpStatus: Int = 0,
  val latencyMs: Long = 0L,
  val estimatedTokens: Int = 0
)

data class VisionSupportStatus(
  val supported: Boolean,
  val reason: String
)

object VisionCapabilityResolver {
  private val TEXT_ONLY_PREFIXES = listOf(
    "deepseek", "llama-3.1", "llama-3.3", "llama3", "mistral-7b", "mixtral",
    "gemma", "phi-3", "phi-4", "gpt-3.5", "claude-2", "o1-mini", "o3-mini", "o3-low"
  )
  private val VISION_KEYWORDS = listOf(
    "gemini", "4o", "gpt-4-turbo", "gpt-4.1", "gpt-4.5", "vision", "-vl", "vl-",
    "claude-3", "claude-4", "sonnet", "opus", "haiku", "pixtral", "llava", "llama-4"
  )

  fun check(provider: AiProviderOption, model: String): VisionSupportStatus {
    val cleanModel = model.trim().ifBlank { provider.defaultModel }.lowercase()
    if (provider == AiProviderOption.GEMINI) {
      return if (cleanModel.startsWith("gemini")) {
        VisionSupportStatus(true, "Gemini multimodal vision supported ($cleanModel).")
      } else {
        VisionSupportStatus(false, "Model '$cleanModel' does not support Gemini image input. Use offline palette extraction or switch to a Gemini vision model.")
      }
    }

    val isQwenTextOnly = cleanModel.contains("qwen") &&
      !cleanModel.contains("vl") &&
      !cleanModel.contains("vision")
    val isKnownTextOnly = isQwenTextOnly || TEXT_ONLY_PREFIXES.any { cleanModel.contains(it) }
    if (isKnownTextOnly && !cleanModel.contains("vision") && !cleanModel.contains("-vl")) {
      return VisionSupportStatus(
        false,
        "Selected model '$cleanModel' does not support image/vision input. Using offline palette extraction instead."
      )
    }

    if (VISION_KEYWORDS.any { cleanModel.contains(it) }) {
      return VisionSupportStatus(true, "Vision input supported ($cleanModel).")
    }

    return VisionSupportStatus(
      false,
      "Model '$cleanModel' may be text-only and does not advertise vision support. Select a vision model (e.g. gemini-2.0-flash, gpt-4o-mini, claude-3.5-sonnet) or use Offline Local Palette."
    )
  }
}

class AiProviderAdapter(private val credentialStore: SecureCredentialStore) {

  suspend fun testConnection(settings: SonicSettings): AiCallResult {
    return executeChat(
      settings = settings,
      systemPrompt = "You are a connectivity check endpoint.",
      userPrompt = "Reply with OK and nothing else.",
      maxTokensOverride = 16
    )
  }

  suspend fun askAssistant(
    settings: SonicSettings,
    userPrompt: String,
    contextSummary: String
  ): AiCallResult {
    val systemPrompt = buildString {
      append("You are Sonic AI Assistant inside Sonic AI Dialer. ")
      append("Respond clearly in the user's language (English, Tamil, or Tanglish). ")
      append("Language preference: ${settings.aiPreferredLanguage.label}. ")
      append("Never invent call history, contacts, or facts outside provided context. ")
      append("Keep responses concise and practical for a phone dialer screen.")
      if (contextSummary.isNotBlank()) {
        append("\nContext:\n$contextSummary")
      }
    }
    return executeChat(settings = settings, systemPrompt = systemPrompt, userPrompt = userPrompt)
  }

  suspend fun generateThemeFromImage(
    settings: SonicSettings,
    base64Jpeg: String,
    preferDark: Boolean
  ): Result<SonicThemeConfig> {
    val activeModel = settings.aiModel.ifBlank { settings.aiProvider.defaultModel }
    val visionStatus = VisionCapabilityResolver.check(settings.aiProvider, activeModel)
    if (!visionStatus.supported) {
      return Result.failure(IllegalStateException(visionStatus.reason))
    }
    val prompt = buildString {
      append("Analyze the image colors and output ONLY valid JSON matching SonicThemeConfig v1: ")
      append("{\"schemaVersion\":1,\"id\":\"ai_photo_theme\",\"name\":\"Photo Studio\",\"isDark\":$preferDark,")
      append("\"primaryColor\":\"#RRGGBB\",\"secondaryColor\":\"#RRGGBB\",\"accentColor\":\"#RRGGBB\",")
      append("\"backgroundColor\":\"#RRGGBB\",\"surfaceColor\":\"#RRGGBB\",\"elevatedSurfaceColor\":\"#RRGGBB\",")
      append("\"dividerColor\":\"#RRGGBB\",\"textPrimary\":\"#RRGGBB\",\"textSecondary\":\"#RRGGBB\",")
      append("\"callButtonColor\":\"#00C853\",\"declineButtonColor\":\"#D32F2F\",\"dialpadButtonColor\":\"#RRGGBB\",")
      append("\"dialpadTextColor\":\"#RRGGBB\",\"dynamicIslandBg\":\"#RRGGBB\",\"dynamicIslandAccent\":\"#RRGGBB\",")
      append("\"dynamicIslandCornerRadiusDp\":28,\"dynamicIslandAlpha\":0.95,\"cornerRadiusDp\":18,\"cardAlpha\":1.0,")
      append("\"dialpadShapeStyle\":\"CIRCLE\",\"gradientEnabled\":true,\"gradientStart\":\"#RRGGBB\",\"gradientEnd\":\"#RRGGBB\",")
      append("\"sourceLabel\":\"AI Vision\"}. Ensure high readable text contrast.")
    }
    val res = executeChat(
      settings = settings,
      systemPrompt = "You output ONLY raw JSON with no markdown fences.",
      userPrompt = prompt,
      imageBase64Jpeg = base64Jpeg,
      maxTokensOverride = 650
    )
    if (!res.success) {
      return Result.failure(IllegalStateException(res.errorMessage ?: "AI theme generation failed."))
    }
    val cleanedJson = extractJsonObject(res.text)
    return ThemeJsonSerializer.fromJson(cleanedJson).map {
      it.copy(isBuiltIn = false, sourceLabel = "AI Photo (${settings.aiProvider.label})".take(32))
    }
  }

  suspend fun summarizeCallNotes(
    settings: SonicSettings,
    contactLabel: String,
    userNotes: String,
    userTranscript: String
  ): AiCallResult {
    val systemPrompt =
      "Summarize user-provided call notes/transcript accurately. NEVER fabricate details not present. " +
        "Format two clear sections: 'Observed Facts:' (bullet points strictly from input) and 'Suggested Next Steps:' (optional inferred actions clearly labeled as suggestions)."
    val input = buildString {
      append("Contact: $contactLabel\n")
      if (userNotes.isNotBlank()) append("User Notes:\n$userNotes\n")
      if (userTranscript.isNotBlank()) append("Authorized Transcript:\n$userTranscript\n")
    }
    return executeChat(settings = settings, systemPrompt = systemPrompt, userPrompt = input)
  }

  private suspend fun executeChat(
    settings: SonicSettings,
    systemPrompt: String,
    userPrompt: String,
    imageBase64Jpeg: String? = null,
    maxTokensOverride: Int? = null
  ): AiCallResult = withContext(Dispatchers.IO) {
    if (!settings.aiEnabled) {
      return@withContext AiCallResult(
        success = false,
        errorMessage = "Online AI is disabled in AI Settings."
      )
    }
    val apiKey = credentialStore.getApiKey(settings.aiProvider)
    if (apiKey.isNullOrBlank()) {
      return@withContext AiCallResult(
        success = false,
        errorMessage = "No API key stored for ${settings.aiProvider.label}. Configure it in AI Settings."
      )
    }
    val spec = runCatching {
      buildRequestSpec(
        provider = settings.aiProvider,
        baseUrl = settings.aiBaseUrl.ifBlank { settings.aiProvider.defaultBaseUrl },
        model = settings.aiModel.ifBlank { settings.aiProvider.defaultModel },
        apiKey = apiKey,
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        temperature = settings.aiTemperature,
        maxTokens = maxTokensOverride ?: settings.aiMaxTokens,
        imageBase64Jpeg = imageBase64Jpeg
      )
    }.getOrElse { err ->
      return@withContext AiCallResult(success = false, errorMessage = err.message ?: "Invalid AI configuration.")
    }

    var attempt = 0
    val startMs = System.currentTimeMillis()
    while (attempt < 2) {
      attempt++
      var conn: HttpURLConnection? = null
      try {
        conn = (URL(spec.endpointUrl).openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 10_000
          readTimeout = 25_000
          doOutput = true
          spec.headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        conn.outputStream.use { os ->
          os.write(spec.bodyJson.toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        val rawBody = (if (code in 200..299) conn.inputStream else conn.errorStream)
          ?.bufferedReader()
          ?.use { it.readText() }
          .orEmpty()

        val elapsed = System.currentTimeMillis() - startMs
        if (code in 200..299) {
          val parsedText = parseResponseText(settings.aiProvider, rawBody)
          if (parsedText.isNullOrBlank()) {
            return@withContext AiCallResult(
              success = false,
              httpStatus = code,
              latencyMs = elapsed,
              errorMessage = "Provider returned HTTP $code with an empty message."
            )
          }
          val approxTokens = ((userPrompt.length + parsedText.length) / 4).coerceAtLeast(1)
          return@withContext AiCallResult(
            success = true,
            text = parsedText.trim(),
            httpStatus = code,
            latencyMs = elapsed,
            estimatedTokens = approxTokens
          )
        }

        if (code in 500..599 && attempt < 2) {
          continue
        }
        val friendlyErr = when (code) {
          401, 403 -> "Authentication failed (HTTP $code). Check your ${settings.aiProvider.label} API key."
          429 -> "Rate limit reached (HTTP 429) for ${settings.aiProvider.label}. Try again shortly or use offline mode."
          else -> "Provider HTTP $code: ${extractErrorDetail(rawBody)}"
        }
        return@withContext AiCallResult(
          success = false,
          httpStatus = code,
          latencyMs = elapsed,
          errorMessage = friendlyErr
        )
      } catch (_: SocketTimeoutException) {
        if (attempt < 2) continue
        return@withContext AiCallResult(
          success = false,
          latencyMs = System.currentTimeMillis() - startMs,
          errorMessage = "Request to ${settings.aiProvider.label} timed out."
        )
      } catch (e: Exception) {
        return@withContext AiCallResult(
          success = false,
          latencyMs = System.currentTimeMillis() - startMs,
          errorMessage = "Network error: ${e.message ?: "offline"}"
        )
      } finally {
        conn?.disconnect()
      }
    }
    AiCallResult(success = false, errorMessage = "AI request failed after retry.")
  }

  companion object {
    fun buildRequestSpec(
      provider: AiProviderOption,
      baseUrl: String,
      model: String,
      apiKey: String,
      systemPrompt: String,
      userPrompt: String,
      temperature: Float = 0.3f,
      maxTokens: Int = 600,
      imageBase64Jpeg: String? = null
    ): AiRequestSpec {
      val cleanBase = baseUrl.trim().trimEnd('/')
      require(cleanBase.startsWith("https://", ignoreCase = true)) {
        "AI provider Base URL must use HTTPS."
      }
      val cleanModel = model.trim().ifBlank { provider.defaultModel }
      val clampedTemp = temperature.coerceIn(0f, 1.5f).toDouble()
      val clampedMax = maxTokens.coerceIn(16, 4096)

      return when (provider) {
        AiProviderOption.GEMINI -> {
          val url = if (cleanBase.contains(":generateContent")) {
            cleanBase
          } else {
            "$cleanBase/models/$cleanModel:generateContent"
          }
          val parts = JSONArray().apply {
            put(JSONObject().put("text", userPrompt))
            if (!imageBase64Jpeg.isNullOrBlank()) {
              put(
                JSONObject().put(
                  "inlineData",
                  JSONObject()
                    .put("mimeType", "image/jpeg")
                    .put("data", imageBase64Jpeg)
                )
              )
            }
          }
          val body = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
              put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
              )
            }
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            put(
              "generationConfig",
              JSONObject()
                .put("temperature", clampedTemp)
                .put("maxOutputTokens", clampedMax)
            )
          }
          AiRequestSpec(
            endpointUrl = url,
            headers = mapOf(
              "Content-Type" to "application/json",
              "x-goog-api-key" to apiKey
            ),
            bodyJson = body.toString()
          )
        }

        AiProviderOption.OPENROUTER,
        AiProviderOption.OPENAI_COMPATIBLE,
        AiProviderOption.CUSTOM -> {
          val url = if (cleanBase.endsWith("/chat/completions")) {
            cleanBase
          } else {
            "$cleanBase/chat/completions"
          }
          val messages = JSONArray().apply {
            if (systemPrompt.isNotBlank()) {
              put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            if (imageBase64Jpeg.isNullOrBlank()) {
              put(JSONObject().put("role", "user").put("content", userPrompt))
            } else {
              val contentArr = JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", userPrompt))
                put(
                  JSONObject()
                    .put("type", "image_url")
                    .put(
                      "image_url",
                      JSONObject().put("url", "data:image/jpeg;base64,$imageBase64Jpeg")
                    )
                )
              }
              put(JSONObject().put("role", "user").put("content", contentArr))
            }
          }
          val body = JSONObject().apply {
            put("model", cleanModel)
            put("messages", messages)
            put("temperature", clampedTemp)
            put("max_tokens", clampedMax)
          }
          val headers = LinkedHashMap<String, String>().apply {
            put("Content-Type", "application/json")
            put("Authorization", "Bearer $apiKey")
            if (provider == AiProviderOption.OPENROUTER) {
              put("HTTP-Referer", "https://sonicdialer.app")
              put("X-Title", "Sonic AI Dialer")
            }
          }
          AiRequestSpec(endpointUrl = url, headers = headers, bodyJson = body.toString())
        }
      }
    }

    fun parseResponseText(provider: AiProviderOption, rawJson: String): String? {
      if (rawJson.isBlank()) return null
      return runCatching {
        val root = JSONObject(rawJson)
        when (provider) {
          AiProviderOption.GEMINI -> {
            val candidates = root.optJSONArray("candidates") ?: return null
            val first = candidates.optJSONObject(0) ?: return null
            val content = first.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            buildString {
              for (i in 0 until parts.length()) {
                val txt = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (txt.isNotBlank()) append(txt)
              }
            }
          }
          else -> {
            val choices = root.optJSONArray("choices") ?: return null
            val first = choices.optJSONObject(0) ?: return null
            first.optJSONObject("message")?.optString("content", null)
          }
        }
      }.getOrNull()
    }

    fun extractErrorDetail(rawJson: String): String {
      return runCatching {
        val root = JSONObject(rawJson)
        root.optJSONObject("error")?.optString("message")?.take(140)
          ?: root.optString("message").take(140).ifBlank { "Unexpected response" }
      }.getOrDefault(rawJson.take(120).ifBlank { "Unexpected response" })
    }

    fun extractJsonObject(raw: String): String {
      val trimmed = raw.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
      val start = trimmed.indexOf('{')
      val end = trimmed.lastIndexOf('}')
      return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
  }
}
