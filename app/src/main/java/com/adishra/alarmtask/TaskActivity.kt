package com.adishra.alarmtask

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.AlarmRepository
import com.adishra.alarmtask.data.Prefs
import com.adishra.alarmtask.data.ReferenceStore
import com.adishra.alarmtask.notify.CompletionStatus
import com.adishra.alarmtask.notify.ContactNotifier
import com.adishra.alarmtask.service.AlarmService
import com.adishra.alarmtask.ui.AlarmTheme
import com.adishra.alarmtask.verify.Challenge
import com.adishra.alarmtask.verify.FaceAnalyzer
import com.adishra.alarmtask.verify.FrameBuffer
import com.adishra.alarmtask.verify.LivenessChecker
import com.adishra.alarmtask.verify.LivenessPhase
import com.adishra.alarmtask.verify.VerifyApi
import com.adishra.alarmtask.verify.VerifyTracker
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private const val CHECK_INTERVAL_MS = 4_000L
private const val MAX_CLOUD_CHECKS = 15 // about one minute of trying, then fall back to the basic check

class TaskActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this) { /* back is disabled while the alarm is active */ }

        val taskName = intent.getStringExtra(Extras.TASK_NAME) ?: "Complete your task"
        val alarmId = intent.getIntExtra(Extras.ALARM_ID, -1)
        setContent {
            AlarmTheme {
                TaskScreen(taskName, alarmId) {
                    stopService(Intent(this, AlarmService::class.java))
                    finish()
                }
            }
        }
    }
}

@Composable
private fun TaskScreen(taskName: String, alarmId: Int, onFinished: () -> Unit) {
    val ctx = LocalContext.current
    var alarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var loaded by remember { mutableStateOf(alarmId <= 0) }
    LaunchedEffect(alarmId) {
        if (alarmId > 0) {
            alarm = AlarmRepository.create(ctx).get(alarmId)
            loaded = true
        }
    }
    if (!loaded) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    } else {
        TaskContent(alarm?.taskName?.ifBlank { null } ?: taskName, alarm, onFinished)
    }
}

@Composable
private fun TaskContent(taskName: String, alarm: AlarmEntity?, onFinished: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var confirmEmergency by remember { mutableStateOf(false) }

    // ---- Mode: AI check (needs backend + user consent) or basic liveness check ----
    val cloudAllowed = remember { VerifyApi.isConfigured && Prefs.aiConsent(ctx) }
    var cloudFailed by remember { mutableStateOf(false) }
    val useCloud = cloudAllowed && !cloudFailed
    val useCloudState = rememberUpdatedState(useCloud)

    // Basic check
    val challenge = remember { Challenge.values().random() }
    val checkerState = rememberUpdatedState(remember(useCloud) { LivenessChecker(challenge) })
    val phaseState = remember { mutableStateOf(LivenessPhase.NO_FACE) }
    val phase by phaseState
    LaunchedEffect(useCloud) { phaseState.value = LivenessPhase.NO_FACE }

    // AI check
    val frames = remember { FrameBuffer() }
    var cloudPassed by remember { mutableStateOf(false) }
    var statusLine by remember { mutableStateOf("Show yourself and your task to the camera") }
    var streak by remember { mutableIntStateOf(0) }

    val analyzer = remember {
        FaceAnalyzer(
            onSample = { s -> if (!useCloudState.value) phaseState.value = checkerState.value.update(s) },
            onFrame = { frames.add(it) }
        )
    }
    DisposableEffect(Unit) { onDispose { analyzer.close() } }

    LaunchedEffect(useCloud) {
        if (!useCloud) return@LaunchedEffect
        val refs = withContext(Dispatchers.IO) { alarm?.referenceList().orEmpty().mapNotNull { ReferenceStore.readBytes(it) } }
        val tracker = VerifyTracker()
        var failures = 0
        var checks = 0
        while (isActive && !cloudPassed) {
            delay(CHECK_INTERVAL_MS)
            val snapshot = frames.snapshot()
            if (snapshot.size < 2) { statusLine = "Show yourself and your task to the camera"; continue }
            if (checks >= MAX_CLOUD_CHECKS) { cloudFailed = true; break }
            checks++
            statusLine = "Analyzing…"
            val result = VerifyApi.verify(taskName, refs, snapshot)
            if (result == null) {
                if (++failures >= 2) { cloudFailed = true; break }
                continue
            }
            failures = 0
            statusLine = result.reason.ifBlank { if (result.performed) "Looks good, keep going" else "I can't see the task yet" }
            if (tracker.onResult(result.performed, result.confidence)) cloudPassed = true
            streak = tracker.streak
        }
    }

    fun finishWith(status: CompletionStatus) {
        alarm?.let { ContactNotifier.notify(ctx, it, status) }
        onFinished()
    }

    val passed = if (useCloud) cloudPassed else phase == LivenessPhase.PASSED
    LaunchedEffect(passed) {
        if (passed) {
            delay(800)
            finishWith(CompletionStatus.COMPLETED)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Time to complete your task", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(taskName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            Box(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (granted) {
                    CameraPreview(Modifier.fillMaxSize(), analyzer)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text("Camera permission is needed to check your task.", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                    }
                }
            }

            if (cloudAllowed && cloudFailed) {
                Text("AI check unavailable right now, using the basic camera check.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (useCloud) {
                if (cloudPassed) Text("Verified ✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                else {
                    Text(statusLine, style = MaterialTheme.typography.titleMedium)
                    Text("Confirmed $streak of 2", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val instruction = when (challenge) {
                    Challenge.SMILE -> "Look at the camera, relax, then give a big smile 😊"
                    Challenge.TURN_HEAD -> "Look straight at the camera, then turn your head to one side"
                }
                when (phase) {
                    LivenessPhase.NO_FACE -> Text("Show your face to the camera", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LivenessPhase.IN_PROGRESS -> Text(instruction, style = MaterialTheme.typography.titleMedium)
                    LivenessPhase.PASSED -> Text("Verified ✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }

            TextButton(onClick = { confirmEmergency = true }) {
                Text("Emergency dismiss", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (confirmEmergency) {
        AlertDialog(
            onDismissRequest = { confirmEmergency = false },
            title = { Text("Dismiss without verifying?") },
            text = { Text("Use this only if the camera is not working. Your contact is told that the task check was skipped.") },
            confirmButton = { TextButton(onClick = { finishWith(CompletionStatus.SKIPPED) }) { Text("Dismiss alarm") } },
            dismissButton = { TextButton(onClick = { confirmEmergency = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CameraPreview(modifier: Modifier, analyzer: ImageAnalysis.Analyzer) {
    val owner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { executor.shutdown() } }

    AndroidView(
        modifier = modifier,
        factory = { c ->
            PreviewView(c).also { view ->
                val future = ProcessCameraProvider.getInstance(c)
                future.addListener({
                    try {
                        val provider = future.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(executor, analyzer) }
                        val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA))
                            CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        provider.unbindAll()
                        provider.bindToLifecycle(owner, selector, preview, analysis)
                    } catch (_: Exception) {
                        // Camera unavailable: the user can still use "Emergency dismiss".
                    }
                }, ContextCompat.getMainExecutor(c))
            }
        }
    )
}
