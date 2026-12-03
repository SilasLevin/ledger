package com.workbuddy.ledger.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.backup.BackupManager
import com.workbuddy.ledger.data.backup.BackupPreview
import com.workbuddy.ledger.data.csv.CsvManager
import com.workbuddy.ledger.data.csv.CsvModule
import com.workbuddy.ledger.data.csv.CsvPreview
import com.workbuddy.ledger.feature.ledger.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DataPortabilityUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val backupPreview: BackupPreview? = null,
    val csvPreview: CsvPreview? = null,
)

@HiltViewModel
class DataPortabilityViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val csvManager: CsvManager,
) : ViewModel() {
    private val _state = MutableStateFlow(DataPortabilityUiState())
    val state: StateFlow<DataPortabilityUiState> = _state.asStateFlow()

    fun exportBackup(uri: Uri) = run("正在导出备份") {
        val count = backupManager.export(uri)
        "备份完成，共 $count 条记录"
    }

    fun previewBackup(uri: Uri) = run("正在校验备份") {
        val preview = backupManager.preview(uri)
        _state.value = _state.value.copy(backupPreview = preview)
        "备份校验通过，请确认恢复"
    }

    fun restoreBackup() {
        val preview = _state.value.backupPreview ?: return
        run("正在恢复备份") {
            backupManager.restore(preview)
            _state.value = _state.value.copy(backupPreview = null)
            "恢复完成，共 ${preview.totalRecords} 条记录"
        }
    }

    fun exportCsv(module: CsvModule, uri: Uri) = run("正在导出 CSV") {
        val count = csvManager.export(module, uri)
        "${module.label} CSV 已导出，共 $count 行"
    }

    fun previewCsv(module: CsvModule, uri: Uri) = run("正在检查 CSV") {
        val preview = csvManager.preview(module, uri)
        _state.value = _state.value.copy(csvPreview = preview)
        if (preview.errors.isEmpty()) "CSV 预检完成，请确认导入" else "CSV 发现 ${preview.errors.size} 个错误"
    }

    fun commitCsv() {
        val preview = _state.value.csvPreview ?: return
        run("正在导入 CSV") {
            val count = csvManager.commit(preview)
            _state.value = _state.value.copy(csvPreview = null)
            "导入完成，共 $count 行"
        }
    }

    fun dismissPreviews() {
        _state.value = _state.value.copy(backupPreview = null, csvPreview = null)
    }

    private fun run(workingMessage: String, block: suspend () -> String) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, message = workingMessage)
            runCatching { block() }
                .onSuccess { result -> _state.value = _state.value.copy(busy = false, message = result) }
                .onFailure { error -> _state.value = _state.value.copy(busy = false, message = error.userMessage()) }
        }
    }
}
