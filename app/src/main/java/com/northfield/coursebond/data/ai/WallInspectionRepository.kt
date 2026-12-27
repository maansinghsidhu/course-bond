package com.northfield.coursebond.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import kotlin.math.max

class WallInspectionRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun assessWallPhoto(
        photoUri: Uri?,
        wallLabel: String,
    ): Result<WallAssessmentResult> =
        withContext(Dispatchers.IO) {
            if (photoUri == null) {
                return@withContext Result.success(demoAssessment(wallLabel, isBrick = true))
            }

            val bitmap =
                decodeBoundedBitmap(photoUri)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Unable to decode selected masonry photo"),
                    )

            if (FirebaseApp.getApps(context).isEmpty()) {
                bitmap.recycle()
                return@withContext Result.success(demoAssessment(wallLabel, isBrick = true))
            }

            return@withContext runCatching {
                val model =
                    Firebase.ai(backend = GenerativeBackend.googleAI())
                        .generativeModel("gemini-2.5-flash")
                val prompt = buildInspectionPrompt(wallLabel)
                val response =
                    model.generateContent(
                        content {
                            image(bitmap)
                            text(prompt)
                        },
                    )
                bitmap.recycle()
                parseStructuredJson(response.text?.trim().orEmpty(), wallLabel)
            }.recoverCatching {
                bitmap.recycle()
                demoAssessment(wallLabel, isBrick = true).copy(
                    structuralNotes =
                        "Offline/Preview assessment shown (AI service unreachable). " +
                            "Rake joints 5/8\" deep and repoint with Type N lime mortar.",
                )
            }
        }

    fun demoAssessment(
        wallLabel: String,
        isBrick: Boolean,
    ): WallAssessmentResult {
        return if (isBrick) {
            WallAssessmentResult(
                wallLabel = wallLabel.ifBlank { "Sample Brick Elevation" },
                bondPatternDetected = "Running Bond (1/2 offset)",
                unitDimensionDetected = "Modular Brick (7-5/8 × 2-1/4 × 3-5/8\")",
                mortarCondition = "Surface erosion along lower 4 courses (3/8\" joint)",
                repointingSeverity = "Moderate",
                estimatedJointDepthIn = 0.625,
                recommendedMortarType = "Type N (1 : 1 : 6)",
                repointingBagsPer100SqFt = 5,
                structuralNotes =
                    "Rake weathered bed/head joints to 5/8\" depth, pre-wet brick lightly, " +
                        "and tool concave joints with Type N mortar.",
                confidenceLabel = "Offline Demo Preview",
                isDemoFallback = true,
            )
        } else {
            WallAssessmentResult(
                wallLabel = wallLabel.ifBlank { "Sample CMU Wall" },
                bondPatternDetected = "Running Bond CMU",
                unitDimensionDetected = "8\" CMU Block (15-5/8 × 7-5/8 × 7-5/8\")",
                mortarCondition = "Hairline step cracking near control joint",
                repointingSeverity = "Light",
                estimatedJointDepthIn = 0.50,
                recommendedMortarType = "Type S (1 : 0.5 : 4.5)",
                repointingBagsPer100SqFt = 3,
                structuralNotes =
                    "Seal control joint with backer rod and elastomeric sealant; tuckpoint cracked " +
                        "head joints with Type S mortar.",
                confidenceLabel = "Offline Demo Preview",
                isDemoFallback = true,
            )
        }
    }

    private fun buildInspectionPrompt(wallLabel: String): String =
        """
        Analyze this masonry wall photo for a contractor. Return ONLY valid JSON with these exact keys:
        {
          "wallLabel": "$wallLabel",
          "bondPatternDetected": "Running Bond | Stack Bond | Flemish Bond",
          "unitDimensionDetected": "e.g. Modular Brick or 8-inch CMU Block",
          "mortarCondition": "brief condition summary",
          "repointingSeverity": "Sound | Light | Moderate | Severe",
          "estimatedJointDepthIn": 0.625,
          "recommendedMortarType": "Type M | Type S | Type N | Type O",
          "repointingBagsPer100SqFt": 5,
          "structuralNotes": "concise repointing and structural guidance"
        }
        """.trimIndent()

    private fun decodeBoundedBitmap(uri: Uri): Bitmap? {
        val maxBytes = 15 * 1024 * 1024
        val validBytes =
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buffer, 0, read)
                }
                out.toByteArray().takeIf { it.isNotEmpty() }
            }
        return validBytes?.let { data ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            val sampleSize = if (maxDim > 1280) (maxDim / 1280).coerceAtLeast(1) else 1
            BitmapFactory.decodeByteArray(
                data,
                0,
                data.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        }
    }

    private fun parseStructuredJson(
        rawText: String,
        wallLabel: String,
    ): WallAssessmentResult {
        val cleaned =
            rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        val parsed = json.decodeFromString<WallAssessmentResult>(cleaned)
        return parsed.copy(
            wallLabel = parsed.wallLabel.ifBlank { wallLabel },
            confidenceLabel = "Gemini 2.5 Flash",
            isDemoFallback = false,
        )
    }
}
