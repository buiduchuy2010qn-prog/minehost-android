package com.mineserve.mobile.ui.screens

import androidx.compose.ui.res.stringResource
import com.mineserve.mobile.R

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineserve.mobile.ui.McViewModel
import com.mineserve.mobile.ui.theme.Card
import com.mineserve.mobile.ui.theme.Indigo
import com.mineserve.mobile.ui.theme.Ink
import com.mineserve.mobile.ui.theme.McIcon
import com.mineserve.mobile.ui.theme.McShape
import com.mineserve.mobile.ui.theme.McSpacing
import com.mineserve.mobile.ui.theme.MineHostSemanticColors
import com.mineserve.mobile.ui.theme.Muted
import com.mineserve.mobile.ui.theme.mineHostColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 日志页：只读可视化反馈（不是交互入口）。
 * - 顶部"返回"按钮回到概览
 * - 实时滚动展示 consoleFlow 输出
 * - 底部提供一条 send 框（受控、给高级用户用），不影响"全程不接触命令行"定位
 */
@Composable
fun LogsScreen(vm: McViewModel, onBack: () -> Unit) {
    val lines by vm.consoleLines.collectAsState()
    var input by remember { mutableStateOf("") }
    // 会话面板状态
    val serverState by vm.serverState.collectAsState()
    val termuxLines by vm.termuxLines.collectAsState()
    val termuxBusy by vm.termuxBusy.collectAsState()
    var termuxInput by remember { mutableStateOf("") }
    var mcExpanded by remember { mutableStateOf(true) }
    // Termux 会话默认收起（高级功能，默认折叠避免占用主界面）
    var termuxExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // 日志汉化开关（prefs，默认开启）；仅中文系统语言下生效
    val logPrefs = remember { context.getSharedPreferences("log_prefs", Context.MODE_PRIVATE) }
    var logLocalized by remember { mutableStateOf(logPrefs.getBoolean("localize", true)) }
    var showLogSettings by remember { mutableStateOf(false) }
    val isChineseLocale = java.util.Locale.getDefault().language == "zh"

    // 日志每 200ms 批量刷新一次。显示文本和颜色的计算放到后台线程完成，
    // 避免每次刷新都在主线程对全量行做汉化映射，导致触摸输入/滚动掉帧。
    val semantic = MaterialTheme.mineHostColors
    var displayLines by remember { mutableStateOf(emptyList<Pair<String, Color>>()) }
    LaunchedEffect(lines, logLocalized, isChineseLocale, semantic) {
        if (lines.isEmpty()) {
            displayLines = emptyList()
        } else {
            displayLines = withContext(Dispatchers.Default) {
                lines.map { line ->
                    val text = if (logLocalized && isChineseLocale) localizeLogLine(line) else line
                    text to consoleLineColor(line, semantic)
                }
            }
        }
    }

    // 日志行 → 稳定 id：日志缓冲是有界的，写满后会从头部裁剪旧行，用下标作 LazyColumn 的 key
    // 会在裁剪时把同一 key 指向不同内容，导致行内容闪变与滚动跳动。
    // 这里维护一份自增 id，并在每次刷新时按「上一帧尾部 ↔ 新一帧头部」的重叠区间复用旧 id。
    var logLineIds by remember { mutableStateOf(emptyList<Long>()) }
    var prevLogLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var nextLogId by remember { mutableStateOf(0L) }
    var termuxLineIds by remember { mutableStateOf(emptyList<Long>()) }
    var prevTermuxLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var nextTermuxId by remember { mutableStateOf(0L) }

    LaunchedEffect(lines) {
        if (lines.isEmpty()) {
            logLineIds = emptyList(); prevLogLines = emptyList(); nextLogId = 0L
        } else {
            val (ids, next) = assignStableLineIds(prevLogLines, logLineIds, lines, nextLogId)
            logLineIds = ids; nextLogId = next; prevLogLines = lines.toList()
        }
    }
    LaunchedEffect(termuxLines) {
        if (termuxLines.isEmpty()) {
            termuxLineIds = emptyList(); prevTermuxLines = emptyList(); nextTermuxId = 0L
        } else {
            val (ids, next) = assignStableLineIds(prevTermuxLines, termuxLineIds, termuxLines, nextTermuxId)
            termuxLineIds = ids; nextTermuxId = next; prevTermuxLines = termuxLines.toList()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 与其它子页面统一的返回栏度量：左侧 8dp 承接 40dp 返回键，右侧 16dp 与卡片对齐
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Card)
                .padding(start = 8.dp, end = McSpacing.Page, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(McIcon.Touch)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.s404),
                    tint = Ink,
                    modifier = Modifier.size(McIcon.Item)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("LOG STREAM", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text(stringResource(R.string.s557), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            // 日志设置齿轮按钮（汉化开关）
            IconButton(onClick = { showLogSettings = true }, modifier = Modifier.size(McIcon.Touch)) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.ui_log_localize),
                    tint = Indigo,
                    modifier = Modifier.size(McIcon.Item)
                )
            }
        }

        // 快捷指令栏：原版 MC 常用指令，横向滑动查看全部
        val quickCommands = listOf(
            R.string.cmd_time_day to "/time set day",
            R.string.cmd_time_night to "/time set night",
            R.string.cmd_weather_clear to "/weather clear",
            R.string.cmd_weather_rain to "/weather rain",
            R.string.cmd_weather_thunder to "/weather thunder",
            R.string.cmd_gamemode_survival to "/gamemode survival",
            R.string.cmd_gamemode_creative to "/gamemode creative",
            R.string.cmd_list to "/list",
            R.string.cmd_tps to "/tps",
            R.string.cmd_save_all to "/save-all",
            R.string.cmd_say to "/say ",
            R.string.cmd_kick to "/kick "
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = McSpacing.Page, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickCommands.forEach { (labelRes, cmd) ->
                androidx.compose.material3.TextButton(
                    onClick = { vm.sendCommand(cmd) },
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 44.dp).heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = McShape.Small,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = semantic.terminalInfo)
                ) {
                    Text(
                        stringResource(labelRes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // ── 会话面板 1：MC 终端（服务器运行中，或已有日志（含下载/初始化 bootstrap 日志）时显示） ──
        if (serverState.isRunning || lines.isNotEmpty()) {
            TerminalPanel(
                title = stringResource(R.string.mc_terminal),
                statusColor = semantic.terminalCmd,
                expanded = mcExpanded,
                onToggle = { mcExpanded = !mcExpanded },
                onCopy = {
                    if (lines.isNotEmpty()) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("MCServer Logs", lines.joinToString("\n")))
                        Toast.makeText(context, context.getString(R.string.s558, lines.size), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.s559), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = if (mcExpanded) Modifier.weight(1f) else Modifier
            ) {
        // 日志列表
        val listState = rememberLazyListState()
        // 进入页面时定位到最新日志（底部），而非顶部
        LaunchedEffect(Unit) {
            if (lines.isNotEmpty()) listState.scrollToItem(lines.size - 1)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(McShape.Card)
                .background(semantic.terminalBg)
        ) {
            if (lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.s561), color = semantic.terminalMuted, fontSize = 12.sp)
                }
            } else {
                // 自动滚动：仅当用户已位于底部附近时才跟随（瞬时，不打扰上翻）
                val atBottom by remember {
                    derivedStateOf {
                        val info = listState.layoutInfo
                        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                        lastVisible >= info.totalItemsCount - 3
                    }
                }
                androidx.compose.runtime.LaunchedEffect(lines.size, atBottom) {
                    if (lines.isNotEmpty() && atBottom) listState.scrollToItem(lines.size - 1)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        displayLines,
                        // id 列表与文本列表由不同 Effect 更新，短暂错位时用负数兜底，避免与真实 id 撞车导致重复 key 崩溃
                        key = { index, _ -> logLineIds.getOrNull(index) ?: (-1L - index) },
                        contentType = { _, _ -> "console-log" }
                    ) { _, (text, color) ->
                        Text(
                            text,
                            color = color, fontSize = 12.sp, fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 控制台输入框（受控，非交互式 UI 入口）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Card)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.s562), fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.height(0.dp))
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        vm.sendCommand(input)
                        input = ""
                    }
                },
                modifier = Modifier.size(McIcon.Touch)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.s563),
                    tint = Indigo,
                    modifier = Modifier.size(McIcon.Item)
                )
            }
        }
            }  // MC 终端面板结束
        } // if (serverState.isRunning || lines.isNotEmpty()) — MC 终端在服务器运行时或有日志（含下载/初始化）时显示

        // ── 会话面板 2：Termux 终端（始终显示） ──
            TerminalPanel(
                title = stringResource(R.string.termux_terminal),
                statusColor = semantic.terminalInfo,
                expanded = termuxExpanded,
                onToggle = { termuxExpanded = !termuxExpanded },
                onCopy = {
                    if (termuxLines.isNotEmpty()) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Termux Logs", termuxLines.joinToString("\n")))
                        Toast.makeText(context, context.getString(R.string.s558, termuxLines.size), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.s559), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = if (termuxExpanded) Modifier.weight(1f) else Modifier
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(McShape.Card)
                        .background(semantic.terminalBg)
                ) {
                    if (termuxLines.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.termux_placeholder), color = semantic.terminalMuted, fontSize = 12.sp)
                        }
                    } else {
                        val tState = rememberLazyListState()
                        LaunchedEffect(termuxLines.size) {
                            if (termuxLines.isNotEmpty()) tState.scrollToItem(termuxLines.size - 1)
                        }
                        LazyColumn(
                            state = tState,
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                termuxLines,
                                key = { index, _ -> termuxLineIds.getOrNull(index) ?: (-1L - index) },
                                contentType = { _, _ -> "termux-log" }
                            ) { _, line ->
                                Text(
                                    line,
                                    color = if (line.startsWith("$ ")) semantic.terminalCmd else semantic.terminalText,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Card)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = termuxInput,
                        onValueChange = { termuxInput = it },
                        placeholder = { Text(stringResource(R.string.termux_hint), fontSize = 12.sp) },
                        singleLine = true,
                        enabled = !termuxBusy,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.height(0.dp))
                    IconButton(
                        onClick = {
                            if (termuxInput.isNotBlank() && !termuxBusy) {
                                vm.execTermuxCommand(termuxInput)
                                termuxInput = ""
                            }
                        },
                        enabled = !termuxBusy,
                        modifier = Modifier.size(McIcon.Touch)
                    ) {
                        if (termuxBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(McIcon.Action), strokeWidth = 2.dp, color = Indigo)
                        } else {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.s563),
                                tint = Indigo,
                                modifier = Modifier.size(McIcon.Item)
                            )
                        }
                    }
                }
        }
    }

    // 日志设置弹窗（汉化开关）
    if (showLogSettings) {
        AlertDialog(
            onDismissRequest = { showLogSettings = false },
            shape = McShape.Dialog,
            title = { Text(stringResource(R.string.ui_log_localize), fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_log_localize), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.ui_log_localize_hint), color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    Switch(
                        checked = logLocalized,
                        onCheckedChange = {
                            logLocalized = it
                            logPrefs.edit().putBoolean("localize", it).apply()
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogSettings = false }) {
                    Text(stringResource(R.string.s620))
                }
            }
        )
    }
}

