package com.kiki.app.ui.handwriting

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.CheckboxStyle
import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HandwritingUiState(
    val source: HandwritingSource = HandwritingSource.TODAY_TASKS,
    val allTasks: List<TaskEntity> = emptyList(),
    val filteredTasks: List<TaskEntity> = emptyList(),
    val selectedTaskIds: Set<Long> = emptySet(),
    val customHeading: String = "My Handwritten Planner",
    val customText: String = "",
    val style: HandwritingStyle = HandwritingStyle.CAVEAT,
    val paper: PaperTemplate = PaperTemplate.RULED_CREAM,
    val ink: InkColor = InkColor.MIDNIGHT,
    val checkboxStyle: CheckboxStyle = CheckboxStyle.SQUARE,
    val fontSizeSp: Float = 20f,
    val lineSpacing: Float = 1.45f,
    val marginDp: Float = 28f,
    val previewBitmap: Bitmap? = null,
    val statusMessage: String? = null,
    val lastExport: ExportResult? = null,
    val isExporting: Boolean = false
)

class HandwritingViewModel(
    private val application: Application,
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val localPrefs = MutableStateFlow(HandwritingUiState())
    private var defaultsLoaded = false

    val uiState: StateFlow<HandwritingUiState> = combine(
        localPrefs,
        repository.observeTasks(),
        settingsDataStore.settingsFlow
    ) { state, allTasks, settings ->
        val base = if (!defaultsLoaded) {
            defaultsLoaded = true
            state.copy(
                style = settings.handwritingStyle,
                paper = settings.paperTemplate,
                ink = settings.inkColor,
                checkboxStyle = settings.checkboxStyle,
                fontSizeSp = settings.fontSizeSp,
                lineSpacing = settings.lineSpacingMultiplier,
                marginDp = settings.marginDp
            )
        } else {
            state
        }

        val todayEpoch = LocalDate.now().toEpochDay()
        val tomorrowEpoch = todayEpoch + 1
        val weekEndEpoch = todayEpoch + 6

        val matchingTasks = when (base.source) {
            HandwritingSource.TODAY_TASKS -> allTasks.filter { it.dueDateEpochDay <= todayEpoch }
            HandwritingSource.TOMORROW_TASKS -> allTasks.filter { it.dueDateEpochDay == tomorrowEpoch }
            HandwritingSource.WEEKLY_TASKS -> allTasks.filter { it.dueDateEpochDay in todayEpoch..weekEndEpoch }
            HandwritingSource.SELECTED_TASKS -> allTasks.filter { it.id in base.selectedTaskIds }
            HandwritingSource.CUSTOM_TEXT -> emptyList()
        }

        base.copy(
            allTasks = allTasks,
            filteredTasks = matchingTasks
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HandwritingUiState()
    )

    init {
        viewModelScope.launch {
            uiState.collect { state ->
                refreshPreview(state)
            }
        }
    }

    private fun buildRenderConfig(state: HandwritingUiState): HandwritingRenderConfig {
        val subtitle = when (state.source) {
            HandwritingSource.TODAY_TASKS -> "Today - ${LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d"))}"
            HandwritingSource.TOMORROW_TASKS -> "Tomorrow - ${LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("EEEE, MMM d"))}"
            HandwritingSource.WEEKLY_TASKS -> "Weekly Plan - ${LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d"))}"
            HandwritingSource.SELECTED_TASKS -> "Selected Tasks (${state.filteredTasks.size})"
            HandwritingSource.CUSTOM_TEXT -> LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy"))
        }
        return HandwritingRenderConfig(
            heading = state.customHeading.ifBlank { "My Handwritten Planner" },
            subtitle = subtitle,
            tasks = state.filteredTasks,
            customText = state.customText,
            includeTasks = state.source != HandwritingSource.CUSTOM_TEXT,
            style = state.style,
            paper = state.paper,
            ink = state.ink,
            checkboxStyle = state.checkboxStyle,
            fontSizeSp = state.fontSizeSp,
            lineSpacingMultiplier = state.lineSpacing,
            marginDp = state.marginDp
        )
    }

    private fun refreshPreview(state: HandwritingUiState) {
        viewModelScope.launch {
            val config = buildRenderConfig(state)
            val bmp = withContext(Dispatchers.Default) {
                HandwritingRenderer.renderPreviewBitmap(application, config)
            }
            localPrefs.value = localPrefs.value.copy(previewBitmap = bmp)
        }
    }

    fun setSource(source: HandwritingSource) {
        localPrefs.value = localPrefs.value.copy(source = source, statusMessage = null)
    }

    fun setSelectedTaskIds(ids: Set<Long>) {
        localPrefs.value = localPrefs.value.copy(
            source = if (ids.isNotEmpty()) HandwritingSource.SELECTED_TASKS else HandwritingSource.TODAY_TASKS,
            selectedTaskIds = ids
        )
    }

    fun toggleTaskId(id: Long) {
        val current = localPrefs.value.selectedTaskIds.toMutableSet()
        if (!current.add(id)) current.remove(id)
        localPrefs.value = localPrefs.value.copy(selectedTaskIds = current)
    }

    fun setHeading(heading: String) {
        localPrefs.value = localPrefs.value.copy(customHeading = heading)
    }

    fun setCustomText(text: String) {
        localPrefs.value = localPrefs.value.copy(customText = text)
    }

    fun appendSpokenText(spoken: String) {
        val current = localPrefs.value.customText
        val updated = if (current.isBlank()) spoken else "$current\n$spoken"
        localPrefs.value = localPrefs.value.copy(
            source = HandwritingSource.CUSTOM_TEXT,
            customText = updated
        )
    }

    fun applyFromKikiCommand(source: HandwritingSource, customText: String = "", heading: String? = null) {
        localPrefs.value = localPrefs.value.copy(
            source = source,
            customText = if (customText.isNotBlank()) customText else localPrefs.value.customText,
            customHeading = heading ?: localPrefs.value.customHeading
        )
    }

    fun setStyle(style: HandwritingStyle) {
        localPrefs.value = localPrefs.value.copy(style = style)
    }

    fun setPaper(paper: PaperTemplate) {
        localPrefs.value = localPrefs.value.copy(paper = paper)
    }

    fun setInk(ink: InkColor) {
        localPrefs.value = localPrefs.value.copy(ink = ink)
    }

    fun setCheckboxStyle(checkboxStyle: CheckboxStyle) {
        localPrefs.value = localPrefs.value.copy(checkboxStyle = checkboxStyle)
    }

    fun setFontSize(sizeSp: Float) {
        localPrefs.value = localPrefs.value.copy(fontSizeSp = sizeSp)
    }

    fun setLineSpacing(spacing: Float) {
        localPrefs.value = localPrefs.value.copy(lineSpacing = spacing)
    }

    fun setMargin(marginDp: Float) {
        localPrefs.value = localPrefs.value.copy(marginDp = marginDp)
    }

    fun exportPng(onReadyToShare: ((ExportResult) -> Unit)? = null) {
        viewModelScope.launch {
            localPrefs.value = localPrefs.value.copy(isExporting = true, statusMessage = null)
            val current = uiState.first()
            val config = buildRenderConfig(current)
            val result = withContext(Dispatchers.IO) {
                HandwritingRenderer.exportPng(application, config)
            }
            result.onSuccess { exported ->
                localPrefs.value = localPrefs.value.copy(
                    isExporting = false,
                    lastExport = exported,
                    statusMessage = if (exported.savedToPublicGalleryOrDocs) {
                        "Saved PNG to Pictures/Kiki"
                    } else {
                        "PNG ready to share"
                    }
                )
                onReadyToShare?.invoke(exported)
            }.onFailure { err ->
                localPrefs.value = localPrefs.value.copy(
                    isExporting = false,
                    statusMessage = "PNG export failed: ${err.localizedMessage}"
                )
            }
        }
    }

    fun exportPdf(onReadyToShare: ((ExportResult) -> Unit)? = null) {
        viewModelScope.launch {
            localPrefs.value = localPrefs.value.copy(isExporting = true, statusMessage = null)
            val current = uiState.first()
            val config = buildRenderConfig(current)
            val result = withContext(Dispatchers.IO) {
                HandwritingRenderer.exportPdf(application, config)
            }
            result.onSuccess { exported ->
                localPrefs.value = localPrefs.value.copy(
                    isExporting = false,
                    lastExport = exported,
                    statusMessage = if (exported.savedToPublicGalleryOrDocs) {
                        "Saved PDF to Documents/Kiki"
                    } else {
                        "PDF ready to share"
                    }
                )
                onReadyToShare?.invoke(exported)
            }.onFailure { err ->
                localPrefs.value = localPrefs.value.copy(
                    isExporting = false,
                    statusMessage = "PDF export failed: ${err.localizedMessage}"
                )
            }
        }
    }

    class Factory(
        private val application: Application,
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HandwritingViewModel(application, repository, settingsDataStore) as T
        }
    }
}
