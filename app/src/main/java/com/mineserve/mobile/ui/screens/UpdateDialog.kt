package com.mineserve.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineserve.mobile.BuildConfig
import com.mineserve.mobile.R
import com.mineserve.mobile.ui.McViewModel
import com.mineserve.mobile.ui.McViewModel.UpdateUiState
import com.mineserve.mobile.ui.theme.McShape
import com.mineserve.mobile.ui.theme.mineHostColors

@Composable
fun UpdateDialog(vm: McViewModel) {
    val visible by vm.updateDialogVisible.collectAsState()
    val state by vm.updateState.collectAsState()
    if (!visible) return
    val semanticColors = MaterialTheme.mineHostColors
    when (val current = state) {
        UpdateUiState.Checking -> AlertDialog(
            onDismissRequest = vm::dismissUpdateDialog,
            shape = McShape.Dialog,
            title = { Text("Đang kiểm tra bản cập nhật...") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        "Đang kết nối tới GitHub Releases để kiểm tra phiên bản mới nhất...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = vm::dismissUpdateDialog) { Text(stringResource(R.string.upd_cancel)) } }
        )
        is UpdateUiState.Available -> {
            val cleanTag = current.release.tag.trim().removePrefix("v").removePrefix("V")
            AlertDialog(
                onDismissRequest = vm::skipCurrentUpdate,
                shape = McShape.Dialog,
                title = { Text("Phát hiện bản cập nhật mới v$cleanTag") },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME} → Bản mới: v$cleanTag",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Hỗ trợ cài đè trực tiếp 100% — giữ nguyên toàn bộ Server, Thế giới (Map), Mod & Cấu hình, tự dọn file APK tạm sau khi xong.",
                            color = semanticColors.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            current.release.notes.ifBlank { stringResource(R.string.upd_notes_empty) },
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp).heightIn(max = 180.dp).verticalScroll(rememberScrollState())
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { vm.downloadUpdate(autoInstallWhenDone = true) },
                        shape = McShape.Control,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.success,
                            contentColor = semanticColors.onSuccess
                        )
                    ) {
                        Text("Cập nhật", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = vm::skipCurrentUpdate) {
                        Text("Bỏ qua", fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
        is UpdateUiState.Downloading -> {
            val cleanTag = current.release.tag.trim().removePrefix("v").removePrefix("V")
            AlertDialog(
                onDismissRequest = vm::dismissUpdateDialog,
                shape = McShape.Dialog,
                title = { Text("Đang tải bản cập nhật v$cleanTag...") },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        LinearProgressIndicator({ current.progress.coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                        Text(
                            "Tiến độ: ${(current.progress.coerceIn(0f, 1f) * 100).toInt()}% • Tự động mở trình cài đặt ngay khi tải xong.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = vm::dismissUpdateDialog) { Text("Ẩn xuống nền") }
                }
            )
        }
        is UpdateUiState.Downloaded -> {
            val cleanTag = current.release.tag.trim().removePrefix("v").removePrefix("V")
            AlertDialog(
                onDismissRequest = vm::skipCurrentUpdate,
                shape = McShape.Dialog,
                title = { Text("Đã tải xong bản v$cleanTag") },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            "File APK v$cleanTag đã được xác minh chữ ký số an toàn. Bấm \"Cập nhật ngay\" để cài đè trực tiếp không mất dữ liệu Server & Map.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { vm.installDownloadedUpdate(current.apkPath) },
                        shape = McShape.Control,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.success,
                            contentColor = semanticColors.onSuccess
                        )
                    ) {
                        Text("Cập nhật ngay", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = vm::skipCurrentUpdate) {
                        Text("Bỏ qua", fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
        is UpdateUiState.Failed -> AlertDialog(
            onDismissRequest = vm::dismissUpdateDialog,
            shape = McShape.Dialog,
            title = { Text(stringResource(R.string.upd_failed)) },
            text = {
                Text(
                    current.message,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (current.release == null) vm.checkForUpdate(manual = true) else vm.downloadUpdate(autoInstallWhenDone = true)
                }) {
                    Text(
                        if (current.release == null) stringResource(R.string.upd_retry_check) else stringResource(R.string.upd_retry_download),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = { TextButton(onClick = vm::dismissUpdateDialog) { Text(stringResource(R.string.upd_close)) } }
        )
        UpdateUiState.Idle -> Unit
    }
}
