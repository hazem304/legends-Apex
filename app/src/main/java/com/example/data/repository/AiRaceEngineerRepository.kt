package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiRaceEngineer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

enum class ConceptResolution(val label: String, val imageSize: ImageSize) {
    RES_1K("1K", ImageSize.SIZE_1K),
    RES_2K("2K", ImageSize.SIZE_2K),
    RES_4K("4K", ImageSize.SIZE_4K)
}

class AiRaceEngineerRepository {
    private val raceEngineerSystem = content {
        text(
            "أنت كبير مهندسي السباقات في لعبة أسفلت الأسطورة (Asphalt & Need for Speed). " +
                "أجب باللغة العربية الاحترافية والمختصرة والواضحة مع نقاط عملية لضبط السيارات الخارقة الحقيقية " +
                "(Bugatti, Koenigsegg, Pagani, Ferrari, Porsche, BMW M3 GTR) وتكتيكات الدريفت والنيترو وShockwave."
        )
    }

    private val deepTuningModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = raceEngineerSystem
        )
    }

    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = raceEngineerSystem
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = raceEngineerSystem
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamEngineeringAdvice(prompt: String, deepThinking: Boolean): Flow<String> = flow {
        val primary = if (deepThinking) deepTuningModel else generalModel
        val accumulated = StringBuilder()
        runWithFallback(primary) { model ->
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("لم يُرجِع النموذج نصاً. حاول مرة أخرى.")
        }
    }

    suspend fun quickRadioTip(carName: String, trackName: String, eventMode: String): Result<String> {
        return try {
            val prompt = "أعطني نصيحة لاسلكي حماسية قصيرة جداً (جملتان فقط) لقيادة $carName على حلبة $trackName في نمط $eventMode."
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                fallbackModel.generateContent(prompt).text
            }
            if (!text.isNullOrBlank()) Result.success(text.trim())
            else Result.failure(IllegalStateException("رد فارغ من مهندس السباق"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick radio tip failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateHypercarConcept(
        prompt: String,
        resolution: ConceptResolution
    ): Result<Bitmap> {
        return try {
            val model = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = ImageConfig.builder()
                        .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                        .setImageSize(resolution.imageSize)
                        .build()
                }
            )
            val fullPrompt = "Photorealistic Unreal Engine 5 automotive studio render, extreme clearcoat reflections, " +
                "aggressive aerodynamic carbon fiber hypercar, volumetric lighting, ACES filmic tone mapping: $prompt"
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = model.generateContent(fullPrompt)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) Result.success(bitmap)
            else Result.failure(IllegalStateException("لم يتم إرجاع صورة من النموذج"))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Concept image timed out", e)
            Result.failure(Exception("انتهت مهلة توليد الصورة (60 ثانية). حاول مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Concept image failed", e)
            Result.failure(e)
        }
    }
}
