package com.proofalarm.feature.proof

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.proofalarm.domain.repository.ProofRepository
import com.proofalarm.domain.verification.VerificationResult
import com.proofalarm.domain.verification.VerificationStatus
import com.proofalarm.domain.verification.VerifyProofUseCase
import com.proofalarm.alarm.AlarmStopReceiver
import com.proofalarm.alarm.AlarmAudioService
import com.proofalarm.feature.theme.ProofAlarmTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@AndroidEntryPoint
class ProofCaptureActivity : ComponentActivity() {
    @Inject lateinit var proofRepository: ProofRepository
    @Inject lateinit var verifyProof: VerifyProofUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        val mediaType = intent.getStringExtra(EXTRA_MEDIA_TYPE) ?: "PHOTO"
        val activityName = intent.getStringExtra(EXTRA_ACTIVITY_NAME) ?: "Task"
        val instructions = intent.getStringExtra(EXTRA_INSTRUCTIONS).orEmpty()
        setContent {
            ProofAlarmTheme {
                var saving by remember { mutableStateOf(false) }
                var submitted by remember { mutableStateOf(false) }
                var deleted by remember { mutableStateOf(false) }
                var submittedProofId by remember { mutableStateOf<Long?>(null) }
                var error by remember { mutableStateOf<String?>(null) }
                var verification by remember { mutableStateOf<VerificationResult?>(null) }
                var verifying by remember { mutableStateOf(false) }
                ProofCaptureScreen(
                    sessionId = sessionId,
                    mediaType = mediaType,
                    activityName = activityName,
                    instructions = instructions,
                    isSaving = saving,
                    isSubmitted = submitted,
                    isDeleted = deleted,
                    submissionError = error,
                    verification = verification,
                    isVerifying = verifying,
                    onExit = { finish() },
                    onDeleteSubmitted = {
                        val id = submittedProofId
                        if (id != null) lifecycleScope.launch {
                            saving = true
                            error = null
                            runCatching { proofRepository.deleteEvidence(id) }
                                .onSuccess {
                                    deleted = false
                                    submitted = false
                                    verification = null
                                    verifying = false
                                    submittedProofId = null
                                    setResult(Activity.RESULT_CANCELED)
                                }
                                .onFailure { error = it.message ?: "Could not delete this proof" }
                            saving = false
                        }
                    },
                    onSubmit = { relativePath, capturedType ->
                        if (sessionId <= 0) {
                            error = "This proof is not linked to an active alarm."
                        } else {
                            saving = true
                            error = null
                            lifecycleScope.launch {
                                runCatching { proofRepository.submitEvidence(sessionId, relativePath, capturedType) }
                                    .onSuccess { id ->
                                        submittedProofId = id
                                        submitted = true
                                        verifying = true
                                        runCatching { withContext(Dispatchers.Default) { verifyProof(id) } }
                                            .onSuccess { result ->
                                                verification = result
                                                if (result.status == VerificationStatus.VERIFIED) {
                                                    sendBroadcast(Intent(this@ProofCaptureActivity, AlarmStopReceiver::class.java)
                                                        .putExtra(AlarmAudioService.EXTRA_SESSION_ID, sessionId)
                                                        .putExtra(AlarmStopReceiver.EXTRA_VERIFIED, true))
                                                }
                                                setResult(Activity.RESULT_OK, Intent()
                                                    .putExtra(EXTRA_VERIFICATION_STATUS, result.status.name)
                                                    .putExtra(EXTRA_VERIFICATION_DETAILS, result.details)
                                                    .putExtra(EXTRA_VERIFIED, result.status == VerificationStatus.VERIFIED))
                                            }
                                            .onFailure { err ->
                                                val failure = VerificationResult(VerificationStatus.ERROR, details = err.message ?: "Verification failed. The alarm remains active.")
                                                verification = failure
                                                setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_VERIFICATION_STATUS, failure.status.name).putExtra(EXTRA_VERIFICATION_DETAILS, failure.details))
                                            }
                                        verifying = false
                                    }
                                    .onFailure { error = it.message ?: "Could not submit this proof" }
                                saving = false
                            }
                        }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "com.proofalarm.capture.SESSION_ID"
        const val EXTRA_MEDIA_TYPE = "com.proofalarm.capture.MEDIA_TYPE"
        const val EXTRA_ACTIVITY_NAME = "com.proofalarm.capture.ACTIVITY_NAME"
        const val EXTRA_INSTRUCTIONS = "com.proofalarm.capture.INSTRUCTIONS"
        const val EXTRA_PROOF_DELETED = "com.proofalarm.capture.PROOF_DELETED"
        const val EXTRA_VERIFICATION_STATUS = "com.proofalarm.capture.VERIFICATION_STATUS"
        const val EXTRA_VERIFICATION_DETAILS = "com.proofalarm.capture.VERIFICATION_DETAILS"
        const val EXTRA_VERIFIED = "com.proofalarm.capture.VERIFIED"
    }
}

