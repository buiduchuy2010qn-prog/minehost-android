@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.mineserve.mobile.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.asImageBitmap
import com.mineserve.mobile.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mineserve.mobile.server.PlayerManager
import com.mineserve.mobile.ui.HeaderBlock
import com.mineserve.mobile.ui.EmptyHint
import com.mineserve.mobile.ui.McCard
import com.mineserve.mobile.ui.McViewModel
import com.mineserve.mobile.ui.SegmentedTabs
import com.mineserve.mobile.ui.SwipeableInstantSnackbarHost
import com.mineserve.mobile.ui.showInstantSnackbar
import com.mineserve.mobile.ui.theme.Coral
import com.mineserve.mobile.ui.theme.CoralSoft
import com.mineserve.mobile.ui.theme.Indigo
import com.mineserve.mobile.ui.theme.IndigoSoft
import com.mineserve.mobile.ui.theme.McIcon
import com.mineserve.mobile.ui.theme.McShape
import com.mineserve.mobile.ui.theme.McSpacing
import com.mineserve.mobile.ui.theme.Mint
import com.mineserve.mobile.ui.theme.MintSoft
import com.mineserve.mobile.ui.theme.Muted
import com.mineserve.mobile.ui.theme.mineHostColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private enum class PlayerListTab(val labelRes: Int) {
    Online(R.string.s657),
    History(R.string.s677),
    Ops(R.string.s658),
    Whitelist(R.string.s659),
    Banned(R.string.s660)
}

private enum class HistoryFilterMode(val label: String) {
    ALL("Tất cả"),
    ONLINE("Online"),
    OFFLINE("Offline")
}

private enum class HistorySortMode(val label: String) {
    RECENT("Mới tham gia gần đây"),
    NAME("Tên A → Z"),
    PLAYTIME("Thời gian chơi nhiều nhất")
}

private enum class BanDuration(val labelRes: Int, val value: String) {
    FOREVER(R.string.s661, ""),
    MIN30(R.string.s662, "30m"),
    HOUR1(R.string.s663, "1h"),
    HOURS6(R.string.s664, "6h"),
    DAY1(R.string.s665, "1d"),
    DAYS7(R.string.s666, "7d"),
    DAYS30(R.string.s667, "30d")
}

private enum class OpLevel(val labelRes: Int, val value: Int) {
    L1(R.string.s668, 1),
    L2(R.string.s669, 2),
    L3(R.string.s670, 3),
    L4(R.string.s671, 4)
}

private fun matchesPlayerQuery(name: String, query: String): Boolean {
    val normalizedName = name.filterNot(Char::isWhitespace).lowercase()
    val normalizedQuery = query.filterNot(Char::isWhitespace).lowercase()
    if (normalizedQuery.isBlank()) return true
    if (normalizedName.contains(normalizedQuery)) return true
    var cursor = 0
    normalizedName.forEach { char ->
        if (cursor < normalizedQuery.length && char == normalizedQuery[cursor]) cursor++
    }
    return cursor == normalizedQuery.length
}

/**
 * 玩家管理页（重构版）
 *
 * 优化点：
 *  - 命令发送前校验服务器运行状态，未运行给明确错误反馈
 *  - 命令后延迟 600ms 再刷新列表，避免读到旧 JSON
 *  - 新增限时封禁（tempban）、白名单开关、OP 等级选择
 *  - 每个列表加搜索框
 *  - 点击列表项弹出玩家详情对话框
 *  - 移除冗余的快捷操作卡片（操作整合到列表行）
 *  - 服务器未运行时显示醒目状态横幅
 */
