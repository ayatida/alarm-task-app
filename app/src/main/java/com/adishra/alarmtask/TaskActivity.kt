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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.adishra.alarmtask.data.AlarmRepository
import com.adishra.alarmtask.service.AlarmService
import com.adishra.alarmtask.ui.AlarmTheme
import com.adishra.alarmtask.verify.Challenge
import com.adishra.alarmtask.verify.FaceAnalyzer
import com.adishra.alarmtask.verify.LivenessChecker
import com.adishra.alarmtask.verify.LivenessPhase
import com.adishra.alarmtask.verify.RandomTaskPool
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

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
private fun TaskScreen(taskName: String, alarmId: Int, onDone: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var confirmEmergency by remember { mutableStateOf(false) }

    val challenge = remember { Challenge.values().random() }
    val checker = remember { LivenessChecker(challenge) }
    var phase by remember { mutableStateOf(LivenessPhase.NO_FACE) }
    val analyzer = remember { FaceAnalyzer { sample -> phase = checker.update(sample) } }
    DisposableEffect(Unit) { onDispose { analyzer.close() } }
    LaunchedEffect(phase) {
        if (phase == LivenessPhase.PASSED) {
            delay(800)
            // Notify the contact person if one is configured.
            if (alarmId > 0) {
                val repo = AlarmRepository.create(ctx)
                val alarm = repo.get(alarmId)
                if (alarm != null) {
                    repo.markCompleted(alarm, ctx)
                }
            }
            onDone()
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
                        Text("Camera permission is needed to check that you are awake.", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                    }
                }
            }

            val instruction = when (challenge) {
                Challenge.SMILE -> "Look at the camera, relax, then give a big smile 😊"
                Challenge.TURN_HEAD -> "Look straight at the camera, then turn your head to one side"
            }
            when (phase) {
                LivenessPhase.NO_FACE -> Text("Show your face to the camera", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LivenessPhase.IN_PROGRESS -> Text(instruction, style = MaterialTheme.typography.titleMedium)
                LivenessPhase.PASSED -> Text("Verified ✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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
            text = { Text("Use this only if the camera is not working.") },
            confirmButton = { TextButton(onClick = onDone) { Text("Dismiss alarm") } },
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
