package com.proofalarm.domain.verification

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ImageLabelingVerifier @Inject constructor(@ApplicationContext private val context: Context) {
    suspend fun verify(request: VerificationRequest, activity: ActivityLabels): VerificationResult {
        if (!request.hasValidConfidenceThreshold()) return VerificationResult(VerificationStatus.ERROR, details = "Confidence threshold must be between 0% and 100%.")
        if (request.mediaType != "PHOTO") return VerificationResult(VerificationStatus.INVALID_MEDIA, details = "This activity needs a photo.")
        val file = File(request.mediaPath)
        if (!file.isFile || file.length() == 0L) return VerificationResult(VerificationStatus.INVALID_MEDIA, details = "The proof photo is missing or empty.")
        val labeler: ImageLabeler = ImageLabeling.getClient(
            ImageLabelerOptions.Builder().setConfidenceThreshold(0.15f).build()
        )
        return try {
            val labels = labeler.process(InputImage.fromFilePath(context, Uri.fromFile(file))).awaitResult()
            val matched = labels.map { it.text.lowercase() to it.confidence }.filter { (text, _) -> activity.matches(text) }
            val best = matched.maxByOrNull { it.second }
            when {
                best == null -> VerificationResult(VerificationStatus.REJECTED, details = activity.notFoundMessage)
                best.second < request.confidenceThreshold -> VerificationResult(
                    VerificationStatus.LOW_CONFIDENCE,
                    confidence = best.second,
                    details = "The model noticed ${best.first}, but confidence was below ${(request.confidenceThreshold * 100).toInt()}%. Retake the photo in clear lighting."
                )
                else -> VerificationResult(VerificationStatus.VERIFIED, best.second, details = activity.verifiedMessage(best.first))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            VerificationResult(VerificationStatus.ERROR, details = "On-device image recognition failed: ${error.message ?: "unknown error"}. The alarm remains active.")
        } finally {
            labeler.close()
        }
    }
}

enum class ActivityLabels(
    private val accepted: Set<String>,
    val notFoundMessage: String,
    private val success: (String) -> String
) {
    FOOD(setOf("food", "dish", "meal", "cuisine", "fruit", "vegetable"), "No food label was detected. Retake a clear photo of the meal.", { "Food label '$it' recognized in the photo." }),
    GYM(setOf("gym", "fitness", "exercise equipment", "dumbbell", "barbell", "weight training", "sports equipment"), "No gym or workout equipment label was detected. The photo cannot confirm gym attendance.", { "Workout label '$it' recognized. This photo does not confirm physical gym attendance." }),
    STUDY(setOf("book", "notebook", "laptop", "computer", "desk", "writing", "stationery"), "No study material label was detected. Retake a clear photo of your study setup.", { "Study setup label '$it' recognized in the photo." });

    fun matches(label: String): Boolean = label in accepted
    fun verifiedMessage(label: String): String = success(label)
}

class FoodVerification @Inject constructor(private val labeler: ImageLabelingVerifier) : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = labeler.verify(request, ActivityLabels.FOOD)
}

class GymVerification @Inject constructor(private val labeler: ImageLabelingVerifier) : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = labeler.verify(request, ActivityLabels.GYM)
}

class StudyVerification @Inject constructor(private val labeler: ImageLabelingVerifier) : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = labeler.verify(request, ActivityLabels.STUDY)
}

internal suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
    kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
        addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }

