package com.mineserve.mobile.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mineserve.mobile.data.JavaServerPerformance
import com.mineserve.mobile.ui.LocalMineHostChrome
import com.mineserve.mobile.ui.McViewModel
import com.mineserve.mobile.ui.TerminalLogTone
import com.mineserve.mobile.ui.TerminalSessionType
import com.mineserve.mobile.ui.theme.JetBrainsMonoFamily
import com.mineserve.mobile.ui.theme.LiveStatusDot
import com.mineserve.mobile.ui.theme.LocalReducedMotion
import com.mineserve.mobile.ui.theme.McCodeStyle
import com.mineserve.mobile.ui.theme.McIcon
import com.mineserve.mobile.ui.theme.McShape
import com.mineserve.mobile.ui.theme.MineHostSemanticColors
import com.mineserve.mobile.ui.theme.mineHostColors
import kotlinx.coroutines.flow.distinctUntilChanged

private enum class CmdCategory(val title: String) {
    ProTools("Công cụ Pro"),
    WeatherTime("Thời tiết & Giờ"),
    ModeDiff("Chế độ & Độ khó"),
    Gamerules("Luật thế giới"),
    Admin("Quản trị")
}

private enum class LogFilterMode(val label: String) {
    All("Tất cả"),
    ErrorsAndWarns("Lỗi & Cảnh báo"),
    PlayerAndCmd("Người chơi & Lệnh")
}

private data class QuickMcCommand(
    val category: CmdCategory,
    val icon: ImageVector,
    val label: String,
    val command: String
)

private fun usesSnakeCaseGamerules(mcVersion: String): Boolean {
    val clean = mcVersion.trim()
    if (clean.startsWith("26.") || clean.startsWith("25w")) return true
    val parts = clean.split(".", "-").mapNotNull { it.toIntOrNull() }
    if (parts.size >= 2 && parts[0] == 1) {
        val minor = parts[1]
        val patch = parts.getOrElse(2) { 0 }
        if (minor > 21) return true
        if (minor == 21 && patch >= 11) return true
    }
    return false
}

private fun adaptCommandForServer(
    rawCommand: String,
    mcVersion: String,
    supportsPlugins: Boolean
): String {
    val trimmed = rawCommand.trim().removePrefix("/")
    if (trimmed.equals("tps", ignoreCase = true) && !supportsPlugins) {
        return "tick query"
    }
    val snake = usesSnakeCaseGamerules(mcVersion)
    if (trimmed.startsWith("gamerule ", ignoreCase = true)) {
        val tokens = trimmed.split(Regex("\\s+"))
        if (tokens.size >= 2) {
            val rule = tokens[1]
            val rest = tokens.drop(2).joinToString(" ")
            val mappedRule = if (snake) {
                when (rule) {
                    "doDaylightCycle" -> "advance_time"
                    "doWeatherCycle" -> "advance_weather"
                    "keepInventory" -> "keep_inventory"
                    "mobGriefing" -> "mob_griefing"
                    "doImmediateRespawn" -> "immediate_respawn"
                    "playersSleepingPercentage" -> "players_sleeping_percentage"
                    "doMobSpawning" -> "spawn_mobs"
                    "naturalRegeneration" -> "natural_health_regeneration"
                    "showDeathMessages" -> "show_death_messages"
                    "sendCommandFeedback" -> "send_command_feedback"
                    else -> rule
                }
            } else {
                when (rule) {
                    "advance_time" -> "doDaylightCycle"
                    "advance_weather" -> "doWeatherCycle"
                    "keep_inventory" -> "keepInventory"
                    "mob_griefing" -> "mobGriefing"
                    "immediate_respawn" -> "doImmediateRespawn"
                    "players_sleeping_percentage" -> "playersSleepingPercentage"
                    "spawn_mobs" -> "doMobSpawning"
                    "natural_health_regeneration" -> "naturalRegeneration"
                    "show_death_messages" -> "showDeathMessages"
                    "send_command_feedback" -> "sendCommandFeedback"
                    else -> rule
                }
            }
            return if (rest.isNotEmpty()) "gamerule $mappedRule $rest" else "gamerule $mappedRule"
        }
    }
    return trimmed
}

