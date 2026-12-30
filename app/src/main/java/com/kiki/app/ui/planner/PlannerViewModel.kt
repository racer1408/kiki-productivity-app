package com.kiki.app.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.model.ScheduleSlotEntity
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PlannerUiState(
    val selectedDayOffset: Int = 0,
    val selectedDate: LocalDate = LocalDate.now(),
    val slots: List<ScheduleSlotEntity> = emptyList(),
    val statusMessage: String? = null
)

class PlannerViewModel(
    private val repository: KikiRepository
) : ViewModel() {

    private val dayOffset = MutableStateFlow(0)
    private val statusMessage = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val slotsFlow = dayOffset.flatMapLatest { offset ->
        repository.observeScheduleForDate(LocalDate.now().plusDays(offset.toLong()).toEpochDay())
    }

    val uiState: StateFlow<PlannerUiState> = combine(
        dayOffset,
        slotsFlow,
        statusMessage
    ) { offset, slots, msg ->
        PlannerUiState(
            selectedDayOffset = offset,
            selectedDate = LocalDate.now().plusDays(offset.toLong()),
            slots = slots,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState()
    )

    fun selectDayOffset(offset: Int) {
        dayOffset.value = offset
        statusMessage.value = null
    }

    fun updateSlot(slot: ScheduleSlotEntity) {
        viewModelScope.launch {
            repository.updateScheduleSlot(slot)
            statusMessage.value = "Time slot updated."
        }
    }

    fun deleteSlot(slot: ScheduleSlotEntity) {
        viewModelScope.launch {
            repository.deleteScheduleSlot(slot)
        }
    }

    fun acceptSchedule() {
        viewModelScope.launch {
            val epoch = LocalDate.now().plusDays(dayOffset.value.toLong()).toEpochDay()
            repository.acceptScheduleForDate(epoch)
            statusMessage.value = "Schedule saved and accepted!"
        }
    }

    fun clearSchedule() {
        viewModelScope.launch {
            val epoch = LocalDate.now().plusDays(dayOffset.value.toLong()).toEpochDay()
            repository.replaceScheduleForDate(epoch, emptyList())
            statusMessage.value = "Schedule cleared."
        }
    }

    class Factory(private val repository: KikiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlannerViewModel(repository) as T
        }
    }
}
