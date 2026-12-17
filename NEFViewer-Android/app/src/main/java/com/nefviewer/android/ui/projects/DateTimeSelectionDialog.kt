package com.nefviewer.android.ui.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.nefviewer.android.importer.ImportTimeSelection
import com.nefviewer.android.importer.SourceFile
import java.time.format.DateTimeFormatter

@Composable
fun DateTimeSelectionDialog(
    files: List<SourceFile>,
    onDismiss: () -> Unit,
    onApply: (Set<Int>) -> Unit,
) {
    val timestamps = remember(files) { files.map { it.dateTaken } }
    val groups = remember(timestamps) { ImportTimeSelection.groups(timestamps) }
    var dates by remember { mutableStateOf(groups.mapNotNull { it.date }.toSet()) }
    var includeUnknown by remember { mutableStateOf(groups.any { it.date == null }) }
    var startText by remember { mutableStateOf("00:00") }
    var endText by remember { mutableStateOf("23:59") }
    val startMinute = ImportTimeSelection.parseMinute(startText)
    val endMinute = ImportTimeSelection.parseMinute(endText)
    val timeValid = startMinute != null && endMinute != null && startMinute <= endMinute
    val matching = ImportTimeSelection.matchingIndices(
        timestamps = timestamps,
        dates = dates,
        includeUnknown = includeUnknown,
        startMinute = startMinute ?: 0,
        endMinute = endMinute ?: 1439,
    )
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("按拍摄日期 / 时间选择") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "依据 EXIF 拍摄时间，应用后替换当前勾选",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("拍摄日期", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        dates = groups.mapNotNull { it.date }.toSet()
                        includeUnknown = groups.any { it.date == null }
                    }) { Text("全部") }
                    TextButton(onClick = {
                        dates = emptySet()
                        includeUnknown = false
                    }) { Text("清空") }
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    items(groups, key = { it.date?.toString() ?: "unknown" }) { group ->
                        val isChecked = group.date?.let { it in dates } ?: includeUnknown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { selected ->
                                    if (group.date == null) {
                                        includeUnknown = selected
                                    } else {
                                        dates = if (selected) dates + group.date else dates - group.date
                                    }
                                },
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        dates = setOfNotNull(group.date)
                                        includeUnknown = group.date == null
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(group.date?.format(dateFormatter) ?: "时间未知")
                                Text(
                                    if (group.date == null) "${group.count} 张 · 不受时段限制" else "${group.count} 张",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = {
                                dates = setOfNotNull(group.date)
                                includeUnknown = group.date == null
                            }) { Text("仅此日") }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text("开始时间") },
                        placeholder = { Text("00:00") },
                        singleLine = true,
                        isError = startMinute == null || (endMinute != null && startMinute > endMinute),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text("结束时间") },
                        placeholder = { Text("23:59") },
                        singleLine = true,
                        isError = endMinute == null || (startMinute != null && startMinute > endMinute),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    if (!timeValid) "请输入有效的 24 小时制时间，且开始不晚于结束"
                    else "按设备时区计算，包含起止分钟",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (timeValid) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(matching)
                    onDismiss()
                },
                enabled = timeValid && matching.isNotEmpty(),
            ) { Text("选中 ${matching.size} 张") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