private val categorizedCommands = listOf(
    // Công cụ Pro
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.CleaningServices, "Dọn đồ rơi", "kill @e[type=item]"),
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.AutoAwesome, "Dọn XP", "kill @e[type=experience_orb]"),
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.Save, "Lưu thế giới", "save-all"),
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.Speed, "Kiểm tra TPS", "tps"),
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.Group, "Danh sách online", "list"),
    QuickMcCommand(CmdCategory.ProTools, Icons.Rounded.StopCircle, "Dừng máy chủ", "stop"),

    // Thời tiết & Giờ
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.WbSunny, "Trời nắng", "weather clear"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.WaterDrop, "Trời mưa", "weather rain"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.Thunderstorm, "Giông bão", "weather thunder"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.WbTwilight, "Bình minh", "time set day"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.LightMode, "Giữa trưa", "time set noon"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.NightsStay, "Hoàng hôn", "time set sunset"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.DarkMode, "Ban đêm", "time set night"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.Lock, "Khóa ngày đêm", "gamerule doDaylightCycle false"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.LockOpen, "Mở ngày đêm", "gamerule doDaylightCycle true"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.Lock, "Khóa thời tiết", "gamerule doWeatherCycle false"),
    QuickMcCommand(CmdCategory.WeatherTime, Icons.Rounded.LockOpen, "Mở thời tiết", "gamerule doWeatherCycle true"),

    // Chế độ & Độ khó
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Shield, "Sinh tồn (@a)", "gamemode survival @a"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Construction, "Sáng tạo (@a)", "gamemode creative @a"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Explore, "Phiêu lưu (@a)", "gamemode adventure @a"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Visibility, "Khán giả (@a)", "gamemode spectator @a"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Spa, "Hòa bình", "difficulty peaceful"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.CheckCircleOutline, "Dễ", "difficulty easy"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Bolt, "Bình thường", "difficulty normal"),
    QuickMcCommand(CmdCategory.ModeDiff, Icons.Rounded.Whatshot, "Khó", "difficulty hard"),

    // Luật Thế Giới
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.VerifiedUser, "Giữ đồ: BẬT", "gamerule keepInventory true"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.Dangerous, "Giữ đồ: TẮT", "gamerule keepInventory false"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.Security, "Chống nổ nhà", "gamerule mobGriefing false"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.LockOpen, "Bật Mob Griefing", "gamerule mobGriefing true"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.FlashOn, "Hồi sinh nhanh", "gamerule doImmediateRespawn true"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.Hotel, "1 người ngủ", "gamerule playersSleepingPercentage 1"),
    QuickMcCommand(CmdCategory.Gamerules, Icons.Rounded.Place, "Đặt Spawn thế giới", "setworldspawn"),

    // Quản trị
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.People, "Danh sách online", "list"),
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.CheckCircle, "Bật Whitelist", "whitelist on"),
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.Block, "Tắt Whitelist", "whitelist off"),
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.Refresh, "Tải lại Whitelist", "whitelist reload"),
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.Inventory2, "Tải lại Datapack", "reload"),
    QuickMcCommand(CmdCategory.Admin, Icons.Rounded.DeleteSweep, "Xóa quái & vật thể", "kill @e[type=!player]"),
    QuickMcCommand(CmdCategory.Admin, Icons.AutoMirrored.Rounded.HelpOutline, "Trợ giúp lệnh", "help")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalScreen(vm: McViewModel) {
    val sessions by vm.terminalSessions.collectAsStateWithLifecycle()
    val activeId by vm.activeTerminalSessionId.collectAsStateWithLifecycle()
    val active = sessions.firstOrNull { it.id == activeId } ?: sessions.first()
    val mcLines by vm.terminalConsoleLines.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val serverState by vm.serverState.collectAsStateWithLifecycle()
    val serverProps by vm.serverProperties.collectAsStateWithLifecycle()
    val onlinePlayers by vm.onlinePlayerNames.collectAsStateWithLifecycle()
    val serverPort by vm.serverPort.collectAsStateWithLifecycle()
    val activeCore = config.installedCores.firstOrNull { it.name == config.activeCoreName }
    val activeMcVersion = activeCore?.version ?: config.mcVersion
    val activeSupportsPlugins = activeCore?.core?.supportsPlugins == true
    val context = LocalContext.current
    val semanticColors = MaterialTheme.mineHostColors
    val sharedChrome = LocalMineHostChrome.current
    val reducedMotion = LocalReducedMotion.current

    var input by remember(activeId) { mutableStateOf("") }
    var commandHistory by remember { mutableStateOf(listOf<String>()) }
    var historyIndex by remember { mutableIntStateOf(-1) }
    var lastSentCommandKey by remember { mutableStateOf<String?>(null) }

    val logPrefs = remember { context.getSharedPreferences("log_prefs", Context.MODE_PRIVATE) }
    var translateLogs by remember { mutableStateOf(logPrefs.getBoolean("localize", true)) }
    var fontSizeSp by remember { mutableIntStateOf(logPrefs.getInt("font_size_sp", 12)) }

    var showSettings by remember { mutableStateOf(false) }
    var showFilterBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(LogFilterMode.All) }
    var selectedCategory by rememberSaveable { mutableStateOf(CmdCategory.ProTools) }
    var showCommandDeck by rememberSaveable { mutableStateOf(true) }

    var showViewDistDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showPlayerToolDialog by remember { mutableStateOf(false) }

    var autoScrollPaused by rememberSaveable { mutableStateOf(false) }
    var pendingDangerousCommand by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val rawLines = if (active.type == TerminalSessionType.Minecraft) mcLines else active.lines

    val currentViewDist = (serverProps["view-distance"]?.toIntOrNull() ?: JavaServerPerformance.VIEW_DISTANCE).coerceIn(4, 32)
    val currentSimDist = (serverProps["simulation-distance"]?.toIntOrNull() ?: JavaServerPerformance.SIMULATION_DISTANCE).coerceIn(4, 16)

    LaunchedEffect(Unit) {
        vm.setLogTranslationEnabled(translateLogs)
        vm.loadRecentTerminalLog()
        vm.loadServerProperties()
    }

    val filteredLines = remember(rawLines, searchQuery, filterMode) {
        val base = rawLines.takeLast(MAX_RENDERED_LINES)
        base.filter { line ->
            val modeMatch = when (filterMode) {
                LogFilterMode.All -> true
                LogFilterMode.ErrorsAndWarns ->
                    line.tone == TerminalLogTone.Error || line.tone == TerminalLogTone.Warning
                LogFilterMode.PlayerAndCmd ->
                    line.tone == TerminalLogTone.Command ||
                        line.text.contains("Người chơi", ignoreCase = true) ||
                        line.text.contains("joined", ignoreCase = true) ||
                        line.text.contains("left", ignoreCase = true) ||
                        line.text.contains("issued server command", ignoreCase = true) ||
                        line.text.contains("op", ignoreCase = true)
            }
            val queryMatch = searchQuery.isBlank() || line.text.contains(searchQuery.trim(), ignoreCase = true)
            modeMatch && queryMatch
        }
    }

    var userScrolledUp by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible < layout.totalItemsCount - 2
        }.distinctUntilChanged().collect { scrolledUp -> userScrolledUp = scrolledUp }
    }

    LaunchedEffect(activeId) {
        userScrolledUp = false
        if (filteredLines.isNotEmpty()) listState.scrollToItem(filteredLines.lastIndex)
    }

    LaunchedEffect(rawLines.lastOrNull()) {
        if (filteredLines.isNotEmpty() && !userScrolledUp && !autoScrollPaused) {
            listState.scrollToItem(filteredLines.lastIndex, Int.MAX_VALUE)
        }
    }

    LaunchedEffect(autoScrollPaused) {
        if (!autoScrollPaused && filteredLines.isNotEmpty()) {
            listState.scrollToItem(filteredLines.lastIndex, Int.MAX_VALUE)
        }
    }

    val sendCommand: (String) -> Unit = { command ->
        val rawClean = command.trim()
        val clean = if (active.type == TerminalSessionType.Minecraft) {
            adaptCommandForServer(rawClean, activeMcVersion, activeSupportsPlugins)
        } else {
            rawClean
        }
        if (clean.isNotEmpty()) {
            commandHistory = (listOf(clean) + commandHistory.filter { it != clean }).take(25)
            historyIndex = -1
            lastSentCommandKey = rawClean
        }
        val dangerous = active.type == TerminalSessionType.Minecraft && clean in setOf(
            "stop",
            "kill @e[type=!player]",
            "whitelist off"
        )
        if (dangerous) {
            pendingDangerousCommand = clean
        } else if (active.type == TerminalSessionType.Termux) {
            vm.executeTerminalCommand(active.id, clean)
        } else {
            vm.sendCommand(clean)
            vm.notifyActionDone("Đã gửi lệnh: /$clean")
        }
    }

    val sendInput = {
        if (input.isNotBlank()) {
            if (active.type == TerminalSessionType.Termux && active.busy) {
                vm.sendTerminalInput(active.id, input)
            } else {
                sendCommand(input)
            }
            input = ""
        }
    }

    Scaffold(
        containerColor = semanticColors.terminalBg,
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            // Thumb-First Bottom Dock: Pro Command Deck stacked right above the input field.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(semanticColors.terminalSurface)
                    .imePadding()
            ) {
                HorizontalDivider(color = semanticColors.terminalBorder, thickness = 1.dp)

                if (active.type == TerminalSessionType.Minecraft) {
                    val showDeckBlock = showCommandDeck
                    AnimatedVisibility(
                        visible = showDeckBlock,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(semanticColors.terminalSurfaceElevated)
                                .padding(top = 8.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CmdCategory.entries.forEach { cat ->
                                    val selected = selectedCategory == cat
                                    Surface(
                                        onClick = { selectedCategory = cat },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else semanticColors.terminalSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else semanticColors.terminalBorder
                                        ),
                                        modifier = Modifier.heightIn(min = 38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                cat.title,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else semanticColors.terminalMuted,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedCategory == CmdCategory.ProTools) {
                                    AssistChip(
                                        onClick = { showViewDistDialog = true },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = semanticColors.terminalCmd,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                "Nhẹ ($currentViewDist Chunk)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semanticColors.terminalCmd
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = semanticColors.terminalSurface
                                        ),
                                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                                    )
                                    AssistChip(
                                        onClick = { showBroadcastDialog = true },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Campaign,
                                                contentDescription = null,
                                                tint = semanticColors.terminalInfo,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                "Thông báo (Say/Title)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semanticColors.terminalInfo
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = semanticColors.terminalSurface
                                        ),
                                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                                    )
                                    AssistChip(
                                        onClick = { showPlayerToolDialog = true },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = semanticColors.terminalWarn,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                "OP / Chế độ / Kick",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semanticColors.terminalWarn
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = semanticColors.terminalSurface
                                        ),
                                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                                    )
                                }

                                categorizedCommands
                                    .filter { it.category == selectedCategory }
                                    .forEach { item ->
                                        val isLastSent = lastSentCommandKey == item.command
                                        AssistChip(
                                            onClick = { sendCommand(item.command) },
                                            leadingIcon = {
                                                Icon(
                                                    item.icon,
                                                    contentDescription = null,
                                                    tint = if (isLastSent) semanticColors.terminalCmd else semanticColors.terminalMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    if (isLastSent) "Đã gửi: ${item.label}" else item.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isLastSent) semanticColors.terminalCmd else semanticColors.terminalText,
                                                    fontWeight = if (isLastSent) FontWeight.SemiBold else FontWeight.Medium
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = semanticColors.terminalSurface
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLastSent) semanticColors.terminalCmd.copy(alpha = 0.55f) else semanticColors.terminalBorder
                                            )
                                        )
                                    }
                            }
                        }
                    }
                    HorizontalDivider(color = semanticColors.terminalBorder.copy(alpha = 0.7f), thickness = 0.5.dp)
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (active.type == TerminalSessionType.Minecraft) ">" else "$",
                        color = semanticColors.terminalCmd,
                        style = McCodeStyle,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    if (commandHistory.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val nextIdx = (historyIndex + 1).coerceAtMost(commandHistory.lastIndex)
                                historyIndex = nextIdx
                                input = commandHistory[nextIdx]
                            },
                            modifier = Modifier.size(McIcon.Touch)
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "Lệnh vừa nhập",
                                tint = semanticColors.terminalInfo,
                                modifier = Modifier.size(McIcon.Item)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                if (active.type == TerminalSessionType.Minecraft) "Nhập lệnh MC (op TenBan, say...)"
                                else "Nhập lệnh shell Linux...",
                                color = semanticColors.terminalMuted,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = McShape.Control,
                        textStyle = McCodeStyle.copy(color = semanticColors.terminalText),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = semanticColors.terminalText,
                            unfocusedTextColor = semanticColors.terminalText,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semanticColors.terminalBorder,
                            cursorColor = semanticColors.terminalCmd
                        )
                    )
                    Surface(
                        shape = McShape.Control,
                        color = if (input.isNotBlank()) MaterialTheme.colorScheme.primary else semanticColors.terminalSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (input.isNotBlank()) MaterialTheme.colorScheme.primary else semanticColors.terminalBorder
                        )
                    ) {
                        IconButton(
                            onClick = sendInput,
                            enabled = input.isNotBlank(),
                            modifier = Modifier.size(McIcon.Touch)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Gửi lệnh",
                                tint = if (input.isNotBlank()) MaterialTheme.colorScheme.onPrimary else semanticColors.terminalMuted,
                                modifier = Modifier.size(McIcon.Item)
                            )
                        }
                    }
                }
            }
        }
    ) { terminalPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(semanticColors.terminalBg)
                .let { if (sharedChrome) it else it.statusBarsPadding() }
                .padding(terminalPadding)
        ) {
            // Top Dark Ops status & toolbar
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(semanticColors.terminalSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = semanticColors.terminalSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (serverState.isRunning) semanticColors.terminalCmd.copy(alpha = 0.45f)
                            else semanticColors.terminalBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveStatusDot(
                                color = if (serverState.isRunning) semanticColors.terminalCmd else semanticColors.terminalMuted,
                                active = serverState.isRunning,
                                size = 6.dp
                            )
                            Text(
                                if (serverState.isRunning) "Chạy :$serverPort" else "Đang dừng",
                                color = if (serverState.isRunning) semanticColors.terminalCmd else semanticColors.terminalMuted,
                                style = McCodeStyle.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { showFilterBar = !showFilterBar }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Tìm & lọc nhật ký",
                                tint = if (showFilterBar || searchQuery.isNotBlank() || filterMode != LogFilterMode.All) semanticColors.terminalInfo else semanticColors.terminalText,
                                modifier = Modifier.size(McIcon.Item)
                            )
                        }
                        IconButton(onClick = { showViewDistDialog = true }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Chỉnh tầm nhìn", tint = semanticColors.terminalCmd, modifier = Modifier.size(McIcon.Item))
                        }
                        IconButton(onClick = { autoScrollPaused = !autoScrollPaused }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(
                                if (autoScrollPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (autoScrollPaused) "Tiếp tục tự cuộn" else "Tạm dừng tự cuộn",
                                tint = if (autoScrollPaused) semanticColors.terminalWarn else semanticColors.terminalText,
                                modifier = Modifier.size(McIcon.Item)
                            )
                        }
                        IconButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(active.name, rawLines.joinToString("\n") { it.text }))
                            vm.notifyActionDone("Đã sao chép nhật ký hiện tại.")
                        }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép nhật ký", tint = semanticColors.terminalText, modifier = Modifier.size(McIcon.Action))
                        }
                        IconButton(onClick = {
                            if (active.type == TerminalSessionType.Minecraft) vm.clearConsole()
                            else vm.clearTerminalSession(active.id)
                        }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa màn hình", tint = semanticColors.terminalError, modifier = Modifier.size(McIcon.Action))
                        }
                        IconButton(onClick = { showSettings = true }, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Cài đặt", tint = semanticColors.terminalText, modifier = Modifier.size(McIcon.Action))
                        }
                        IconButton(onClick = vm::createTerminalSession, modifier = Modifier.size(McIcon.Touch)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tạo phiên mới", tint = semanticColors.terminalText, modifier = Modifier.size(McIcon.Item))
                        }
                    }
                }

                // Telemetry & quick shortcut strip + Deck toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { showPlayerToolDialog = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = semanticColors.terminalInfo, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text("${onlinePlayers.size} online", style = MaterialTheme.typography.labelMedium, color = semanticColors.terminalInfo, maxLines = 1)
                        },
                        colors = AssistChipDefaults.assistChipColors(containerColor = semanticColors.terminalSurfaceElevated),
                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                    )
                    AssistChip(
                        onClick = { showViewDistDialog = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = semanticColors.terminalAccent, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text("$currentViewDist Chunk", style = MaterialTheme.typography.labelMedium, color = semanticColors.terminalAccent, maxLines = 1)
                        },
                        colors = AssistChipDefaults.assistChipColors(containerColor = semanticColors.terminalSurfaceElevated),
                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                    )
                    AssistChip(
                        onClick = { vm.cleanRamNow() },
                        leadingIcon = {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = semanticColors.terminalCmd, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text("Dọn RAM", style = MaterialTheme.typography.labelMedium, color = semanticColors.terminalCmd, maxLines = 1)
                        },
                        colors = AssistChipDefaults.assistChipColors(containerColor = semanticColors.terminalSurfaceElevated),
                        border = BorderStroke(1.dp, semanticColors.terminalBorder)
                    )
                    if (active.type == TerminalSessionType.Minecraft) {
                        AssistChip(
                            onClick = { showCommandDeck = !showCommandDeck },
                            leadingIcon = {
                                Icon(
                                    if (showCommandDeck) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = null,
                                    tint = semanticColors.terminalText,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (showCommandDeck) "Ẩn bảng lệnh" else "Bảng lệnh",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semanticColors.terminalText,
                                    maxLines = 1
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(containerColor = semanticColors.terminalSurfaceElevated),
                            border = BorderStroke(1.dp, semanticColors.terminalBorder)
                        )
                    }
                }
            }
            HorizontalDivider(color = semanticColors.terminalBorder, thickness = 1.dp)

            if (showFilterBar) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(semanticColors.terminalSurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Tìm từ khóa trong log (Error, mod, người chơi)...",
                                color = semanticColors.terminalMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        shape = McShape.Control,
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(McIcon.Touch)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm", tint = semanticColors.terminalText)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = semanticColors.terminalText,
                            unfocusedTextColor = semanticColors.terminalText,
                            focusedBorderColor = semanticColors.terminalInfo,
                            unfocusedBorderColor = semanticColors.terminalBorder
                        )
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = filterMode == mode,
                                onClick = { filterMode = mode },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = semanticColors.terminalSurface,
                                    labelColor = semanticColors.terminalText
                                )
                            )
                        }
                    }
                }
                HorizontalDivider(color = semanticColors.terminalBorder, thickness = 1.dp)
            }

            // Session tabs (when multiple sessions exist)
            if (sessions.size > 1) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(semanticColors.terminalSurface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sessions.forEach { session ->
                        val isActiveSession = session.id == activeId
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isActiveSession) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else semanticColors.terminalSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isActiveSession) MaterialTheme.colorScheme.primary else semanticColors.terminalBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.heightIn(min = McIcon.Touch),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    session.name,
                                    color = if (isActiveSession) semanticColors.terminalInfo else semanticColors.terminalText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isActiveSession) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clickable { vm.selectTerminalSession(session.id) }
                                        .padding(start = 12.dp, end = if (session.type == TerminalSessionType.Termux) 2.dp else 12.dp, top = 10.dp, bottom = 10.dp)
                                )
                                if (session.type == TerminalSessionType.Termux) {
                                    IconButton(
                                        onClick = { vm.closeTerminalSession(session.id) },
                                        modifier = Modifier.size(McIcon.Touch)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Đóng phiên", tint = semanticColors.terminalMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = semanticColors.terminalBorder, thickness = 0.5.dp)
            }

            // Log stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(
                    filteredLines,
                    key = { _, line -> line.id },
                    contentType = { _, _ -> "terminal-log" }
                ) { _, line ->
                    val displayText = remember(line.text) { line.text.forTerminalDisplay() }
                    Text(
                        displayText,
                        color = terminalLogColor(line.tone, semanticColors),
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp + 5).sp,
                        fontFamily = JetBrainsMonoFamily,
                        softWrap = true
                    )
                }
            }
        }
    }

    if (showViewDistDialog) {
        val viewDraft = JavaServerPerformance.VIEW_DISTANCE
        val simDraft = JavaServerPerformance.SIMULATION_DISTANCE

        AlertDialog(
            onDismissRequest = { showViewDistDialog = false },
            shape = McShape.Dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Cấu hình nhẹ $viewDraft / $simDraft chunk", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Đang lưu: tầm nhìn $currentViewDist chunk, mô phỏng $currentSimDist chunk.", style = MaterialTheme.typography.bodyMedium)
                    Text("Áp dụng: tầm nhìn $viewDraft chunk (~96 ô), mô phỏng $simDraft chunk.", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Giảm tải chunk cho điện thoại. CPU, nhiệt độ, số người chơi và mod vẫn ảnh hưởng độ mượt. Có hiệu lực sau khi khởi động lại server.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (serverState.isRunning) {
                        OutlinedButton(onClick = {
                            vm.applyQuickServerConfig(
                                viewDistance = viewDraft,
                                simulationDistance = simDraft,
                                autoRestartIfRunning = true
                            )
                            showViewDistDialog = false
                        }) {
                            Text("Lưu & Khởi động lại", maxLines = 1)
                        }
                    }
                    Button(onClick = {
                        vm.applyQuickServerConfig(viewDistance = viewDraft, simulationDistance = simDraft)
                        showViewDistDialog = false
                    }) {
                        Text("Lưu ($viewDraft Chunk)", maxLines = 1)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showViewDistDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showBroadcastDialog) {
        var msgText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            shape = McShape.Dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Phát thông báo toàn máy chủ", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nhập nội dung gửi tới tất cả người chơi đang online:", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        placeholder = { Text("VD: Server sắp bảo trì sau 5 phút...") },
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = msgText.isNotBlank(),
                        onClick = {
                            val clean = msgText.trim().replace("\"", "\\\"")
                            vm.sendCommand("title @a title {\"text\":\"$clean\",\"color\":\"gold\",\"bold\":true}")
                            vm.sendCommand("say [Thông báo] ${msgText.trim()}")
                            showBroadcastDialog = false
                        }
                    ) {
                        Text("Hiện Title", maxLines = 1)
                    }
                    Button(
                        enabled = msgText.isNotBlank(),
                        onClick = {
                            vm.sendCommand("say ${msgText.trim()}")
                            showBroadcastDialog = false
                        }
                    ) {
                        Text("Gửi Chat", maxLines = 1)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBroadcastDialog = false }) { Text("Hủy") }
            }
        )
    }

    val knownPlayers by vm.knownServerPlayers.collectAsState()
    if (showPlayerToolDialog) {
        var targetPlayer by remember(knownPlayers) {
            mutableStateOf(knownPlayers.firstOrNull()?.name ?: "@a")
        }
        AlertDialog(
            onDismissRequest = { showPlayerToolDialog = false },
            shape = McShape.Dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Quản trị người chơi nhanh", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chọn người chơi trong Server (1 chạm):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = targetPlayer == "@a" || targetPlayer.isBlank(),
                            onClick = { targetPlayer = "@a" },
                            label = { Text("Tất cả (@a)", fontWeight = FontWeight.SemiBold) }
                        )
                        knownPlayers.forEach { kp ->
                            val suffix = if (kp.isOp) " (OP)" else ""
                            FilterChip(
                                selected = targetPlayer.equals(kp.name, ignoreCase = true),
                                onClick = { targetPlayer = kp.name },
                                leadingIcon = {
                                    LiveStatusDot(
                                        color = if (kp.isOnline) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                        active = kp.isOnline,
                                        size = 6.dp
                                    )
                                },
                                label = { Text("${kp.name}$suffix", fontWeight = FontWeight.Medium) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = targetPlayer,
                        onValueChange = { targetPlayer = it },
                        label = { Text("Tên người chơi") },
                        singleLine = true,
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val who = targetPlayer.trim().ifBlank { "@a" }
                    Text("Thao tác cho '$who':", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = { vm.quickPlayerAction(who, "op"); showPlayerToolDialog = false },
                            label = { Text("Cấp OP") }
                        )
                        AssistChip(
                            onClick = { vm.quickPlayerAction(who, "deop"); showPlayerToolDialog = false },
                            label = { Text("Gỡ OP") }
                        )
                        AssistChip(
                            onClick = { vm.quickPlayerAction(who, "whitelist_add"); showPlayerToolDialog = false },
                            label = { Text("+Whitelist") }
                        )
                        AssistChip(
                            onClick = { vm.sendCommand("gamemode creative $who"); showPlayerToolDialog = false },
                            label = { Text("Sáng tạo") }
                        )
                        AssistChip(
                            onClick = { vm.sendCommand("gamemode survival $who"); showPlayerToolDialog = false },
                            label = { Text("Sinh tồn") }
                        )
                        AssistChip(
                            onClick = { vm.sendCommand("gamemode spectator $who"); showPlayerToolDialog = false },
                            label = { Text("Khán giả") }
                        )
                        AssistChip(
                            onClick = { vm.quickPlayerAction(who, "heal"); showPlayerToolDialog = false },
                            label = { Text("Hồi đầy máu") }
                        )
                        AssistChip(
                            onClick = { vm.sendCommand("effect clear $who"); showPlayerToolDialog = false },
                            label = { Text("Xóa hiệu ứng") }
                        )
                        if (targetPlayer.isNotBlank() && !targetPlayer.startsWith("@")) {
                            AssistChip(
                                onClick = { vm.sendCommand("kick ${targetPlayer.trim()}"); showPlayerToolDialog = false },
                                label = { Text("Đuổi (Kick)", color = MaterialTheme.colorScheme.error) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.refreshOnlinePlayers()
                    vm.refreshPlayers()
                }) { Text("Làm mới") }
            },
            dismissButton = {
                TextButton(onClick = { showPlayerToolDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showSettings) AlertDialog(
        onDismissRequest = { showSettings = false },
        shape = McShape.Dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Cài đặt Console", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Việt hóa nhật ký & Gợi ý sửa lỗi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Chỉ dịch khi hiển thị, giữ nguyên tệp log gốc",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = translateLogs,
                        onCheckedChange = {
                            translateLogs = it
                            logPrefs.edit().putBoolean("localize", it).apply()
                            vm.setLogTranslationEnabled(it)
                        }
                    )
                }
                Text("Cỡ chữ nhật ký: ${fontSizeSp}sp", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10 to "Nhỏ (10)", 12 to "Vừa (12)", 14 to "Lớn (14)").forEach { (sz, label) ->
                        FilterChip(
                            selected = fontSizeSp == sz,
                            onClick = {
                                fontSizeSp = sz
                                logPrefs.edit().putInt("font_size_sp", sz).apply()
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Xong") } }
    )

    pendingDangerousCommand?.let { command ->
        AlertDialog(
            onDismissRequest = { pendingDangerousCommand = null },
            shape = McShape.Dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Xác nhận chạy lệnh quan trọng", color = MaterialTheme.colorScheme.error) },
            text = { Text("Lệnh này có thể dừng máy chủ, xóa thực thể hoặc tắt Whitelist:\n\n$command") },
            dismissButton = {
                TextButton(onClick = { pendingDangerousCommand = null }) { Text("Hủy") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDangerousCommand = null
                        vm.sendCommand(command)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Xác nhận chạy") }
            }
        )
    }
}

private const val MAX_RENDERED_LINES = 300
private const val MAX_DISPLAY_LOG_CHARS = 400

@Composable
private fun terminalLogColor(tone: TerminalLogTone, semantic: MineHostSemanticColors): Color = when (tone) {
    TerminalLogTone.Command -> semantic.terminalCmd
    TerminalLogTone.Error -> semantic.terminalError
    TerminalLogTone.Warning -> semantic.terminalWarn
    TerminalLogTone.Info -> semantic.terminalInfo
    TerminalLogTone.Debug -> semantic.terminalAccent
    TerminalLogTone.Download -> semantic.terminalInfo
    TerminalLogTone.Success -> semantic.terminalCmd
    TerminalLogTone.Default -> semantic.terminalText
}

private fun String.forTerminalDisplay(): String =
    if (length > MAX_DISPLAY_LOG_CHARS) take(MAX_DISPLAY_LOG_CHARS) + "..." else this