/**
 * 为日志行分配稳定递增 id，供 LazyColumn 的 key 使用。
 *
 * 日志缓冲是有界的：写满后会从头部丢弃旧行，因此「下标」与「内容」的对应关系会整体前移，
 * 直接拿 index 当 key 会在裁剪时把同一 key 指向不同内容，造成行内容闪变与滚动跳动。
 * 这里比较「上一帧尾部」与「新一帧头部」的重叠区间以复用旧 id，其余视为新增行分配新 id。
 *
 * @return 新 id 列表 to 下一个可用 id
 */
private fun assignStableLineIds(
    prevLines: List<String>,
    prevIds: List<Long>,
    newLines: List<String>,
    nextId: Long
): Pair<List<Long>, Long> {
    val maxOverlap = minOf(prevLines.size, newLines.size)
    var overlap = maxOverlap
    while (overlap > 0) {
        val offset = prevLines.size - overlap
        var same = true
        for (i in 0 until overlap) {
            if (prevLines[offset + i] != newLines[i]) { same = false; break }
        }
        if (same) break
        overlap--
    }
    val ids = ArrayList<Long>(newLines.size)
    val base = prevIds.size - overlap
    for (i in 0 until overlap) ids.add(prevIds[base + i])
    var id = nextId
    for (i in overlap until newLines.size) ids.add(id++)
    return ids to id
}

