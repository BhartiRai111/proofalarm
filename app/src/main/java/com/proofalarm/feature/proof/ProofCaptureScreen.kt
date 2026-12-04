package com.proofalarm.feature.proof

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.ViewGroup
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.proofalarm.domain.verification.VerificationResult
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun ProofCaptureScreen(
    sessionId: Long,
    mediaType: String,
    activityName: String,
    instructions: String,
    isSaving: Boolean,
    isSubmitted: Boolean,
    isDeleted: Boolean,
    submissionError: String?,
    verification: VerificationResult?,
    isVerifying: Boolean,
    onExit: () -> Unit,
    onDeleteSubmitted: () -> Unit,
    onSubmit: (relativePath: String, mediaType: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isVideo = mediaType == "VIDEO"
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var error by remember { mutableStateOf<String?>(null) }
    var capturedPath by remember { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var frontCamera by remember { mutableStateOf(false) }
    val submittedState = rememberUpdatedState(isSubmitted)
    val cameraController = remember(context, isVideo) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(if (isVideo) CameraController.VIDEO_CAPTURE else CameraController.IMAGE_CAPTURE)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) error = "Camera permission is needed to capture this proof."
    }

    if (hasCameraPermission) {
        DisposableEffect(cameraController, lifecycleOwner) {
            cameraController.bindToLifecycle(lifecycleOwner)
            onDispose { recording?.stop() }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (!submittedState.value) capturedPath?.let { File(it).delete() }
        }
    }
    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000)
            elapsedSeconds++
            if (elapsedSeconds >= MAX_VIDEO_SECONDS) recording?.stop()
        }
    }

    Scaffold(topBar = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                if (isRecording) recording?.stop()
                if (!isSubmitted) capturedPath?.let { File(it).delete() }
                onExit()
            }, enabled = !isSaving) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Column {
                Text(if (isVideo) "Record proof" else "Capture proof", style = MaterialTheme.typography.titleLarge)
                Text(activityName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(instructions, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                isDeleted -> DeletedCard(onExit)
                isSubmitted -> SubmittedCard(activityName, isSaving, isVerifying, verification, submissionError, onExit, onDelete = { capturedPath = null; onDeleteSubmitted() })
                capturedPath != null -> PreviewContent(
                    path = capturedPath!!,
                    video = isVideo,
                    isSaving = isSaving,
                    error = submissionError,
                    onRetake = {
                        capturedPath?.let { File(it).delete() }
                        capturedPath = null
                        error = null
                    },
                    onSubmit = {
                        val file = File(capturedPath!!)
                        val relativePath = runCatching { file.relativeTo(context.filesDir).invariantSeparatorsPath }.getOrNull()
                        if (relativePath == null) error = "The captured file is outside private app storage."
                        else onSubmit(relativePath, if (isVideo) "VIDEO" else "PHOTO")
                    }
                )
                !hasCameraPermission -> PermissionCard(
                    onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
                else -> {
                    AndroidView(
                        factory = { viewContext -> PreviewView(viewContext).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            controller = cameraController
                        } },
                        modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    )
                    Text("Camera media stays private on this phone. Video is recorded without microphone audio.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (isRecording) Text("Recording  ${formatDuration(elapsedSeconds)}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            val selector = if (frontCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                            runCatching { cameraController.cameraSelector = selector; frontCamera = !frontCamera }
                                .onFailure { error = "That camera is unavailable on this device." }
                        }, enabled = !isRecording) { Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera") }
                        Button(onClick = {
                            error = null
                            val proofs = File(context.filesDir, "proofs")
                            if (!proofs.exists() && !proofs.mkdirs()) { error = "Could not create private proof storage."; return@Button }
                            val file = File(proofs, "session_${sessionId}_${System.currentTimeMillis()}.${if (isVideo) "mp4" else "jpg"}")
                            if (isVideo) {
                                runCatching {
                                    cameraController.setEnabledUseCases(CameraController.VIDEO_CAPTURE)
                                    val output = FileOutputOptions.Builder(file).build()
                                    recording = cameraController.startRecording(output, AudioConfig.AUDIO_DISABLED, ContextCompat.getMainExecutor(context)) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> { isRecording = true; elapsedSeconds = 0 }
                                            is VideoRecordEvent.Finalize -> {
                                                isRecording = false
                                                recording = null
                                                if (event.hasError()) {
                                                    file.delete()
                                                    error = event.cause?.message ?: "Video recording failed. Please try again."
                                                } else capturedPath = file.absolutePath
                                            }
                                        }
                                    }
                                    isRecording = true
                                    elapsedSeconds = 0
                                }.onFailure { file.delete(); error = it.message ?: "Could not start video recording." }
                            } else {
                                val output = ImageCapture.OutputFileOptions.Builder(file).build()
                                cameraController.takePicture(output, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) { capturedPath = file.absolutePath }
                                    override fun onError(exception: ImageCaptureException) { file.delete(); error = exception.message ?: "Photo capture failed. Please try again." }
                                })
                            }
                        }, modifier = Modifier.weight(1f), enabled = !isRecording) {
                            Icon(if (isVideo) Icons.Rounded.FiberManualRecord else Icons.Rounded.PhotoCamera, null)
                            Text(if (isVideo) "  Start recording" else "  Take photo")
                        }
                        if (isRecording) Button(onClick = { recording?.stop() }) { Icon(Icons.Rounded.Stop, contentDescription = "Stop recording") }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.PermissionCard(onRequest: () -> Unit) {
    Card(Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Camera access is needed only while you capture proof.", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onRequest, modifier = Modifier.padding(top = 12.dp)) { Text("Allow camera") }
        }
    }
}

