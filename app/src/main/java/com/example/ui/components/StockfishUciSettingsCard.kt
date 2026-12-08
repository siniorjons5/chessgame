package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bot.stockfish.StockfishNnueManager
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState
import kotlin.math.roundToInt

private val HashMbOptions = listOf(16, 32, 64, 128, 256)
private val MultiPvOptions = listOf(1, 2, 3, 4)
private val ThinkTimeOptions = listOf(
    0L to "خودکار",
    500L to "0.5s",
    1000L to "1s",
    2000L to "2s",
    3000L to "3s",
    5000L to "5s"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockfishUciSettingsCard(
    uiState: ChessUiState,
    onUpdateThreads: (Int) -> Unit,
    onUpdateHashMb: (Int) -> Unit,
    onUpdateMultiPv: (Int) -> Unit,
    onUpdateThinkTimeMs: (Long) -> Unit,
    onToggleLimitStrength: (Boolean) -> Unit,
    onUpdateTargetElo: (Int) -> Unit
) {
    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .testTag("stockfish_uci_settings_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تنظیمات واقعی UCI (Stockfish 17)",
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmIvory
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "شبکه عصبی NNUE رسمی فعال است • UCI_LimitStrength به‌صورت پیش‌فرض خاموش است",
                style = MaterialTheme.typography.labelSmall,
                color = WarmIvoryMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Threads
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تعداد رشته‌ها (Threads)",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmIvory
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${uiState.uciThreads} / ${uiState.maxSafeThreads}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGoldLight
                    )
                }
            }
            if (uiState.maxSafeThreads > 1) {
                Slider(
                    value = uiState.uciThreads.toFloat(),
                    onValueChange = { onUpdateThreads(it.roundToInt()) },
                    valueRange = 1f..uiState.maxSafeThreads.toFloat(),
                    steps = (uiState.maxSafeThreads - 2).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGold,
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = WalnutOutline
                    ),
                    modifier = Modifier.testTag("uci_threads_slider")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Hash MB
            Text(
                text = "حافظه جدول انتقال (Hash MB)",
                style = MaterialTheme.typography.labelLarge,
                color = WarmIvory
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HashMbOptions.forEach { mb ->
                    val selected = uiState.uciHashMb == mb
                    UciChip(
                        label = "${mb}MB",
                        selected = selected,
                        testTag = "uci_hash_$mb",
                        onClick = { onUpdateHashMb(mb) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // MultiPV
            Text(
                text = "خطوط موازی تحلیل (MultiPV)",
                style = MaterialTheme.typography.labelLarge,
                color = WarmIvory
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiPvOptions.forEach { pv ->
                    UciChip(
                        label = "$pv",
                        selected = uiState.uciMultiPv == pv,
                        testTag = "uci_multipv_$pv",
                        onClick = { onUpdateMultiPv(pv) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Think Time
            Text(
                text = "زمان تفکر موتور (Think Time)",
                style = MaterialTheme.typography.labelLarge,
                color = WarmIvory
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThinkTimeOptions.forEach { (ms, label) ->
                    UciChip(
                        label = label,
                        selected = uiState.uciThinkTimeMs == ms,
                        testTag = "uci_time_$ms",
                        onClick = { onUpdateThinkTimeMs(ms) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional UCI_LimitStrength (OFF by default)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WalnutElevated)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "محدودسازی دستی UCI_Elo",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmIvory
                    )
                    Text(
                        text = if (uiState.uciLimitStrengthEnabled) {
                            "فعال: محدود به ${uiState.uciTargetElo} Elo"
                        } else {
                            "غیرفعال (قدرت کامل Stockfish 17)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.uciLimitStrengthEnabled) AntiqueGoldLight else JadeEmerald
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = uiState.uciLimitStrengthEnabled,
                    onCheckedChange = onToggleLimitStrength,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnGoldDark,
                        checkedTrackColor = AntiqueGold
                    ),
                    modifier = Modifier.testTag("uci_limit_strength_switch")
                )
            }

            if (uiState.uciLimitStrengthEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مقدار UCI_Elo",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmIvoryMuted
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${uiState.uciTargetElo} Elo",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGoldLight
                        )
                    }
                }
                Slider(
                    value = uiState.uciTargetElo.toFloat(),
                    onValueChange = { onUpdateTargetElo((it / 50f).roundToInt() * 50) },
                    valueRange = 1320f..3190f,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGold,
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = WalnutOutline
                    ),
                    modifier = Modifier.testTag("uci_elo_slider")
                )
            }
        }
    }
}

@Composable
private fun UciChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) AntiqueGold else WalnutElevated)
                .border(1.dp, if (selected) AntiqueGoldLight else WalnutOutline, RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) OnGoldDark else WarmIvory
            )
        }
    }
}

@Composable
fun StockfishGplNoticeButton(
    onClick: () -> Unit
) {
    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WalnutOutline.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .testTag("stockfish_gpl_license_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Gavel,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "اطلاعات و مجوز Stockfish 17 (GPLv3)",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmIvory
                    )
                    Text(
                        text = "سورس رسمی sf_17 • NNUE 16KB • نسخه ${com.example.BuildConfig.VERSION_NAME} (بیلد ${com.example.BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvoryMuted
                    )
                }
            }
        }
    }
}

@Composable
fun StockfishGplLicenseDialog(
    licenseText: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutSurface,
        titleContentColor = WarmIvory,
        textContentColor = WarmIvoryMuted,
        title = {
            Text(
                text = "Stockfish 17 — مجوز GPLv3",
                style = MaterialTheme.typography.titleLarge,
                color = AntiqueGoldLight
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "این برنامه شامل موتور رسمی ${StockfishNnueManager.STOCKFISH_VERSION_LABEL} با مجوز GNU General Public License v3.0 (GPLv3) است.\n" +
                        "منبع رسمی: ${StockfishNnueManager.STOCKFISH_REPO_URL}\n" +
                        "شبکه‌های NNUE رسمی:\n" +
                        "• ${StockfishNnueManager.BIG_NET_NAME}\n" +
                        "• ${StockfishNnueManager.SMALL_NET_NAME}\n" +
                        "معماری‌های بومی پشتیبانی‌شده: arm64-v8a، armeabi-v7a، x86_64",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmIvory
                )
                Spacer(modifier = Modifier.height(12.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = licenseText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = WarmIvoryMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = AntiqueGoldLight)
            }
        }
    )
}
