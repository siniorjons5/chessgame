package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.network.DiscoveredRoom
import com.example.network.WifiConnectionState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RubyContainer
import com.example.ui.theme.RubyCrimson
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState
import com.example.viewmodel.ColorPreference

private val TimeOptions = listOf(
    0 to "نامحدود",
    180 to "۳ دقیقه",
    300 to "۵ دقیقه",
    600 to "۱۰ دقیقه",
    900 to "۱۵ دقیقه"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostWifiScreen(
    uiState: ChessUiState,
    onSelectColor: (ColorPreference) -> Unit,
    onSelectTime: (Int) -> Unit,
    onStartHosting: () -> Unit,
    onCancelHosting: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var copiedNotice by remember { mutableStateOf(false) }
    val connState = uiState.connectionState

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 540.dp)) {
                SetupTopBar(
                    title = stringResource(R.string.host_wifi_game),
                    onBack = onBack
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (connState is WifiConnectionState.Hosting) {
                    // Live waiting room with pulsing radar & direct IP:Port info
                    Surface(
                        color = WalnutSurface,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            RadarPulseIndicator(
                                color = AntiqueGold,
                                icon = Icons.Default.WifiTethering
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = stringResource(R.string.waiting_for_opponent),
                                style = MaterialTheme.typography.titleLarge,
                                color = WarmIvory,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.room_ready_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvoryMuted,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            // IP & Port Card
                            Surface(
                                color = WalnutElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, WalnutOutline, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.direct_ip_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WarmIvoryMuted
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${connState.roomInfo.ipAddress} : ${connState.roomInfo.port}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = AntiqueGoldLight,
                                            modifier = Modifier.testTag("host_ip_port_text")
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = ClipData.newPlainText(
                                                "WiFi Chess Address",
                                                "${connState.roomInfo.ipAddress}:${connState.roomInfo.port}"
                                            )
                                            cm?.setPrimaryClip(clip)
                                            copiedNotice = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("copy_host_ip_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (copiedNotice) stringResource(R.string.copied_toast)
                                            else stringResource(R.string.copy_address),
                                            color = WarmIvory
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            OutlinedButton(
                                onClick = onCancelHosting,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("cancel_hosting_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.cancel_hosting),
                                    color = RubyCrimson,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    // Host setup options
                    if (!uiState.isLocalNetworkAvailable) {
                        NetworkWarningBanner()
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (connState is WifiConnectionState.Error) {
                        ErrorBanner(connState.message)
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Color selection
                    Surface(
                        color = WalnutSurface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = stringResource(R.string.choose_color),
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val options = listOf(
                                    ColorPreference.WHITE to stringResource(R.string.color_white),
                                    ColorPreference.BLACK to stringResource(R.string.color_black),
                                    ColorPreference.RANDOM to stringResource(R.string.color_random)
                                )
                                options.forEach { (pref, label) ->
                                    val selected = uiState.colorPreference == pref
                                    SelectableOptionChip(
                                        label = label,
                                        selected = selected,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("color_pref_${pref.name.lowercase()}"),
                                        onClick = { onSelectColor(pref) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Time control selection
                    Surface(
                        color = WalnutSurface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.time_control),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TimeOptions.forEach { (sec, label) ->
                                    SelectableOptionChip(
                                        label = label,
                                        selected = uiState.timeControlSeconds == sec,
                                        modifier = Modifier.testTag("time_opt_$sec"),
                                        onClick = { onSelectTime(sec) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onStartHosting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("start_hosting_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = null,
                            tint = OnGoldDark
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ایجاد اتاق و شروع انتظار",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnGoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JoinWifiScreen(
    uiState: ChessUiState,
    onRescan: () -> Unit,
    onJoinRoom: (DiscoveredRoom) -> Unit,
    onConnectManually: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val defaultIpPrefix = remember(uiState.localIpAddress) {
        val ip = uiState.localIpAddress
        if (ip != null && ip.count { it == '.' } == 3) {
            ip.substringBeforeLast('.') + "."
        } else {
            "192.168.1."
        }
    }
    var manualIp by remember { mutableStateOf(defaultIpPrefix) }
    var manualPort by remember { mutableStateOf("") }
    val connState = uiState.connectionState

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 540.dp)) {
                SetupTopBar(
                    title = stringResource(R.string.join_wifi_game),
                    onBack = onBack,
                    trailingAction = {
                        IconButton(
                            onClick = onRescan,
                            modifier = Modifier.testTag("rescan_rooms_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.rescan_action),
                                tint = JadeEmerald
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (!uiState.isLocalNetworkAvailable) {
                    NetworkWarningBanner()
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (connState is WifiConnectionState.Error) {
                    ErrorBanner(connState.message)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (connState is WifiConnectionState.Connecting) {
                    Surface(
                        color = JadeContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, JadeEmerald.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = JadeEmerald,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "در حال اتصال به ${connState.targetLabel}…",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Auto-discovered NSD Rooms Card
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JadeEmerald.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = JadeEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "اتاق‌های فعال روی وای‌فای",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                            }
                            if (connState is WifiConnectionState.Scanning) {
                                CircularProgressIndicator(
                                    color = JadeEmerald,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (uiState.discoveredRooms.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(WalnutElevated)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.scanning_rooms),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JadeEmerald
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.no_rooms_found),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmIvoryMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                uiState.discoveredRooms.forEach { room ->
                                    DiscoveredRoomCard(
                                        room = room,
                                        onClick = { onJoinRoom(room) }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Direct IP & Port Fallback Card (great for mobile hotspots)
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lan,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.manual_connect_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it.take(24) },
                                    singleLine = true,
                                    label = { Text("IP") },
                                    placeholder = { Text(stringResource(R.string.host_ip_hint)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AntiqueGold,
                                        unfocusedBorderColor = WalnutOutline,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    ),
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .testTag("manual_ip_input")
                                )
                                OutlinedTextField(
                                    value = manualPort,
                                    onValueChange = { manualPort = it.filter(Char::isDigit).take(5) },
                                    singleLine = true,
                                    label = { Text("Port") },
                                    placeholder = { Text("45812") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AntiqueGold,
                                        unfocusedBorderColor = WalnutOutline,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_port_input")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { onConnectManually(manualIp, manualPort) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("manual_connect_button")
                        ) {
                            Text(
                                text = stringResource(R.string.connect_action),
                                style = MaterialTheme.typography.titleMedium,
                                color = EspressoBg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                uiState.statusToast?.let { toast ->
                    Spacer(modifier = Modifier.height(12.dp))
                    ErrorBanner(toast)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DiscoveredRoomCard(
    room: DiscoveredRoom,
    onClick: () -> Unit
) {
    val timeLabel = if (room.timeControlSeconds <= 0) {
        "نامحدود"
    } else {
        "${room.timeControlSeconds / 60} دقیقه"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WalnutElevated)
            .border(1.dp, JadeEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("discovered_room_${room.port}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = room.displayHostName,
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvory
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${room.hostIp}:${room.port}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = WarmIvoryMuted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "• $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGoldLight
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(JadeEmerald)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = "اتصال",
                style = MaterialTheme.typography.labelLarge,
                color = EspressoBg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SetupTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("setup_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.back_action),
                tint = WarmIvory
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = WarmIvory,
            modifier = Modifier.weight(1f)
        )
        trailingAction?.invoke()
    }
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AntiqueGold else WalnutElevated)
            .border(
                width = 1.dp,
                color = if (selected) AntiqueGoldLight else WalnutOutline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnGoldDark else WarmIvory,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun RadarPulseIndicator(
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )

    Box(
        modifier = Modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            val r1 = maxR * (0.35f + 0.65f * pulse)
            val a1 = (1f - pulse).coerceIn(0f, 1f) * 0.55f
            drawCircle(
                color = color.copy(alpha = a1),
                radius = r1,
                style = Stroke(width = 3f)
            )
            val p2 = (pulse + 0.5f) % 1f
            val r2 = maxR * (0.35f + 0.65f * p2)
            val a2 = (1f - p2).coerceIn(0f, 1f) * 0.55f
            drawCircle(
                color = color.copy(alpha = a2),
                radius = r2,
                style = Stroke(width = 3f)
            )
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f))
                .border(1.5.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun NetworkWarningBanner() {
    Surface(
        color = Color(0xFF362413),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
    ) {
        Text(
            text = stringResource(R.string.wifi_not_connected_warning),
            style = MaterialTheme.typography.bodyMedium,
            color = AntiqueGoldLight,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        color = RubyContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, RubyCrimson.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = WarmIvory,
            modifier = Modifier.padding(14.dp)
        )
    }
}
