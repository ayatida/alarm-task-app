package com.adishra.alarmtask.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.AlarmRepository
import com.adishra.alarmtask.scheduler.AlarmScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NextAlarm(val alarm: AlarmEntity, val triggerAt: Long)

class AlarmViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AlarmRepository.create(app)

    val alarms: StateFlow<List<AlarmEntity>> = repo.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val next: StateFlow<NextAlarm?> = repo.alarms.map { list ->
        list.filter { it.isEnabled }
            .mapNotNull { a -> AlarmScheduler.nextTriggerMillis(a)?.let { NextAlarm(a, it) } }
            .minByOrNull { it.triggerAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun get(id: Int): AlarmEntity? = repo.get(id)

    fun save(alarm: AlarmEntity) { viewModelScope.launch { repo.save(alarm) } }
    fun setEnabled(alarm: AlarmEntity, enabled: Boolean) { viewModelScope.launch { repo.setEnabled(alarm, enabled) } }
    fun delete(alarm: AlarmEntity) { viewModelScope.launch { repo.delete(alarm) } }
}
