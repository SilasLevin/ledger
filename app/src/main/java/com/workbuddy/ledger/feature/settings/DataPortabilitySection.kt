package com.workbuddy.ledger.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.data.csv.CsvModule
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DataPortabilitySection(viewModel: DataPortabilityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingModule by remember { mutableStateOf<CsvModule?>(null) }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let(viewModel::exportBackup)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::previewBackup)
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val module = pendingModule
        if (uri != null && module != null) viewModel.exportCsv(module, uri)
        pendingModule = null
    }
    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val module = pendingModule
        if (uri != null && module != null) viewModel.previewCsv(module, uri)
        pendingModule = null
    }

    Text("备份与迁移", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Backup, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("全量备份", style = MaterialTheme.typography.titleMedium)
                    Text("ZIP · 格式 v1 · 未加密", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("包含所有模块、周期执行记录和主题设置。恢复会替换当前账本，请先导出当前数据。", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row {
                Button(
                    onClick = {
                        val name = "账本备份-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".zip"
                        exportBackup.launch(name)
                    },
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                ) { Icon(Icons.Rounded.FileUpload, null); Text("导出") }
                Spacer(Modifier.padding(4.dp))
                OutlinedButton(
                    onClick = { importBackup.launch(arrayOf("application/zip", "application/octet-stream")) },
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                ) { Icon(Icons.Rounded.FileDownload, null); Text("恢复") }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("CSV 导入导出", style = MaterialTheme.typography.titleMedium)
            Text("UTF-8 · 追加导入 · 不触发自动扣款", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            CsvModule.entries.forEach { module ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(module.label, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { pendingModule = module; exportCsv.launch(module.fileName) },
                        enabled = !state.busy,
                    ) { Text("导出") }
                    TextButton(
                        onClick = { pendingModule = module; importCsv.launch(arrayOf("text/csv", "text/plain", "application/octet-stream")) },
                        enabled = !state.busy,
                    ) { Text("导入") }
                }
                if (module != CsvModule.entries.last()) HorizontalDivider()
            }
        }
    }
    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
    state.message?.let { Text(it, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.primary) }

    state.backupPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::dismissPreviews,
            title = { Text("确认恢复全量备份？") },
            text = {
                Column {
                    Text("记录总数：${preview.totalRecords}")
                    Text("备份时间：${Instant.ofEpochMilli(preview.manifest.createdAt).atZone(ZoneId.systemDefault()).toLocalDateTime()}")
                    Spacer(Modifier.height(12.dp))
                    Text("此操作会替换当前所有数据，且无法撤销。建议先导出当前备份。", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(onClick = viewModel::restoreBackup, enabled = !state.busy) { Text("替换并恢复") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissPreviews) { Text("取消") } },
        )
    }
    state.csvPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::dismissPreviews,
            title = { Text("${preview.module.label} CSV 预检") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text("有效数据：${preview.rowCount} 行")
                    if (preview.errors.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("错误（不会导入任何数据）", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                        preview.errors.forEach { Text(it, Modifier.padding(vertical = 3.dp), color = MaterialTheme.colorScheme.error) }
                    }
                    if (preview.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("提示", style = MaterialTheme.typography.titleMedium)
                        preview.warnings.forEach { Text(it, Modifier.padding(vertical = 3.dp)) }
                    }
                    if (preview.errors.isEmpty()) Text("导入采用追加模式，不覆盖已有记录。", Modifier.padding(top = 12.dp))
                }
            },
            confirmButton = {
                Button(onClick = viewModel::commitCsv, enabled = !state.busy && preview.errors.isEmpty() && preview.rowCount > 0) { Text("确认导入") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissPreviews) { Text("取消") } },
        )
    }
}