@Composable
fun PlayersScreen(
    vm: McViewModel,
    onNavigateProperties: () -> Unit = {},
    onNavigateOpGuide: () -> Unit = {},
    onPlayerTools: () -> Unit = {}
) {
    val serverState by vm.serverState.collectAsState()
    val ops by vm.ops.collectAsState()
    val whitelist by vm.whitelist.collectAsState()
    val banned by vm.bannedPlayers.collectAsState()
    val whitelistEnabled by vm.whitelistEnabled.collectAsState()
    val defaultOpLevel by vm.defaultOpLevel.collectAsState()
    val onlinePlayers by vm.onlinePlayerNames.collectAsState()
    val playerHistory by vm.playerHistory.collectAsState()
    val knownPlayers by vm.knownServerPlayers.collectAsState()
    val config by vm.config.collectAsState()
    val termuxBootstrapped by vm.isBootstrapped.collectAsState()
    val rustEngineStatus by vm.rustEngineStatus.collectAsState()
    val activeCore = config.installedCores.find { it.name == config.activeCoreName }
    val envReady = termuxBootstrapped ||
        activeCore?.core == com.mineserve.mobile.data.ServerCore.Pumpkin ||
        rustEngineStatus.isNativeRustEnabled
    val activitySummaries = remember(playerHistory, onlinePlayers, serverState.isRunning) {
        vm.playerActivitySummaries()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(PlayerListTab.Online) }
    var detailPlayer by remember { mutableStateOf<DetailInfo?>(null) }
    var detailInitialTab by remember { mutableStateOf(0) }
    var showHistory by remember { mutableStateOf(false) }
    val historyExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> uri?.let(vm::exportPlayerHistory) }

    // 进入页面/切换核心/服务器启动状态变化时刷新 OP/白名单/封禁列表
    // （服务器启动完成后 ops.json 等才会生成，故监听 isRunning）
    LaunchedEffect(envReady, config.activeCoreName, serverState.isRunning) {
        if (envReady && config.activeCoreName != null) {
            vm.refreshPlayers()
        }
    }
    // 进入在线玩家 tab 时发送 list 命令，全量校正在线名单
    LaunchedEffect(activeTab) {
        if (activeTab == PlayerListTab.Online) vm.refreshOnlinePlayers()
    }
    LaunchedEffect(Unit) { vm.errorFlow.collectLatest { snackbarHostState.showInstantSnackbar(it) } }
    LaunchedEffect(Unit) { vm.messageFlow.collectLatest { snackbarHostState.showInstantSnackbar(it) } }

            val isRunning = serverState.isRunning

    Scaffold(
        snackbarHost = { SwipeableInstantSnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            TextButton(onClick = onPlayerTools, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Skin, danh hiệu & bảo vệ OP →")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderBlock(
                    eyebrow = stringResource(R.string.eyebrow_players),
                    title = stringResource(R.string.s672),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showHistory = true },
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(McIcon.Touch)
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = stringResource(R.string.s673),
                        tint = Indigo,
                        modifier = Modifier.size(McIcon.Item)
                    )
                }
            }

            // ── 服务器状态横幅 ──
            ServerStatusBanner(
                isRunning = isRunning,
                isBootstrapped = envReady,
                hasActiveCore = activeCore != null,
                onlineCount = if (isRunning) onlinePlayers.size.coerceAtLeast(serverState.onlinePlayers) else 0,
                maxPlayers = serverState.maxPlayers,
                onRefresh = { vm.refreshPlayers(); vm.refreshOnlinePlayers() }
            )

            // ── 标签切换 (Ngắn gọn, không bao giờ bị cắt chữ "...") ──
            val playerTabs = PlayerListTab.values()
            SegmentedTabs(
                options = playerTabs.map { tab ->
                    val count = when (tab) {
                        PlayerListTab.Online -> if (isRunning) onlinePlayers.size else 0
                        PlayerListTab.History -> activitySummaries.size
                        PlayerListTab.Ops -> ops.size
                        PlayerListTab.Whitelist -> whitelist.size
                        PlayerListTab.Banned -> banned.size
                    }
                    val tabLabel = when (tab) {
                        PlayerListTab.Online -> "Online"
                        PlayerListTab.History -> "Lịch sử"
                        PlayerListTab.Ops -> "OP"
                        PlayerListTab.Whitelist -> "Trắng"
                        PlayerListTab.Banned -> "Cấm"
                    }
                    if (count > 0) "$tabLabel ($count)" else tabLabel
                },
                selectedIndex = playerTabs.indexOf(activeTab),
                modifier = Modifier.padding(horizontal = McSpacing.Page, vertical = 4.dp),
                onSelect = { index -> playerTabs.getOrNull(index)?.let { activeTab = it } }
            )

            when (activeTab) {
                PlayerListTab.Online -> {
                    OnlineTab(
                        players = if (isRunning) onlinePlayers else emptyList(),
                        summaries = activitySummaries,
                        ops = ops,
                        isRunning = isRunning,
                        onRefresh = { vm.refreshOnlinePlayers(); vm.refreshPlayers() },
                        onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Activity(it) },
                        onOpenInventory = { detailInitialTab = 1; detailPlayer = DetailInfo.Activity(it) },
                        onToggleOp = { name, isOp -> if (isOp) vm.deopPlayer(name) else vm.opPlayer(name) },
                        onCopy = { name ->
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MC Player", name))
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.s188, name)) }
                        },
                        onKick = { name -> vm.kickPlayer(name) },
                        onSetGameMode = { name, mode -> vm.setGameMode(name, mode) }
                    )
                    // Hiển thị luôn Phần B — Lịch sử người chơi đã từng tham gia ngay bên dưới Phần A
                    PersistentPlayerHistorySection(
                        summaries = activitySummaries,
                        history = playerHistory,
                        ops = ops,
                        whitelist = whitelist,
                        isRunning = isRunning,
                        onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Activity(it) },
                        onOpenInventory = { detailInitialTab = 1; detailPlayer = DetailInfo.Activity(it) },
                        onToggleOp = { name, isOp -> if (isOp) vm.deopPlayer(name) else vm.opPlayer(name) },
                        onToggleWhitelist = { name, isWl -> if (isWl) vm.whitelistRemove(name) else vm.whitelistAdd(name) },
                        onSetGameMode = { name, mode -> vm.setGameMode(name, mode) },
                        onCopyText = { textToCopy ->
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MC Player Info", textToCopy))
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.s188, textToCopy)) }
                        },
                        onDeleteRecord = { playerName -> vm.deletePlayerHistoryForPlayer(playerName) },
                        onClearAll = { vm.clearPlayerHistory() },
                        onExportCsv = { historyExportLauncher.launch("player_activity.csv") }
                    )
                }
                PlayerListTab.History -> {
                    PersistentPlayerHistorySection(
                        summaries = activitySummaries,
                        history = playerHistory,
                        ops = ops,
                        whitelist = whitelist,
                        isRunning = isRunning,
                        onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Activity(it) },
                        onOpenInventory = { detailInitialTab = 1; detailPlayer = DetailInfo.Activity(it) },
                        onToggleOp = { name, isOp -> if (isOp) vm.deopPlayer(name) else vm.opPlayer(name) },
                        onToggleWhitelist = { name, isWl -> if (isWl) vm.whitelistRemove(name) else vm.whitelistAdd(name) },
                        onSetGameMode = { name, mode -> vm.setGameMode(name, mode) },
                        onCopyText = { textToCopy ->
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MC Player Info", textToCopy))
                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.s188, textToCopy)) }
                        },
                        onDeleteRecord = { playerName -> vm.deletePlayerHistoryForPlayer(playerName) },
                        onClearAll = { vm.clearPlayerHistory() },
                        onExportCsv = { historyExportLauncher.launch("player_activity.csv") }
                    )
                }
                PlayerListTab.Ops -> OpsTab(
                    ops = ops,
                    knownPlayers = knownPlayers,
                    isRunning = isRunning,
                    defaultOpLevel = defaultOpLevel,
                    onOpAddDefault = { vm.opPlayer(it) },
                    onOpAdd = { name, level -> vm.opPlayerWithLevel(name, level) },
                    onNavigateProperties = onNavigateProperties,
                    onNavigateOpGuide = onNavigateOpGuide,
                    onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Op(it) }
                )
                PlayerListTab.Whitelist -> WhitelistTab(
                    whitelist = whitelist,
                    knownPlayers = knownPlayers,
                    isRunning = isRunning,
                    whitelistEnabled = whitelistEnabled,
                    onToggle = { vm.toggleWhitelist(it) },
                    onWhitelistAdd = { vm.whitelistAdd(it) },
                    onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Whitelist(it) }
                )
                PlayerListTab.Banned -> BannedTab(
                    banned = banned,
                    knownPlayers = knownPlayers,
                    isRunning = isRunning,
                    onBan = { name, duration, reason ->
                        if (duration.isBlank()) vm.banPlayer(name, reason)
                        else vm.tempBanPlayer(name, duration, reason)
                    },
                    onShowDetail = { detailInitialTab = 0; detailPlayer = DetailInfo.Banned(it) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // 详情对话框
    detailPlayer?.let { info ->
        PlayerDetailDialog(
            vm = vm,
            info = info,
            initialTab = detailInitialTab,
            activity = activitySummaries.firstOrNull { it.player.equals(info.playerName(), ignoreCase = true) },
            isPlayerOnline = isRunning && onlinePlayers.any { it.equals(info.playerName(), ignoreCase = true) },
            isRunning = isRunning,
            onDismiss = {
                vm.clearSelectedInventoryState()
                detailPlayer = null
            },
            onDeleteHistory = { playerName ->
                vm.deletePlayerHistoryForPlayer(playerName)
                vm.clearSelectedInventoryState()
                detailPlayer = null
            },
            onDeop = { vm.deopPlayer(it); vm.clearSelectedInventoryState(); detailPlayer = null },
            onWhitelistRemove = { vm.whitelistRemove(it); vm.clearSelectedInventoryState(); detailPlayer = null },
            onPardon = { vm.pardonPlayer(it); vm.clearSelectedInventoryState(); detailPlayer = null },
            onKick = { vm.kickPlayer(it, context.getString(R.string.s675)); vm.clearSelectedInventoryState(); detailPlayer = null },
            onBan = { vm.banPlayer(it, context.getString(R.string.s676)); vm.clearSelectedInventoryState(); detailPlayer = null },
            onSetGameMode = { name, mode -> vm.setGameMode(name, mode) },
            onGiveXp = { name, amount -> vm.giveXp(name, amount) }
        )
    }

    // 玩家进服/离服历史记录对话框
    if (showHistory) {
        PlayerHistoryDialog(
            history = playerHistory,
            summaries = activitySummaries,
            onDismiss = { showHistory = false },
            onExport = { historyExportLauncher.launch("player_activity.csv") },
            onClear = vm::clearPlayerHistory,
            onShowPlayer = { detailPlayer = DetailInfo.Activity(it) }
        )
    }
}

// ── 玩家历史记录对话框 ──────────────────────────────────────────────

@Composable
private fun PlayerHistoryDialog(
    history: List<McViewModel.PlayerHistoryEntry>,
    summaries: List<McViewModel.PlayerActivitySummary>,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onClear: () -> Unit,
    onShowPlayer: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var clearConfirm by remember { mutableStateOf(false) }
    val filtered = remember(history, search) { history.filter { matchesPlayerQuery(it.player, search) } }
    AlertDialog(
        shape = McShape.Dialog,
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = Indigo, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.s677), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.s678), color = Muted, fontSize = 12.sp)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(stringResource(R.string.player_history_summary, summaries.size, formatActivitySeconds(summaries.sumOf { it.totalSeconds })), color = Muted, fontSize = 12.sp)
                    OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text(stringResource(R.string.player_search)) })
                    filtered.forEach { h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onShowPlayer(h.player) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isJoin = h.event == stringResource(R.string.s189)
                            Box(
                                modifier = Modifier
                                    .clip(McShape.Chip)
                                    .background(if (isJoin) MintSoft else CoralSoft)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    h.event,
                                    color = if (isJoin) Mint else Coral,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    h.player,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(buildString { append(h.time); if (h.sessionStart != null && h.sessionEnd != null) append("  |  ${formatActivitySeconds(((h.sessionEnd - h.sessionStart) / 1000).coerceAtLeast(0))}"); if (h.interrupted) append("  |  Gián đoạn") }, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onExport) { Text(stringResource(R.string.player_export_csv)) }
                TextButton(onClick = { clearConfirm = true }) { Text(stringResource(R.string.player_clear), color = Coral) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.s620)) }
            }
        }
    )
    if (clearConfirm) AlertDialog(shape = McShape.Dialog, onDismissRequest = { clearConfirm = false }, title = { Text(stringResource(R.string.player_clear_title)) }, text = { Text(stringResource(R.string.player_clear_hint)) }, confirmButton = { TextButton(onClick = { onClear(); clearConfirm = false }) { Text(stringResource(R.string.player_clear), color = Coral) } }, dismissButton = { TextButton(onClick = { clearConfirm = false }) { Text(stringResource(R.string.props_cancel)) } })
}

