package com.adishra.alarmtask.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.RepeatType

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
    val time = rememberTimePickerState(initialHour = a.hour, initialMinute = a.minute, is24Hour = false)
    var task by remember { mutableStateOf(a.taskName) }
    var contactName by remember { mutableStateOf(a.contactName) }
    var contactPhone by remember { mutableStateOf(a.contactPhone) }
    var repeat by remember { mutableStateOf(a.repeatType) }
    var days by remember { mutableStateOf(a.selectedDays.toSet()) }
    val weeklyInvalid = repeat == RepeatType.WEEKLY && days.isEmpty()
    val valid = !weeklyInvalid // Task can be blank now (random)

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TimePicker(state = time)

        OutlinedTextField(
            value = task,
            onValueChange = { task = it },
            label = { Text("Task (blank for random physical task)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Notify contact on completion", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Contact Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Phone Number") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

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

        Button(
            onClick = {
                onSave(
                    a.copy(
                        hour = time.hour, minute = time.minute, taskName = task.trim(),
                        contactName = contactName.trim(),
                        contactPhone = contactPhone.trim(),
                        repeatType = repeat,
                        selectedDays = if (repeat == RepeatType.WEEKLY) days.sorted() else emptyList(),
                        isEnabled = true
                    )
                )
            },
            enabled = valid,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Save alarm") }
    }
}