/** 日志行颜色（纯主线程判断，开销很小） */
private fun consoleLineColor(line: String, colors: MineHostSemanticColors): Color = when {
    line.contains("[ERROR]") || line.contains("ERROR") || line.contains("FATAL") -> colors.terminalError
    line.contains("[WARN]") || line.contains("WARN") -> colors.terminalWarn
    line.contains("[tunnel]") -> colors.terminalInfo
    line.contains("[crash]") -> colors.rust
    line.contains("[bootstrap]") -> colors.terminalCmd
    else -> colors.terminalText
}

// 正则只在进程生命周期内编译一次（原先每次 localizeLogLine 都重新编译）。
private val JOINED_RE = Regex("(\\w+) joined the game")
private val LEFT_RE = Regex("(\\w+) left the game")
private val ONLINE_RE = Regex("There are (\\d+) of a max of (\\d+) players online")
private val DONE_RE = Regex("Done \\(([\\d.]+)s\\)!.*")

/** Việt hóa trực tiếp các dòng nhật ký phổ biến (chỉ ở tầng hiển thị, giữ nguyên dữ liệu gốc) */
private fun localizeLogLine(line: String): String {
    return line
        .replace(JOINED_RE, "Người chơi $1 đã tham gia máy chủ")
        .replace(LEFT_RE, "Người chơi $1 đã rời máy chủ")
        .replace(ONLINE_RE, "Hiện đang trực tuyến $1/$2 người chơi")
        .replace("Saving worlds", "Đang lưu thế giới")
        .replace("Saved the game", "Đã lưu thế giới")
        .replace("Saved the world", "Đã lưu thế giới")
        .replace(DONE_RE, "Máy chủ khởi động hoàn tất ($1s)")
        .replace("You need to agree to the EULA", "Chưa đồng ý điều khoản EULA, không thể khởi động")
        .replace("Address already in use", "Cổng mạng đang bị chiếm dụng")
        .replace("BindException", "Lỗi mở cổng mạng (BindException)")
        .replace("Can't keep up", "Máy chủ đang quá tải / trễ nhịp TPS")
        .replace("OutOfMemoryError", "Tràn bộ nhớ RAM (OutOfMemoryError)")
        .replace("Java heap space", "Thiếu bộ nhớ Heap RAM cho Java")
        .replace("You are not white-listed", "Chưa có trong danh sách trắng (Whitelist)")
        .replace("Stopping the server", "Đang dừng máy chủ")
        .replace("Stopping server", "Đang dừng máy chủ")
        .replace("Autosaved", "Đã tự động lưu thế giới")
        .replace("Saving chunks", "Đang lưu các vùng bản đồ (Chunks)")
        .replace("Saving players", "Đang lưu dữ liệu người chơi")
        .replace("Internal Exception", "Lỗi nội bộ (Internal Exception)")
        .replace("Connection reset", "Kết nối bị đặt lại (Connection reset)")
        .replace("Connection refused", "Kết nối bị từ chối (Connection refused)")
        .replace("Timed out", "Quá thời gian kết nối (Timed out)")
}

/** 可折叠会话面板（标题栏：状态点 + 名称 + 展开/收起箭头） */
@Composable
private fun TerminalPanel(
    title: String,
    statusColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCopy: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = McSpacing.Page, vertical = 4.dp)
            .clip(McShape.Card)
            .background(Card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
            Spacer(Modifier.width(6.dp))
            Text(title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            // 会话面板各自的复制按钮（复制本面板日志）
            if (onCopy != null) {
                IconButton(onClick = onCopy, modifier = Modifier.size(McIcon.Touch)) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.s560),
                        tint = Indigo,
                        modifier = Modifier.size(McIcon.Action)
                    )
                }
            }
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(McIcon.Action)
            )
        }
        if (expanded) {
            // 占满父面板剩余高度，保证内部 content 的 weight(1f) 生效（否则日志区高度为 0 → 空白）
            Column(modifier = Modifier.fillMaxWidth().weight(1f)) { content() }
        }
    }
}