@Composable
private fun formatActivitySeconds(seconds: Long): String = when {
    seconds >= 3600 -> stringResource(R.string.fmt_hours_min, seconds / 3600, (seconds % 3600) / 60)
    seconds >= 60 -> stringResource(R.string.fmt_minutes, seconds / 60)
    else -> stringResource(R.string.fmt_seconds, seconds)
}

// ── 服务器状态横幅 ──────────────────────────────────────────────────

@Composable
private fun ServerStatusBanner(
    isRunning: Boolean,
    isBootstrapped: Boolean,
    hasActiveCore: Boolean,
    onlineCount: Int,
    maxPlayers: Int,
    onRefresh: () -> Unit
) {
    McCard(
        title = stringResource(R.string.s679),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.s333),
                    tint = Indigo,
                    modifier = Modifier.size(16.dp).clickable { onRefresh() }
                )
            }
        }
    ) {
        if (!isBootstrapped) {
            StatusRow(color = Coral, text = stringResource(R.string.s680))
        } else if (!hasActiveCore) {
            StatusRow(color = Coral, text = stringResource(R.string.s681))
        } else if (!isRunning) {
            StatusRow(color = Coral, text = stringResource(R.string.s682))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Mint)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    stringResource(R.string.s683, onlineCount, maxPlayers),
                    color = Mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StatusRow(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Spacer(Modifier.size(6.dp))
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ── 在线玩家标签 ────────────────────────────────────────────────────

@Composable
private fun OnlineTab(
    players: List<String>,
    summaries: List<McViewModel.PlayerActivitySummary>,
    ops: List<PlayerManager.OpEntry>,
    isRunning: Boolean,
    onRefresh: () -> Unit,
    onShowDetail: (String) -> Unit,
    onOpenInventory: (String) -> Unit,
    onToggleOp: (String, Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onKick: (String) -> Unit,
    onSetGameMode: (String, Int) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filteredPlayers = remember(players, search) { players.filter { matchesPlayerQuery(it, search) } }
    McCard(title = "Phần A — Người chơi đang trực tuyến (${if (isRunning) players.size else 0})") {
        if (isRunning) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                label = { Text(stringResource(R.string.player_search), fontSize = 12.sp) }
            )
        }
        if (!isRunning) {
            StatusRow(color = Coral, text = "Server đang dừng — hiện không có ai trực tuyến. Xem danh sách người chơi đã từng tham gia ở Phần B bên dưới.")
        } else if (filteredPlayers.isEmpty()) {
            EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s685))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredPlayers.forEach { name ->
                    val summary = summaries.firstOrNull { it.player.equals(name, ignoreCase = true) }
                    val isPlayerOp = ops.any { it.name.equals(name, ignoreCase = true) }
                    OnlinePlayerRow(
                        name = name,
                        summary = summary,
                        isOp = isPlayerOp,
                        onShowDetail = { onShowDetail(name) },
                        onOpenInventory = { onOpenInventory(name) },
                        onToggleOp = { onToggleOp(name, isPlayerOp) },
                        onCopy = { onCopy(name) },
                        onKick = { onKick(name) },
                        onSetGameMode = { mode -> onSetGameMode(name, mode) }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onRefresh, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Indigo)
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.s686), color = Indigo, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun OnlinePlayerRow(
    name: String,
    summary: McViewModel.PlayerActivitySummary?,
    isOp: Boolean,
    onShowDetail: () -> Unit,
    onOpenInventory: () -> Unit,
    onToggleOp: () -> Unit,
    onCopy: () -> Unit,
    onKick: () -> Unit,
    onSetGameMode: (Int) -> Unit
) {
    var modeMenuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(IndigoSoft)
            .clickable(onClick = onShowDetail)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinecraftPlayerAvatar(name = name, isOnline = true, size = 38.dp)
            Spacer(Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (isOp) "$name (OP)" else name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(McShape.Chip)
                            .background(Mint.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "Trực tuyến",
                            color = Mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                val joinText = summary?.currentSessionJoinTime ?: summary?.lastJoinTime
                val sessionSec = summary?.currentSessionSeconds ?: 0L
                Text(
                    buildString {
                        if (isOp) append("Đang là OP • ")
                        if (!joinText.isNullOrBlank()) append("Vào lúc: $joinText")
                        if (sessionSec > 0L) append(" • Phiên này: ${formatActivitySeconds(sessionSec)}")
                    }.ifBlank { stringResource(R.string.s318) },
                    color = Mint,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Sao chép tên người chơi
            IconButton(onClick = onCopy, modifier = Modifier.size(McIcon.Touch)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.s687), tint = Indigo, modifier = Modifier.size(18.dp))
            }
            // Đuổi (Kick) người chơi
            IconButton(onClick = onKick, modifier = Modifier.size(McIcon.Touch)) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = stringResource(R.string.s688), tint = Coral, modifier = Modifier.size(18.dp))
            }
            // Chuyển chế độ chơi
            Box {
                IconButton(onClick = { modeMenuOpen = true }, modifier = Modifier.size(McIcon.Touch)) {
                    Icon(Icons.Rounded.VideogameAsset, contentDescription = stringResource(R.string.s689), tint = Indigo, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = modeMenuOpen, onDismissRequest = { modeMenuOpen = false }) {
                    listOf(R.string.s281 to 0, R.string.s282 to 1, R.string.s283 to 2, R.string.s284 to 3).forEach { (labelRes, mode) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(labelRes), fontSize = 12.sp) },
                            onClick = { modeMenuOpen = false; onSetGameMode(mode) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AssistChip(
                onClick = onOpenInventory,
                label = {
                    Text(
                        "Mở Túi đồ",
                        color = Indigo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            )
            AssistChip(
                onClick = onToggleOp,
                label = {
                    Text(
                        if (isOp) "Đang là OP (Bấm gỡ)" else "Cấp OP (1 chạm)",
                        color = if (isOp) Coral else MaterialTheme.mineHostColors.warning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            )
        }
    }
}

@Composable
private fun PersistentPlayerHistorySection(
    summaries: List<McViewModel.PlayerActivitySummary>,
    history: List<McViewModel.PlayerHistoryEntry>,
    ops: List<PlayerManager.OpEntry>,
    whitelist: List<PlayerManager.WhitelistEntry>,
    isRunning: Boolean,
    onShowDetail: (String) -> Unit,
    onOpenInventory: (String) -> Unit,
    onToggleOp: (String, Boolean) -> Unit,
    onToggleWhitelist: (String, Boolean) -> Unit,
    onSetGameMode: (String, Int) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearAll: () -> Unit,
    onExportCsv: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(HistoryFilterMode.ALL) }
    var sortMode by remember { mutableStateOf(HistorySortMode.RECENT) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var pendingDeletePlayer by remember { mutableStateOf<String?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filteredSummaries = remember(summaries, search, filterMode, sortMode) {
        summaries
            .filter { item ->
                val matchQuery = matchesPlayerQuery(item.player, search) ||
                    (item.uuid?.contains(search.trim(), ignoreCase = true) == true)
                val matchFilter = when (filterMode) {
                    HistoryFilterMode.ALL -> true
                    HistoryFilterMode.ONLINE -> item.active
                    HistoryFilterMode.OFFLINE -> !item.active
                }
                matchQuery && matchFilter
            }
            .let { list ->
                when (sortMode) {
                    HistorySortMode.RECENT -> list.sortedWith(
                        compareByDescending<McViewModel.PlayerActivitySummary> { it.active }
                            .thenByDescending { it.lastJoinMs }
                    )
                    HistorySortMode.NAME -> list.sortedBy { it.player.lowercase(java.util.Locale.ROOT) }
                    HistorySortMode.PLAYTIME -> list.sortedWith(
                        compareByDescending<McViewModel.PlayerActivitySummary> { it.totalSeconds }
                            .thenByDescending { it.lastJoinMs }
                    )
                }
            }
    }

    McCard(
        title = "Phần B — Lịch sử người chơi đã từng tham gia (${summaries.size})"
    ) {
        Text(
            "Danh sách được lưu bền vững theo từng server trên thiết bị — giữ nguyên ngay cả sau khi dừng server, đóng ứng dụng hoặc khởi động lại điện thoại.",
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))

        // Thống kê nhanh
        val onlineCount = summaries.count { it.active }
        val offlineCount = summaries.size - onlineCount
        val totalPlaySec = summaries.sumOf { it.totalSeconds }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(McShape.Control)
                .background(IndigoSoft)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Tổng: ${summaries.size} người ($onlineCount online • $offlineCount ngoại tuyến)",
                color = Indigo,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "Tích lũy: ${formatActivitySeconds(totalPlaySec)}",
                color = Muted,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        // Ô tìm kiếm toàn chiều ngang + Nút Sắp xếp tách dòng gọn gàng
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Tìm theo tên người chơi hoặc UUID...", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )

        Spacer(Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { sortMenuOpen = true },
                shape = McShape.Control,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
            ) {
                Text(
                    "Sắp xếp: ${sortMode.label}",
                    color = Indigo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                HistorySortMode.values().forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.label, fontSize = 12.sp) },
                        onClick = {
                            sortMode = mode
                            sortMenuOpen = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Bộ lọc trạng thái: Tất cả / Online / Offline (vừa khít 1 dòng, không bị cắt "...")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HistoryFilterMode.values().forEach { mode ->
                val selected = filterMode == mode
                val count = when (mode) {
                    HistoryFilterMode.ALL -> summaries.size
                    HistoryFilterMode.ONLINE -> onlineCount
                    HistoryFilterMode.OFFLINE -> offlineCount
                }
                if (selected) {
                    Button(
                        onClick = { filterMode = mode },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = McShape.Control,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("${mode.label} ($count)", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    OutlinedButton(
                        onClick = { filterMode = mode },
                        shape = McShape.Control,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("${mode.label} ($count)", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (summaries.isEmpty()) {
            EmptyHint(
                icon = Icons.Rounded.History,
                text = "Chưa có lịch sử người chơi nào trên server này. Khi bạn bè tham gia server, tên, UUID, thời điểm vào/rời và thời gian chơi sẽ tự động lưu lại tại đây."
            )
        } else if (filteredSummaries.isEmpty()) {
            EmptyHint(
                icon = Icons.Rounded.Search,
                text = "Không tìm thấy người chơi nào khớp với bộ lọc hiện tại."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredSummaries.forEach { item ->
                    val isPlayerOp = ops.any { it.name.equals(item.player, ignoreCase = true) }
                    val isPlayerWl = whitelist.any { it.name.equals(item.player, ignoreCase = true) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (item.active) MintSoft else IndigoSoft)
                            .clickable { onShowDetail(item.player) }
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinecraftPlayerAvatar(name = item.player, isOnline = item.active, size = 38.dp)
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        if (isPlayerOp) "${item.player} (OP)" else item.player,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(McShape.Chip)
                                            .background((if (item.active) Mint else Muted).copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            if (item.active) "Trực tuyến" else "Ngoại tuyến",
                                            color = if (item.active) Mint else Muted,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Text(
                                    "UUID: ${item.uuid ?: "Chưa ghi nhận UUID"}",
                                    color = Muted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onCopyText(item.uuid ?: item.player) },
                                modifier = Modifier.size(McIcon.Touch)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép", tint = Indigo, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { pendingDeletePlayer = item.player },
                                modifier = Modifier.size(McIcon.Touch)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Xóa bản ghi", tint = Coral, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        // Thanh Mở Túi Đồ, Cấp Quyền & Đổi Chế Độ Chơi 1 chạm ngay trên từng thẻ người chơi
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AssistChip(
                                onClick = { onOpenInventory(item.player) },
                                label = {
                                    Text(
                                        "Mở Túi đồ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Indigo
                                    )
                                }
                            )
                            AssistChip(
                                onClick = { onToggleOp(item.player, isPlayerOp) },
                                label = {
                                    Text(
                                        if (isPlayerOp) "Đang là OP (Bấm gỡ)" else "Cấp OP (1 chạm)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isPlayerOp) Coral else MaterialTheme.mineHostColors.warning
                                    )
                                }
                            )
                            AssistChip(
                                onClick = { onToggleWhitelist(item.player, isPlayerWl) },
                                label = {
                                    Text(
                                        if (isPlayerWl) "Đã Whitelist (Bấm gỡ)" else "+Whitelist",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Indigo
                                    )
                                }
                            )
                            if (isRunning && item.active) {
                                AssistChip(
                                    onClick = { onSetGameMode(item.player, 1) },
                                    label = { Text("Sáng tạo", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                )
                                AssistChip(
                                    onClick = { onSetGameMode(item.player, 0) },
                                    label = { Text("Sinh tồn", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            buildString {
                                append("• Lần đầu vào: ${item.firstSeenTime ?: "Chưa rõ"}\n")
                                append("• Vào gần nhất: ${item.lastJoinTime ?: "Chưa rõ"}\n")
                                append("• Rời gần nhất: ${item.lastLeaveTime ?: "Chưa rõ"}\n")
                                append("• Số lần tham gia: ${item.sessions} phiên • Tổng thời gian chơi: ${formatActivitySeconds(item.totalSeconds)}")
                            },
                            color = Muted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        if (summaries.isNotEmpty() || history.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    shape = McShape.Control,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.player_export_csv),
                        color = Indigo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { confirmClearAll = true },
                    shape = McShape.Control,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(
                        "Xóa lịch sử",
                        color = Coral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    pendingDeletePlayer?.let { targetPlayer ->
        AlertDialog(
            shape = McShape.Dialog,
            onDismissRequest = { pendingDeletePlayer = null },
            title = { Text("Xóa lịch sử của「$targetPlayer」?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Bản ghi lịch sử tham gia của「$targetPlayer」trong ứng dụng sẽ bị xóa.\n\n" +
                        "An toàn dữ liệu: Thao tác này KHÔNG xóa nhân vật, túi đồ hay dữ liệu thế giới (world/playerdata) trong server.",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(targetPlayer)
                        pendingDeletePlayer = null
                    }
                ) {
                    Text("Xóa bản ghi", color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlayer = null }) {
                    Text(stringResource(R.string.props_cancel))
                }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            shape = McShape.Dialog,
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Xóa toàn bộ lịch sử người chơi?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Toàn bộ danh sách lịch sử người chơi của server này trong ứng dụng sẽ được làm trống.\n\n" +
                        "An toàn dữ liệu: Thao tác này KHÔNG xóa thế giới, túi đồ (playerdata), danh sách OP, Whitelist hay Ban của server.",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        confirmClearAll = false
                    }
                ) {
                    Text("Xóa toàn bộ lịch sử", color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text(stringResource(R.string.props_cancel))
                }
            }
        )
    }
}

// ── OP 列表标签 ──────────────────────────────────────────────────────

@Composable
private fun OpsTab(
    ops: List<PlayerManager.OpEntry>,
    knownPlayers: List<McViewModel.KnownServerPlayer>,
    isRunning: Boolean,
    defaultOpLevel: Int?,
    onOpAddDefault: (String) -> Unit,
    onOpAdd: (String, Int) -> Unit,
    onNavigateProperties: () -> Unit,
    onNavigateOpGuide: () -> Unit,
    onShowDetail: (PlayerManager.OpEntry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var opName by remember { mutableStateOf("") }
    // 默认勾选"使用配置文件默认等级"——无需重启，实时生效
    var useDefaultLevel by remember { mutableStateOf(true) }
    var selectedLevel by remember { mutableStateOf(OpLevel.L4) }
    var levelMenuOpen by remember { mutableStateOf(false) }

    McCard(title = stringResource(R.string.s690)) {
        Text(
            stringResource(R.string.s691),
            color = Muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))

        // 搜索框
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(stringResource(R.string.s692), fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )
        Spacer(Modifier.height(10.dp))

        if (ops.isEmpty()) {
            EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s693))
        } else {
            val filtered = ops.filter { matchesPlayerQuery(it.name, search) }
            if (filtered.isEmpty()) {
                EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s694))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { op ->
                        PlayerListRow(
                            name = op.name,
                            subtitle = stringResource(R.string.s695, op.level, op.uuid.take(8)),
                            badgeText = "Lv.${op.level}",
                            badgeColor = Indigo,
                            onClick = { onShowDetail(op) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Cấp quyền OP 1 chạm cho người chơi trong Server (Không cần nhập tay):", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        if (knownPlayers.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                knownPlayers.forEach { kp ->
                    val dot = if (kp.isOnline) "Online" else "Offline"
                    AssistChip(
                        onClick = {
                            if (useDefaultLevel) {
                                onOpAddDefault(kp.name)
                            } else {
                                onOpAdd(kp.name, selectedLevel.value)
                            }
                        },
                        label = {
                            Text(
                                if (kp.isOp) "${kp.name} (Đã OP)" else "${kp.name} ($dot · +Cấp OP)",
                                fontSize = 12.sp,
                                fontWeight = if (kp.isOnline) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (kp.isOp) Mint else Indigo
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        } else {
            Text(
                "Chưa có người chơi nào trong danh sách server. Khi có người vào server, tên của họ sẽ tự động hiện sẵn tại đây để bấm cấp OP 1 chạm!",
                color = Muted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(6.dp))
        }

        OutlinedTextField(
            value = opName,
            onValueChange = { opName = it },
            label = { Text("Hoặc nhập tên người chơi khác (nếu chưa từng vào server)", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )
        Spacer(Modifier.height(8.dp))

        // ── 勾选框：使用配置文件默认 OP 等级（无需重启） ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = useDefaultLevel,
                onCheckedChange = { useDefaultLevel = it },
                colors = CheckboxDefaults.colors(checkedColor = Indigo)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.s1031),
                    fontSize = 12.sp
                )
                // 显示当前配置的默认 OP 等级
                Text(
                    if (defaultOpLevel != null) stringResource(R.string.s1059, defaultOpLevel)
                    else stringResource(R.string.s1060),
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            Text(
                stringResource(R.string.s1032),
                color = Indigo,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onNavigateProperties() }
            )
        }

        // ── 手动指定等级模式 ──
        if (!useDefaultLevel) {
            Spacer(Modifier.height(6.dp))
            // 等级选择
            Box {
                OutlinedButton(
                    onClick = { levelMenuOpen = true },
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(stringResource(selectedLevel.labelRes), color = Indigo, fontSize = 12.sp)
                }
                DropdownMenu(expanded = levelMenuOpen, onDismissRequest = { levelMenuOpen = false }) {
                    OpLevel.values().forEach { lvl ->
                        DropdownMenuItem(
                            text = { Text(stringResource(lvl.labelRes), fontSize = 12.sp) },
                            onClick = { selectedLevel = lvl; levelMenuOpen = false }
                        )
                    }
                }
            }
            // 红色提示 + 蓝色"不想重启？"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.s1033),
                    color = Coral,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    stringResource(R.string.s1034),
                    color = Indigo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onNavigateOpGuide() }
                )
            }
            Text(
                stringResource(R.string.s1036),
                color = Muted,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (opName.isNotBlank()) {
                    if (useDefaultLevel) {
                        onOpAddDefault(opName.trim())
                    } else {
                        onOpAdd(opName.trim(), selectedLevel.value)
                    }
                    opName = ""
                }
            },
            enabled = opName.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = McShape.Control,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(
                if (useDefaultLevel) stringResource(R.string.s1035)
                else stringResource(R.string.s700, selectedLevel.value),
                fontSize = 12.sp
            )
        }
    }
}

// ── 白名单标签 ──────────────────────────────────────────────────────

@Composable
private fun WhitelistTab(
    whitelist: List<PlayerManager.WhitelistEntry>,
    knownPlayers: List<McViewModel.KnownServerPlayer>,
    isRunning: Boolean,
    whitelistEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onWhitelistAdd: (String) -> Unit,
    onShowDetail: (PlayerManager.WhitelistEntry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }

    McCard(title = stringResource(R.string.s659)) {
        // 白名单开关
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (whitelistEnabled) stringResource(R.string.s272) else stringResource(R.string.s273),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (whitelistEnabled) Mint else Muted
                )
                Text(
                    if (whitelistEnabled) stringResource(R.string.s703)
                    else stringResource(R.string.s704),
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = whitelistEnabled,
                onCheckedChange = onToggle,
                enabled = isRunning
            )
        }
        if (!isRunning) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.s274), color = Coral, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(stringResource(R.string.s705), fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )
        Spacer(Modifier.height(10.dp))

        if (whitelist.isEmpty()) {
            EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s706))
        } else {
            val filtered = whitelist.filter { matchesPlayerQuery(it.name, search) }
            if (filtered.isEmpty()) {
                EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s707))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { w ->
                        PlayerListRow(
                            name = w.name,
                            subtitle = w.uuid,
                            badgeText = null,
                            badgeColor = Color.Transparent,
                            onClick = { onShowDetail(w) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Thêm vào Whitelist 1 chạm (Chọn người chơi trong Server — Không cần nhập tay):", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        if (knownPlayers.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                knownPlayers.forEach { kp ->
                    val dot = if (kp.isOnline) "Online" else "Offline"
                    AssistChip(
                        onClick = { onWhitelistAdd(kp.name) },
                        label = {
                            Text(
                                if (kp.isWhitelisted) "${kp.name} (Đã thêm)" else "${kp.name} ($dot · +Whitelist)",
                                fontSize = 12.sp,
                                fontWeight = if (kp.isOnline) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (kp.isWhitelisted) Mint else Indigo
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Hoặc nhập tên người chơi mới", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = McShape.Control
            )
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onWhitelistAdd(newName.trim())
                        newName = ""
                    }
                },
                enabled = newName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = McShape.Control,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.s709), fontSize = 12.sp) }
        }
    }
}

// ── 封禁列表标签 ────────────────────────────────────────────────────

@Composable
private fun BannedTab(
    banned: List<PlayerManager.BannedEntry>,
    knownPlayers: List<McViewModel.KnownServerPlayer>,
    isRunning: Boolean,
    onBan: (String, String, String) -> Unit,
    onShowDetail: (PlayerManager.BannedEntry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var banName by remember { mutableStateOf("") }
    var banReason by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf(BanDuration.FOREVER) }
    var durationMenuOpen by remember { mutableStateOf(false) }

    McCard(title = stringResource(R.string.s660)) {
        if (banned.isEmpty()) {
            EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s710))
        } else {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.s711), fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = McShape.Control
            )
            Spacer(Modifier.height(10.dp))
            val filtered = banned.filter { matchesPlayerQuery(it.name, search) }
            if (filtered.isEmpty()) {
                EmptyHint(icon = Icons.Rounded.Person, text = stringResource(R.string.s712))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { b ->
                        val isTemp = b.expires != "forever" && b.expires.isNotBlank()
                        PlayerListRow(
                            name = b.name,
                            subtitle = if (isTemp) stringResource(R.string.s713, b.expires) else stringResource(R.string.s714),
                            badgeText = if (isTemp) stringResource(R.string.s715) else stringResource(R.string.s661),
                            badgeColor = if (isTemp) Coral else CoralSoft,
                            onClick = { onShowDetail(b) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Chọn nhanh người chơi trong Server để Cấm (1 chạm — Không cần nhập tay):", color = Coral, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        if (knownPlayers.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                knownPlayers.forEach { kp ->
                    val dot = if (kp.isOnline) "Online" else "Offline"
                    FilterChip(
                        selected = banName.equals(kp.name, ignoreCase = true),
                        onClick = { banName = kp.name },
                        label = { Text("${kp.name} ($dot)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        OutlinedTextField(
            value = banName,
            onValueChange = { banName = it },
            label = { Text(stringResource(R.string.s697), fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = banReason,
            onValueChange = { banReason = it },
            label = { Text(stringResource(R.string.s717), fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = McShape.Control
        )
        Spacer(Modifier.height(6.dp))
        // 封禁时长选择
        Box {
            OutlinedButton(
                onClick = { durationMenuOpen = true },
                shape = McShape.Control,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(selectedDuration.labelRes), color = Indigo, fontSize = 12.sp)
            }
            DropdownMenu(expanded = durationMenuOpen, onDismissRequest = { durationMenuOpen = false }) {
                BanDuration.values().forEach { d ->
                    DropdownMenuItem(
                        text = { Text(stringResource(d.labelRes), fontSize = 12.sp) },
                        onClick = { selectedDuration = d; durationMenuOpen = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!isRunning) {
            Text(stringResource(R.string.s718), color = Coral, fontSize = 12.sp)
        }
        Button(
            onClick = {
                if (banName.isNotBlank()) {
                    onBan(banName.trim(), selectedDuration.value, banReason.trim())
                    banName = ""
                    banReason = ""
                }
            },
            enabled = isRunning && banName.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            shape = McShape.Control,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(
                if (selectedDuration == BanDuration.FOREVER) stringResource(R.string.s714)
                else stringResource(R.string.s719, stringResource(selectedDuration.labelRes)),
                fontSize = 12.sp
            )
        }
    }
}

// ── 详情对话框 ──────────────────────────────────────────────────────

private sealed class DetailInfo {
    data class Activity(val player: String) : DetailInfo()
    data class Op(val entry: PlayerManager.OpEntry) : DetailInfo()
    data class Whitelist(val entry: PlayerManager.WhitelistEntry) : DetailInfo()
    data class Banned(val entry: PlayerManager.BannedEntry) : DetailInfo()
}

private fun DetailInfo.playerName(): String = when (this) {
    is DetailInfo.Activity -> player
    is DetailInfo.Op -> entry.name
    is DetailInfo.Whitelist -> entry.name
    is DetailInfo.Banned -> entry.name
}

@Composable
private fun PlayerDetailDialog(
    vm: McViewModel,
    info: DetailInfo,
    initialTab: Int = 0,
    activity: McViewModel.PlayerActivitySummary?,
    isPlayerOnline: Boolean,
    isRunning: Boolean,
    onDismiss: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onDeop: (String) -> Unit,
    onWhitelistRemove: (String) -> Unit,
    onPardon: (String) -> Unit,
    onKick: (String) -> Unit,
    onBan: (String) -> Unit,
    onSetGameMode: (String, Int) -> Unit,
    onGiveXp: (String, Int) -> Unit
) {
    var confirmDeleteThisPlayer by remember { mutableStateOf(false) }
    var selectedDialogTab by remember(info, initialTab) { mutableStateOf(initialTab) }
    val playerName = info.playerName()
    val resolvedUuid = remember(info, activity) {
        when (info) {
            is DetailInfo.Activity -> activity?.uuid
            is DetailInfo.Op -> info.entry.uuid.ifBlank { activity?.uuid }
            is DetailInfo.Whitelist -> info.entry.uuid.ifBlank { activity?.uuid }
            is DetailInfo.Banned -> info.entry.uuid.ifBlank { activity?.uuid }
        }
    }
    val activeInventory by vm.activePlayerInventory.collectAsState()
    val isInventoryLoading by vm.isInventoryLoading.collectAsState()
    val isInventoryMutating by vm.isInventoryMutating.collectAsState()
    val inventoryErrorMessage by vm.inventoryErrorMessage.collectAsState()

    LaunchedEffect(playerName, selectedDialogTab, isPlayerOnline, isRunning) {
        if (selectedDialogTab == 1) {
            vm.loadPlayerInventory(
                playerName = playerName,
                playerUuid = resolvedUuid
            )
        }
    }

    AlertDialog(
        shape = McShape.Dialog,
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.95f),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MinecraftPlayerAvatar(name = playerName, isOnline = isPlayerOnline || activity?.active == true, size = 34.dp)
                Spacer(Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(playerName, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text(
                        if (selectedDialogTab == 1) "Quản lý Túi đồ & Trang bị" else stringResource(R.string.s720),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SegmentedTabs(
                    options = listOf("Thông tin", "Túi đồ"),
                    selectedIndex = selectedDialogTab,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    onSelect = { selectedDialogTab = it }
                )

                if (selectedDialogTab == 1) {
                    val snapshotMatchesPlayer = activeInventory?.playerName?.equals(playerName, ignoreCase = true) == true
                    PlayerInventoryTabContent(
                        playerName = playerName,
                        playerUuid = resolvedUuid,
                        playerXuid = null,
                        support = vm.inventorySupportForCurrentCore(),
                        snapshot = if (snapshotMatchesPlayer) activeInventory else null,
                        isLoading = isInventoryLoading,
                        isMutating = isInventoryMutating,
                        errorMessage = inventoryErrorMessage,
                        onRefresh = {
                            vm.loadPlayerInventory(
                                playerName = playerName,
                                playerUuid = resolvedUuid
                            )
                        },
                        onForceSaveAndRefresh = {
                            vm.forceSaveAndReloadPlayerInventory(
                                playerName = playerName,
                                playerUuid = resolvedUuid
                            )
                        },
                        onEquipStarterKit = { useNetherite ->
                            vm.equipStarterKitForPlayer(
                                playerName = playerName,
                                playerUuid = resolvedUuid,
                                playerXuid = null,
                                useNetherite = useNetherite
                            )
                        },
                        onUpdateSlot = { section, slot, newItem, actionDesc ->
                            vm.updatePlayerInventorySlot(
                                playerName = playerName,
                                playerUuid = resolvedUuid,
                                playerXuid = null,
                                section = section,
                                slot = slot,
                                newItem = newItem,
                                actionDescriptionVi = actionDesc
                            )
                        },
                        onMoveOrSwapSlot = { fromSection, fromSlot, toSection, toSlot ->
                            vm.moveOrSwapPlayerInventorySlot(
                                playerName = playerName,
                                playerUuid = resolvedUuid,
                                playerXuid = null,
                                fromSection = fromSection,
                                fromSlot = fromSlot,
                                toSection = toSection,
                                toSlot = toSlot
                            )
                        }
                    )
                } else {
                when (info) {
                    is DetailInfo.Activity -> {
                        DetailRow(stringResource(R.string.s697), info.player)
                        DetailRow("UUID", activity?.uuid ?: "Chưa ghi nhận UUID")
                    }
                    is DetailInfo.Op -> {
                        val op = info.entry
                        DetailRow(stringResource(R.string.s697), op.name)
                        DetailRow("UUID", op.uuid.ifBlank { activity?.uuid ?: "Chưa ghi nhận UUID" })
                        DetailRow(stringResource(R.string.s721), "${op.level} / 4")
                    }
                    is DetailInfo.Whitelist -> {
                        val w = info.entry
                        DetailRow(stringResource(R.string.s697), w.name)
                        DetailRow("UUID", w.uuid.ifBlank { activity?.uuid ?: "Chưa ghi nhận UUID" })
                    }
                    is DetailInfo.Banned -> {
                        val b = info.entry
                        DetailRow(stringResource(R.string.s697), b.name)
                        DetailRow("UUID", b.uuid.ifBlank { activity?.uuid ?: "Chưa ghi nhận UUID" })
                        DetailRow(stringResource(R.string.s722), b.reason.ifBlank { stringResource(R.string.s723) })
                        DetailRow(stringResource(R.string.s724), b.expires.ifBlank { stringResource(R.string.s661) })
                        if (b.source.isNotBlank()) DetailRow(stringResource(R.string.s725), b.source)
                    }
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { selectedDialogTab = 1 },
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Mở Túi đồ, Giáp & Ender Chest của $playerName", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                activity?.let { summary ->
                    Spacer(Modifier.height(8.dp))
                    Text("Lịch sử tham gia bền vững", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    DetailRow("Trạng thái hiện tại", if (summary.active) "Đang trực tuyến" else "Ngoại tuyến")
                    DetailRow("Lần đầu tham gia", summary.firstSeenTime ?: "Chưa có dữ liệu")
                    DetailRow("Lần vào gần nhất", summary.lastJoinTime ?: "Chưa có dữ liệu")
                    DetailRow("Lần rời gần nhất", summary.lastLeaveTime ?: if (summary.active) "Đang trực tuyến" else "Chưa có dữ liệu")
                    DetailRow("Tổng số lần tham gia", "${summary.sessions} phiên")
                    DetailRow("Tổng thời gian đã chơi", formatActivitySeconds(summary.totalSeconds))
                    DetailRow("Ghi chú phiên gần nhất", summary.lastExitReason ?: if (summary.active) "Đang trực tuyến" else "Chưa có dữ liệu")
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { confirmDeleteThisPlayer = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Xóa bản ghi lịch sử của người chơi này", color = Coral, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                val currentOps by vm.ops.collectAsState()
                val currentWhitelist by vm.whitelist.collectAsState()
                val isCurrentlyOp = currentOps.any { it.name.equals(playerName, ignoreCase = true) }
                val isCurrentlyWhitelisted = currentWhitelist.any { it.name.equals(playerName, ignoreCase = true) }

                Text("Cấp quyền 1 chạm (Hoạt động cả khi Server đang bật hoặc tắt):", color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (isCurrentlyOp) vm.deopPlayer(playerName) else vm.opPlayer(playerName)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrentlyOp) Coral else MaterialTheme.mineHostColors.warning,
                            contentColor = if (isCurrentlyOp) MaterialTheme.colorScheme.onError else MaterialTheme.mineHostColors.onWarning
                        ),
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (isCurrentlyOp) "Gỡ OP ($playerName)" else "Cấp OP ($playerName)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (isCurrentlyWhitelisted) vm.whitelistRemove(playerName) else vm.whitelistAdd(playerName)
                        },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (isCurrentlyWhitelisted) "Gỡ Whitelist" else "+Whitelist",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Indigo
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                if (!isRunning) {
                    Text(stringResource(R.string.s726), color = Coral, fontSize = 12.sp)
                } else {
                    Text(stringResource(R.string.s727), color = Indigo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))

                    Text(stringResource(R.string.s730), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(R.string.s281 to 0, R.string.s282 to 1, R.string.s283 to 2, R.string.s284 to 3).forEach { (labelRes, mode) ->
                            TextButton(onClick = { onSetGameMode(playerName, mode) }, modifier = Modifier.heightIn(min = 44.dp)) {
                                Text(stringResource(labelRes), fontSize = 12.sp, color = Indigo, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { onKick(playerName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.s688), color = Coral, fontSize = 12.sp)
                        }
                        TextButton(onClick = { onBan(playerName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.s728), color = Coral, fontSize = 12.sp)
                        }
                    }

                    // 根据类型显示对应操作
                    when (info) {
                        is DetailInfo.Activity -> Unit
                        is DetailInfo.Op -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onDeop(playerName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.s729), color = Coral, fontSize = 12.sp)
                                }
                            }
                        }
                        is DetailInfo.Whitelist -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onWhitelistRemove(playerName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.s732), color = Coral, fontSize = 12.sp)
                                }
                            }
                        }
                        is DetailInfo.Banned -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onPardon(playerName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.s733), color = Mint, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.s620)) }
        }
    )
    if (confirmDeleteThisPlayer) {
        val targetName = info.playerName()
        AlertDialog(
            shape = McShape.Dialog,
            onDismissRequest = { confirmDeleteThisPlayer = false },
            title = { Text("Xóa lịch sử của「$targetName」?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Bản ghi lịch sử tham gia của「$targetName」trong ứng dụng sẽ bị xóa. Dữ liệu nhân vật và túi đồ trong thế giới (world/playerdata) KHÔNG bị ảnh hưởng.",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteThisPlayer = false
                        onDeleteHistory(targetName)
                    }
                ) {
                    Text("Xóa bản ghi", color = Coral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteThisPlayer = false }) {
                    Text(stringResource(R.string.props_cancel))
                }
            }
        )
    }
}

// ── 通用组件 & Avatar Đầu Nhân Vật Minecraft (2D/3D Skin Head + Pixel-Art Steve/Alex Fallback) ──

@Composable
fun MinecraftPlayerAvatar(
    name: String,
    isOnline: Boolean? = null,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    var headBitmap by remember(name) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(name) {
        headBitmap = AddonIconLoader.loadPlayerHead(name)
    }

    val pixelFace = remember(name) { buildMinecraftFaceGrid(name) }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            val bmp = headBitmap
            if (bmp != null) {
                androidx.compose.foundation.Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.None
                )
            } else {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = this.size.width / 8f
                    val cellH = this.size.height / 8f
                    for (r in 0 until 8) {
                        for (c in 0 until 8) {
                            drawRect(
                                color = Color(pixelFace[r][c]),
                                topLeft = androidx.compose.ui.geometry.Offset(c * cellW, r * cellH),
                                size = androidx.compose.ui.geometry.Size(cellW + 0.5f, cellH + 0.5f)
                            )
                        }
                    }
                }
            }
        }
        if (isOnline != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isOnline) Mint else Muted)
            )
        }
    }
}

private fun buildMinecraftFaceGrid(name: String): Array<IntArray> {
    val hash = kotlin.math.abs(name.lowercase(java.util.Locale.ROOT).hashCode())
    val hairPalette = intArrayOf(
        0xFF3B2314.toInt(), // Steve Dark Brown
        0xFFB45309.toInt(), // Alex Auburn Orange
        0xFF06B6D4.toInt(), // Diamond Helmet Cyan
        0xFF1E293B.toInt(), // Netherite Dark
        0xFF15803D.toInt(), // Creeper Hood Green
        0xFF7C3AED.toInt()  // Enderman Purple
    )
    val eyePalette = intArrayOf(
        0xFF3B82F6.toInt(), // Steve Blue
        0xFF16A34A.toInt(), // Alex Emerald Green
        0xFF8B5CF6.toInt(), // Ender Violet
        0xFFDC2626.toInt()  // Redstone Red
    )
    val skinPalette = intArrayOf(
        0xFFD69E72.toInt(),
        0xFFE5B895.toInt(),
        0xFFC2855A.toInt()
    )
    val H = hairPalette[hash % hairPalette.size]
    val E = eyePalette[(hash / 7) % eyePalette.size]
    val S = skinPalette[(hash / 13) % skinPalette.size]
    val W = 0xFFFFFFFF.toInt()
    val M = 0xFF7C472F.toInt()
    return arrayOf(
        intArrayOf(H, H, H, H, H, H, H, H),
        intArrayOf(H, H, H, H, H, H, H, H),
        intArrayOf(H, S, S, S, S, S, S, H),
        intArrayOf(S, S, S, S, S, S, S, S),
        intArrayOf(S, W, E, S, S, E, W, S),
        intArrayOf(S, S, S, M, M, S, S, S),
        intArrayOf(S, S, M, M, M, M, S, S),
        intArrayOf(S, S, S, S, S, S, S, S)
    )
}

@Composable
private fun PlayerListRow(
    name: String,
    subtitle: String,
    badgeText: String?,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(IndigoSoft)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinecraftPlayerAvatar(name = name, isOnline = null, size = 36.dp)
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(McShape.Chip)
                    .background(badgeColor.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(badgeText, color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.size(6.dp))
        }
        Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.s734), tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
