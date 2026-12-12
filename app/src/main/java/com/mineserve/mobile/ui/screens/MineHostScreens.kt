package com.mineserve.mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mineserve.mobile.data.ServerCore
import com.mineserve.mobile.data.StartupPhase
import com.mineserve.mobile.ui.CoreBrandLogo
import com.mineserve.mobile.ui.McViewModel
import com.mineserve.mobile.ui.MinecraftArtKind
import com.mineserve.mobile.ui.PlayConnectionMode
import com.mineserve.mobile.ui.SubPage
import com.mineserve.mobile.ui.components.MhBentoMetricCard
import com.mineserve.mobile.ui.components.MhBentoPairRow
import com.mineserve.mobile.ui.components.MhCard
import com.mineserve.mobile.ui.components.MhCopyAddressRow
import com.mineserve.mobile.ui.components.MhEngineOptionCard
import com.mineserve.mobile.ui.components.MhSectionHeader
import com.mineserve.mobile.ui.components.MhStatusBadge
import com.mineserve.mobile.ui.theme.EyeCareColorPreset
import com.mineserve.mobile.ui.theme.LiveStatusDot
import com.mineserve.mobile.ui.theme.McCodeStyle
import com.mineserve.mobile.ui.theme.McIcon
import com.mineserve.mobile.ui.theme.McShape
import com.mineserve.mobile.ui.theme.McSpacing
import com.mineserve.mobile.ui.theme.ObsidianSemanticColors
import com.mineserve.mobile.ui.theme.mineHostColorScheme
import com.mineserve.mobile.ui.theme.mineHostColors
import com.mineserve.mobile.ui.theme.pressScale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private data class OverviewStatusSpec(
    val label: String,
    val accent: Color,
    val container: Color,
    val contentColor: Color,
    val pulsing: Boolean
)

private fun vectorIconForLegacyArt(kind: MinecraftArtKind?): ImageVector? = when (kind) {
    MinecraftArtKind.GRASS -> Icons.Rounded.Public
    MinecraftArtKind.CREEPER -> Icons.Rounded.Dns
    MinecraftArtKind.COMMAND_BLOCK -> Icons.Rounded.Terminal
    MinecraftArtKind.DIAMOND_SWORD -> Icons.Rounded.People
    MinecraftArtKind.CHEST -> Icons.Rounded.Folder
    MinecraftArtKind.ENDER_EYE -> Icons.Rounded.Router
    MinecraftArtKind.GOLDEN_APPLE -> Icons.Rounded.VerifiedUser
    MinecraftArtKind.REDSTONE -> Icons.Rounded.Memory
    null -> null
}

@Composable
internal fun HostPage(
    title: String,
    subtitle: String,
    trailingHeader: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    val sharedChrome = com.mineserve.mobile.ui.LocalMineHostChrome.current
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!sharedChrome || subtitle.isNotBlank() || trailingHeader != null) {
            item(key = "heading") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!sharedChrome) Text(title, style = MaterialTheme.typography.headlineSmall)
                        if (subtitle.isNotBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    trailingHeader?.invoke()
                }
            }
        }
        content()
    }
}

@Composable
internal fun HostCard(
    title: String,
    artKind: MinecraftArtKind? = null,
    badgeText: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedIcon = icon ?: vectorIconForLegacyArt(artKind)
    MhCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (resolvedIcon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolvedIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Text(
                            badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        content()
    }
}

@Composable
internal fun HostAction(
    title: String,
    detail: String,
    icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") artKind: MinecraftArtKind? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().pressScale(interaction),
        shape = McShape.Card,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f))
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickPixelTile(
    title: String,
    subtitle: String,
    artKind: MinecraftArtKind,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val icon = vectorIconForLegacyArt(artKind) ?: Icons.Rounded.Tune
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction),
        shape = McShape.Card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class OverviewState(
    val isRunning: Boolean = false,
    val startupPhase: StartupPhase = StartupPhase.Idle,
    val tps: Double = 0.0,
    val onlinePlayers: Int = 0,
    val usedMemoryMb: Long = 0
)

