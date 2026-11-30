package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AntiLagFeatureId
import com.example.data.AntiLagFeatureState
import com.example.data.DeviceTelemetry
import com.example.data.GameAvailability
import com.example.data.GameVariant
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanDark
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.FreeFireOrange
import com.example.ui.theme.FreeFireOrangeDark
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun OptimizerDashboardScreen(
    uiState: OptimizerUiState,
    events: SharedFlow<OptimizerUiEvent>,
    onToggleFeature: (AntiLagFeatureId, Boolean) -> Unit,
    onActivateAll: () -> Unit,
    onRefreshEnvironment: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onLaunchGame: (GameVariant) -> Unit,
    onOpenGameInPlayStore: (GameVariant) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var missingGamePrompt by remember { mutableStateOf<GameVariant?>(null) }

    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is OptimizerUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is OptimizerUiEvent.PromptInstallGame -> {
                    missingGamePrompt = event.variant
                }
            }
        }
    }

    missingGamePrompt?.let { variant ->
        AlertDialog(
            onDismissRequest = { missingGamePrompt = null },
            containerColor = CarbonSurfaceElevated,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = stringResource(R.string.dialog_install_game_title, variant.displayName),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_install_game_msg,
                        variant.displayName,
                        variant.packageName
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        missingGamePrompt = null
                        onOpenGameInPlayStore(variant)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("confirm_open_play_store_button")
                ) {
                    Text(
                        text = stringResource(R.string.btn_open_play_store),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { missingGamePrompt = null },
                    modifier = Modifier.testTag("cancel_install_game_button")
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            GameLaunchBottomBar(
                games = uiState.games,
                onLaunchGame = onLaunchGame
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HudHeroHeader(
                        uiState = uiState,
                        onRefresh = onRefreshEnvironment,
                        onReconnectShizuku = onRequestShizukuPermission
                    )
                }

                item {
                    val allEnabled = uiState.features.isNotEmpty() && uiState.features.all { it.isEnabled }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.section_antilag_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val activeCount = uiState.features.count { it.isEnabled }
                            Text(
                                text = "Активно модулей: $activeCount из ${uiState.features.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeCount == 3) EmeraldActive else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        FilledTonalButton(
                            onClick = onActivateAll,
                            enabled = !uiState.isActivatingAll && !allEnabled,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (allEnabled) EmeraldActive.copy(alpha = 0.16f) else CyberCyan,
                                contentColor = if (allEnabled) EmeraldActive else ObsidianBg,
                                disabledContainerColor = EmeraldActive.copy(alpha = 0.14f),
                                disabledContentColor = EmeraldActive
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("activate_all_antilag_button")
                        ) {
                            if (uiState.isActivatingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (allEnabled) {
                                    stringResource(R.string.btn_all_active)
                                } else {
                                    stringResource(R.string.btn_activate_all)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                items(uiState.features, key = { it.id.name }) { feature ->
                    AntiLagFeatureCard(
                        feature = feature,
                        onToggle = { enabled -> onToggleFeature(feature.id, enabled) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudHeroHeader(
    uiState: OptimizerUiState,
    onRefresh: () -> Unit,
    onReconnectShizuku: () -> Unit
) {
    val shizukuReady = uiState.shizuku.isBinderAlive && uiState.shizuku.hasPermission

    Box(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_optimizer_1796066598641),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.35f)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.45f),
                            ObsidianBg.copy(alpha = 0.85f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.dashboard_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.dashboard_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (shizukuReady) {
                            EmeraldActive.copy(alpha = 0.16f)
                        } else {
                            DangerCrimson.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (shizukuReady) EmeraldActive.copy(alpha = 0.6f)
                            else DangerCrimson.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = !shizukuReady, onClick = onReconnectShizuku)
                            .testTag("shizuku_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (shizukuReady) {
                                    Icons.Filled.VerifiedUser
                                } else {
                                    Icons.Filled.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (shizukuReady) EmeraldActive else DangerCrimson,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (shizukuReady) {
                                    val uid = uiState.shizuku.shizukuUid
                                    if (uid != null) "SHIZUKU UID:$uid" else "SHIZUKU OK"
                                } else {
                                    "НЕТ SHIZUKU"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (shizukuReady) EmeraldActive else DangerCrimson
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CarbonSurfaceElevated,
                        border = BorderStroke(1.dp, CarbonBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefresh)
                            .testTag("refresh_telemetry_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.btn_recheck_shizuku),
                                tint = CyberCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            TelemetryStrip(telemetry = uiState.telemetry)
        }
    }
}

@Composable
private fun TelemetryStrip(telemetry: DeviceTelemetry) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TelemetryChip(
            label = "СВОБОДНО ОЗУ",
            value = "${telemetry.freeRamMb} МБ",
            subValue = "из ${telemetry.totalRamMb} МБ",
            accent = CyberCyan,
            modifier = Modifier.weight(1f)
        )
        TelemetryChip(
            label = "ЭКРАН",
            value = "${telemetry.refreshRateHz} Hz",
            subValue = "Плавность",
            accent = EmeraldActive,
            modifier = Modifier.weight(1f)
        )
        TelemetryChip(
            label = "ПРОЦЕССОР",
            value = "${telemetry.cpuCores} ядер",
            subValue = "Приоритет",
            accent = FreeFireOrange,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = CarbonSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AntiLagFeatureCard(
    feature: AntiLagFeatureState,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedLogs by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (feature.isEnabled) CyberCyan.copy(alpha = 0.75f) else CarbonBorder,
        label = "cardBorder"
    )
    val iconColor by animateColorAsState(
        targetValue = if (feature.isEnabled) CyberCyan else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "iconTint"
    )

    val icon: ImageVector = when (feature.id) {
        AntiLagFeatureId.NETWORK_AND_LATENCY -> Icons.Filled.Speed
        AntiLagFeatureId.SMOOTH_FPS_BOOST -> Icons.Filled.Bolt
        AntiLagFeatureId.RAM_AND_PRIORITY -> Icons.Filled.CleaningServices
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = !feature.isApplying) {
                onToggle(!feature.isEnabled)
            }
            .testTag("antilag_card_${feature.id.name.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        color = if (feature.isEnabled) CarbonSurfaceElevated else CarbonSurface,
        tonalElevation = if (feature.isEnabled) 6.dp else 2.dp,
        border = BorderStroke(if (feature.isEnabled) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (feature.isEnabled) CyberCyan.copy(alpha = 0.16f)
                            else ObsidianBg.copy(alpha = 0.7f)
                        )
                        .border(
                            1.dp,
                            if (feature.isEnabled) CyberCyan.copy(alpha = 0.4f) else CarbonBorder,
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = feature.title,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (feature.isEnabled) {
                            EmeraldActive.copy(alpha = 0.16f)
                        } else {
                            ObsidianBg.copy(alpha = 0.7f)
                        }
                    ) {
                        Text(
                            text = if (feature.isEnabled) "${feature.badge} • АКТИВНО" else feature.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (feature.isEnabled) EmeraldActive else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (feature.isApplying) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = CyberCyan
                        )
                    }
                } else {
                    Switch(
                        checked = feature.isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("switch_${feature.id.name.lowercase()}"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = CyberCyan,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = ObsidianBg,
                            uncheckedBorderColor = CarbonBorder
                        )
                    )
                }
            }

            Text(
                text = feature.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!feature.lastStatusText.isNullOrBlank() || feature.executedCommands.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { expandedLogs = !expandedLogs }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terminal,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = feature.lastStatusText ?: "Команды Shizuku",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (feature.executedCommands.isNotEmpty()) {
                        Icon(
                            imageVector = if (expandedLogs) {
                                Icons.Filled.ExpandLess
                            } else {
                                Icons.Filled.ExpandMore
                            },
                            contentDescription = "Показать команды",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = expandedLogs && feature.executedCommands.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBg.copy(alpha = 0.85f))
                            .border(1.dp, CarbonBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        feature.executedCommands.forEach { cmdLog ->
                            Text(
                                text = cmdLog,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cmdLog.startsWith("OK:")) EmeraldActive
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameLaunchBottomBar(
    games: List<GameAvailability>,
    onLaunchGame: (GameVariant) -> Unit
) {
    val freeFireInstalled = games.firstOrNull { it.variant == GameVariant.FREE_FIRE }?.isInstalled ?: false
    val freeFireMaxInstalled = games.firstOrNull { it.variant == GameVariant.FREE_FIRE_MAX }?.isInstalled ?: false

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CarbonSurface,
        tonalElevation = 10.dp,
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.launch_section_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameVariantButton(
                        variant = GameVariant.FREE_FIRE,
                        isInstalled = freeFireInstalled,
                        accentColor = FreeFireOrange,
                        containerColor = FreeFireOrangeDark,
                        icon = Icons.Filled.LocalFireDepartment,
                        onClick = { onLaunchGame(GameVariant.FREE_FIRE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_free_fire_button")
                    )

                    GameVariantButton(
                        variant = GameVariant.FREE_FIRE_MAX,
                        isInstalled = freeFireMaxInstalled,
                        accentColor = CyberCyan,
                        containerColor = CyberCyanDark,
                        icon = Icons.Filled.Memory,
                        onClick = { onLaunchGame(GameVariant.FREE_FIRE_MAX) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_free_fire_max_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun GameVariantButton(
    variant: GameVariant,
    isInstalled: Boolean,
    accentColor: Color,
    containerColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.72f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = variant.displayName,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = variant.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isInstalled) {
                        stringResource(R.string.game_installed)
                    } else {
                        stringResource(R.string.game_not_installed)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isInstalled) EmeraldActive else accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Запустить ${variant.displayName}",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
