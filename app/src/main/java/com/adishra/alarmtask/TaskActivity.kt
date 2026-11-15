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
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.adishra.alarmtask.service.AlarmService
import com.adishra.alarmtask.ui.AlarmTheme
import com.adishra.alarmtask.verify.SimulatedTaskVerifier
import com.adishra.alarmtask.verify.TaskVerifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class VerifyState { IDLE, ANALYZING, VERIFIED, FAILED }

class TaskActivity : ComponentActivity() {

    private val verifier: TaskVerifier = SimulatedTaskVerifier()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this) { /* back is disabled while the alarm is active */ }

        val taskName = intent.getStringExtra(Extras.TASK_NAME) ?: "Complete your task"
        setContent {
            AlarmTheme {
                TaskScreen(taskName, verifier) {
                    stopService(Intent(this, AlarmService::class.java))
                    finish()
                }
            }
        }
    }
}

@Composable
private fun TaskScreen(taskName: String, verifier: TaskVerifier, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var cameraReady by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(VerifyState.IDLE) }
    var confirmEmergency by remember { mutableStateOf(false) }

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
                    CameraPreview(Modifier.fillMaxSize()) { cameraReady = it }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text("Camera permission is needed to verify your task.", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                    }
                }
            }

            when (state) {
                VerifyState.ANALYZING -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Analyzing task…")
                }
                VerifyState.VERIFIED -> Text("Verified ✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                VerifyState.FAILED -> Text("Couldn’t verify. Make sure the camera is working and try again.", color = MaterialTheme.colorScheme.error)
                VerifyState.IDLE -> Text("Show your task to the camera, then tap the button.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = {
                    state = VerifyState.ANALYZING
                    scope.launch {
                        if (verifier.verify(cameraReady)) {
                            state = VerifyState.VERIFIED
                            delay(800)
                            onDone()
                        } else state = VerifyState.FAILED
                    }
                },
                enabled = granted && cameraReady && state != VerifyState.ANALYZING && state != VerifyState.VERIFIED,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Capture & Verify", style = MaterialTheme.typography.titleMedium) }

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
private fun CameraPreview(modifier: Modifier, onReady: (Boolean) -> Unit) {
    val owner = LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { c ->
            PreviewView(c).also { view ->
                val future = ProcessCameraProvider.getInstance(c)
                future.addListener({
                    try {
                        val provider = future.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA))
                            CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        provider.unbindAll()
                        provider.bindToLifecycle(owner, selector, preview)
                        onReady(true)
                    } catch (e: Exception) {
                        onReady(false)
                    }
                }, ContextCompat.getMainExecutor(c))
            }
        }
    )
}
