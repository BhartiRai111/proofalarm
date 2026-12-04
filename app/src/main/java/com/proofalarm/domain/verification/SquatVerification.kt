package com.proofalarm.domain.verification

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.io.File
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class SquatVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest): VerificationResult {
        if (!request.hasValidConfidenceThreshold()) return result(VerificationStatus.ERROR, "Confidence threshold must be between 0% and 100%.")
        if (request.mediaType != "VIDEO") return result(VerificationStatus.INVALID_MEDIA, "Squat verification requires a video.")
        if (request.requiredCount !in 1..99) return result(VerificationStatus.ERROR, "Set a squat count from 1 to 99.")
        val file = File(request.mediaPath)
        if (!file.isFile || file.length() == 0L) return result(VerificationStatus.INVALID_MEDIA, "The proof video is missing or empty.")
        val retriever = MediaMetadataRetriever()
        var detector: PoseDetector? = null
        try {
            retriever.setDataSource(file.absolutePath)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: return result(VerificationStatus.INVALID_MEDIA, "Could not read the video duration.")
            if (duration !in 1..MAX_DURATION_MS) return result(VerificationStatus.INVALID_MEDIA, "Record a video no longer than 120 seconds.")
            detector = PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
            val counter = SquatCounter()
            var quality = 0f
            var frames = 0
            var time = 0L
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            while (time <= duration && frames < MAX_FRAMES) {
                val bitmap = retriever.getFrameAtTime(time * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST)
                if (bitmap != null) {
                    val rotated = rotate(bitmap, rotation)
                    try {
                        val pose = detector.process(InputImage.fromBitmap(rotated, 0)).await()
                        val observation = listOfNotNull(
                            observe(pose.getPoseLandmark(PoseLandmark.LEFT_HIP), pose.getPoseLandmark(PoseLandmark.LEFT_KNEE), pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE)),
                            observe(pose.getPoseLandmark(PoseLandmark.RIGHT_HIP), pose.getPoseLandmark(PoseLandmark.RIGHT_KNEE), pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE))
                        ).maxByOrNull { it.visibility }
                        if (observation != null && observation.visibility >= MIN_VISIBILITY) {
                            counter.observe(observation.angle)
                            quality += observation.visibility
                            frames++
                        }
                    } finally {
                        if (rotated !== bitmap) rotated.recycle()
                        bitmap.recycle()
                    }
                }
                time += FRAME_INTERVAL_MS
            }
            if (frames < MIN_VALID_FRAMES) return VerificationResult(VerificationStatus.LOW_CONFIDENCE, 0f, counter.count, "Keep your full body, including hips, knees and ankles, visible in the video and try again.")
            val confidence = (quality / frames).coerceIn(0f, 1f)
            if (confidence < request.confidenceThreshold) return VerificationResult(VerificationStatus.LOW_CONFIDENCE, confidence, counter.count, "Pose confidence was below ${(request.confidenceThreshold * 100).toInt()}%. Improve lighting and keep your full body in frame.")
            val status = if (counter.count >= request.requiredCount) VerificationStatus.VERIFIED else VerificationStatus.REJECTED
            val detail = "Detected ${counter.count} complete squats; required ${request.requiredCount}." + if (status == VerificationStatus.REJECTED) " The alarm remains active." else ""
            return VerificationResult(status, confidence, counter.count, detail)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return result(VerificationStatus.ERROR, "Pose analysis failed: ${error.message ?: "unknown error"}. The alarm remains active.")
        } finally {
            detector?.close()
            retriever.release()
        }
    }

    private data class Observation(val angle: Double, val visibility: Float)
    private fun observe(hip: PoseLandmark?, knee: PoseLandmark?, ankle: PoseLandmark?): Observation? {
        if (hip == null || knee == null || ankle == null) return null
        val visibility = minOf(hip.inFrameLikelihood, knee.inFrameLikelihood, ankle.inFrameLikelihood)
        val ax = hip.position.x - knee.position.x; val ay = hip.position.y - knee.position.y
        val bx = ankle.position.x - knee.position.x; val by = ankle.position.y - knee.position.y
        val denominator = kotlin.math.sqrt((ax * ax + ay * ay) * (bx * bx + by * by))
        if (denominator == 0f) return null
        val cosine = ((ax * bx + ay * by) / denominator).coerceIn(-1f, 1f)
        return Observation(Math.toDegrees(kotlin.math.acos(cosine.toDouble())), visibility)
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees % 360 == 0) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
        addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }

    private fun result(status: VerificationStatus, details: String) = VerificationResult(status, details = details)

    companion object {
        private const val FRAME_INTERVAL_MS = 400L
        private const val MAX_FRAMES = 300
        private const val MAX_DURATION_MS = 120_000L
        private const val MIN_VALID_FRAMES = 4
        private const val MIN_VISIBILITY = 0.5f
    }
}

internal class SquatCounter {
    private enum class Stage { UNKNOWN, STANDING, DOWN }
    private var stage = Stage.UNKNOWN
    var count = 0
        private set

    fun observe(kneeAngle: Double) {
        when {
            kneeAngle >= 155.0 -> { if (stage == Stage.DOWN) count++; stage = Stage.STANDING }
            kneeAngle <= 110.0 && stage == Stage.STANDING -> stage = Stage.DOWN
            kneeAngle <= 110.0 && stage == Stage.UNKNOWN -> stage = Stage.DOWN
        }
    }
}