/**
 * Main server page: session controls, connection summary and game chat.
 * Resource tuning and administration reuse the existing actions on a dedicated tool page.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MineHostOverview(
    vm: McViewModel,
    navigate: (SubPage) -> Unit,
    onConsole: () -> Unit,
    section: Int = 0,
    onBack: (() -> Unit)? = null
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val overview = remember(vm) {
        vm.serverState.map { OverviewState(it.isRunning, it.startupPhase, it.tps, it.onlinePlayers, it.usedMemoryMb) }.distinctUntilChanged()
    }
    val state by overview.collectAsStateWithLifecycle(initialValue = OverviewState())
    val device by vm.deviceProfile.collectAsStateWithLifecycle()
    val applying by vm.applyingDeviceTuning.collectAsStateWithLifecycle()
    val importing by vm.worldImportBusy.collectAsStateWithLifecycle()
    val bootstrapRunning by vm.bootstrapRunning.collectAsStateWithLifecycle()
    val ready by vm.isBootstrapped.collectAsStateWithLifecycle()
    val bootstrapError by vm.bootstrapError.collectAsStateWithLifecycle()
    val stopping by vm.stopInFlight.collectAsStateWithLifecycle()
    val downloading by vm.isDownloadingCore.collectAsStateWithLifecycle()
    val installing by vm.isInstalling.collectAsStateWithLifecycle()
    val addonBusy by vm.pluginDownloadProgress.collectAsStateWithLifecycle()
    val javaOperation by vm.javaOperation.collectAsStateWithLifecycle()
    val lanIp by vm.lanIp.collectAsStateWithLifecycle()
    val lanInterfaceLabel by vm.lanInterfaceLabel.collectAsStateWithLifecycle()
    val vpnActiveWarning by vm.vpnActiveWarning.collectAsStateWithLifecycle()
    val connectionCheckStatus by vm.connectionCheckStatus.collectAsStateWithLifecycle()
    val connectionCheckRunning by vm.connectionCheckRunning.collectAsStateWithLifecycle()
    val playConnectionMode by vm.playConnectionMode.collectAsStateWithLifecycle()
    val playitState by vm.playitState.collectAsStateWithLifecycle()
    val playitNumericAddress by vm.playitNumericAddress.collectAsStateWithLifecycle()
    val serverStorageMap by vm.serverStorageMap.collectAsStateWithLifecycle()
    val autoCleanRamOnStart by vm.autoCleanRamOnStart.collectAsStateWithLifecycle()
    val isCleaningRam by vm.isCleaningRam.collectAsStateWithLifecycle()
    val port by vm.serverPort.collectAsStateWithLifecycle()
    val installedMods by vm.mods.collectAsStateWithLifecycle()
    val installedPlugins by vm.installedPlugins.collectAsStateWithLifecycle()
    val optPackStatus by vm.serverOptPackStatus.collectAsStateWithLifecycle()
    val isTogglingOptPack by vm.isTogglingServerOptPack.collectAsStateWithLifecycle()
    val optPackProgress by vm.serverOptPackProgress.collectAsStateWithLifecycle()

    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val semanticColors = MaterialTheme.mineHostColors
    val active = config.installedCores.firstOrNull { it.name == config.activeCoreName }
    val activeStorage = active?.let { serverStorageMap[it.name] }
    var lastCopiedTag by remember { mutableStateOf<String?>(null) }

    var confirm by remember { mutableStateOf<String?>(null) }
    var showPastePlayitKeyDialog by remember { mutableStateOf(false) }
    var pastedPlayitKeyInput by remember { mutableStateOf("") }
    val heapLimit = device?.maxManualHeapMb ?: 2048
    var heap by remember(config.maxHeapMb, heapLimit) { mutableFloatStateOf(config.maxHeapMb.toFloat().coerceIn(512f, heapLimit.toFloat())) }
    var showRamSlider by remember { mutableStateOf(false) }
    var showServerSwitcherSheet by rememberSaveable { mutableStateOf(false) }
    var showNetworkSheet by rememberSaveable { mutableStateOf(false) }
    var showRustQuickCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showRustVersionSwitchDialog by rememberSaveable { mutableStateOf(false) }
    var quickRustProfileId by rememberSaveable { mutableStateOf("multi_all") }
    var quickRustGamemode by rememberSaveable { mutableStateOf("survival") }
    var quickRustServerName by rememberSaveable { mutableStateOf("") }
    var quickRustMultiversion by rememberSaveable { mutableStateOf(true) }

    val otaState by vm.updateState.collectAsStateWithLifecycle()
    val rustEngineStatus by vm.rustEngineStatus.collectAsStateWithLifecycle()
    val isActiveRust = active?.core == ServerCore.Pumpkin || rustEngineStatus.isNativeRustEnabled
    val envReadyForActive = ready || isActiveRust

    val busy = downloading || installing || addonBusy.isNotEmpty() || javaOperation != null || importing || applying
    val statusSpec = when {
        stopping -> OverviewStatusSpec(
            label = "Đang dừng",
            accent = semanticColors.warning,
            container = semanticColors.warningContainer,
            contentColor = semanticColors.onWarningContainer,
            pulsing = true
        )
        state.startupPhase == StartupPhase.Failed -> OverviewStatusSpec(
            label = "Lỗi mở",
            accent = MaterialTheme.colorScheme.error,
            container = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            pulsing = false
        )
        state.isRunning && state.startupPhase != StartupPhase.Ready -> OverviewStatusSpec(
            label = "Đang mở",
            accent = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            pulsing = true
        )
        state.isRunning -> OverviewStatusSpec(
            label = "Đang chạy",
            accent = semanticColors.success,
            container = semanticColors.successContainer,
            contentColor = semanticColors.onSuccessContainer,
            pulsing = true
        )
        else -> OverviewStatusSpec(
            label = "Đã dừng",
            accent = MaterialTheme.colorScheme.onSurfaceVariant,
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            pulsing = false
        )
    }

    LaunchedEffect(Unit) { vm.refreshLanIp() }
    LaunchedEffect(ready, isActiveRust, config.activeCoreName, config.installedCores.size) {
        if (config.activeCoreName != null) {
            vm.refreshRustEngineStatus()
            vm.refreshServerStorage()
        }
        if ((ready || isActiveRust) && config.activeCoreName != null) {
            vm.ensureProMonitorsStarted()
            vm.refreshMods()
            vm.refreshInstalledPlugins()
            vm.refreshPlayers()
            vm.refreshOnlinePlayers()
        }
    }

    val tpsHistory by vm.tpsHistory.collectAsStateWithLifecycle()
    val ramHistory by vm.ramHistory.collectAsStateWithLifecycle()
    val heroThermal by vm.thermalInfo.collectAsStateWithLifecycle()
    val lagHotspotReport by vm.lagHotspotReport.collectAsStateWithLifecycle()
    val missingModDeps by vm.missingModDependencies.collectAsStateWithLifecycle()
    val installingMissingDeps by vm.installingMissingDeps.collectAsStateWithLifecycle()
    val autoBatteryShutdown by vm.autoBatteryShutdownGuard.collectAsStateWithLifecycle()
    val autoOverheatShutdown by vm.autoOverheatShutdownGuard.collectAsStateWithLifecycle()
    val lastGuardEvent by vm.lastGuardShutdownEvent.collectAsStateWithLifecycle()
    val liveChatMessages by vm.liveChatMessages.collectAsStateWithLifecycle()
    val antiBotFloodGuard by vm.antiBotFloodGuard.collectAsStateWithLifecycle()
    val blockedBotIpsCount by vm.blockedBotIpsCount.collectAsStateWithLifecycle()
    val recentInstalledModNames by vm.recentInstalledModNames.collectAsStateWithLifecycle()
    val mrpackInstallBusy by vm.mrpackInstallBusy.collectAsStateWithLifecycle()
    val mrpackInstallProgress by vm.mrpackInstallProgress.collectAsStateWithLifecycle()
    val mrpackPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uriPicked: android.net.Uri? ->
        if (uriPicked != null) {
            vm.installMrpackFromUri(uriPicked)
        }
    }
    val overviewTab = section

    // Hoisted connection state so both the Copy-First card and Network Bottom Sheet stay in sync.
    val localhostAddress = "127.0.0.1:$port"
    val lanAddress = lanIp.takeIf {
        it.matches(Regex("""\d{1,3}(\.\d{1,3}){3}""")) && it != "0.0.0.0" && !it.startsWith("127.")
    }?.let { "$it:$port" }
    val playitAddress = playitState.publicAddress.takeIf { it.isNotBlank() }
    val playitAllocIpv4 = playitState.allocatedIpv4Address.takeIf { it.isNotBlank() }
    val playitIpv4Host = remember(playitAllocIpv4, playitAddress, playitNumericAddress) {
        vm.extractPlayitIpv4Host(playitAllocIpv4)
            ?: vm.extractPlayitIpv4Host(playitAddress)
            ?: vm.extractPlayitIpv4Host(playitNumericAddress)
    }
    val playitTcpPort = remember(playitAddress, playitAllocIpv4) {
        playitAddress?.substringAfterLast(":", "")?.takeIf { it.isNotBlank() }
            ?: playitAllocIpv4?.substringAfterLast(":", "")?.takeIf { it.isNotBlank() }
    }
    val playitPureIpv4Address = remember(playitAllocIpv4, playitIpv4Host, playitTcpPort, playitNumericAddress) {
        when {
            playitAllocIpv4 != null && playitAllocIpv4.substringBeforeLast(":").matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$""")) ->
                playitAllocIpv4
            playitIpv4Host != null && playitTcpPort != null ->
                "$playitIpv4Host:$playitTcpPort"
            else ->
                playitNumericAddress?.takeIf { !it.contains("::") }
        }
    }
    val crossplayStatus = remember(
        active?.dirName,
        installedPlugins,
        installedMods,
        state.isRunning,
        connectionCheckStatus
    ) {
        vm.inspectActiveCrossplayStatus()
    }
    val bedrockPort = crossplayStatus.configuredPort
    val hasGeyserInstalled = (active?.core?.isBedrock == true) || crossplayStatus.isInstalledAndValid
    val javaAddress = if (playConnectionMode == PlayConnectionMode.SameNetwork) {
        lanAddress ?: localhostAddress
    } else {
        playitAddress ?: playitPureIpv4Address
    }
    val peAddress = if (playConnectionMode == PlayConnectionMode.SameNetwork) {
        val host = lanIp.takeIf { it.isNotBlank() && it != "0.0.0.0" && it != "--" } ?: "127.0.0.1"
        "$host:$bedrockPort"
    } else {
        playitState.bedrockAddress.takeIf { it.isNotBlank() }
    }

    HostPage(
        title = when (section) { 0 -> "Máy chủ"; 2 -> "Luật chơi & tọa độ"; 4 -> "Tiện ích người chơi"; 5 -> "Gói mở rộng"; else -> "Tối ưu & chạy nền" },
        subtitle = when {
            section == 0 && active == null -> ""
            section == 0 -> "Điều khiển, theo dõi chỉ số và chia sẻ địa chỉ."
            else -> "Máy chủ: ${active?.name ?: "Chưa chọn"}."
        },
        trailingHeader = if (onBack != null) {
            {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                }
            }
        } else null
    ) {
        // ── BANNER PHÁT HIỆN & CÀI ĐÈ BẢN CẬP NHẬT MỚI (OTA) ──
        if (section == 0 && (otaState is McViewModel.UpdateUiState.Available ||
            otaState is McViewModel.UpdateUiState.Downloading ||
            otaState is McViewModel.UpdateUiState.Downloaded)
        ) {
            item(key = "ota_auto_update_banner") {
                MhCard(
                    containerColor = semanticColors.successContainer.copy(alpha = 0.72f),
                    borderColor = semanticColors.success.copy(alpha = 0.55f)
                ) {
                    when (val cur = otaState) {
                        is McViewModel.UpdateUiState.Available -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(semanticColors.success.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = semanticColors.onSuccessContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "Đã có bản cập nhật v${cur.release.tag}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = semanticColors.onSuccessContainer
                                    )
                                    Text(
                                        "Cài đè trực tiếp, giữ nguyên toàn bộ Server, Map & Mod.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semanticColors.onSuccessContainer.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { vm.skipCurrentUpdate() },
                                    shape = McShape.Control,
                                    border = BorderStroke(1.dp, semanticColors.onSuccessContainer.copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text(
                                        "Bỏ qua",
                                        color = semanticColors.onSuccessContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { vm.downloadUpdate(autoInstallWhenDone = true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1.4f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Cập nhật v${cur.release.tag}",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        is McViewModel.UpdateUiState.Downloading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Đang tải cập nhật v${cur.release.tag}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = semanticColors.onSuccessContainer
                                )
                                Text(
                                    "${(cur.progress.coerceIn(0f, 1f) * 100).toInt()}%",
                                    style = McCodeStyle,
                                    color = semanticColors.onSuccessContainer
                                )
                            }
                            LinearProgressIndicator(
                                progress = { cur.progress.coerceIn(0f, 1f) },
                                color = semanticColors.success,
                                trackColor = semanticColors.onSuccessContainer.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                            Text(
                                "Sẽ tự động mở trình cài đặt ngay khi tải xong.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.onSuccessContainer.copy(alpha = 0.85f)
                            )
                        }
                        is McViewModel.UpdateUiState.Downloaded -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semanticColors.onSuccessContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Bản v${cur.release.tag} đã tải xong và sẵn sàng",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = semanticColors.onSuccessContainer
                                )
                            }
                            Button(
                                onClick = { vm.installDownloadedUpdate(cur.apkPath) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semanticColors.success,
                                    contentColor = semanticColors.onSuccess
                                ),
                                shape = McShape.Control,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Cài đè v${cur.release.tag} ngay",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // ── CHỈ HIỆN MÔI TRƯỜNG JAVA KHI ĐANG DÙNG SERVER JAVA HOẶC ĐANG CÀI / LỖI ──
        if (section == 0 && ((active != null && !isActiveRust && !ready) || bootstrapRunning || bootstrapError != null)) {
            item(key = "bootstrap") {
                HostCard("Chuẩn bị môi trường Java", icon = Icons.Rounded.DownloadForOffline) {
                    if (bootstrapRunning) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                        Text(
                            "Đang cài môi trường chạy vào thiết bị. Giữ ứng dụng mở và kết nối mạng; chỉ cần thực hiện 1 lần.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            bootstrapError ?: "Sẵn sàng cài đặt môi trường Java cho máy chủ Paper / Fabric / Forge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (bootstrapError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = vm::retryBootstrap,
                            shape = McShape.Control,
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Text(
                                if (bootstrapError == null) "Cài môi trường Java" else "Thử lại",
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // PHẦN 1: ONBOARDING GỌN (KHI CHƯA CÓ SERVER) HOẶC HERO + BENTO 2×2
        // ══════════════════════════════════════════════════════════════════════
        if (section == 0) {
            item(key = "hero_server_card") {
                val soundOnReady by vm.soundOnServerReady.collectAsStateWithLifecycle()
                val liveTask by vm.liveTaskProgress.collectAsStateWithLifecycle()
                val activePluginDl = addonBusy.entries.firstOrNull()?.value
                val animatedStartupProgress by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (state.isRunning && state.startupPhase != StartupPhase.Ready) {
                        state.startupPhase.progress.coerceIn(0.05f, 0.98f)
                    } else if (state.isRunning) 1f else 0f,
                    animationSpec = androidx.compose.animation.core.tween(420),
                    label = "startup_progress_anim"
                )

                if (active == null) {
                    val preflight = remember(device, ready, config.installedCores.size) {
                        vm.inspectDevicePreFlight()
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(McSpacing.CardGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MhCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Dns,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Chào mừng đến MineHost",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Chọn nhân máy chủ bên dưới để khởi tạo ngay.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Memory,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${preflight.tierTitle} · Trống ${preflight.availRamMb} MB RAM · Còn ${preflight.freeStorageGb}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        MhEngineOptionCard(
                            title = "Server Rust thuần",
                            badge = "0% Java",
                            subtitle = "Nhẹ ~50–90 MB RAM · Chơi PC & PE đa phiên bản",
                            accent = semanticColors.rust,
                            accentContainer = semanticColors.rustContainer,
                            onAccentContainer = semanticColors.onRustContainer,
                            coreLogo = ServerCore.Pumpkin,
                            enabled = !liveTask.active && !downloading,
                            onClick = { showRustQuickCreateDialog = true }
                        )

                        MhEngineOptionCard(
                            title = "Server Java / PE",
                            badge = "Mod & Plugin",
                            subtitle = "Paper, Fabric, Forge, NeoForge, Spigot & Bedrock",
                            accent = MaterialTheme.colorScheme.primary,
                            accentContainer = MaterialTheme.colorScheme.primaryContainer,
                            onAccentContainer = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Rounded.Extension,
                            onClick = { navigate(SubPage.Cores) }
                        )

                        if (liveTask.active || downloading) {
                            val rawProgress = if (liveTask.active) liveTask.progress else -1f
                            Surface(
                                color = semanticColors.terminalSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, semanticColors.info.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            tint = semanticColors.info,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (liveTask.active) liveTask.title else "Đang chuẩn bị tài nguyên...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (rawProgress >= 0f) {
                                            Text(
                                                text = "${(rawProgress * 100).toInt()}%",
                                                style = McCodeStyle,
                                                color = semanticColors.info
                                            )
                                        }
                                    }
                                    if (rawProgress >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { rawProgress.coerceIn(0f, 1f) },
                                            color = semanticColors.info,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            color = semanticColors.info,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!preflight.ignoringBatteryOptimizations) {
                                OutlinedButton(
                                    onClick = { vm.requestIgnoreBatteryOptimization() },
                                    shape = McShape.Control,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                                ) {
                                    Icon(
                                        Icons.Rounded.BatteryChargingFull,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Chống tắt ngầm", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = { vm.cleanRamNow() },
                                enabled = !isCleaningRam,
                                shape = McShape.Control,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                            ) {
                                Icon(
                                    Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isCleaningRam) "Đang dọn..." else "Dọn RAM", maxLines = 1)
                            }
                            if (config.installedCores.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { navigate(SubPage.ServerList) },
                                    shape = McShape.Control,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = McIcon.Touch)
                                ) {
                                    Text("Danh sách (${config.installedCores.size})", maxLines = 1)
                                }
                            }
                        }
                    }
                } else {
                    val activeAccentBorder = when {
                        state.startupPhase == StartupPhase.Failed -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                        state.isRunning -> statusSpec.accent.copy(alpha = 0.60f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    }
                    MhCard(borderColor = activeAccentBorder) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MhStatusBadge(
                                label = statusSpec.label,
                                accent = statusSpec.accent,
                                container = statusSpec.container,
                                contentColor = statusSpec.contentColor,
                                pulsing = statusSpec.pulsing
                            )
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.setSoundOnServerReady(!soundOnReady)
                                },
                                modifier = Modifier.size(McIcon.Touch)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (soundOnReady) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = if (soundOnReady) "Đang bật chuông báo" else "Đang tắt chuông báo",
                                        tint = if (soundOnReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), RoundedCornerShape(13.dp))
                                    .clickable { navigate(SubPage.ServerIcon) },
                                contentAlignment = Alignment.Center
                            ) {
                                CoreBrandLogo(core = active.core, size = 36.dp)
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showServerSwitcherSheet = true }
                                        .padding(vertical = 2.dp, horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = active.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.UnfoldMore,
                                        contentDescription = "Chuyển máy chủ",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (active.core == ServerCore.Pumpkin) {
                                        "Rust ARM64 · ${active.version} · :$port"
                                    } else {
                                        "${active.core.displayName} ${active.version} · :$port"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active.core == ServerCore.Pumpkin) semanticColors.rust else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeStorage != null) {
                                    Text(
                                        text = "${vm.formatStorageBytes(activeStorage.totalBytes)} · Map ${vm.formatStorageBytes(activeStorage.worldBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (state.isRunning && state.startupPhase != StartupPhase.Ready) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = state.startupPhase.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${(animatedStartupProgress * 100).toInt()}%",
                                            style = McCodeStyle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { animatedStartupProgress },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                    )
                                    Text(
                                        text = if (soundOnReady) "Sẽ phát chuông báo ngay khi Server sẵn sàng." else "Đang khởi động nhanh từ bộ đệm...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (liveTask.active || activePluginDl != null || isTogglingOptPack || mrpackInstallBusy) {
                            val rawProgress = when {
                                liveTask.active -> liveTask.progress
                                activePluginDl != null && activePluginDl.totalBytes > 0 ->
                                    (activePluginDl.downloadedBytes.toFloat() / activePluginDl.totalBytes.toFloat()).coerceIn(0f, 1f)
                                else -> -1f
                            }
                            val taskTitle = when {
                                liveTask.active -> liveTask.title
                                activePluginDl != null -> "Đang tải ${activePluginDl.pluginId} (${activePluginDl.speedBytesPerSec / 1024} KB/s)"
                                isTogglingOptPack -> optPackProgress ?: "Đang cấu hình gói tối ưu Server..."
                                mrpackInstallBusy -> mrpackInstallProgress ?: "Đang cài gói Modpack .mrpack..."
                                else -> "Đang xử lý tác vụ..."
                            }
                            Surface(
                                color = semanticColors.terminalSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, semanticColors.info.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            tint = semanticColors.info,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = taskTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = semanticColors.info,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (rawProgress >= 0f) {
                                            Text(
                                                text = "${(rawProgress * 100).toInt()}%",
                                                style = McCodeStyle,
                                                color = semanticColors.success
                                            )
                                        }
                                    }
                                    if (rawProgress >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { rawProgress.coerceIn(0f, 1f) },
                                            color = semanticColors.info,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            color = semanticColors.info,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                        )
                                    }
                                    if (liveTask.detail.isNotBlank()) {
                                        Text(
                                            text = liveTask.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (state.startupPhase == StartupPhase.Failed && !state.isRunning) {
                            val modDoctorBusy by vm.modDoctorBusy.collectAsStateWithLifecycle()
                            val modDoctorProgress by vm.modDoctorProgress.collectAsStateWithLifecycle()
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Máy chủ dừng bất ngờ hoặc khởi động lỗi",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (modDoctorBusy && !modDoctorProgress.isNullOrBlank()) {
                                        Text(
                                            text = modDoctorProgress.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (active.core.supportsMods) {
                                        Button(
                                            onClick = { vm.autoFixModCrashAndRestart(autoRestart = true) },
                                            enabled = !modDoctorBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = semanticColors.success,
                                                contentColor = semanticColors.onSuccess
                                            ),
                                            shape = McShape.Control,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = McIcon.Touch)
                                        ) {
                                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (modDoctorBusy) "Đang sửa lỗi Mod..." else "Tự sửa lỗi Mod & bật lại",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { vm.openLatestCrashReport { navigate(SubPage.CrashReports) } },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            shape = McShape.Control,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1.2f).heightIn(min = McIcon.Touch)
                                        ) {
                                            Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Xem lỗi sập", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = onConsole,
                                            shape = McShape.Control,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(0.95f).heightIn(min = McIcon.Touch)
                                        ) {
                                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Nhật ký", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if (active.core == ServerCore.Pumpkin) {
                            Surface(
                                color = semanticColors.rustContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, semanticColors.rust.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(semanticColors.rust.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Memory,
                                            contentDescription = null,
                                            tint = semanticColors.onRustContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Nhân Rust ARM64 (0% Java)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = semanticColors.onRustContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (rustEngineStatus.isMultiversionWasmEnabled) {
                                                "Đa phiên bản WASM · PC & PE"
                                            } else {
                                                "Phiên bản ${active.version} · Không dùng JVM"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semanticColors.onRustContainer.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            quickRustProfileId = rustEngineStatus.activeProfileId
                                            quickRustMultiversion = rustEngineStatus.isMultiversionWasmEnabled
                                            showRustVersionSwitchDialog = true
                                        },
                                        enabled = !state.isRunning && !liveTask.active,
                                        border = BorderStroke(1.dp, semanticColors.onRustContainer.copy(alpha = 0.45f)),
                                        shape = McShape.Control,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = McIcon.Touch)
                                    ) {
                                        Text(
                                            text = "Đổi bản",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = semanticColors.onRustContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else if (!active.core.isBedrock) {
                            val isOriginalJava = !rustEngineStatus.isNativeRustEnabled && !rustEngineStatus.isRustJvmTurboEnabled
                            val isJavaRustTurbo = !rustEngineStatus.isNativeRustEnabled && rustEngineStatus.isRustJvmTurboEnabled
                            val isPureRust = rustEngineStatus.isNativeRustEnabled
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isPureRust -> semanticColors.rust.copy(alpha = 0.45f)
                                        isJavaRustTurbo -> semanticColors.success.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        listOf(
                                            Triple("Java Mod", isOriginalJava) { vm.selectOriginalJavaEngineOneTap() },
                                            Triple("Turbo", isJavaRustTurbo) { vm.toggleRustJvmTurboMode(true) },
                                            Triple("Rust", isPureRust) { if (!isPureRust) vm.enableNativeRustEngineOneTap() }
                                        ).forEachIndexed { idx, (labelTxt, isSel, actionFn) ->
                                            val segEnabled = !liveTask.active && (idx != 2 || !state.isRunning) && (!isPureRust || !state.isRunning || idx == 2)
                                            val segBg = when {
                                                isSel && idx == 2 -> semanticColors.rust
                                                isSel && idx == 1 -> semanticColors.success
                                                isSel -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                            val segFg = when {
                                                isSel && idx == 2 -> semanticColors.onRust
                                                isSel && idx == 1 -> semanticColors.onSuccess
                                                isSel -> MaterialTheme.colorScheme.onPrimary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                            Surface(
                                                onClick = actionFn,
                                                enabled = segEnabled,
                                                shape = RoundedCornerShape(9.dp),
                                                color = segBg,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = labelTxt,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = segFg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isOriginalJava -> "Java gốc (${active.core.displayName}): Hỗ trợ 100% Mod, Plugin & Geyser PE."
                                            isJavaRustTurbo -> "Java + bộ nhớ Rust: Giữ 100% Mod/Plugin và giảm ~35% RAM."
                                            else -> "Nhân Rust tạm trên thư mục này (~50 MB RAM · 0% Java)."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }

                        val canLaunchActive = ready || active.core == ServerCore.Pumpkin || rustEngineStatus.isNativeRustEnabled
                        val primaryInteraction = remember { MutableInteractionSource() }
                        val primaryContainerColor = when {
                            state.isRunning -> MaterialTheme.colorScheme.error
                            active.core == ServerCore.Pumpkin -> semanticColors.rust
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val primaryContentColor = when {
                            state.isRunning -> MaterialTheme.colorScheme.onError
                            active.core == ServerCore.Pumpkin -> semanticColors.onRust
                            else -> MaterialTheme.colorScheme.onPrimary
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (state.isRunning) confirm = "stop" else vm.startServer()
                                },
                                enabled = canLaunchActive && !stopping && (state.isRunning || !busy),
                                interactionSource = primaryInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryContainerColor,
                                    contentColor = primaryContentColor
                                ),
                                shape = McShape.Control,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .pressScale(primaryInteraction)
                            ) {
                                Icon(
                                    imageVector = if (state.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.isRunning -> "Dừng Server"
                                        active.core == ServerCore.Pumpkin -> "Bật Server Rust"
                                        else -> "Bật Server"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.isRunning) {
                                OutlinedButton(
                                    onClick = { confirm = "restart" },
                                    enabled = !stopping && !busy,
                                    shape = McShape.Control,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 50.dp)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Khởi động lại", maxLines = 1)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { vm.cleanRamNow() },
                                    enabled = !isCleaningRam,
                                    shape = McShape.Control,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 50.dp)
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (isCleaningRam) "Đang dọn..." else "Dọn RAM", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (active != null) {
                item(key = "bento_metrics_grid") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MhBentoPairRow(
                            first = { cardMod ->
                                MhBentoMetricCard(
                                    label = "TPS nhịp game",
                                    value = if (state.isRunning && state.tps > 0) "%.1f".format(state.tps) else "—",
                                    icon = Icons.Rounded.Speed,
                                    accentColor = semanticColors.success,
                                    sparklineSamples = tpsHistory,
                                    sparklineMax = 20f,
                                    modifier = cardMod,
                                    onClick = onConsole
                                )
                            },
                            second = { cardMod ->
                                MhBentoMetricCard(
                                    label = if (active.core == ServerCore.Pumpkin) "RAM (Rust)" else "RAM / ${config.maxHeapMb}MB",
                                    value = when {
                                        state.isRunning && state.usedMemoryMb > 0 -> "${state.usedMemoryMb} MB"
                                        active.core == ServerCore.Pumpkin -> "~50 MB"
                                        else -> "—"
                                    },
                                    icon = Icons.Rounded.Memory,
                                    accentColor = if (active.core == ServerCore.Pumpkin) semanticColors.rust else semanticColors.info,
                                    sparklineSamples = ramHistory,
                                    sparklineMax = if (active.core == ServerCore.Pumpkin) 512f else config.maxHeapMb.toFloat().coerceAtLeast(512f),
                                    modifier = cardMod,
                                    onClick = {
                                        if (active.core == ServerCore.Pumpkin) {
                                            vm.notifyActionDone("Rust tự quản lý RAM (~50–90 MB), không dùng Java Heap.")
                                        } else {
                                            showRamSlider = !showRamSlider
                                        }
                                    }
                                )
                            }
                        )
                        MhBentoPairRow(
                            first = { cardMod ->
                                MhBentoMetricCard(
                                    label = "Người chơi",
                                    value = if (state.isRunning && state.startupPhase == StartupPhase.Ready) "${state.onlinePlayers}" else "0",
                                    icon = Icons.Rounded.Group,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    supportingText = if (state.isRunning && state.onlinePlayers > 0) "Đang trực tuyến" else "Chạm để quản lý",
                                    modifier = cardMod,
                                    onClick = { navigate(SubPage.PlayerList) }
                                )
                            },
                            second = { cardMod ->
                                MhBentoMetricCard(
                                    label = "Nhiệt độ & Pin",
                                    value = "${heroThermal.tempCelsius.toInt()}°C · ${heroThermal.batteryPercent}%",
                                    icon = if (heroThermal.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Thermostat,
                                    accentColor = if (heroThermal.tempCelsius >= 43f) semanticColors.warning else semanticColors.success,
                                    supportingText = when {
                                        heroThermal.isCharging -> "Đang sạc"
                                        heroThermal.tempCelsius >= 43f -> "Máy đang ấm"
                                        else -> "Nhiệt ổn định"
                                    },
                                    modifier = cardMod,
                                    onClick = { navigate(SubPage.Performance) }
                                )
                            }
                        )
                        AnimatedVisibility(visible = showRamSlider && active.core != ServerCore.Pumpkin) {
                            MhCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Giới hạn RAM Java",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${heap.toInt()} MB",
                                        style = McCodeStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = heap,
                                    onValueChange = { heap = it },
                                    valueRange = 512f..heapLimit.toFloat(),
                                    steps = ((heapLimit - 512) / 256 - 1).coerceAtLeast(0),
                                    enabled = !state.isRunning && !busy,
                                    onValueChangeFinished = {
                                        vm.setAutoHeap(false)
                                        vm.setMaxHeap((heap.toInt() / 256) * 256)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── CẢNH BÁO BẢO VỆ MAP TỰ ĐỘNG KHI PIN YẾU / QUÁ NHIỆT ──
        if (lastGuardEvent.isNotBlank()) {
            item(key = "last_guard_shutdown_banner") {
                MhCard(
                    containerColor = semanticColors.successContainer.copy(alpha = 0.72f),
                    borderColor = semanticColors.success.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = semanticColors.onSuccessContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = lastGuardEvent,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semanticColors.onSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { vm.clearLastGuardShutdownEvent() }) {
                            Text(
                                "Đã hiểu",
                                fontWeight = FontWeight.SemiBold,
                                color = semanticColors.onSuccessContainer
                            )
                        }
                    }
                }
            }
        }

        // ── PHÁT HIỆN MOD THIẾU THƯ VIỆN PHỤ TRỢ & CÀI BÙ 1 CHẠM ──
        if (missingModDeps.isNotEmpty()) {
            item(key = "missing_mod_deps_alert_card") {
                MhCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Thiếu ${missingModDeps.size} thư viện Mod phụ trợ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Text(
                        text = missingModDeps.joinToString("\n") { dep ->
                            "• Cần thêm: ${dep.displayName}" +
                                (if (dep.requiredBy.isNotBlank()) " (cho '${dep.requiredBy}')" else "")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { vm.installAllMissingModDependencies(autoRestartAfter = true) },
                            enabled = !installingMissingDeps,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = semanticColors.success,
                                contentColor = semanticColors.onSuccess
                            ),
                            shape = McShape.Control,
                            modifier = Modifier.weight(1.3f).heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (installingMissingDeps) "Đang cài..." else "Cài bù & bật SV",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { vm.installAllMissingModDependencies(autoRestartAfter = false) },
                            enabled = !installingMissingDeps,
                            shape = McShape.Control,
                            modifier = Modifier.weight(0.95f).heightIn(min = 44.dp)
                        ) {
                            Text("Chỉ tải thư viện", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // ── HOÀN TÁC / TẠM TẮT MOD VỪA CÀI GÂY LỖI KHI KHỞI ĐỘNG THẤT BẠI ──
        if (state.startupPhase == StartupPhase.Failed && recentInstalledModNames.isNotEmpty()) {
            item(key = "recent_mod_crash_rollback_banner") {
                MhCard(
                    containerColor = semanticColors.warningContainer.copy(alpha = 0.78f),
                    borderColor = semanticColors.warning.copy(alpha = 0.60f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = semanticColors.onWarningContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Server lỗi sau khi thêm Mod mới",
                            style = MaterialTheme.typography.titleSmall,
                            color = semanticColors.onWarningContainer
                        )
                    }
                    Text(
                        text = "Mod mới cài: ${recentInstalledModNames.joinToString()}. Bấm để tạm tắt (.disabled) các mod này và bật lại an toàn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.onWarningContainer.copy(alpha = 0.9f)
                    )
                    Button(
                        onClick = { vm.rollbackRecentModsNow() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.warning,
                            contentColor = semanticColors.onWarning
                        ),
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tạm tắt Mod vừa cài & bật lại", maxLines = 1)
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // PHẦN 2: TRUNG TÂM ĐƯỜNG HẦM PLAYIT.GG & CHƠI CHUNG PC + ĐIỆN THOẠI PE
        // ══════════════════════════════════════════════════════════════════════
        if (active != null && (overviewTab == 0 || overviewTab == 3)) {
            item(key = "unified_connection_crossplay_card") {
                val isLanMode = playConnectionMode == PlayConnectionMode.SameNetwork
                val modeBadgeText = when {
                    isLanMode -> "Cùng Wi-Fi"
                    playitState.isRunning && playitState.publicAddress.isNotBlank() -> "Playit Online"
                    playitState.isBusy -> "Đang nối..."
                    else -> "Playit.gg"
                }
                val modeAccent = when {
                    isLanMode -> MaterialTheme.colorScheme.primary
                    playitState.isRunning && playitState.publicAddress.isNotBlank() -> semanticColors.success
                    playitState.stage == com.mineserve.mobile.ui.PlayitStage.Error -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val modeContainer = when {
                    isLanMode -> MaterialTheme.colorScheme.primaryContainer
                    playitState.isRunning && playitState.publicAddress.isNotBlank() -> semanticColors.successContainer
                    playitState.stage == com.mineserve.mobile.ui.PlayitStage.Error -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val modeContentColor = when {
                    isLanMode -> MaterialTheme.colorScheme.onPrimaryContainer
                    playitState.isRunning && playitState.publicAddress.isNotBlank() -> semanticColors.onSuccessContainer
                    playitState.stage == com.mineserve.mobile.ui.PlayitStage.Error -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                MhCard {
                    MhSectionHeader(
                        title = "Kết nối & Mời bạn",
                        subtitle = if (isLanMode) "Chơi chung Wi-Fi / Hotspot" else "Chơi từ xa qua Playit.gg",
                        trailing = {
                            MhStatusBadge(
                                label = modeBadgeText,
                                accent = modeAccent,
                                container = modeContainer,
                                contentColor = modeContentColor,
                                pulsing = !isLanMode && (playitState.isRunning && playitState.publicAddress.isNotBlank() || playitState.isBusy),
                                onClick = { showNetworkSheet = true }
                            )
                        }
                    )

                    if (!active.core.isBedrock) {
                        MhCopyAddressRow(
                            platformLabel = "Java / Máy tính",
                            address = javaAddress,
                            fallbackText = if (isLanMode) "Chưa có Wi-Fi (Dùng 127.0.0.1:$port)" else "Chưa bật Playit.gg",
                            icon = Icons.Rounded.Computer,
                            subtitle = if (isLanMode) {
                                "Trên máy này: $localhostAddress · $lanInterfaceLabel"
                            } else {
                                "Tên miền chuẩn Playit (TCP $port)"
                            },
                            onCopy = { addr ->
                                clipboard.setText(AnnotatedString(addr))
                                vm.notifyActionDone("Đã chép địa chỉ Java: $addr")
                            }
                        )
                    }

                    if (hasGeyserInstalled || isActiveRust) {
                        MhCopyAddressRow(
                            platformLabel = "Bedrock / Điện thoại (PE)",
                            address = peAddress,
                            fallbackText = if (isLanMode) "Chưa có Wi-Fi (Port UDP $bedrockPort)" else "Mở Thiết lập mạng để lấy cổng PE",
                            icon = Icons.Rounded.Smartphone,
                            subtitle = "Cổng UDP: $bedrockPort (Nhập IP và Port vào 2 ô riêng)",
                            onCopy = { addr ->
                                clipboard.setText(AnnotatedString(addr))
                                vm.notifyActionDone("Đã chép địa chỉ PE: $addr")
                            }
                        )
                    } else if (!active.core.isBedrock) {
                        Surface(
                            onClick = { showNetworkSheet = true },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Chưa bật chơi chung PE (GeyserMC) · Chạm để cài nhanh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (vpnActiveWarning && isLanMode) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "VPN đang bật: có thể chặn bạn bè cùng Wi-Fi thấy server.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    AdaptiveActionRow {
                        Button(
                            onClick = {
                                val pcInvite = if (isLanMode) {
                                    lanAddress ?: localhostAddress
                                } else {
                                    playitAddress ?: playitPureIpv4Address ?: lanAddress ?: localhostAddress
                                }
                                val peHostInvite = if (isLanMode) {
                                    lanIp.takeIf { it.isNotBlank() && it != "0.0.0.0" && it != "--" } ?: "127.0.0.1"
                                } else if (playitState.bedrockAddress.isNotBlank()) {
                                    vm.extractPlayitBedrockIpv4Host(playitState.bedrockAddress)
                                        ?: playitState.bedrockAddress.substringBeforeLast(":")
                                } else {
                                    lanIp.takeIf { it.isNotBlank() && it != "0.0.0.0" && it != "--" } ?: "127.0.0.1"
                                }
                                val pePortInvite = if (!isLanMode && playitState.bedrockAddress.isNotBlank()) {
                                    playitState.bedrockAddress.substringAfterLast(":", bedrockPort.toString())
                                } else {
                                    bedrockPort.toString()
                                }
                                vm.shareServerInviteCardImage(
                                    context = context,
                                    javaIpOverride = pcInvite,
                                    peHostOverride = peHostInvite,
                                    pePortOverride = pePortInvite
                                )
                            },
                            enabled = if (active.core.isBedrock) peAddress != null else (javaAddress != null || lanAddress != null || localhostAddress.isNotBlank()),
                            shape = McShape.Control,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chia sẻ thẻ mời", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showNetworkSheet = true },
                            shape = McShape.Control,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thiết lập mạng", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // PHẦN 3: TỐI ƯU SERVER & RAM 1 CHẠM (GỘP GÓI MOD TỐI ƯU + DỌN RAM GỌN GÀNG)
        // ══════════════════════════════════════════════════════════════════════
        if (active != null && (overviewTab == 1 || overviewTab == 3)) {
            item(key = "unified_optimization_card") {
                val enabledModCount = installedMods.count { it.isEnabled }
                HostDisclosure("RAM & chống lag",
                    "Đang cấp ${config.maxHeapMb} MB. Chỉnh tài nguyên và gói mod tối ưu.", initiallyExpanded = true) {
                    // Công tắc 0: Bộ Chọn 3 Chế Độ Nhân Chạy Server (Java Nguyên Bản Chơi Mod / Java + Rust Turbo / Nhân Rust Thuần)
                    if (!active.core.isBedrock) {
                        val isOriginalJava = !rustEngineStatus.isNativeRustEnabled && !rustEngineStatus.isRustJvmTurboEnabled
                        val isJavaRustTurbo = !rustEngineStatus.isNativeRustEnabled && rustEngineStatus.isRustJvmTurboEnabled
                        val isPureRust = rustEngineStatus.isNativeRustEnabled
                        Surface(
                            color = when {
                                isPureRust -> semanticColors.rustContainer.copy(alpha = 0.72f)
                                isJavaRustTurbo -> semanticColors.successContainer.copy(alpha = 0.72f)
                                else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.2.dp,
                                when {
                                    isPureRust -> semanticColors.rust
                                    isJavaRustTurbo -> semanticColors.success
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Chọn chế độ nhân chạy Server (Java Chơi Mod / Rust Siêu Nhẹ)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    when {
                                        isOriginalJava ->
                                            "Đang chọn: Java Nguyên Bản (${active.core.displayName}) — Chơi được 100% Mod (.jar / .mrpack), Plugin & GeyserMC."
                                        isJavaRustTurbo ->
                                            "Đang chọn: Java + Rust Turbo (${active.core.displayName}) — Chơi được 100% Mod & Plugin hiện tại nhưng nhẹ RAM hơn ~35-40% và chống khựng TPS."
                                        else ->
                                            "Đang chọn: Nhân Rust Thuần (Pumpkin ARM64 · ${rustEngineStatus.binarySizeMb}) — Không bật Java, RAM ~50MB, mở 0.2s (Dành cho Sinh tồn cơ bản không cài Mod)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 14.sp
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = isOriginalJava,
                                        onClick = { vm.selectOriginalJavaEngineOneTap() },
                                        enabled = !stopping && (!isPureRust || !state.isRunning),
                                        label = {
                                            Text(
                                                "1. Java Nguyên Bản (Full Mod)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    )
                                    FilterChip(
                                        selected = isJavaRustTurbo,
                                        onClick = { vm.toggleRustJvmTurboMode(true) },
                                        enabled = !stopping && (!isPureRust || !state.isRunning),
                                        label = {
                                            Text(
                                                "2. Java + Rust Turbo (Nhẹ RAM)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    )
                                    FilterChip(
                                        selected = isPureRust,
                                        onClick = {
                                            if (!isPureRust) vm.enableNativeRustEngineOneTap()
                                        },
                                        enabled = !state.isRunning && !stopping,
                                        label = {
                                            Text(
                                                when {
                                                    isPureRust -> "3. Nhân Rust Thuần (~50MB · 0% Java)"
                                                    rustEngineStatus.isNativeBinaryInstalled -> "3. Nhân Rust Thuần (~50MB · Không Mod)"
                                                    else -> "3. Tải Nhân Rust Thuần (~50MB · Không Mod)"
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Công tắc 1: Gói Mod Tối Ưu Server Lưu Sẵn (Tự khớp phiên bản)
                    if (!active.core.isBedrock) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (optPackStatus.isPackActive) semanticColors.success else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Gói Mod Tối Ưu Server Lưu Sẵn (MC ${active.version})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            if (optPackStatus.isPackActive) {
                                                "Đang bật ${optPackStatus.enabledCount}/${optPackStatus.totalModsInPack} Mod (Lithium, FerriteCore, C2ME, Krypton, ModernFix, ServerCore...)"
                                            } else {
                                                "Bật 1 chạm tự chọn đúng bản MC ${active.version} · Chỉ cài cho Server, người chơi không cần cài mod."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Switch(
                                        checked = optPackStatus.isPackActive,
                                        onCheckedChange = { wantEnable ->
                                            vm.toggleServerOptimizationPack(enable = wantEnable, customMcVersion = active.version)
                                        },
                                        enabled = !isTogglingOptPack && !stopping
                                    )
                                }
                                if (optPackProgress != null) {
                                    Text(
                                        optPackProgress ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Công tắc 2: Tự động dọn bộ nhớ đệm & chỉnh dung lượng RAM
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Tự động dọn bộ nhớ đệm & Tối ưu G1GC đa nhân", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(
                                device?.let { "RAM máy: %.1f GB · Đang cấp cho Server: ${config.maxHeapMb} MB (Gợi ý: ${it.recommendedHeapMb} MB)".format(it.totalMb / 1024.0) }
                                    ?: "Đang cấp cho Server: ${config.maxHeapMb} MB",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoCleanRamOnStart,
                            onCheckedChange = vm::setAutoCleanRamOnStart
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Tự động chọn mức RAM tối ưu theo máy",
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = config.autoHeap,
                            onCheckedChange = vm::setAutoHeap,
                            enabled = !state.isRunning && !busy
                        )
                    }

                    if (!config.autoHeap || showRamSlider) {
                        Text("Mức RAM tối đa cho Server: ${heap.toInt()} MB", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Slider(
                            value = heap,
                            onValueChange = { heap = it },
                            valueRange = 512f..heapLimit.toFloat(),
                            steps = ((heapLimit - 512) / 256 - 1).coerceAtLeast(0),
                            enabled = !state.isRunning && !busy,
                            onValueChangeFinished = {
                                vm.setAutoHeap(false)
                                vm.setMaxHeap((heap.toInt() / 256) * 256)
                            }
                        )
                    }

                    AdaptiveActionRow {
                        Button(
                            onClick = { vm.runSmartAutoOptimization() },
                            enabled = ready && !isCleaningRam,
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                        ) {
                            Text("Tối Ưu Thông Minh", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        OutlinedButton(
                            onClick = { navigate(SubPage.Plugins) },
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = McIcon.Touch)
                        ) {
                            Text(
                                if (installedMods.isNotEmpty() || installedPlugins.isNotEmpty()) {
                                    "Mod & Plugin ($enabledModCount/${installedMods.size + installedPlugins.size})"
                                } else {
                                    "Mở Kho Modrinth"
                                },
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // ── Radar quét tọa độ gây lag & dọn lag bảo vệ dân làng ──
                    Surface(
                        color = semanticColors.info.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, semanticColors.info.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Radar quét điểm nóng & dọn lag bảo vệ dân làng",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                lagHotspotReport.summaryVi,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.scanWorldLagHotspotsOneTap() },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Quét tọa độ điểm nóng", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (lagHotspotReport.hotspotFound) {
                                    OutlinedButton(
                                        onClick = {
                                            val tpCmd = "/tp @s ${lagHotspotReport.hotspotCenterX} 100 ${lagHotspotReport.hotspotCenterZ}"
                                            clipboard.setText(AnnotatedString(tpCmd))
                                            vm.notifyActionDone("Đã chép lệnh dịch chuyển tới vùng nặng nhất: $tpCmd")
                                        },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                    ) {
                                        Text("Chép lệnh TP tới đó", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.smartPurgeLagEntitiesOneTap(includeHostileMobs = false) },
                                    enabled = state.isRunning,
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Chỉ dọn vật phẩm & XP", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { vm.smartPurgeLagEntitiesOneTap(includeHostileMobs = true) },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Dọn quái lag (Giữ dân làng)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // ── Trình dọn lag 1 chạm & tối ưu sâu cho điện thoại ──
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Trình dọn lag 1 chạm & tối ưu sâu cho điện thoại",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.runCountdownClearGroundItems(countdownSec = 10) },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1.25f).heightIn(min = 44.dp)
                                ) {
                                    Text("Dọn đồ rơi (Báo trước 10s)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { vm.runCountdownClearGroundItems(countdownSec = 0) },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp)
                                ) {
                                    Text("Dọn ngay", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.clearHostileLagMobsAndGc() },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Dọn quái lag & lưu map", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                Button(
                                    onClick = { vm.applyDeepMobileLagOptimization() },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Tối ưu cấu hình sâu", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            val autoClearLag15m by vm.autoClearLag15m.collectAsStateWithLifecycle()
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tự động dọn vật phẩm rơi mỗi 15 phút (Auto-ClearLag)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Tự báo đếm ngược 10s trong game trước khi dọn · Bảo vệ Dân làng, Thú cưng & Boss", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = autoClearLag15m,
                                    onCheckedChange = { vm.setAutoClearLag15m(it) }
                                )
                            }
                            HorizontalDivider()
                            Text(
                                "Dành riêng cho điện thoại RAM ít (1GB - 2GB RAM — Chống tràn OutOfMemory):",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Button(
                                onClick = { vm.applyUltraLiteLowRamMode() },
                                shape = McShape.Control,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semanticColors.success,
                                    contentColor = semanticColors.onSuccess
                                ),
                                modifier = Modifier.fillMaxWidth().heightIn(min = McIcon.Touch)
                            ) {
                                Text(
                                    "Bật cấu hình siêu nhẹ cho máy RAM ít (View=4, Sim=3, ~600-900MB RAM)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (!active.core.isBedrock && active.core.supportsMods) {
                                OutlinedButton(
                                    onClick = { vm.installUltraLite5ModsPack(active.version) },
                                    enabled = !isTogglingOptPack && !stopping,
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Text(
                                        "Cài gói 5 mod sinh tồn siêu nhẹ (FerriteCore giảm 45% RAM + chặt cây + đào quặng + bia mộ)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                OutlinedButton(
                                    onClick = { vm.scanMissingModDependenciesNow() },
                                    enabled = !installingMissingDeps,
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Text(
                                        "Quét lỗi thiếu thư viện mod phụ trợ & tải bù 1 chạm (Fabric API / GeckoLib / Cloth Config...)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Button(
                                    onClick = { mrpackPickerLauncher.launch("*/*") },
                                    enabled = !mrpackInstallBusy && !stopping,
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = McIcon.Touch)
                                ) {
                                    Text(
                                        if (mrpackInstallBusy) (mrpackInstallProgress ?: "Đang cài gói Modpack .mrpack...")
                                        else "Cài gói Modpack .mrpack (Modrinth) 1 chạm (Tự lọc Mod client)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (recentInstalledModNames.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { vm.rollbackRecentModsNow() },
                                        enabled = !state.isRunning && !stopping,
                                        shape = McShape.Control,
                                        border = BorderStroke(1.2.dp, semanticColors.warning),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                    ) {
                                        Text(
                                            "Hoàn tác / Tạm tắt Mod vừa cài gây lỗi (${recentInstalledModNames.take(2).joinToString()}${if (recentInstalledModNames.size > 2) "..." else ""})",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = semanticColors.warning
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()
                            val liveThermal by vm.thermalInfo.collectAsStateWithLifecycle()
                            Text(
                                "Bảo vệ Map, chống văng & menu nổi admin (${liveThermal.statusLabelVi}):",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Bong bóng menu admin nổi khi đang chơi game", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Hiện nút nổi Trời sáng · Dọn lag · Hồi máu @a · Copy IP · Lưu & Tắt ngay trên màn hình Minecraft", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = config.keepStatusOverlay,
                                    onCheckedChange = { vm.toggleInGameAdminBubble(context, it) }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tự động bật lại Server khi bị văng đột ngột (Auto-Restart)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Tự động khởi động lại Server nếu bị crash giữa chừng (tối đa 3 lần liên tiếp để tránh lặp lỗi)", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = config.autoRestartOnCrash,
                                    onCheckedChange = { vm.setAutoRestart(it) }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Lá chắn chống Bot & Spam kết nối" +
                                            if (blockedBotIpsCount > 0) " (Đã chặn $blockedBotIpsCount IP)" else "",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    Text("Tự động ban-ip khi phát hiện 1 IP lạ spam >= 6 kết nối hoặc >= 3 tài khoản ảo trong 15 giây", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = antiBotFloodGuard,
                                    onCheckedChange = { vm.setAntiBotFloodGuardEnabled(it) }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tự động Lưu Map & Tắt Server khi Pin <= 10% (chưa cắm sạc)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Báo trước trong game 10s, chạy save-all 2 lần rồi tắt an toàn chống hỏng Map khi sập nguồn", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = autoBatteryShutdown,
                                    onCheckedChange = { vm.setAutoBatteryShutdownGuardEnabled(it) }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tự động Lưu Map & Tắt Server khi máy quá nóng >= 45.0°C", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Bảo vệ tuổi thọ pin & phần cứng điện thoại khi treo Server lâu", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = autoOverheatShutdown,
                                    onCheckedChange = { vm.setAutoOverheatShutdownGuardEnabled(it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // [v2.8.3] KHUNG CHAT TRỰC TIẾP 2 CHIỀU VỚI NGƯỜI CHƠI TRONG GAME & BẬT NHANH MENU NỔI ADMIN
        // ══════════════════════════════════════════════════════════════════════
        if (active != null && overviewTab == 0) {
            item(key = "live_game_chat_messenger_card") {
                var hostChatInput by rememberSaveable(active.dirName) { mutableStateOf("") }
                MhCard {
                    MhSectionHeader(
                        title = "Trò chuyện trong game",
                        subtitle = "Đồng bộ hai chiều với người chơi",
                        trailing = {
                            MhStatusBadge(
                                label = if (liveChatMessages.isNotEmpty()) "${liveChatMessages.size} tin" else "Trực tiếp",
                                accent = MaterialTheme.colorScheme.primary,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                pulsing = state.isRunning
                            )
                        }
                    )

                    Surface(
                        color = semanticColors.terminalBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, semanticColors.terminalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (liveChatMessages.isEmpty()) {
                                Text(
                                    text = "Chưa có tin nhắn nào trong phiên này. Hội thoại người chơi (đã lọc log hệ thống) sẽ hiển thị tại đây.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                liveChatMessages.takeLast(12).forEach { msg ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val isOwnerMsg = msg.kind == "host" || msg.sender.contains("Chủ Server")
                                        Text(
                                            text = "[${msg.timeStr}] ${if (msg.kind == "join" || msg.kind == "leave") "Hoạt động" else msg.sender}",
                                            style = McCodeStyle,
                                            color = if (isOwnerMsg) semanticColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = msg.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (msg.kind == "join" || msg.kind == "leave") semanticColors.info else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = hostChatInput,
                            onValueChange = { hostChatInput = it },
                            label = { Text("Tin nhắn vào game") },
                            singleLine = true,
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                vm.sendHostLiveChatMessage(hostChatInput)
                                hostChatInput = ""
                            },
                            enabled = state.isRunning && hostChatInput.isNotBlank(),
                            shape = McShape.Control,
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Gửi",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // NÂNG CẤP 1, 3, 4, 5: BẢNG CÔNG TẮC LUẬT THẾ GIỚI TRỰC TIẾP, HẸN GIỜ TỰ ĐỘNG,
        // KHO SEED ĐẸP & CÀI ADDON .MCPACK / .MCADDON 1 CHẠM
        // ══════════════════════════════════════════════════════════════════════
        if (active != null && (overviewTab == 1 || overviewTab == 2 || overviewTab == 5)) {
            item(key = "six_upgrades_world_gamerules_card") {
                var keepInvSwitch by remember(active.dirName) { mutableStateOf(vm.readSavedGameruleBoolean("keepInventory", true)) }
                var antiCreeperSwitch by remember(active.dirName) { mutableStateOf(!vm.readSavedGameruleBoolean("mobGriefing", true)) }
                var onePlayerSleepSwitch by remember(active.dirName) { mutableStateOf(vm.readSavedGameruleBoolean("playersSleepingPercentage", false)) }
                var noFireSpreadSwitch by remember(active.dirName) { mutableStateOf(!vm.readSavedGameruleBoolean("doFireTick", true)) }
                val voiceChatStatus by vm.voiceChatStatus.collectAsStateWithLifecycle()
                val resPackInfo by vm.serverResourcePackInfo.collectAsStateWithLifecycle()
                val homeAddonLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) vm.installBedrockAddonFromUri(uri)
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HostDisclosure("Sao lưu & khởi động theo lịch", "Bật lịch sao lưu hoặc đếm ngược trước khi khởi động lại.", visible = section == 1) {
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.enableQuickAutomationPreset("backup_60m") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Tự sao lưu 60p (3 bản)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { vm.runCountdownServerRestart(countdownSec = 30) },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Restart đếm ngược 30s", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                        TextButton(onClick = { navigate(SubPage.Automation) }) { Text("Xem tất cả lịch tự động") }
                    }
                    if (section == 2) HostAction(
                        title = "Tạo và chuyển map",
                        detail = "Mở tab Map để chọn OneBlock, SkyBlock hoặc nhập thế giới.",
                        icon = Icons.Rounded.Public
                    ) { navigate(SubPage.WorldManage) }

                    // [v3.1.0] Bảng Điểm Scoreboard & Thanh Thông Báo BossBar Trong Game (0 MB RAM)
                    if (section == 2) {
                        val activeSb by vm.activeScoreboardPreset.collectAsStateWithLifecycle()
                        val savedBossText by vm.bossBarText.collectAsStateWithLifecycle()
                        val savedBossColor by vm.bossBarColor.collectAsStateWithLifecycle()
                        val savedBossOn by vm.bossBarEnabled.collectAsStateWithLifecycle()
                        var bossInput by rememberSaveable(active.dirName, savedBossText) {
                            mutableStateOf(savedBossText.ifBlank { "Chào mừng đến ${active.name} · Chúc chơi vui vẻ!" })
                        }
                        var selectedColor by rememberSaveable(active.dirName, savedBossColor) {
                            mutableStateOf(savedBossColor.ifBlank { "yellow" })
                        }
                        HostDisclosure(
                            "Bảng điểm Scoreboard & Thanh BossBar",
                            "Hiển thị bảng xếp hạng bên phải màn hình và chữ màu trên đỉnh game (0 MB RAM).",
                            initiallyExpanded = true
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "1. Bảng xếp hạng cạnh phải màn hình game (Scoreboard):",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                com.mineserve.mobile.server.ProHostFeatures.SCOREBOARD_PRESETS.forEach { preset ->
                                    val isSel = activeSb == preset.id
                                    Surface(
                                        onClick = { vm.applyInGameScoreboardPresetOneTap(preset.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(preset.titleVi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                                Text(preset.subtitleVi, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (isSel) {
                                                Text("ĐANG BẬT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                                if (activeSb.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { vm.applyInGameScoreboardPresetOneTap("off") },
                                        shape = McShape.Control,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                    ) {
                                        Text("Ẩn bảng điểm Scoreboard", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }

                                HorizontalDivider()
                                Text(
                                    "2. Thanh chữ màu đầu màn hình game (BossBar Banner):",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = bossInput,
                                    onValueChange = { bossInput = it },
                                    label = { Text("Nội dung thanh thông báo trên đỉnh màn hình game") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "yellow" to "Vàng",
                                        "green" to "Xanh lá",
                                        "blue" to "Xanh dương",
                                        "red" to "Đỏ",
                                        "purple" to "Tím",
                                        "pink" to "Hồng"
                                    ).forEach { (cId, cLabel) ->
                                        FilterChip(
                                            selected = selectedColor == cId,
                                            onClick = { selectedColor = cId },
                                            label = { Text(cLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                        )
                                    }
                                }
                                AdaptiveActionRow {
                                    Button(
                                        onClick = { vm.applyInGameBossBarOneTap(bossInput, selectedColor, true) },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                    ) {
                                        Text(
                                            if (savedBossOn) "Cập nhật BossBar" else "Bật thanh BossBar",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (savedBossOn) {
                                        OutlinedButton(
                                            onClick = { vm.applyInGameBossBarOneTap(bossInput, selectedColor, false) },
                                            shape = McShape.Control,
                                            modifier = Modifier.weight(0.8f).heightIn(min = 44.dp)
                                        ) {
                                            Text("Ẩn BossBar", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Bảng công tắc Gamerule 1 chạm (Anti-Grief Shield 2.0)
                    HostDisclosure("Luật chơi & thời tiết", "Giữ đồ, chống nổ, lửa lan và thời tiết của server đang chọn.", visible = section == 2) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "1. Lá chắn chống phá hoại 2.0 (Tự nhớ & áp dụng cả khi tắt/mở SV):",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    keepInvSwitch = true
                                    antiCreeperSwitch = true
                                    onePlayerSleepSwitch = true
                                    noFireSpreadSwitch = true
                                    vm.enableFullAntiGriefShieldOneTap()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semanticColors.success,
                                    contentColor = semanticColors.onSuccess
                                ),
                                shape = McShape.Control,
                                modifier = Modifier.fillMaxWidth().heightIn(min = McIcon.Touch)
                            ) {
                                Text("Bật toàn bộ lá chắn bảo vệ Map (1 chạm)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Giữ đồ khi chết (keepInventory)", modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = keepInvSwitch,
                                    onCheckedChange = { enabled ->
                                        keepInvSwitch = enabled
                                        vm.applyQuickGamerule("keepInventory", enabled.toString(), "Giữ đồ khi chết")
                                    }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Chống Creeper nổ nhà (mobGriefing = false)", modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = antiCreeperSwitch,
                                    onCheckedChange = { antiExplosion ->
                                        antiCreeperSwitch = antiExplosion
                                        vm.applyQuickGamerule("mobGriefing", (!antiExplosion).toString(), if (antiExplosion) "Chống Creeper nổ nhà" else "Cho phép nổ mặc định")
                                    }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Chỉ cần 1 người ngủ là qua đêm (playersSleepingPercentage)", modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = onePlayerSleepSwitch,
                                    onCheckedChange = { oneSleep ->
                                        onePlayerSleepSwitch = oneSleep
                                        vm.applyQuickGamerule("playersSleepingPercentage", if (oneSleep) "1" else "100", "1 người ngủ qua đêm")
                                    }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Chống lửa cháy lan (doFireTick = false)", modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = noFireSpreadSwitch,
                                    onCheckedChange = { blockFire ->
                                        noFireSpreadSwitch = blockFire
                                        vm.applyQuickGamerule("doFireTick", (!blockFire).toString(), "Chống lửa cháy lan")
                                    }
                                )
                            }

                            HorizontalDivider()
                            Text("Chỉnh nhanh Thời gian & Thời tiết 1 chạm:", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("time set day", "Trời Sáng") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Sáng", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("time set noon", "Buổi Trưa") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Trưa", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("time set sunset", "Hoàng Hôn") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Chiều", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("time set midnight", "Ban Đêm") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Đêm", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { vm.applyQuickWorldEnvironment("weather clear", "Trời Quang Tạnh Mưa") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Tạnh mưa", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("weather rain", "Trời Mưa") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Gọi mưa", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldEnvironment("weather thunder", "Sấm Sét") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Sấm sét", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                    }

                    // 3, 4, 5: Hẹn giờ tự động, Kho Seed Đẹp & Cài Addon .mcpack/.mcaddon 1 chạm
                    HostDisclosure("Addon & tiện ích mở rộng", "Cài addon PE, Voice Chat và truy cập các gói nội dung.", visible = section == 5) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Chọn gói phù hợp với loại server đang dùng.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AdaptiveActionRow {
                                Button(
                                    onClick = { homeAddonLauncher.launch("*/*") },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Cài Addon .mcpack/.mcaddon", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { navigate(SubPage.WorldManage) },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Kho Seed & Kiểu Map", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.installSimpleVoiceChatOneTap() },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Cài Voice Chat (24454)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { navigate(SubPage.Plugins) },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Gói Việt hóa / Quặng", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Khóa biên giới, thao tác người chơi, visual MOTD & màn hình đen OLED
        if (active != null && section != 0) {
            item(key = "low_ram_zero_mb_upgrades_card") {
                val onlinePlayers by vm.onlinePlayerNames.collectAsStateWithLifecycle()
                val knownPlayers by vm.knownServerPlayers.collectAsStateWithLifecycle()
                var selectedTargetPlayer by rememberSaveable(active.dirName) {
                    mutableStateOf(knownPlayers.firstOrNull()?.name.orEmpty())
                }
                LaunchedEffect(knownPlayers) {
                    if (selectedTargetPlayer.isBlank() && knownPlayers.isNotEmpty()) {
                        selectedTargetPlayer = knownPlayers.first().name
                    }
                }
                var customMotdText by rememberSaveable(active.dirName) {
                    mutableStateOf("§a§l${active.name} §7• §bChơi Chung PC + PE §eSiêu Mượt!")
                }
                var showOledBlackScreen by remember { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 1. Khóa Biên Giới Thế Giới 1 chạm
                    HostDisclosure("Biên giới thế giới", "Giới hạn khu vực khám phá bằng WorldBorder.", visible = section == 2) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "1. Khóa biên giới thế giới 1 chạm (WorldBorder — Tốn 0 MB RAM):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Giới hạn phạm vi khám phá giúp điện thoại RAM ít không phải nạp hàng nghìn vùng đất mới:",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.applyQuickWorldBorder(500, "Siêu Nhẹ RAM (500 ô)") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("500 ô (Máy yếu)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldBorder(1000, "Chuẩn Nhẹ (1.000 ô)") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("1.000 ô (Chuẩn)", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldBorder(2500, "Rộng Vừa (2.500 ô)") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("2.500 ô (Rộng)", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.applyQuickWorldBorder(29999984, "Mở Khóa Biên Giới") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Mở biên giới", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                    }

                    // 2. Bảng Cấp Quyền & Thao Tác Người Chơi 1 chạm
                    HostDisclosure("Quyền & thao tác người chơi", "Chọn đúng người trước khi cấp quyền hoặc gửi lệnh.", visible = section == 4) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "2. Cấp quyền OP, Whitelist, chữa trị & đổi chế độ 1 chạm:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Chạm chọn tên người chơi trong Server bên dưới hoặc tự gõ tên vào ô (Đã gỡ nút @a sẵn để tránh cấp OP nhầm):",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                knownPlayers.forEach { kp ->
                                    val roleTags = buildString {
                                        if (kp.isOp) append(" · OP")
                                        if (kp.isWhitelisted) append(" · WL")
                                    }
                                    FilterChip(
                                        selected = selectedTargetPlayer.equals(kp.name, ignoreCase = true),
                                        onClick = { selectedTargetPlayer = kp.name },
                                        leadingIcon = {
                                            LiveStatusDot(
                                                color = if (kp.isOnline) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                active = kp.isOnline,
                                                size = 6.dp
                                            )
                                        },
                                        label = {
                                            Text(
                                                "${kp.name}$roleTags",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    )
                                }
                                AssistChip(
                                    onClick = {
                                        vm.refreshOnlinePlayers()
                                        vm.refreshPlayers()
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Làm mới", fontSize = 14.sp) }
                                )
                            }
                            OutlinedTextField(
                                value = selectedTargetPlayer,
                                onValueChange = { selectedTargetPlayer = it },
                                label = { Text("Tên người chơi cần thao tác (chạm chọn hoặc tự nhập)", fontSize = 14.sp) },
                                placeholder = { Text("Nhập tên người chơi (hoặc gõ @a)", fontSize = 14.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "op") },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.warning,
                                        contentColor = semanticColors.onWarning
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Cấp OP (Admin)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "deop") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Gỡ quyền OP", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "whitelist_add") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Thêm Whitelist", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "kick") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Đuổi ra (Kick)", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "heal") },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Hồi đầy máu & ăn", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                                Button(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "starter_kit") },
                                    shape = McShape.Control,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Tặng Starter Kit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "gm_survival") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Chế độ Sinh tồn", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "gm_creative") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Chế độ Sáng tạo", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "gm_spectator") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Chế độ Khán giả", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                OutlinedButton(
                                    onClick = { vm.quickPlayerAction(selectedTargetPlayer, "tp_spawn") },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("Dịch chuyển về Spawn", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                    }

                    // 3. Bộ Tạo Tên Server Màu Sắc (Visual MOTD Studio)
                    HostDisclosure("Tên & lời chào server", "Chỉnh MOTD hiển thị trong danh sách Minecraft.", visible = section == 1) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "3. Tạo tên Server màu sắc 1 chạm (Visual MOTD — 0 MB RAM):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val motdPresets = remember(active.name) {
                                listOf(
                                    "SMP Việt Nam" to "§a§l${active.name} §7• §e§lSMP Sinh Tồn Việt Nam §b[PC + PE]",
                                    "Chơi Chung PC+PE" to "§b§l${active.name} §7| §aChơi Chung Máy Tính & Điện Thoại §624/7",
                                    "Siêu Mượt" to "§2§l${active.name} §7• §fServer Siêu Nhẹ Mượt §a20 TPS",
                                    "Thế Giới Bạn Bè" to "§6§l${active.name} §7- §dThế Giới Sinh Tồn Cùng Bạn Bè!"
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                motdPresets.forEach { (label, rawMotd) ->
                                    FilterChip(
                                        selected = customMotdText == rawMotd,
                                        onClick = {
                                            customMotdText = rawMotd
                                            vm.applyVisualMotdPreset(rawMotd, label)
                                        },
                                        label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = customMotdText,
                                    onValueChange = { customMotdText = it },
                                    label = { Text("Tên MOTD màu sắc (§a xanh, §e vàng, §b lam, §l đậm)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { vm.applyVisualMotdPreset(customMotdText, customMotdText) },
                                    shape = McShape.Control,
                                    modifier = Modifier.heightIn(min = McIcon.Touch)
                                ) {
                                    Text("Lưu", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HostDisclosure("Màn hình đen", "Giảm ánh sáng khi treo máy; hiệu quả tùy màn hình.", visible = section == 1) {
                    // 4. Chế độ Màn Hình Đen Treo Máy Siêu Tiết Kiệm Pin (OLED Keep-Alive)
                    Button(
                        onClick = { showOledBlackScreen = true },
                        shape = McShape.Control,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = McIcon.Touch)
                    ) {
                        Text(
                            "Mở màn hình đen khi treo server",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (showOledBlackScreen) {
                        androidx.compose.ui.window.Dialog(
                            onDismissRequest = { showOledBlackScreen = false },
                            properties = androidx.compose.ui.window.DialogProperties(
                                usePlatformDefaultWidth = false,
                                dismissOnBackPress = true,
                                dismissOnClickOutside = false
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black)
                                    .clickable { showOledBlackScreen = false }
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "CHẾ ĐỘ MÀN HÌNH ĐEN TREO SERVER (OLED KEEP-ALIVE)",
                                        color = ObsidianSemanticColors.terminalMuted.copy(alpha = 0.65f),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "${if (state.isRunning) "Server '${active.name}' đang chạy" else "Server đang dừng"} · Online: ${onlinePlayers.size} người · RAM: ${config.maxHeapMb}MB",
                                        color = ObsidianSemanticColors.terminalMuted.copy(alpha = 0.75f),
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "Chạm bất kỳ đâu vào màn hình để mở sáng trở lại",
                                        color = ObsidianSemanticColors.terminalMuted.copy(alpha = 0.50f),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    }

                    // ══════════════════════════════════════════════════════════════════
                    // [v2.7.5] GÓI ĐẠI NÂNG CẤP 12 TÍNH NĂNG PRO SIÊU XỊN (TỐN 0 MB RAM)
                    // ══════════════════════════════════════════════════════════════════
                    LaunchedEffect(active.dirName) {
                        vm.ensureProMonitorsStarted()
                        vm.refreshPlayers()
                        vm.refreshOnlinePlayers()
                        vm.refreshSkinRestorerStatus()
                    }
                    val skinRestorerStatus by vm.skinRestorerStatus.collectAsStateWithLifecycle()
                    val thermalInfo by vm.thermalInfo.collectAsStateWithLifecycle()
                    val autoThermalGuard by vm.autoThermalGuard.collectAsStateWithLifecycle()
                    val autoSleepIdleMinutes by vm.autoSleepIdleMinutes.collectAsStateWithLifecycle()
                    val opGuardAdminName by vm.opGuardAdminName.collectAsStateWithLifecycle()
                    val opGuardEnabled by vm.opGuardEnabled.collectAsStateWithLifecycle()
                    val opGuardUnlocked by vm.opGuardUnlockedSession.collectAsStateWithLifecycle()
                    val lastLocatedCoords by vm.lastLocatedCoords.collectAsStateWithLifecycle()
                    val warpPoints by vm.warpPoints.collectAsStateWithLifecycle()

                    val datapackPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
                    ) { uriPicked: android.net.Uri? ->
                        if (uriPicked != null) {
                            vm.installDatapackFromUri(uriPicked)
                        }
                    }

                    if (section == 5) HostCard("Datapack") {
                        Text("Cài gói dữ liệu vào thế giới đang chọn. Kiểm tra gói tương thích với phiên bản server.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(
                                    onClick = { datapackPickerLauncher.launch("*/*") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Text("Cài Datapack (.zip)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                    }

                    HostDisclosure("Skin người chơi", "Kiểm tra plugin hỗ trợ rồi chọn skin cho người chơi.", visible = section == 4) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Đồng bộ & Đổi Skin Server Cracked 1 chạm",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (skinRestorerStatus.isInstalled) semanticColors.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        if (skinRestorerStatus.isInstalled) "ĐÃ CÀI" else "1 CHẠM",
                                        color = if (skinRestorerStatus.isInstalled) semanticColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                "Khi bật Chơi Cracked (online-mode=false), Server không lấy được Skin từ Launcher nên nhân vật bị về Skin mặc định (Noor/Zuri). Bấm nút dưới để cài SkinsRestorer / FabricTailor giúp hiện đúng Skin cho mọi người.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { vm.installSkinRestorerOneTap() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semanticColors.success,
                                    contentColor = semanticColors.onSuccess
                                ),
                                shape = McShape.Control,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                            ) {
                                Text(
                                    if (skinRestorerStatus.isInstalled) "Cập nhật lại đồng bộ Skin (${skinRestorerStatus.fileName})"
                                    else "Cài đồng bộ Skin 1 chạm (SkinsRestorer / FabricTailor)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            var skinTargetPlayer by rememberSaveable(active.dirName) {
                                mutableStateOf(knownPlayers.firstOrNull()?.name.orEmpty())
                            }
                            var customSkinNameOrUrl by remember { mutableStateOf("") }
                            LaunchedEffect(knownPlayers) {
                                if (skinTargetPlayer.isBlank() && knownPlayers.isNotEmpty()) {
                                    skinTargetPlayer = knownPlayers.first().name
                                }
                            }
                            AdaptiveActionRow {
                                OutlinedTextField(
                                    value = skinTargetPlayer,
                                    onValueChange = { skinTargetPlayer = it },
                                    label = { Text("Tên người chơi") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customSkinNameOrUrl,
                                    onValueChange = { customSkinNameOrUrl = it },
                                    label = { Text("Tên Skin / Link PNG") },
                                    placeholder = { Text("VD: Notch, Dream...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }
                            Button(
                                onClick = { vm.applyPlayerSkinInGame(skinTargetPlayer, customSkinNameOrUrl) },
                                enabled = state.isRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = McShape.Control,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                            ) {
                                Text("Áp dụng đổi Skin trong game ngay (/skin set)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }

                    HostDisclosure(if (section == 4) "Danh hiệu người chơi" else "Sự kiện & bảo vệ khẩn cấp",
                        if (section == 4) "Chọn người chơi và danh hiệu muốn áp dụng." else "Sự kiện sinh tồn và các lệnh xử lý phá hoại.", visible = section == 4 || section == 2) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            if (section == 4) {
                            Text(
                                "Danh hiệu trong game",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = semanticColors.warning
                            )
                            Text(
                                "Gắn danh hiệu màu sắc trên đầu nhân vật (không cần cài LuckPerms/TAB), mở sự kiện sinh tồn & đóng băng kẻ phá map trong 0.5 giây:",
                                style = MaterialTheme.typography.bodySmall
                            )

                            var vipTargetPlayer by rememberSaveable(active.dirName) {
                                mutableStateOf(knownPlayers.firstOrNull()?.name.orEmpty())
                            }
                            LaunchedEffect(knownPlayers) {
                                if (vipTargetPlayer.isBlank() && knownPlayers.isNotEmpty()) {
                                    vipTargetPlayer = knownPlayers.first().name
                                }
                            }
                            var vipGlowing by rememberSaveable { mutableStateOf(true) }
                            Text(
                                "Chọn người nhận Danh hiệu VIP trong Server (chạm tên hoặc tự nhập):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                knownPlayers.forEach { kp ->
                                    val roleTag = if (kp.isOp) " (OP)" else ""
                                    FilterChip(
                                        selected = vipTargetPlayer.equals(kp.name, ignoreCase = true),
                                        onClick = { vipTargetPlayer = kp.name },
                                        leadingIcon = {
                                            LiveStatusDot(
                                                color = if (kp.isOnline) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                active = kp.isOnline,
                                                size = 6.dp
                                            )
                                        },
                                        label = { Text("${kp.name}$roleTag", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                    )
                                }
                                FilterChip(
                                    selected = vipGlowing,
                                    onClick = { vipGlowing = !vipGlowing },
                                    label = { Text("Phát sáng", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                )
                            }
                            OutlinedTextField(
                                value = vipTargetPlayer,
                                onValueChange = { vipTargetPlayer = it },
                                label = { Text("Tên người nhận Danh hiệu VIP (hoặc tự nhập)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val vipRanks = listOf(
                                "owner" to "[Chủ Server]",
                                "god" to "[Chiến Thần]",
                                "rich" to "[Đại Gia]",
                                "angel" to "[Thiên Thần]",
                                "guard" to "[Hộ Vệ]"
                            )
                            vipRanks.chunked(2).forEach { pair ->
                                AdaptiveActionRow {
                                    pair.forEach { (rk, rLabel) ->
                                        OutlinedButton(
                                            onClick = { vm.applyPlayerVipRank(vipTargetPlayer, rk, vipGlowing) },
                                            enabled = state.isRunning,
                                            shape = McShape.Control,
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                        ) {
                                            Text(rLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            }
                            if (section == 2) {
                            HorizontalDivider()
                            Text("Bảng sự kiện mini 1 chạm:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.triggerFunMiniEvent("supply_drop") },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.warning,
                                        contentColor = semanticColors.onWarning
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Rương tiếp tế", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                Button(
                                    onClick = { vm.triggerFunMiniEvent("mining_frenzy") },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Đào nhanh (5p)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = { vm.triggerFunMiniEvent("exp_rain") },
                                    enabled = state.isRunning,
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Mưa +30 cấp EXP", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                OutlinedButton(
                                    onClick = { vm.triggerFunMiniEvent("blood_moon") },
                                    enabled = state.isRunning,
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Đêm thử thách", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }

                            HorizontalDivider()
                            Text("Cứu nguy khẩn cấp khi bị đốt nhà / đặt TNT phá Map:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            AdaptiveActionRow {
                                Button(
                                    onClick = { vm.triggerAntiGriefPanic() },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1.25f).heightIn(min = 44.dp)
                                ) {
                                    Text("XÓA TNT & ĐÓNG BĂNG", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                OutlinedButton(
                                    onClick = { vm.restoreSurvivalAfterPanic() },
                                    enabled = state.isRunning,
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(0.75f).heightIn(min = 44.dp)
                                ) {
                                    Text("Mở Sinh tồn", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                }
                            }
                            }
                        }
                    }

                    HostDisclosure("Công trình & tọa độ", "Tìm công trình, lưu mốc và dịch chuyển người chơi.", visible = section == 2) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Tìm công trình và mốc dịch chuyển",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = semanticColors.info
                            )
                            Text(
                                "Quét tọa độ Làng / Pháo đài / Cổng End gần nhất hoặc lưu các mốc tọa độ để dịch chuyển trong 1 chạm (thay mod Waystones, 0 MB RAM):",
                                style = MaterialTheme.typography.bodySmall
                            )

                            val radarStructures = listOf(
                                "minecraft:village_plains" to "Tìm Làng",
                                "minecraft:fortress" to "Pháo đài Nether",
                                "minecraft:stronghold" to "Cổng End",
                                "minecraft:ancient_city" to "Ancient City",
                                "minecraft:end_city" to "End City",
                                "minecraft:mansion" to "Biệt thự Rừng"
                            )
                            radarStructures.chunked(2).forEach { pair ->
                                AdaptiveActionRow {
                                    pair.forEach { (sId, sLabel) ->
                                        OutlinedButton(
                                            onClick = { vm.locateStructureQuick(sId, sLabel) },
                                            enabled = state.isRunning,
                                            shape = McShape.Control,
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                        ) {
                                            Text(sLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            lastLocatedCoords?.let { (locName, coords) ->
                                Button(
                                    onClick = { vm.teleportAllToLastLocated() },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Text(
                                        "Dịch chuyển cả nhóm tới $locName (${coords.first}, ${coords.second}, ${coords.third})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            HorizontalDivider()
                            var warpTargetPlayer by rememberSaveable(active.dirName) {
                                mutableStateOf(knownPlayers.firstOrNull()?.name.orEmpty())
                            }
                            LaunchedEffect(knownPlayers) {
                                if (warpTargetPlayer.isBlank() && knownPlayers.isNotEmpty()) {
                                    warpTargetPlayer = knownPlayers.first().name
                                }
                            }
                            Text(
                                "Sổ tay điểm dịch chuyển nhanh (chọn người chơi rồi bấm mốc tọa độ):",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (knownPlayers.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    knownPlayers.forEach { kp ->
                                        FilterChip(
                                            selected = warpTargetPlayer.equals(kp.name, ignoreCase = true),
                                            onClick = { warpTargetPlayer = kp.name },
                                            leadingIcon = {
                                                LiveStatusDot(
                                                    color = if (kp.isOnline) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    active = kp.isOnline,
                                                    size = 6.dp
                                                )
                                            },
                                            label = { Text(kp.name, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = warpTargetPlayer,
                                onValueChange = { warpTargetPlayer = it },
                                label = { Text("Tên người chơi cần dịch chuyển (hoặc tự nhập)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                warpPoints.chunked(2).forEach { pair ->
                                    AdaptiveActionRow {
                                        pair.forEach { wp ->
                                            OutlinedButton(
                                                onClick = { vm.teleportToWarpPoint(wp, warpTargetPlayer) },
                                                enabled = state.isRunning,
                                                shape = McShape.Control,
                                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                            ) {
                                                Text(
                                                    "${wp.name} (${wp.x},${wp.y},${wp.z})",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            var newWarpName by rememberSaveable { mutableStateOf("") }
                            var newWarpX by rememberSaveable { mutableStateOf("0") }
                            var newWarpY by rememberSaveable { mutableStateOf("80") }
                            var newWarpZ by rememberSaveable { mutableStateOf("0") }
                            OutlinedTextField(
                                value = newWarpName,
                                onValueChange = { newWarpName = it },
                                label = { Text("Tên mốc") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AdaptiveActionRow {
                                OutlinedTextField(
                                    value = newWarpX,
                                    onValueChange = { newWarpX = it },
                                    label = { Text("X") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                                OutlinedTextField(
                                    value = newWarpY,
                                    onValueChange = { newWarpY = it },
                                    label = { Text("Y") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                                OutlinedTextField(
                                    value = newWarpZ,
                                    onValueChange = { newWarpZ = it },
                                    label = { Text("Z") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                            AdaptiveActionRow {
                                OutlinedButton(
                                    onClick = {
                                        vm.addWarpPoint(
                                            newWarpName,
                                            newWarpX.toIntOrNull() ?: 0,
                                            newWarpY.toIntOrNull() ?: 80,
                                            newWarpZ.toIntOrNull() ?: 0
                                        )
                                        newWarpName = ""
                                    },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("Lưu mốc tọa độ", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                }

                            }
                        }
                    }

                    HostDisclosure(if (section == 1) "Nhiệt độ & tự nghỉ" else "Bảo vệ quyền OP",
                        if (section == 1) "Giảm tải khi nóng và tự dừng lúc vắng người." else "Chọn tài khoản quản trị và xác nhận mở khóa OP.", visible = section == 1 || section == 4) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (section == 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Trạng thái nhiệt độ",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    thermalInfo.statusLabelVi,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (thermalInfo.isOverheating) MaterialTheme.colorScheme.error else semanticColors.success
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tự động dọn lag giảm tải khi máy nóng trên 43°C", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text("Bảo vệ pin điện thoại khi vừa cắm sạc vừa treo Server lâu", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = autoThermalGuard,
                                    onCheckedChange = { vm.setAutoThermalGuardEnabled(it) }
                                )
                            }

                            HorizontalDivider()
                            Text(
                                "Chế độ tự ngủ đông khi vắng khách (tự lưu map & tắt Server khi 0 người chơi):",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    0 to "Tắt (24/7)",
                                    15 to "Sau 15 phút",
                                    30 to "Sau 30 phút",
                                    60 to "Sau 60 phút"
                                ).forEach { (mins, label) ->
                                    FilterChip(
                                        selected = autoSleepIdleMinutes == mins,
                                        onClick = { vm.setAutoSleepIdleMinutes(mins) },
                                        label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }

                            }
                            if (section == 4) {
                            HorizontalDivider()
                            Text(
                                "Khóa bảo vệ tài khoản Admin (OP Guard — chống giả mạo tên trên Server Cracked):",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            var adminNameInput by remember(opGuardAdminName) { mutableStateOf(opGuardAdminName) }
                            if (knownPlayers.isNotEmpty()) {
                                Text(
                                    "Chọn nhanh tài khoản Admin của bạn trong Server (1 chạm):",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    knownPlayers.forEach { kp ->
                                        val roleTag = if (kp.isOp) " (OP)" else ""
                                        FilterChip(
                                            selected = adminNameInput.equals(kp.name, ignoreCase = true),
                                            onClick = {
                                                adminNameInput = kp.name
                                                vm.saveOpGuardConfig(kp.name, opGuardEnabled)
                                            },
                                            leadingIcon = {
                                                LiveStatusDot(
                                                    color = if (kp.isOnline) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    active = kp.isOnline,
                                                    size = 6.dp
                                                )
                                            },
                                            label = { Text("${kp.name}$roleTag", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = adminNameInput,
                                    onValueChange = { adminNameInput = it },
                                    label = { Text("Tên nhân vật Admin (chạm tên hoặc nhập)", fontSize = 14.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = opGuardEnabled,
                                    onCheckedChange = { vm.saveOpGuardConfig(adminNameInput, it) }
                                )
                            }
                            if (opGuardEnabled) {
                                Button(
                                    onClick = {
                                        vm.saveOpGuardConfig(adminNameInput, true)
                                        vm.unlockAdminOpNow()
                                    },
                                    enabled = state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (opGuardUnlocked) semanticColors.success else MaterialTheme.colorScheme.primary,
                                        contentColor = if (opGuardUnlocked) semanticColors.onSuccess else MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                ) {
                                    Text(
                                        if (opGuardUnlocked) "Đã xác nhận chính chủ (Mở khóa OP cho '$adminNameInput')"
                                        else "Xác nhận đã vào game (Mở khóa quyền OP ngay)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Text(
                                "Mẹo: Khi đang chơi trong Minecraft PE, bạn có thể vuốt thanh thông báo Android để bấm nhanh Dọn lag / Trời sáng / Lưu & Dừng.",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            }
                        }
                    }

                }
            }
        }

        if (section != 0 && (active == null || overviewTab == 3)) {
            item(key = "four_admin_tiles") {
                HostCard(
                    title = "Quản trị thế giới & người chơi",
                    artKind = MinecraftArtKind.COMMAND_BLOCK,
                    badgeText = "4 Công cụ"
                ) {
                    AdaptiveActionRow {
                        QuickPixelTile(
                            title = "Quản lý Map & Sao lưu",
                            subtitle = activeStorage?.let { "Map: ${vm.formatStorageBytes(it.worldBytes)} · Dọn nhẹ" } ?: "Tất cả Map & Sao lưu",
                            artKind = MinecraftArtKind.GRASS,
                            modifier = Modifier.weight(1f)
                        ) { navigate(SubPage.WorldManage) }

                        QuickPixelTile(
                            title = "Người chơi & OP",
                            subtitle = "Skin Avatar, OP & Ban",
                            artKind = MinecraftArtKind.DIAMOND_SWORD,
                            modifier = Modifier.weight(1f)
                        ) { navigate(SubPage.PlayerList) }
                    }
                    AdaptiveActionRow {
                        QuickPixelTile(
                            title = "Luật chơi & Cracked",
                            subtitle = "Chế độ, Tọa độ, Giữ đồ",
                            artKind = MinecraftArtKind.ENDER_EYE,
                            modifier = Modifier.weight(1f)
                        ) { navigate(SubPage.Properties) }

                        QuickPixelTile(
                            title = "Tên & Icon 64x64",
                            subtitle = "Ảnh đại diện & MOTD",
                            artKind = MinecraftArtKind.GOLDEN_APPLE,
                            modifier = Modifier.weight(1f)
                        ) { navigate(SubPage.ServerIcon) }
                    }
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════════
        // THẺ CHẨN ĐOÁN PHẦN CỨNG MÁY & CẨM NANG 3 BƯỚC MỞ SERVER
        // ══════════════════════════════════════════════════════════════════════
        if (active != null && (overviewTab == 1 || overviewTab == 3)) {
            item(key = "device_preflight_and_onboarding") {
                val preflight = remember(ready, isActiveRust, state.isRunning, config.installedCores.size) {
                    vm.inspectDevicePreFlight()
                }
                val step1Ready = isActiveRust || ready
                HostCard(
                    title = "Chẩn đoán máy & quy trình mở Server",
                    icon = Icons.AutoMirrored.Rounded.FactCheck,
                    badgeText = preflight.tierTitle
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Phần cứng: Tổng RAM ${preflight.totalRamMb} MB · Trống ~${preflight.availRamMb} MB · Còn ${preflight.freeStorageGb}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Gợi ý: ${preflight.recommendationVi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Quy trình 3 bước mở Server chuẩn",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        listOf(
                            Triple(
                                step1Ready,
                                "Bước 1: Nhân máy chủ",
                                if (isActiveRust) "Đã sẵn sàng (Pure Rust 0% Java)"
                                else if (ready) "Đã sẵn sàng (Môi trường Java)"
                                else "Cài môi trường Java cho Paper / Fabric"
                            ),
                            Triple(
                                config.installedCores.isNotEmpty(),
                                "Bước 2: Chọn & tạo Server",
                                "Đã có ${config.installedCores.size} máy chủ"
                            ),
                            Triple(
                                state.isRunning,
                                "Bước 3: Bật Server & chia sẻ IP",
                                if (state.isRunning) "Máy chủ đang chạy" else "Sẵn sàng khởi động"
                            )
                        ).forEach { (doneStep, stepTitle, stepDetail) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (doneStep) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (doneStep) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$stepTitle · $stepDetail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (doneStep) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!preflight.ignoringBatteryOptimizations) {
                            Button(
                                onClick = { vm.requestIgnoreBatteryOptimization() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semanticColors.warning,
                                    contentColor = semanticColors.onWarning
                                ),
                                shape = McShape.Control,
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("Cấp quyền chạy nền", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (preflight.isLowRamDevice) {
                            OutlinedButton(
                                onClick = { vm.applyUltraLiteLowRamMode() },
                                shape = McShape.Control,
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("Chế độ RAM ít", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPastePlayitKeyDialog) {
        AlertDialog(
            onDismissRequest = { showPastePlayitKeyDialog = false },
            title = { Text("Dán Secret Key hoặc Mã Claim Playit.gg", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nếu bạn đã tạo Agent trên web playit.gg (ví dụ from-key-...), hãy sao chép Secret Key (64 ký tự hex) và dán vào bên dưới để kết nối trực tiếp:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pastedPlayitKeyInput,
                        onValueChange = { pastedPlayitKeyInput = it },
                        label = { Text("Secret Key (64 ký tự hex)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val clipText = clipboard.getText()?.text?.trim().orEmpty()
                                if (clipText.isNotBlank()) {
                                    pastedPlayitKeyInput = clipText
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Dán bộ nhớ tạm", maxLines = 1)
                        }
                        if (playitState.hasSavedSecret) {
                            OutlinedButton(
                                onClick = {
                                    showPastePlayitKeyDialog = false
                                    vm.resetPlayitSecretKey()
                                    vm.startPlayitTunnel()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tạo Claim mới", maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = pastedPlayitKeyInput.trim()
                        if (cleaned.isNotBlank()) {
                            showPastePlayitKeyDialog = false
                            vm.setPlayitSecretKey(cleaned)
                            pastedPlayitKeyInput = ""
                        }
                    },
                    enabled = pastedPlayitKeyInput.trim().isNotBlank()
                ) {
                    Text("Lưu & kết nối", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPastePlayitKeyDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showServerSwitcherSheet) {
        val switcherSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showServerSwitcherSheet = false },
            sheetState = switcherSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MhSectionHeader(
                    title = "Chọn hoặc tạo máy chủ",
                    subtitle = if (state.isRunning) "Dừng server hiện tại trước khi chuyển sang server khác." else "Chạm vào máy chủ để kích hoạt."
                )

                if (config.installedCores.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = McShape.Card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chưa có máy chủ nào được cài đặt.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        config.installedCores.forEach { srv ->
                            val isCurrent = srv.name == config.activeCoreName
                            val isRustSrv = srv.core == ServerCore.Pumpkin
                            Surface(
                                onClick = {
                                    if (!isCurrent) {
                                        if (state.isRunning) {
                                            vm.notifyActionDone("Hãy dừng server hiện tại trước khi chuyển máy chủ.")
                                        } else {
                                            vm.setActiveCore(srv.name)
                                            showServerSwitcherSheet = false
                                        }
                                    } else {
                                        showServerSwitcherSheet = false
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CoreBrandLogo(core = srv.core, size = 34.dp)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = srv.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isRustSrv) "Rust ARM64 · ${srv.version}" else "${srv.core.displayName} ${srv.version}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isRustSrv) semanticColors.rust else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Đang chọn",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Button(
                    onClick = {
                        showServerSwitcherSheet = false
                        showRustQuickCreateDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semanticColors.rust,
                        contentColor = semanticColors.onRust
                    ),
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tạo Server Rust (0% Java)", maxLines = 1)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            showServerSwitcherSheet = false
                            navigate(SubPage.Cores)
                        },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("Tạo Java / PE", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            showServerSwitcherSheet = false
                            navigate(SubPage.ServerList)
                        },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("Quản lý tất cả", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showNetworkSheet && active != null) {
        val networkSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isLanMode = playConnectionMode == PlayConnectionMode.SameNetwork
        val connectionReport by vm.connectionCheckReport.collectAsStateWithLifecycle()
        val activeReport = connectionReport?.takeIf { it.serverId == active.dirName }
        var showSixDiagnostics by remember { mutableStateOf(false) }
        val homeMarker = remember(active.dirName, installing) { vm.crossplayMarker(active.dirName) }
        var homePe by remember(active.dirName) { mutableStateOf(vm.crossplayMarker(active.dirName)["targetPe"].orEmpty()) }
        var showHomePePicker by remember { mutableStateOf(false) }
        val homeCrossCheck = com.mineserve.mobile.ui.rememberCrossplayCheck(active.core, active.version, targetPe = homePe)

        ModalBottomSheet(
            onDismissRequest = { showNetworkSheet = false },
            sheetState = networkSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MhSectionHeader(
                    title = "Thiết lập mạng & Playit.gg",
                    subtitle = "Cấu hình chơi chung Wi-Fi, đường hầm Playit, Geyser PE & kiểm tra cổng."
                )

                // 1. Chế độ Cùng Wi-Fi / Playit.gg
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(6.dp).fillMaxWidth()
                    ) {
                        listOf(
                            Triple("Cùng Wi-Fi", PlayConnectionMode.SameNetwork, Icons.Rounded.Wifi),
                            Triple("Từ xa (Playit.gg)", PlayConnectionMode.Everywhere, Icons.Rounded.Public)
                        ).forEach { (modeLabel, modeVal, modeIcon) ->
                            val selected = playConnectionMode == modeVal
                            Surface(
                                onClick = { vm.setPlayConnectionMode(modeVal) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = modeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Đường hầm Playit.gg
                if (!isLanMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = when {
                                    playitState.isRunning && playitAddress != null && !state.isRunning ->
                                        "Playit.gg đã sẵn sàng (${playitState.agentName.ifBlank { "Agent Online" }}), nhưng Server '${active.name}' đang dừng."
                                    playitState.isRunning && playitAddress != null && state.startupPhase != StartupPhase.Ready ->
                                        "Playit.gg đã sẵn sàng · Đang chờ Server '${active.name}' khởi động xong..."
                                    playitState.isRunning && playitAddress != null ->
                                        "Playit.gg đang chuyển tiếp (${playitState.agentName.ifBlank { "Agent Online" }}) · TCP $port" +
                                            (if (playitState.bedrockAddress.isNotBlank()) " & UDP $bedrockPort" else "")
                                    playitState.stage == com.mineserve.mobile.ui.PlayitStage.WaitingForClaim && playitState.claimUrl.isNotBlank() ->
                                        "Cần xác nhận liên kết trên web Playit.gg (Mã: ${playitState.claimCode})."
                                    playitState.isBusy -> playitState.statusText
                                    else -> "Đường hầm Playit.gg đang tắt."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    playitState.isRunning && playitAddress != null && !state.isRunning -> semanticColors.warning
                                    playitState.isRunning && playitAddress != null -> semanticColors.success
                                    playitState.stage == com.mineserve.mobile.ui.PlayitStage.Error -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (playitState.errorMessage.isNotBlank()) {
                                Text(
                                    text = playitState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (playitState.isRunning && !state.isRunning) {
                                Button(
                                    onClick = { vm.startServer() },
                                    enabled = !stopping,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.success,
                                        contentColor = semanticColors.onSuccess
                                    ),
                                    shape = McShape.Control,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Bật Server '${active.name}' ngay", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (!playitState.isActiveOrConnecting) {
                                    Button(
                                        onClick = { vm.startPlayitTunnel() },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Bật Playit.gg", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showPastePlayitKeyDialog = true },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Dán Secret Key", maxLines = 1)
                                    }
                                } else {
                                    if (playitState.claimUrl.isNotBlank() && !playitState.isClaimed) {
                                        Button(
                                            onClick = { uriHandler.openUri(playitState.claimUrl) },
                                            shape = McShape.Control,
                                            modifier = Modifier.weight(1.2f)
                                        ) { Text("Mở trang Claim", maxLines = 1) }
                                    } else {
                                        Button(
                                            onClick = { vm.refreshPlayitTunnel() },
                                            shape = McShape.Control,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Làm mới", maxLines = 1) }
                                    }
                                    OutlinedButton(
                                        onClick = { showPastePlayitKeyDialog = true },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Dán Key", maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { vm.stopPlayitTunnel() },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(0.8f)
                                    ) { Text("Tắt", maxLines = 1) }
                                }
                            }
                        }
                    }
                }

                // 3. Địa chỉ chi tiết & Crossplay Bedrock PE
                if (!hasGeyserInstalled && !isActiveRust && !active.core.isBedrock) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Chơi chung điện thoại (GeyserMC)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = when {
                                    crossplayStatus.hasDisabledGeyserJar -> "GeyserMC đang bị tắt (.disabled)."
                                    crossplayStatus.missingDependencies.isNotEmpty() ->
                                        "Thiếu thành phần: ${crossplayStatus.missingDependencies.joinToString(", ")}."
                                    crossplayStatus.loadErrorDetail != null -> crossplayStatus.loadErrorDetail.orEmpty()
                                    else -> "Chưa cài cầu nối PE (GeyserMC + Floodgate) cho máy chủ này."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            com.mineserve.mobile.ui.PeVersionPicker(selected = homePe, onSelect = { homePe = it })
                            Button(
                                onClick = { vm.installCrossplayGeyserPack(homePe, startAfterInstall = true) },
                                enabled = !installing && !stopping && homeCrossCheck?.supported == true,
                                shape = McShape.Control,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (installing || stopping) "Đang cài GeyserMC..." else "Cài Geyser & bật chơi chung PE",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Minecraft PE / Bedrock (UDP $bedrockPort)", style = MaterialTheme.typography.titleSmall)
                                if (!isActiveRust) {
                                    TextButton(
                                        onClick = {
                                            showNetworkSheet = false
                                            navigate(SubPage.Crossplay)
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("Chi tiết", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (playitState.bedrockAddress.isNotBlank()) {
                                val peDomainHost = playitState.bedrockAddress.substringBeforeLast(":")
                                val pePort = playitState.bedrockAddress.substringAfterLast(":", bedrockPort.toString())
                                val peIpv4Host = vm.extractPlayitBedrockIpv4Host(playitState.bedrockAddress)
                                Text(
                                    text = "Địa chỉ PE: ${peIpv4Host ?: peDomainHost} · Port UDP: $pePort",
                                    style = McCodeStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val ipToCopy = peIpv4Host ?: peDomainHost
                                            clipboard.setText(AnnotatedString(ipToCopy))
                                            vm.notifyActionDone("Đã chép IP PE: $ipToCopy")
                                        },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Chép IP PE", maxLines = 1) }
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(pePort))
                                            vm.notifyActionDone("Đã chép Port PE: $pePort")
                                        },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Chép Port $pePort", maxLines = 1) }
                                }
                            } else {
                                if (playitState.bedrockStatusNote.isNotBlank()) {
                                    Text(
                                        text = playitState.bedrockStatusNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString("127.0.0.1"))
                                            vm.notifyActionDone("Đã chép IP cục bộ 127.0.0.1 (Port $bedrockPort)")
                                        },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Chép 127.0.0.1", maxLines = 1) }
                                    Button(
                                        onClick = {
                                            if (!playitState.isRunning) vm.startPlayitTunnel()
                                            else vm.createPlayitBedrockTunnel(bedrockPort)
                                        },
                                        shape = McShape.Control,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (!playitState.isRunning) "Bật Playit" else "Lấy Port UDP",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (!isActiveRust && !active.core.isBedrock) {
                                TextButton(
                                    onClick = { showHomePePicker = !showHomePePicker },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text(if (showHomePePicker) "Ẩn chọn bản PE" else "Chọn phiên bản PE / Cài lại Geyser")
                                }
                                if (showHomePePicker) {
                                    com.mineserve.mobile.ui.PeVersionPicker(selected = homePe, onSelect = { homePe = it })
                                    com.mineserve.mobile.ui.CrossplayCompatCard(
                                        core = active.core,
                                        mcVersion = active.version,
                                        result = homeCrossCheck
                                    )
                                    Button(
                                        onClick = { vm.installCrossplayGeyserPack(homePe, startAfterInstall = false) },
                                        enabled = !installing && !stopping && homeCrossCheck?.supported == true,
                                        shape = McShape.Control,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (installing || stopping) "Đang cài lại Geyser..." else "Cài lại Geyser", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Tin nhắn mời bạn bè nhanh
                val buildInviteCardText: () -> String = {
                    val pcInvite = if (isLanMode) (lanAddress ?: localhostAddress) else (playitAddress ?: playitPureIpv4Address ?: lanAddress ?: localhostAddress)
                    val peHostInvite = if (isLanMode) {
                        lanIp.takeIf { it.isNotBlank() && it != "0.0.0.0" && it != "--" } ?: "127.0.0.1"
                    } else if (playitState.bedrockAddress.isNotBlank()) {
                        vm.extractPlayitBedrockIpv4Host(playitState.bedrockAddress) ?: playitState.bedrockAddress.substringBeforeLast(":")
                    } else {
                        lanIp.takeIf { it.isNotBlank() && it != "0.0.0.0" && it != "--" } ?: "127.0.0.1"
                    }
                    val pePortInvite = if (!isLanMode && playitState.bedrockAddress.isNotBlank()) {
                        playitState.bedrockAddress.substringAfterLast(":", bedrockPort.toString())
                    } else {
                        bedrockPort.toString()
                    }
                    buildString {
                        appendLine("Mời vào Server Minecraft: ${active.name}")
                        appendLine("• Phiên bản: ${active.core.displayName} ${active.version}")
                        if (!active.core.isBedrock) {
                            appendLine("• Java / PC: $pcInvite")
                        }
                        if (hasGeyserInstalled || isActiveRust || active.core.isBedrock) {
                            appendLine("• PE / Bedrock: $peHostInvite · Port UDP: $pePortInvite")
                        }
                    }.trim()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(buildInviteCardText()))
                            vm.notifyActionDone("Đã sao chép tin mời bạn bè.")
                        },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) { Text("Chép tin mời", maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, buildInviteCardText())
                                }
                                context.startActivity(
                                    android.content.Intent.createChooser(sendIntent, "Mời bạn bè vào Server")
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) { Text("Gửi tin mời", maxLines = 1) }
                }

                // 5. Chẩn đoán 6 bước & Kiểm tra cổng thực tế
                val s1McRunning = state.isRunning && state.startupPhase == StartupPhase.Ready
                val s2AgentOnline = playitState.isAgentOnline
                val s3HasPublicAddr = playitState.hasPublicEndpoint
                val s4HasBridge = playitState.hasActiveForwardingBridge
                val s5McResponded = (activeReport?.localhostJava?.ok == true) ||
                    (activeReport?.localhostBedrock?.ok == true) ||
                    (activeReport?.lanJava?.ok == true) ||
                    (activeReport?.lanBedrock?.ok == true)
                val s6ExternalVerified = (activeReport?.publicJava?.ok == true) ||
                    (activeReport?.publicBedrock?.ok == true)

                Surface(
                    onClick = { showSixDiagnostics = !showSixDiagnostics },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Chẩn đoán 6 bước",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (showSixDiagnostics) "Thu gọn" else "Mở rộng",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (showSixDiagnostics) {
                            listOf(
                                "1. Server chạy: ${if (s1McRunning) "Sẵn sàng ($port/$bedrockPort)" else if (state.isRunning) state.startupPhase.label else "Đã dừng"}",
                                "2. Agent online: ${if (s2AgentOnline) "Online (${playitState.agentName.ifBlank { "OK" }})" else playitState.phaseDetail}",
                                "3. Địa chỉ public: ${if (s3HasPublicAddr) "Đã cấp IP/Domain" else "Chưa có"}",
                                "4. Cầu nối chuyển tiếp: ${if (s4HasBridge) "TCP:${playitState.forwardedTcpConnections} / UDP:${playitState.activeUdpSessions}" else "Chưa phát sinh"}",
                                "5. Phản hồi Minecraft: ${if (s5McResponded) "OK" else "Chưa xác nhận"}",
                                "6. Kiểm chứng ngoài: ${if (s6ExternalVerified) "OK" else "Chưa kiểm chứng"}"
                            ).forEach { diagLine ->
                                Text(
                                    text = diagLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { vm.checkConnectionReachability() },
                        enabled = !connectionCheckRunning,
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (connectionCheckRunning) "Đang kiểm tra..." else "Kiểm tra cổng", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { vm.copyRedactedDiagnostics(context) },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) { Text("Xuất chẩn đoán", maxLines = 1) }
                }
                connectionCheckStatus?.let { checkReport ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = checkReport,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showRustQuickCreateDialog) {
        val selectedProfile = com.mineserve.mobile.server.ProHostFeatures.resolveRustProfile(quickRustProfileId)
        val rustSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRustQuickCreateDialog = false },
            sheetState = rustSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MhSectionHeader(
                    title = "Tạo Server Rust thuần (0% Java)",
                    subtitle = "Chạy mã máy ARM64 (Pumpkin Rust), tự quản lý ~50–90 MB RAM."
                )

                Surface(
                    color = semanticColors.successContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, semanticColors.success.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = semanticColors.onSuccessContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Không tải Java, không chạy máy ảo JVM.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semanticColors.onSuccessContainer
                        )
                    }
                }

                Text("1. Chọn phiên bản Minecraft", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.mineserve.mobile.server.ProHostFeatures.RUST_VERSION_PROFILES.forEach { prof ->
                        val isSel = prof.id == quickRustProfileId
                        Surface(
                            onClick = {
                                quickRustProfileId = prof.id
                                quickRustMultiversion = prof.defaultMultiversionWasm
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) semanticColors.rustContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isSel) semanticColors.rust else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = prof.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSel) semanticColors.onRustContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = prof.descriptionVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSel) semanticColors.onRustContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Đã chọn",
                                        tint = semanticColors.rust,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("WASM Đa phiên bản (1.7.2 – 26.3)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Plugin WebAssembly chạy trực tiếp trong Rust.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = quickRustMultiversion, onCheckedChange = { quickRustMultiversion = it })
                }

                Text("2. Chế độ chơi", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("survival" to "Sinh tồn", "creative" to "Sáng tạo", "hardcore" to "Siêu khó").forEach { (gmKey, gmLbl) ->
                        FilterChip(
                            selected = quickRustGamemode == gmKey,
                            onClick = { quickRustGamemode = gmKey },
                            label = { Text(gmLbl) }
                        )
                    }
                }

                OutlinedTextField(
                    value = quickRustServerName,
                    onValueChange = { quickRustServerName = it },
                    label = { Text("Tên Server (trống tự đặt theo ${selectedProfile.mcVersionLabel})") },
                    singleLine = true,
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showRustQuickCreateDialog = false },
                        shape = McShape.Control,
                        modifier = Modifier.weight(0.75f).heightIn(min = 48.dp)
                    ) { Text("Đóng", maxLines = 1) }
                    Button(
                        onClick = {
                            showRustQuickCreateDialog = false
                            vm.createStandaloneRustServerOneTap(
                                customName = quickRustServerName,
                                profileId = quickRustProfileId,
                                gamemode = quickRustGamemode,
                                installMultiversionOverride = quickRustMultiversion
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.rust,
                            contentColor = semanticColors.onRust
                        ),
                        shape = McShape.Control,
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp)
                    ) {
                        Text("Tạo Server Rust ngay", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showRustVersionSwitchDialog) {
        val switchSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRustVersionSwitchDialog = false },
            sheetState = switchSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MhSectionHeader(
                    title = "Đổi phiên bản Server Rust",
                    subtitle = "Giữ nguyên toàn bộ thế giới hiện tại (0% Java)."
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.mineserve.mobile.server.ProHostFeatures.RUST_VERSION_PROFILES.forEach { prof ->
                        val isSel = prof.id == quickRustProfileId
                        Surface(
                            onClick = {
                                quickRustProfileId = prof.id
                                quickRustMultiversion = prof.defaultMultiversionWasm
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) semanticColors.rustContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isSel) semanticColors.rust else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = prof.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSel) semanticColors.onRustContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = prof.descriptionVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSel) semanticColors.onRustContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Đã chọn",
                                        tint = semanticColors.rust,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "WASM Đa phiên bản (1.7.2 – 26.3)",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = quickRustMultiversion, onCheckedChange = { quickRustMultiversion = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showRustVersionSwitchDialog = false },
                        shape = McShape.Control,
                        modifier = Modifier.weight(0.75f).heightIn(min = 48.dp)
                    ) { Text("Hủy", maxLines = 1) }
                    Button(
                        onClick = {
                            showRustVersionSwitchDialog = false
                            vm.switchRustServerVersionProfileOneTap(
                                profileId = quickRustProfileId,
                                installMultiversionOverride = quickRustMultiversion
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.rust,
                            contentColor = semanticColors.onRust
                        ),
                        shape = McShape.Control,
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp)
                    ) {
                        Text("Áp dụng phiên bản", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    confirm?.let { action ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            shape = McShape.Dialog,
            title = { Text(if (action == "restart") "Khởi động lại server?" else "Dừng server?") },
            text = { Text("Người chơi sẽ bị ngắt kết nối. MineHost gửi lệnh dừng và chờ server lưu dữ liệu trước.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    if (action == "restart") vm.restartServer() else vm.stopServer()
                }) { Text("Đồng ý") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Hủy") } }
        )
    }
}

@Composable
fun MineHostPerformance(vm: McViewModel, onBack: () -> Unit, navigate: (SubPage) -> Unit) {
    MineHostOverview(
        vm = vm,
        navigate = navigate,
        onConsole = { navigate(SubPage.Console) },
        section = 1,
        onBack = onBack
    )
}

@Composable
private fun RemoteSettingRow(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MineHostRemote(vm: McViewModel, onBack: () -> Unit) {
    val savedToken by vm.telegramBotToken.collectAsStateWithLifecycle()
    val savedChatId by vm.telegramChatId.collectAsStateWithLifecycle()
    val verifiedBotName by vm.telegramBotVerifiedName.collectAsStateWithLifecycle()
    val strictSecurityLock by vm.telegramStrictSecurityLock.collectAsStateWithLifecycle()
    val allowGroupMemberIp by vm.telegramAllowGroupMemberIp.collectAsStateWithLifecycle()
    val adminSenderId by vm.telegramAdminSenderId.collectAsStateWithLifecycle()
    val savedWebhook by vm.discordWebhookUrl.collectAsStateWithLifecycle()
    val telegramEnabled by vm.telegramTwoWayBotEnabled.collectAsStateWithLifecycle()
    val lastCommand by vm.lastTelegramBotCommandLog.collectAsStateWithLifecycle()
    val joinLeaveEnabled by vm.discordNotifyJoinLeave.collectAsStateWithLifecycle()
    val attachImage by vm.attachVisualStatusImage.collectAsStateWithLifecycle()
    val webRunning by vm.lanWebPanelRunning.collectAsStateWithLifecycle()
    val webPin by vm.lanWebPanelPin.collectAsStateWithLifecycle()
    val lanIp by vm.lanIp.collectAsStateWithLifecycle()
    val task by vm.liveTaskProgress.collectAsStateWithLifecycle()
    // Keep drafts above the lazy list so scrolling cannot discard an input field's state.
    // Secrets stay in memory until the existing explicit save action is used.
    var tokenInput by remember(savedToken) { mutableStateOf(savedToken) }
    var chatInput by remember(savedChatId) { mutableStateOf(savedChatId) }
    var webhookInput by remember(savedWebhook) { mutableStateOf(savedWebhook) }
    var showToken by remember { mutableStateOf(false) }
    var showWebhook by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var channel by rememberSaveable { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current
    val uri = LocalUriHandler.current
    val telegramConfigured = savedToken.isNotBlank() && savedChatId.isNotBlank()

    LaunchedEffect(vm) { vm.refreshLanIp() }

    HostPage(
        title = "Điều khiển từ xa",
        subtitle = "Kết nối bảo mật Telegram Pro, Discord và Web nội bộ.",
        trailingHeader = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
            }
        }
    ) {
        item(key = "remote_channels") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Telegram Pro", "Discord", "Web nội bộ").forEachIndexed { index, label ->
                    FilterChip(
                        selected = channel == index,
                        onClick = { channel = index },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }
        }
        if (task.active) {
            item(key = "remote_progress") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(progress = { task.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text(task.title, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (channel == 0) {
            item(key = "telegram_connection") {
                HostCard(
                    "Bot Telegram Điều Khiển Server",
                    badgeText = if (telegramConfigured) "Đã lưu & Bảo mật" else "Chưa cấu hình"
                ) {
                    if (verifiedBotName.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = McShape.Control
                        ) {
                            Text(
                                "Bot đã xác thực: $verifiedBotName\nChỉ phản hồi duy nhất cho Chat ID: ${savedChatId.ifBlank { "Đang chờ lưu" }}",
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Bot Token (@BotFather)") },
                        supportingText = { Text("Dán mã Token lấy từ @BotFather trên Telegram.") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showToken) "Ẩn token" else "Hiện token"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        label = { Text("Chat ID được phép truy cập (Bắt buộc để khóa người lạ)") },
                        supportingText = { Text("Có thể để trống rồi bấm Lưu sau khi bạn đã nhắn '/start' cho Bot.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { vm.autoDetectTelegramChatId(tokenInput) { chatInput = it } },
                        enabled = tokenInput.isNotBlank() && !task.active,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Tự động dò Chat ID từ tin nhắn gần nhất") }
                    Button(
                        onClick = {
                            vm.saveTelegramConfig(tokenInput, chatInput) { detectedChat ->
                                if (detectedChat.isNotBlank()) chatInput = detectedChat
                            }
                        },
                        enabled = !task.active,
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Lưu Bot & Bật Khóa Bảo Mật") }
                    AdaptiveActionRow {
                        OutlinedButton(
                            onClick = { vm.sendTelegramControlPanelMenu(tokenInput, chatInput) },
                            enabled = tokenInput.isNotBlank() && (chatInput.isNotBlank() || savedChatId.isNotBlank()) && !task.active,
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Gửi Bảng 10 Nút Bấm") }
                        OutlinedButton(
                            onClick = { vm.sendTelegramTestMessage(tokenInput, chatInput) },
                            enabled = tokenInput.isNotBlank() && (chatInput.isNotBlank() || savedChatId.isNotBlank()) && !task.active,
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Gửi ảnh trạng thái") }
                    }
                    Button(
                        onClick = { vm.backupCurrentWorldToTelegramOneTap() },
                        enabled = telegramConfigured && !task.active,
                        shape = McShape.Control,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Sao Lưu Map Đang Chạy Lên Đám Mây Telegram (.zip)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item(key = "telegram_control") {
                HostCard("Bảo mật & Điều khiển 2 chiều") {
                    RemoteSettingRow(
                        title = "Bật điều khiển Server qua Telegram",
                        detail = "Nhận lệnh và nút bấm trực tiếp trên Telegram.",
                        checked = telegramEnabled,
                        enabled = telegramConfigured || telegramEnabled,
                        onCheckedChange = vm::setTelegramTwoWayBotEnabled
                    )
                    HorizontalDivider()
                    RemoteSettingRow(
                        title = "Khóa bảo mật Chủ Host (Chặn người lạ 100%)",
                        detail = "Ai biết tên Bot nhắn tin vào đều bị chặn hoàn toàn (không thể xem trộm IP hay trạng thái Server). Chỉ tài khoản Chủ Host mới bấm được nút điều khiển.",
                        checked = strictSecurityLock,
                        onCheckedChange = vm::setTelegramStrictSecurityLock
                    )
                    HorizontalDivider()
                    RemoteSettingRow(
                        title = "Cho phép bạn bè trong nhóm gõ /ip & /list",
                        detail = "Nếu đưa Bot vào nhóm bạn bè: thành viên nhóm chỉ xem được /ip và /list, còn lệnh Bật/Tắt/Đạo cụ vẫn khóa riêng cho Chủ Host.",
                        checked = allowGroupMemberIp,
                        onCheckedChange = vm::setTelegramAllowGroupMemberIp
                    )
                    if (adminSenderId.isNotBlank() && adminSenderId != "0") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ID Chủ Host đã khóa: $adminSenderId",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { vm.resetTelegramAdminSenderId() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Đổi Chủ Host")
                            }
                        }
                    }
                    HorizontalDivider()
                    Text(
                        "Lệnh & Nút hỗ trợ: /menu (Bảng 10 nút bấm) · /ip · /status · /list · /start_sv · /stop_sv · /backup · /clearlag · /day · /supply · /boss · /zombiewave · /say · /cmd <lệnh>",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (lastCommand.isNotBlank()) {
                        HorizontalDivider()
                        Text(lastCommand, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (channel == 1) {
            item(key = "discord_connection") {
                HostCard("Discord", badgeText = if (savedWebhook.isBlank()) "Chưa cấu hình" else "Đã cấu hình") {
                    OutlinedTextField(
                        value = webhookInput,
                        onValueChange = { webhookInput = it },
                        label = { Text("Webhook URL") },
                        singleLine = true,
                        visualTransformation = if (showWebhook) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showWebhook = !showWebhook }) {
                                Icon(
                                    if (showWebhook) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showWebhook) "Ẩn webhook" else "Hiện webhook"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { vm.saveDiscordWebhookUrl(webhookInput) },
                        enabled = !task.active,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Lưu webhook") }
                    OutlinedButton(
                        onClick = {
                            vm.saveDiscordWebhookUrl(webhookInput)
                            vm.sendDiscordTestWebhook()
                        },
                        enabled = webhookInput.isNotBlank() && !task.active,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Gửi thử") }
                }
            }
        }
        if (channel == 0 || channel == 1) {
            item(key = "remote_notifications") {
                HostCard("Nội dung thông báo") {
                    RemoteSettingRow(
                        title = "Đính kèm ảnh trạng thái",
                        detail = "Gửi ảnh chứa địa chỉ, trạng thái và người chơi.",
                        checked = attachImage,
                        onCheckedChange = vm::setAttachVisualStatusImage
                    )
                    HorizontalDivider()
                    RemoteSettingRow(
                        title = "Thông báo người chơi",
                        detail = "Báo khi người chơi vào hoặc rời server.",
                        checked = joinLeaveEnabled,
                        onCheckedChange = vm::setDiscordNotifyJoinLeave
                    )
                }
            }
        }
        if (channel == 2) {
            item(key = "web_connection") {
                val host = lanIp.takeIf { it.isNotBlank() && it != "--" && it != "0.0.0.0" } ?: "127.0.0.1"
                val address = "http://$host:8585"
                HostCard("Web nội bộ (Bảo mật Phiên & Chống dò PIN)", badgeText = if (webRunning) "Đang bật" else "Đang tắt") {
                    RemoteSettingRow(
                        title = "Mở bảng điều khiển Web",
                        detail = "Truy cập từ trình duyệt máy tính/điện thoại cùng mạng Wi-Fi.",
                        checked = webRunning,
                        onCheckedChange = vm::toggleLanWebPanel
                    )
                    HorizontalDivider()
                    Text(
                        "Bảo mật cao cấp: Yêu cầu đăng nhập mã PIN 6 số ngẫu nhiên (phiên Cookie HttpOnly, không lộ PIN trên thanh địa chỉ). Tự động khóa IP 15 phút nếu nhập sai 5 lần.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (showPin) "Mã PIN 6 số: $webPin" else "Mã PIN 6 số: ••••••",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPin) "Ẩn mã PIN" else "Hiện mã PIN"
                            )
                        }
                    }
                    AdaptiveActionRow {
                        OutlinedButton(
                            onClick = {
                                vm.regenerateLanWebPin()
                                showPin = true
                            },
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Đổi mã 6 số mới") }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(webPin))
                                vm.notifyActionDone("Đã sao chép mã PIN 6 số.")
                            },
                            shape = McShape.Control,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Chép mã PIN") }
                    }
                    if (webRunning) {
                        HorizontalDivider()
                        Text("Địa chỉ truy cập: $address", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Button(
                            onClick = { uri.openUri(address) },
                            shape = McShape.Control,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Mở trang đăng nhập Web")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(address))
                                vm.notifyActionDone("Đã sao chép địa chỉ Web ($address).")
                            },
                            shape = McShape.Control,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Sao chép địa chỉ Web") }
                    }
                }
            }
        }
        item(key = "remote_guide") {
            HostCard("Hướng dẫn kết nối & Bảo mật") {
                TextButton(onClick = { showGuide = !showGuide }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (showGuide) "Thu gọn hướng dẫn" else "Xem các bước kết nối")
                }
                if (showGuide) {
                    Text(
                        when (channel) {
                            0 -> "1. Mở @BotFather trên Telegram -> gõ /newbot -> copy mã Bot Token dán vào ô trên.\n" +
                                "2. Mở Bot vừa tạo trên Telegram và bấm Start (hoặc gõ /start).\n" +
                                "3. Quay lại MineHost bấm 'Lưu Bot & Bật Khóa Bảo Mật' — ứng dụng sẽ tự nhận diện bạn là Chủ Host duy nhất và gửi ngay Bảng 10 Nút Bấm Điều Khiển!\n" +
                                "An toàn tuyệt đối: Người lạ dù biết tên Bot nhắn vào cũng bị chặn 100%, không thể xem IP hay phá Server."
                            1 -> "1. Tạo webhook trong kênh Discord.\n2. Dán URL, lưu và gửi thử."
                            else -> "1. Bật Web nội bộ và mở địa chỉ http://<IP>:8585 trên trình duyệt.\n2. Nhập mã PIN 6 số hiển thị ở trên để mở khóa phiên điều khiển.\n3. Khi bấm 'Đổi mã 6 số mới', mọi thiết bị đang đăng nhập trước đó sẽ bị đăng xuất ngay lập tức."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MineHostLibrary(navigate: (SubPage) -> Unit) {
    LaunchedEffect(Unit) {
        navigate(SubPage.Plugins)
    }
}

/**
 * TAB 5: CÀI ĐẶT & HỆ THỐNG (CHỈ CHỨA CÁC MỤC HỆ THỐNG, GIAO DIỆN DỊU MẮT, SAO LƯU ĐÁM MÂY & JAVA — KHÔNG TRÙNG VỚI TRANG CHỦ)
 */
@Composable
fun MineHostManage(vm: McViewModel, navigate: (SubPage) -> Unit) {
    val uri = LocalUriHandler.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val config by vm.config.collectAsStateWithLifecycle()
    val ready by vm.isBootstrapped.collectAsStateWithLifecycle()
    val autoBackupOnStop by vm.autoBackupOnStop.collectAsStateWithLifecycle()
    val autoUploadDriveOnStop by vm.autoUploadDriveOnStop.collectAsStateWithLifecycle()
    val fontScale by com.mineserve.mobile.ui.theme.AppUiSettings.fontScale.collectAsStateWithLifecycle()
    val colorPreset by com.mineserve.mobile.ui.theme.AppUiSettings.colorPreset.collectAsStateWithLifecycle()

    HostPage(
        "Công cụ",
        "Điều khiển, quản lý tệp và tùy chỉnh ứng dụng."
    ) {
        item(key = "daily_tools") {
            HostDisclosure("Vận hành server", "Điều khiển từ xa, tối ưu, quản lý tệp và cấu hình.") {
                HostAction("Điều khiển từ xa", "Kết nối Telegram, Discord và Web nội bộ.", Icons.Rounded.Cloud) {
                    navigate(SubPage.Remote)
                }
                HostAction("Tối ưu & chạy nền", "RAM, chống lag, pin và nhiệt độ.", Icons.Rounded.Tune) {
                    navigate(SubPage.Performance)
                }
                HostAction("Quản lý tệp", "World, mod, plugin và các tệp cấu hình.", Icons.Rounded.Folder) {
                    navigate(SubPage.Files)
                }
                HostAction("Cấu hình server", "Chỉnh server.properties và các thiết lập cơ bản.", Icons.Rounded.Settings) {
                    navigate(SubPage.Properties)
                }
                HostAction("Dọn rác bộ nhớ tạm", "Xóa tệp tạm, APK cũ và log nén dư thừa để giải phóng bộ nhớ.", Icons.Rounded.CleaningServices) {
                    vm.cleanAppStorageJunkOneTap()
                }
            }
        }
        // ── 1. GIAO DIỆN, CỠ CHỮ & BẢNG MÀU BẢO VỆ MẮT (CHỈNH TRỰC TIẾP TẠI CHỖ) ──
        item(key = "eye_care_settings") {
            HostDisclosure(
                title = "Giao diện & cỡ chữ",
                detail = "Chọn cỡ chữ và bảng màu cho toàn bộ ứng dụng.",
                initiallyExpanded = true
            ) {
                Text(
                    "Tùy chỉnh cỡ chữ và bảng màu dịu mắt cho toàn bộ ứng dụng:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val fontOptions = listOf(
                    0.94f to "Gọn",
                    1.00f to "Mặc định",
                    1.08f to "Vừa",
                    1.16f to "Lớn"
                )
                fontOptions.chunked(2).forEach { pair ->
                    AdaptiveActionRow {
                        pair.forEach { (scaleVal, label) ->
                            val selected = kotlin.math.abs(fontScale - scaleVal) < 0.035f
                            if (selected) {
                                Button(
                                    onClick = {
                                        com.mineserve.mobile.ui.theme.AppUiSettings.setFontScale(context, scaleVal)
                                        vm.notifyActionDone("Đã đổi cỡ chữ sang: $label")
                                    },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        com.mineserve.mobile.ui.theme.AppUiSettings.setFontScale(context, scaleVal)
                                        vm.notifyActionDone("Đã đổi cỡ chữ sang: $label")
                                    },
                                    shape = McShape.Control,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                val colorOptions = listOf(
                    EyeCareColorPreset.SoftSlate to "Obsidian Tối",
                    EyeCareColorPreset.WarmMocha to "Đêm ấm",
                    EyeCareColorPreset.WarmPaperLight to "Giấy sáng"
                )
                colorOptions.chunked(2).forEach { pair ->
                    AdaptiveActionRow {
                        pair.forEach { (preset, label) ->
                            val selected = colorPreset == preset
                            val previewScheme = mineHostColorScheme(preset)
                            Surface(
                                onClick = {
                                    com.mineserve.mobile.ui.theme.AppUiSettings.setColorPreset(context, preset)
                                    vm.notifyActionDone("Đã áp dụng bảng màu: $label")
                                },
                                shape = McShape.Control,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        listOf(previewScheme.background, previewScheme.surface, previewScheme.primary).forEach { swatch ->
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                                    .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Đang chọn",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 2. SAO LƯU TỰ ĐỘNG MAP + MOD & GOOGLE DRIVE ──
        item(key = "cloud_backup_settings") {
            val activeCoreIsRust = config.installedCores.firstOrNull { it.name == config.activeCoreName }?.core == ServerCore.Pumpkin
            HostDisclosure(
                title = "Sao lưu tự động & Google Drive",
                detail = if (autoBackupOnStop) "Đang bật sao lưu khi dừng server." else "Thiết lập sao lưu khi dừng và chia sẻ lên Drive."
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Tự động sao lưu Map + Mod khi đóng Server", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Tự nén thế giới hiện tại kèm dữ liệu server ngay khi dừng.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoBackupOnStop,
                        onCheckedChange = vm::setAutoBackupOnStop
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Tự mở Google Drive để lưu ngay khi đóng Server", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Khi dừng Server xong sẽ tự mở bảng đẩy bản sao lưu lên Google Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoUploadDriveOnStop,
                        onCheckedChange = vm::setAutoUploadDriveOnStop
                    )
                }
                AdaptiveActionRow {
                    Button(
                        onClick = { navigate(SubPage.WorldManage) },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Quản lý map", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { navigate(SubPage.Backup) },
                        shape = McShape.Control,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cài đặt sao lưu", fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { vm.backupWorldToExternal(shareToDrive = true) },
                    enabled = ready || activeCoreIsRust,
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sao lưu nhanh hiện tại lên Google Drive", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // ── 3. CÔNG CỤ HỆ THỐNG, MÔI TRƯỜNG JAVA & CHẨN ĐOÁN LỖI (KHÔNG TRÙNG LẶP) ──
        item(key = "system_tools_card") {
            HostDisclosure(
                title = "Hệ thống & chẩn đoán",
                detail = "Java, báo cáo lỗi, lịch tự động và cài đặt nâng cao."
            ) {
                HostAction(
                    "Môi trường Java",
                    "Cài đặt và chuyển đổi phiên bản Java tương thích với từng bản Minecraft.",
                    Icons.Rounded.Memory,
                    artKind = MinecraftArtKind.REDSTONE
                ) { navigate(SubPage.EnvManager) }

                HostAction(
                    "Chẩn đoán",
                    "Kiểm tra môi trường, cổng mạng, phiên bản Java và tự động sửa lỗi khởi động.",
                    Icons.Rounded.HealthAndSafety,
                    artKind = MinecraftArtKind.REDSTONE
                ) { navigate(SubPage.Diagnostics) }

                HostAction(
                    "Báo cáo lỗi server",
                    "Phân tích nguyên nhân sập server bằng tiếng Việt dễ hiểu kèm nút sửa nhanh.",
                    Icons.Rounded.BugReport,
                    artKind = MinecraftArtKind.CREEPER
                ) { navigate(SubPage.CrashReports) }

                HostAction(
                    "Lịch tự động",
                    "Tự động sao lưu/khởi động lại theo lịch và chống hệ thống Android tắt ngầm.",
                    Icons.Rounded.Schedule,
                    artKind = MinecraftArtKind.REDSTONE
                ) { navigate(SubPage.Automation) }

                HostAction(
                    "Cài đặt nâng cao",
                    "Tùy chỉnh thông báo sự kiện, nguồn tải xuống, máy chủ FTP và cấu hình nâng cao.",
                    Icons.Rounded.Settings,
                    artKind = MinecraftArtKind.COMMAND_BLOCK
                ) { navigate(SubPage.AppSettings) }
            }
        }

        item(key = "about_card") {
            val clipboard = LocalClipboardManager.current
            val lastUpdateResult by vm.lastUpdateCheckResult.collectAsStateWithLifecycle()
            val autoInstallUpdate by vm.autoInstallUpdateEnabled.collectAsStateWithLifecycle()
            var showCrashLogModal by remember { mutableStateOf(false) }
            var showPrivacyModal by remember { mutableStateOf(false) }
            var crashLogText by remember { mutableStateOf("") }

            HostCard(
                "Cập nhật MineHost",
                badgeText = "v${com.mineserve.mobile.BuildConfig.VERSION_NAME} · Build ${com.mineserve.mobile.BuildConfig.VERSION_CODE}"
            ) {
                Text(
                    "Tạo và quản lý máy chủ Minecraft trên Android. Bản cập nhật chính thức được lấy từ GitHub Releases.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Tùy chọn cập nhật tự động",
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Text(
                            "App kiểm tra bản phát hành mới khi mở hoặc đang sử dụng. Khi có thông báo, bạn chọn tải và xác nhận cài đặt theo yêu cầu của Android.",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoInstallUpdate,
                        onCheckedChange = { vm.setAutoInstallUpdateEnabled(it) }
                    )
                }
                if (!lastUpdateResult.isNullOrBlank()) {
                    Text(
                        lastUpdateResult.orEmpty(),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                AdaptiveActionRow {
                    Button(
                        onClick = { vm.checkForUpdate(manual = true) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kiểm tra cập nhật", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    OutlinedButton(
                        onClick = { uri.openUri("https://github.com/buiduchuy2010qn-prog/minehost-android/releases") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Các bản phát hành", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    }
                }

                HostDisclosure("Thông tin & hỗ trợ", "Nhật ký lỗi ứng dụng, quyền riêng tư và giấy phép.") {
                AdaptiveActionRow {
                    OutlinedButton(
                        onClick = {
                            crashLogText = vm.readAppCrashLog()
                            showCrashLogModal = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Nhật ký lỗi app", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    }
                    OutlinedButton(
                        onClick = { showPrivacyModal = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Quyền riêng tư", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "TUYÊN BỐ BẢN QUYỀN (TRADEMARK DISCLAIMER):",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.\n(Không phải sản phẩm Minecraft chính thức. Không được phê duyệt bởi hoặc liên kết với Mojang hay Microsoft.)",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                }
                if (showCrashLogModal) {
                    AlertDialog(
                        onDismissRequest = { showCrashLogModal = false },
                        shape = McShape.Dialog,
                        title = { Text("Nhật Ký Lỗi Ứng Dụng (Crash Log)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(crashLogText, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        },
                        confirmButton = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(crashLogText))
                                    vm.notifyActionDone("Đã sao chép nhật ký lỗi vào bộ nhớ tạm!")
                                }) {
                                    Text("Sao chép")
                                }
                                TextButton(onClick = {
                                    vm.clearAppCrashLog()
                                    crashLogText = vm.readAppCrashLog()
                                }) {
                                    Text("Xóa log")
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCrashLogModal = false }) { Text("Đóng") }
                        }
                    )
                }

                if (showPrivacyModal) {
                    AlertDialog(
                        onDismissRequest = { showPrivacyModal = false },
                        shape = McShape.Dialog,
                        title = { Text("Chính Sách Quyền Riêng Tư & Giấy Phép", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "1. Cam Kết Quyền Riêng Tư (Zero Telemetry):\n" +
                                        "• MineHost KHÔNG thu thập, KHÔNG lưu trữ và KHÔNG gửi bất kỳ dữ liệu cá nhân, danh bạ, vị trí hay mã định danh thiết bị (Android ID) nào về máy chủ bên thứ ba.\n" +
                                        "• Toàn bộ dữ liệu thế giới (World), cấu hình máy chủ và bản sao lưu nằm hoàn toàn trên bộ nhớ thiết bị của bạn.",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    "2. Giải Thích Quyền Truy Cập (Permissions):\n" +
                                        "• Mạng (Internet): Chỉ dùng để tải nhân máy chủ Minecraft chính thức (Paper/Fabric), GeyserMC, Mod từ Modrinth và kết nối đường hầm Playit.gg.\n" +
                                        "• Lưu trữ (Storage): Chỉ dùng để xuất/nhập file sao lưu thế giới (.zip) và cài đặt gói Addon/Mod do chính bạn chọn.\n" +
                                        "• Chạy nền (Foreground Service & Wakelock): Giữ tiến trình máy chủ Minecraft không bị hệ điều hành Android đóng khi tắt màn hình.",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    "3. Giấy Phép Mã Nguồn Mở & Miễn Trừ Mojang:\n" +
                                        "• Phát hành theo giấy phép mã nguồn mở GNU GPL-3.0-or-later tại github.com/buiduchuy2010qn-prog/minehost-android.\n" +
                                        "• NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { uri.openUri("https://github.com/buiduchuy2010qn-prog/minehost-android/blob/main/PRIVACY.md") }) {
                                Text("Xem trên GitHub")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showPrivacyModal = false }) { Text("Đã hiểu") }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MineHostCrossplay(vm: McViewModel, onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val config by vm.config.collectAsStateWithLifecycle()
    val isInstalling by vm.isInstalling.collectAsStateWithLifecycle()
    val isDownloadingCore by vm.isDownloadingCore.collectAsStateWithLifecycle()
    val downloadProgress by vm.downloadProgress.collectAsStateWithLifecycle()
    val lanIp by vm.lanIp.collectAsStateWithLifecycle()
    val port by vm.serverPort.collectAsStateWithLifecycle()
    val playitState by vm.playitState.collectAsStateWithLifecycle()
    val active = config.installedCores.firstOrNull { it.name == config.activeCoreName }

    var selectedCrossCore by remember { mutableStateOf(com.mineserve.mobile.data.ServerCore.Paper) }
    var selectedCrossVer by remember { mutableStateOf("1.21.11") }
    var selectedBedrockBranch by remember { mutableStateOf("") }
    var crossRefreshKey by remember { mutableStateOf(0) }
    val crossCheck = com.mineserve.mobile.ui.rememberCrossplayCheck(selectedCrossCore, selectedCrossVer, refreshKey = crossRefreshKey, targetPe = selectedBedrockBranch)
    val activeCrossCheck = com.mineserve.mobile.ui.rememberCrossplayCheck(
        core = active?.core ?: com.mineserve.mobile.data.ServerCore.Paper,
        mcVersion = active?.version.orEmpty(),
        enabled = active != null,
        refreshKey = crossRefreshKey,
        targetPe = selectedBedrockBranch
    )
    var customCrossVerInput by remember { mutableStateOf("") }
    var customServerName by remember { mutableStateOf("") }
    var preferOfflineAuth by remember { mutableStateOf(false) }
    var confirmOfflineAuthChange by remember { mutableStateOf(false) }
    val installedPlugins by vm.installedPlugins.collectAsStateWithLifecycle()
    val installedMods by vm.mods.collectAsStateWithLifecycle()
    val serverState by vm.serverState.collectAsStateWithLifecycle()
    val connectionCheckStatus by vm.connectionCheckStatus.collectAsStateWithLifecycle()
    val crossplayStatus = remember(
        active?.dirName,
        installedPlugins,
        installedMods,
        serverState.isRunning,
        connectionCheckStatus
    ) {
        vm.inspectActiveCrossplayStatus()
    }
    val bedrockPort = crossplayStatus.configuredPort

    HostPage(
        "Chơi Chung PC (Java) + Điện Thoại PE (Bedrock)",
        "Chọn phiên bản Java — app kiểm tra thật xem Minecraft PE bản nào vào được (theo GeyserMC hiện hành), chỉ cho tạo khi chắc chắn chơi chung được."
    ) {
        item {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Quay lại Trang chủ")
            }
        }

        // 1. GIẢI THÍCH DỄ HIỂU VỀ SỰ KHÁC NHAU GIỮA SỐ PHIÊN BẢN BEDROCK (1.21.114) VÀ JAVA (1.21.4 / 1.21.11)
        item {
            HostCard(
                "Giải thích dễ hiểu: Cách để PC (Java) & Điện thoại (PE) vào chung 1 Map",
                artKind = MinecraftArtKind.ENDER_EYE,
                badgeText = "Quan trọng"
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "1. Máy Tính (Java) dùng cổng TCP, còn Điện Thoại (Bedrock PE) dùng cổng UDP (19132):\n" +
                                "• Server Java mặc định chỉ mở cổng TCP cho máy tính. Để điện thoại PE vào được, Server bắt buộc phải bật bộ cầu nối GeyserMC + Floodgate + ViaVersion.\n" +
                                "• Bấm nút 'Cài Geyser + Floodgate + ViaVersion vào Server đang chọn' bên dưới (hoặc ngay tại Trang chủ) để App tự cài đặt và tự cấu hình!",
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        HorizontalDivider()
                        Text(
                            "2. Khi đi qua đường hầm Playit.gg (4G / Khác Wi-Fi):\n" +
                                "• Máy tính PC nhập Địa chỉ IPv4 Số + Cổng TCP (Ví dụ: 147.185.221.216:18020).\n" +
                                "• Điện thoại PE nhập Địa chỉ IPv4 Số vào ô Server Address và nhập Cổng UDP riêng của PE vào ô Port!",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 2. BỘ TÙY CHỈNH TỰ DO PHIÊN BẢN SERVER CHƠI CHUNG
        item {
            HostCard(
                "Cài Cầu Nối PE Vào Server Hiện Tại Hoặc Tạo Server Mới",
                artKind = MinecraftArtKind.COMMAND_BLOCK,
                badgeText = "Tự động 100%"
            ) {
                com.mineserve.mobile.ui.PeVersionPicker(
                    selected = selectedBedrockBranch,
                    onSelect = { selectedBedrockBranch = it }
                )
                if (active != null) {
                    com.mineserve.mobile.ui.CrossplayCompatCard(
                        core = active.core,
                        mcVersion = active.version,
                        result = activeCrossCheck,
                        onRetry = { crossRefreshKey++ }
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Trạng thái thực tế của '${active.name}' (5 giai đoạn):",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "1. Đã cài: ${if (crossplayStatus.isInstalledAndValid) "Hợp lệ" else "Chưa cài / Thiếu file"}  •  " +
                                    "2. Cần restart: ${if (crossplayStatus.needsRestart) "Có" else "Không"}\n" +
                                    "3. Đã load: ${if (crossplayStatus.isRuntimeLoaded) "Đã nạp" else "Chưa nạp"}  •  " +
                                    "4. Nghe cổng UDP $bedrockPort: ${if (crossplayStatus.isListeningOnPort) "Đang mở" else "Chưa mở"}  •  " +
                                    "5. Đã kiểm tra: ${if (crossplayStatus.isVerifiedReachable) "Phản hồi RakNet" else "Chưa kiểm tra"}",
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            if (crossplayStatus.missingDependencies.isNotEmpty()) {
                                Text(
                                    "Thiếu thành phần: ${crossplayStatus.missingDependencies.joinToString(", ")}",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (crossplayStatus.loadErrorDetail != null) {
                                Text(
                                    "Lỗi runtime: ${crossplayStatus.loadErrorDetail}",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        preferOfflineAuth = !preferOfflineAuth
                                        if (!preferOfflineAuth) confirmOfflineAuthChange = false
                                    }
                            ) {
                                Checkbox(
                                    checked = preferOfflineAuth,
                                    onCheckedChange = {
                                        preferOfflineAuth = it
                                        if (!it) confirmOfflineAuthChange = false
                                    }
                                )
                                Text(
                                    "Chuyển xác thực sang Offline (online-mode=false) cho tài khoản chưa mua bản quyền (Mặc định giữ nguyên cấu hình xác thực hiện có của Server)",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                            if (preferOfflineAuth) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { confirmOfflineAuthChange = !confirmOfflineAuthChange }
                                ) {
                                    Checkbox(
                                        checked = confirmOfflineAuthChange,
                                        onCheckedChange = { confirmOfflineAuthChange = it }
                                    )
                                    Text(
                                        "Xác nhận hiểu tác động: Đổi sang online-mode=false sẽ tắt kiểm tra tài khoản Mojang/Microsoft và đổi UUID người chơi nếu chưa dùng plugin bảo vệ mật khẩu.",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            vm.installCrossplayGeyserPack(
                                bedrockBranch = selectedBedrockBranch,
                                startAfterInstall = true,
                                preferOfflineMode = preferOfflineAuth,
                                confirmAuthChange = confirmOfflineAuthChange
                            )
                        },
                        enabled = !isInstalling && !isDownloadingCore && activeCrossCheck?.supported == true && (!preferOfflineAuth || confirmOfflineAuthChange),
                        shape = McShape.Control,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Text(
                            when {
                                isInstalling -> "Đang cài giao dịch staging vào '${active.name}'..."
                                crossplayStatus.isInstalledAndValid && crossplayStatus.needsRestart -> "Cài lại / Khởi động lại '${active.name}' để nạp Geyser"
                                crossplayStatus.isInstalledAndValid -> "Đã cài hợp lệ vào '${active.name}' (Bấm để cài lại / cập nhật)"
                                else -> "BẬT CHƠI CHUNG PC + PE CHO SERVER '${active.name.uppercase()}' NGAY"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                    HorizontalDivider()
                }

                Text(
                    "Hoặc tạo riêng 1 Server Chơi Chung mới:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                val crossCores = listOf(
                    Triple(com.mineserve.mobile.data.ServerCore.Paper, "Paper (Khuyên dùng)", "Siêu mượt 20 TPS • Chuẩn nhất cho Geyser + ViaVersion"),
                    Triple(com.mineserve.mobile.data.ServerCore.Purpur, "Purpur (Mở rộng)", "Nhánh nâng cấp của Paper • Hỗ trợ đầy đủ Plugin"),
                    Triple(com.mineserve.mobile.data.ServerCore.Fabric, "Fabric (Chơi Mod)", "Vừa chạy Mod vừa cho PE vào — chỉ được với bản Java mới nhất mà Geyser hỗ trợ")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    crossCores.forEach { (coreItem, titleTxt, subTxt) ->
                        val isSel = selectedCrossCore == coreItem
                        Surface(
                            color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCrossCore = coreItem }
                        ) {
                            Row(
                                Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                com.mineserve.mobile.ui.CoreBrandLogo(core = coreItem, size = 36.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(titleTxt, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(subTxt, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                RadioButton(selected = isSel, onClick = { selectedCrossCore = coreItem })
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    "Chọn Phiên bản Minecraft Java gốc của Server:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                val geyserJavaTarget = com.mineserve.mobile.server.CrossplayCompat.lastKnownInfo().javaTarget
                val presetCrossVersions = listOf(
                    "1.21.11" to "Khuyên dùng",
                    geyserJavaTarget to "Mới nhất (Fabric/NeoForge chỉ bản này)",
                    "1.21.4" to "Ổn định",
                    "1.21.1" to "Nhiều plugin",
                    "1.20.6" to "Thấp nhất còn chơi chung"
                ).distinctBy { it.first }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetCrossVersions.forEach { (ver, tag) ->
                        val isSel = selectedCrossVer == ver
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCrossVer = ver },
                            label = {
                                Text(
                                    "$ver ($tag)",
                                    fontSize = 14.sp,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = customCrossVerInput,
                        onValueChange = { customCrossVerInput = it },
                        label = { Text("Hoặc tự nhập phiên bản bất kỳ (VD: 1.21.5, 1.17.1)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val v = customCrossVerInput.trim()
                            if (v.isNotBlank()) selectedCrossVer = v
                        },
                        enabled = customCrossVerInput.isNotBlank(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Chọn", fontWeight = FontWeight.Medium)
                    }
                }

                com.mineserve.mobile.ui.CrossplayCompatCard(
                    core = selectedCrossCore,
                    mcVersion = selectedCrossVer,
                    result = crossCheck,
                    onApplySuggestion = { sugCore, sugVer ->
                        if (sugCore in crossCores.map { it.first }) selectedCrossCore = sugCore
                        selectedCrossVer = sugVer
                    },
                    onRetry = { crossRefreshKey++ }
                )

                OutlinedTextField(
                    value = customServerName,
                    onValueChange = { customServerName = it },
                    label = { Text("Đặt tên Server Chơi Chung (Để trống sẽ tự đặt)") },
                    placeholder = { Text("ChoiChung-${selectedCrossCore.displayName}-$selectedCrossVer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        vm.createCrossplayServerAndInstallPack(
                            core = selectedCrossCore,
                            mcVersion = selectedCrossVer,
                            bedrockBranch = selectedBedrockBranch,
                            customName = customServerName,
                            preferOfflineMode = preferOfflineAuth,
                            confirmAuthChange = confirmOfflineAuthChange
                        )
                    },
                    enabled = !isDownloadingCore && !isInstalling && crossCheck?.supported == true && (!preferOfflineAuth || confirmOfflineAuthChange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        when {
                            isDownloadingCore -> "Đang tạo Server (${downloadProgress.percent}% • ${downloadProgress.speedText})..."
                            isInstalling -> "Đang cài Geyser + Floodgate + ViaVersion..."
                            else -> "Tạo Server Chơi Chung Mới (${selectedCrossCore.displayName} $selectedCrossVer)"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 3. HƯỚNG DẪN ĐỊA CHỈ KẾT NỐI CHO CẢ PC (JAVA) VÀ ĐIỆN THOẠI (PE)
        item {
            // Tuyệt đối không lấy IP của Java làm fallback cho hostname PE!
            val peIpv4Host = vm.extractPlayitBedrockIpv4Host(playitState.bedrockAddress)
            val pcIpv4Host = playitState.allocatedIpv4Address.substringBeforeLast(":").takeIf {
                it.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$"""))
            } ?: vm.extractPlayitIpv4Host(playitState.publicAddress)
            val pcTcpPort = playitState.publicAddress.substringAfterLast(":", "")
            val peUdpPort = playitState.bedrockAddress.substringAfterLast(":", bedrockPort.toString())
            HostCard(
                "Tóm Tắt Địa Chỉ Cho PC (Java) & Điện Thoại (PE)",
                artKind = MinecraftArtKind.DIAMOND_SWORD,
                badgeText = "TCP + UDP"
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = McShape.Control,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("A. KHI CHƠI CÙNG WI-FI / HOTSPOT:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("• Máy tính PC (Java): ${lanIp.ifBlank { "192.168.1.x" }}:$port", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("• Điện thoại PE (Bedrock): IP ${lanIp.ifBlank { "192.168.1.x" }} • Port: $bedrockPort", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        Text("• Trên chính điện thoại này: IP 127.0.0.1 • Port: $bedrockPort (PE) hoặc $port (Java)", fontSize = 14.sp)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = McShape.Control,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("B. KHI CHƠI QUA ĐƯỜNG HẦM PLAYIT.GG (4G / KHÁC WI-FI):", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "• Máy tính PC / Pojav (Java - TCP): ${playitState.publicAddress.ifBlank { if (pcIpv4Host != null && pcTcpPort.isNotBlank()) "$pcIpv4Host:$pcTcpPort" else "Hãy bật Playit.gg ở Trang chủ" }}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "• Điện thoại PE (Bedrock - UDP): ${if (playitState.bedrockAddress.isNotBlank()) "IP ${peIpv4Host ?: playitState.bedrockAddress.substringBeforeLast(":")} • Port UDP: $peUdpPort" else playitState.bedrockStatusNote.ifBlank { "PE chưa dùng được từ mạng ngoài — Bấm 'Mở cổng Bedrock UDP' bên dưới" }}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        AdaptiveActionRow {
                            Button(
                                onClick = {
                                    if (!playitState.isRunning) {
                                        vm.startPlayitTunnel()
                                    } else {
                                        vm.createPlayitBedrockTunnel(bedrockPort)
                                    }
                                },
                                shape = McShape.Control,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(
                                    if (!playitState.isRunning) "Bật Playit.gg ngay"
                                    else "Mở cổng Bedrock UDP ($bedrockPort)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (playitState.bedrockAddress.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val copyIp = peIpv4Host ?: playitState.bedrockAddress.substringBeforeLast(":")
                                        clipboard.setText(AnnotatedString(copyIp))
                                        vm.notifyActionDone("Đã chép Địa chỉ PE: $copyIp (Cổng UDP PE là: $peUdpPort)")
                                    },
                                    shape = McShape.Control,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Chép Địa Chỉ PE", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