@Composable
private fun ColumnScope.PreviewContent(path: String, video: Boolean, isSaving: Boolean, error: String?, onRetake: () -> Unit, onSubmit: () -> Unit) {
    if (video) {
        AndroidView(
            factory = { context -> VideoView(context).apply {
                tag = path
                setVideoPath(path)
                setOnPreparedListener { player -> player.isLooping = false; start() }
            } },
            update = { if (it.tag != path) { it.tag = path; it.setVideoPath(path); it.start() } },
            onRelease = { it.stopPlayback() },
            modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        val bitmap: Bitmap? = remember(path) {
            BitmapFactory.Options().run { inSampleSize = 2; BitmapFactory.decodeFile(path, this) }
        }
        if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Captured proof preview", contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)))
        else Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Text("Could not preview this photo") }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onRetake, enabled = !isSaving, modifier = Modifier.weight(1f)) { Text("Retake") }
        Button(onClick = onSubmit, enabled = !isSaving, modifier = Modifier.weight(1f)) {
            if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.CheckCircle, null)
            Text(if (isSaving) "  Saving…" else "  Submit proof")
        }
    }
    Text("Your video is analyzed on this device. It is not uploaded to a server.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ColumnScope.SubmittedCard(activityName: String, isSaving: Boolean, isVerifying: Boolean, verification: VerificationResult?, error: String?, onExit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (isVerifying) CircularProgressIndicator(Modifier.size(42.dp))
            else Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
            Text(if (isVerifying) "Checking your proof…" else verification?.status?.name?.replace('_', ' ') ?: "Proof submitted", style = MaterialTheme.typography.headlineSmall)
            Text(verification?.details ?: if (isVerifying) "Pose detection is analyzing the video on this device." else "Saved privately. The alarm keeps ringing until verification succeeds.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            verification?.detectedCount?.let {
                val countLabel = if (activityName.contains("water", ignoreCase = true)) "Complete drinking gestures detected" else "Complete squats detected"
                Text("$countLabel: $it", style = MaterialTheme.typography.titleMedium)
            }
            verification?.confidence?.let { Text("Model confidence: ${(it * 100).toInt()}%", style = MaterialTheme.typography.bodySmall) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (verification?.status?.name != "VERIFIED") {
                OutlinedButton(onClick = onDelete, enabled = !isSaving && !isVerifying, modifier = Modifier.padding(top = 12.dp)) {
                    Text(if (isSaving) "Removing…" else "Retry with a new video")
                }
            }
            Button(onClick = onExit, modifier = Modifier.padding(top = 16.dp)) { Text("Return to alarm") }
        }
    }
}

@Composable
private fun ColumnScope.DeletedCard(onExit: () -> Unit) {
    Card(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Proof deleted", style = MaterialTheme.typography.headlineSmall)
            Text("The saved proof record and its private media file were removed. The alarm is still active.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onExit, modifier = Modifier.padding(top = 16.dp)) { Text("Return to alarm") }
        }
    }
}

private fun formatDuration(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

private const val MAX_VIDEO_SECONDS = 120

