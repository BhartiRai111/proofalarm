package com.proofalarm.domain.verification

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import android.content.Context
import kotlin.math.hypot
import kotlinx.coroutines.CancellationException

class WaterVerification @Inject constructor(@ApplicationContext private val context: Context) : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest): VerificationResult {
        if (!request.hasValidConfidenceThreshold()) return result(VerificationStatus.ERROR, "Confidence threshold must be between 0% and 100%.")
        if (request.mediaType != "VIDEO") return result(VerificationStatus.INVALID_MEDIA, "Drinking verification requires a video.")
        val file = File(request.mediaPath)
        if (!file.isFile || file.length() == 0L) return result(VerificationStatus.INVALID_MEDIA, "The proof video is missing or empty.")
        val retriever = MediaMetadataRetriever()
        val labeler = ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.15f).build())
        var poseDetector: PoseDetector? = null
        try {
            retriever.setDataSource(file.absolutePath)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: return result(VerificationStatus.INVALID_MEDIA, "Could not read the video duration.")
            if (duration !in 1..MAX_DURATION_MS) return result(VerificationStatus.INVALID_MEDIA, "Record a video no longer than 120 seconds.")
            poseDetector = PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
            val gestureCounter = DrinkingGestureCounter()
            var totalPoseConfidence = 0f
            var poseFrames = 0
            var vesselConfidence = 0f
            var time = 0L
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            while (time <= duration && poseFrames < MAX_FRAMES) {
                val bitmap = retriever.getFrameAtTime(time * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST)
                if (bitmap != null) {
                    val frame = rotate(bitmap, rotation)
                    try {
                        val image = InputImage.fromBitmap(frame, 0)
                        if (time % IMAGE_LABEL_INTERVAL_MS == 0L) {
                            val labels = labeler.process(image).awaitResult()
                            vesselConfidence = maxOf(vesselConfidence, labels.filter { it.text.lowercase() in VESSEL_LABELS }.maxOfOrNull { it.confidence } ?: 0f)
                        }
                        val pose = poseDetector.process(image).awaitResult()
                        val gesture = drinkingGesture(pose.getPoseLandmark(PoseLandmark.NOSE), pose.getPoseLandmark(PoseLandmark.LEFT_WRIST), pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST), pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER), pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER))
                        if (gesture != null) {
                            poseFrames++
                            totalPoseConfidence += gesture.confidence
                            gestureCounter.observe(gesture.nearMouth)
                        }
                    } finally {
                        if (frame !== bitmap) frame.recycle()
                        bitmap.recycle()
                    }
                }
                time += FRAME_INTERVAL_MS
            }
            if (poseFrames < MIN_POSE_FRAMES) return VerificationResult(VerificationStatus.LOW_CONFIDENCE, 0f, gestureCounter.count, "Your face, hands and shoulders were not visible clearly enough. Keep them in frame and try again.")
            val poseConfidence = totalPoseConfidence / poseFrames
            val confidence = if (vesselConfidence > 0f) (poseConfidence * vesselConfidence).let { kotlin.math.sqrt(it.toDouble()).toFloat() } else poseConfidence
            if (confidence < request.confidenceThreshold) return VerificationResult(VerificationStatus.LOW_CONFIDENCE, confidence, gestureCounter.count, "The video was too unclear to check reliably. Improve lighting and keep your face, hand and bottle or cup visible.")
            if (vesselConfidence < request.confidenceThreshold) return VerificationResult(VerificationStatus.REJECTED, confidence, gestureCounter.count, "A bottle or cup was not recognized in the video. Show the drink container clearly.")
            if (gestureCounter.count < REQUIRED_GESTURES) return VerificationResult(VerificationStatus.REJECTED, confidence, gestureCounter.count, "No complete hand-to-mouth drinking gesture was detected. The alarm remains active.")
            return VerificationResult(VerificationStatus.VERIFIED, confidence, gestureCounter.count, "A drinking gesture and a bottle or cup were detected. This visual check cannot confirm that water was swallowed.")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return result(VerificationStatus.ERROR, "Drinking video analysis failed: ${error.message ?: "unknown error"}. The alarm remains active.")
        } finally {
            poseDetector?.close()
            labeler.close()
            retriever.release()
        }
    }

    private data class Gesture(val nearMouth: Boolean, val confidence: Float)

    private fun drinkingGesture(nose: PoseLandmark?, leftWrist: PoseLandmark?, rightWrist: PoseLandmark?, leftShoulder: PoseLandmark?, rightShoulder: PoseLandmark?): Gesture? {
        if (nose == null || leftShoulder == null || rightShoulder == null) return null
        val shoulderWidth = hypot((leftShoulder.position.x - rightShoulder.position.x).toDouble(), (leftShoulder.position.y - rightShoulder.position.y).toDouble())
        if (shoulderWidth <= 0.0) return null
        val wristCandidates = listOfNotNull(leftWrist, rightWrist)
            .filter { it.inFrameLikelihood >= MIN_LANDMARK_CONFIDENCE }
            .map { wrist ->
                val distance = hypot((wrist.position.x - nose.position.x).toDouble(), (wrist.position.y - nose.position.y).toDouble()) / shoulderWidth
                distance to minOf(nose.inFrameLikelihood, wrist.inFrameLikelihood, leftShoulder.inFrameLikelihood, rightShoulder.inFrameLikelihood)
            }
        val (distance, confidence) = wristCandidates.minByOrNull { it.first } ?: return null
        if (confidence < MIN_LANDMARK_CONFIDENCE) return null
        return Gesture(distance <= MOUTH_DISTANCE_RATIO, confidence)
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees % 360 == 0) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
    }

    private fun result(status: VerificationStatus, details: String) = VerificationResult(status, details = details)

    companion object {
        private val VESSEL_LABELS = setOf("bottle", "cup", "mug", "water bottle", "drink")
        private const val FRAME_INTERVAL_MS = 500L
        private const val IMAGE_LABEL_INTERVAL_MS = 1_000L
        private const val MAX_FRAMES = 241
        private const val MAX_DURATION_MS = 120_000L
        private const val MIN_POSE_FRAMES = 4
        private const val MIN_LANDMARK_CONFIDENCE = 0.5f
        private const val MOUTH_DISTANCE_RATIO = 0.6
        private const val REQUIRED_GESTURES = 1
    }
}

internal class DrinkingGestureCounter {
    private enum class Stage { WAITING_FOR_AWAY, AWAY, NEAR }
    private var stage = Stage.WAITING_FOR_AWAY
    private var consecutiveNearFrames = 0
    var count = 0
        private set

    fun observe(nearMouth: Boolean) {
        if (nearMouth) {
            if (stage == Stage.AWAY) {
                consecutiveNearFrames++
                if (consecutiveNearFrames >= 2) stage = Stage.NEAR
            }
        } else {
            if (stage == Stage.NEAR) count++
            stage = Stage.AWAY
            consecutiveNearFrames = 0
        }
    }
}

