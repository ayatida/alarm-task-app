package com.adishra.alarmtask.ui

import android.graphics.BitmapFactory
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.Prefs
import com.adishra.alarmtask.data.ReferenceStore
import com.adishra.alarmtask.data.RepeatType
import com.adishra.alarmtask.verify.VerifyApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_REFERENCES = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAlarmScreen(alarmId: Int, vm: AlarmViewModel, onBack: () -> Unit) {
    val initial by produceState<AlarmEntity?>(null, alarmId) {
        value = if (alarmId == 0) AlarmEntity(hour = 7, minute = 0, taskName = "") else vm.get(alarmId)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (alarmId == 0) "New alarm" else "Edit alarm") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { pad ->
        val a = initial
        if (a == null) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            EditForm(a, Modifier.padding(pad)) { vm.save(it); onBack() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditForm(a: AlarmEntity, modifier: Modifier, onSave: (AlarmEntity) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val time = rememberTimePickerState(initialHour = a.hour, initialMinute = a.minute, is24Hour = false)
    var task by remember { mutableStateOf(a.taskName) }
    var repeat by remember { mutableStateOf(a.repeatType) }
    var days by remember { mutableStateOf(a.selectedDays.toSet()) }
    var refs by remember { mutableStateOf(a.referenceList()) }
    var importing by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(Prefs.aiConsent(ctx)) }
    var contactName by remember { mutableStateOf(a.contactName.orEmpty()) }
    var contactEmail by remember { mutableStateOf(a.contactEmail.orEmpty()) }
    var contactPhone by remember { mutableStateOf(a.contactPhone.orEmpty()) }
    var senderName by remember { mutableStateOf(a.senderName.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            importing = true
            importError = false
            scope.launch {
                val paths = withContext(Dispatchers.IO) { ReferenceStore.import(ctx, uri) }
                importing = false
                if (paths.isEmpty()) importError = true else refs = (refs + paths).take(MAX_REFERENCES)
            }
        }
    }

    val weeklyInvalid = repeat == RepeatType.WEEKLY && days.isEmpty()
    val emailOk = contactEmail.isBlank() || Patterns.EMAIL_ADDRESS.matcher(contactEmail.trim()).matches()
    val valid = task.isNotBlank() && !weeklyInvalid && emailOk && !importing

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TimePicker(state = time)

        OutlinedTextField(
            value = task,
            onValueChange = { task = it },
            label = { Text("Task you will do (e.g. Take medicine, Meditate)") },
            isError = task.isBlank(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // ---- Task proof: reference photo / video ----
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Task example (photo or video)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Add a photo or a short video that shows the task being done. When the alarm rings, the camera is compared with it.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (refs.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    refs.forEach { path ->
                        Box {
                            val bmp = remember(path) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
                            if (bmp != null) {
                                Image(bmp, contentDescription = "Task example", contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(88.dp).clip(RoundedCornerShape(12.dp)))
                            }
                            IconButton(onClick = { refs = refs - path }, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                enabled = !importing && refs.size < MAX_REFERENCES,
                shape = RoundedCornerShape(16.dp)
            ) { Text(if (importing) "Reading…" else "Add photo or video") }
            if (importError) Text("Could not read that file. Try another one.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

            if (!VerifyApi.isConfigured) {
                Text("AI task check is not set up in this build, so the basic camera check (smile / head turn) is used.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (!consent) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("For the AI task check, a few camera frames and your example are sent to the analysis server while the alarm is ringing. They are not stored.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Button(onClick = { Prefs.setAiConsent(ctx, true); consent = true }) { Text("Allow AI task check") }
                    }
                }
            }
        }

        // ---- Repeat ----
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Repeat", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatType.values().forEach { r ->
                    FilterChip(
                        selected = repeat == r,
                        onClick = { repeat = r },
                        label = { Text(when (r) { RepeatType.NONE -> "Once"; RepeatType.DAILY -> "Daily"; RepeatType.WEEKLY -> "Weekly" }) }
                    )
                }
            }
            if (repeat == RepeatType.WEEKLY) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WEEK_DAYS.forEachIndexed { i, name ->
                        val d = i + 1
                        FilterChip(
                            selected = d in days,
                            onClick = { days = if (d in days) days - d else days + d },
                            label = { Text(name) }
                        )
                    }
                }
                if (weeklyInvalid) Text("Pick at least one day", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        // ---- Contact ----
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tell a contact when you are done (optional)", style = MaterialTheme.typography.titleMedium)
            Text("Email is sent automatically. With only a phone number, you get a notification to tap and send an SMS.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field("Your name (shown to the contact)", senderName, { senderName = it })
            Field("Contact name", contactName, { contactName = it })
            Field("Contact email", contactEmail, { contactEmail = it }, KeyboardType.Email, isError = !emailOk)
            Field("Contact phone", contactPhone, { contactPhone = it }, KeyboardType.Phone)
        }

        Button(
            onClick = {
                ReferenceStore.delete(a.referenceList() - refs.toSet()) // remove examples the user deleted
                onSave(
                    a.copy(
                        hour = time.hour, minute = time.minute, taskName = task.trim(),
                        repeatType = repeat,
                        selectedDays = if (repeat == RepeatType.WEEKLY) days.sorted() else emptyList(),
                        isEnabled = true,
                        referencePaths = refs.joinToString("|").ifBlank { null },
                        contactName = contactName.trim().ifBlank { null },
                        contactEmail = contactEmail.trim().ifBlank { null },
                        contactPhone = contactPhone.trim().ifBlank { null },
                        senderName = senderName.trim().ifBlank { null }
                    )
                )
            },
            enabled = valid,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Save alarm") }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, type: KeyboardType = KeyboardType.Text, isError: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
    )
}
