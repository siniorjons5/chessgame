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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.arena.ArenaBotConfig
import com.example.bot.core.BotEngineId
import com.example.bot.core.EngineResourceProfile
import com.example.chess.PieceColor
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

private val LiveThinkOptions = listOf(
    0L to "خودکار",
    300L to "0.3s",
    500L to "0.5s",
    1000L to "1s",
    2000L to "2s",
    3000L to "3s"
)

private val LivePacingOptions = listOf(
    150L to "سریع",
    500L to "عادی",
    1200L to "تحلیلی",
    2000L to "آهسته"
)

/**
 * Live mid-match control dialog for Bot vs Bot Arena mode.
 * Changes take effect immediately on the next move without restarting the current board.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotVsBotLiveControlsDialog(
    uiState: ChessUiState,
    onUpdateWhiteConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit,
    onUpdateBlackConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit,
    onSwapConfigs: () -> Unit,
    onUpdatePacingMs: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var editingSide by remember { mutableStateOf(PieceColor.WHITE) }
    val activeConfig = if (editingSide == PieceColor.WHITE) uiState.whiteBotConfig else uiState.blackBotConfig
    val accent = if (editingSide == PieceColor.WHITE) AntiqueGold else JadeEmerald
    val updateActive: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit = { transform ->
        if (editingSide == PieceColor.WHITE) onUpdateWhiteConfig(transform) else onUpdateBlackConfig(transform)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنظیمات زنده مسابقه",
                    style = MaterialTheme.typography.titleLarge,
                    color = WarmIvory
                )
                TextButton(
                    onClick = onSwapConfigs,
                    modifier = Modifier.testTag("live_swap_bots_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = AntiqueGoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("جابه‌جایی", color = AntiqueGoldLight, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تغییرات بدون شروع مجدد بازی روی حرکت بعدی اعمال می‌شوند.",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmIvoryMuted
                )

                // White / Black Side Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveTabButton(
                        label = "ربات سفید",
                        selected = editingSide == PieceColor.WHITE,
                        accent = AntiqueGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_tab_white"),
                        onClick = { editingSide = PieceColor.WHITE }
                    )
                    LiveTabButton(
                        label = "ربات سیاه",
                        selected = editingSide == PieceColor.BLACK,
                        accent = JadeEmerald,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_tab_black"),
                        onClick = { editingSide = PieceColor.BLACK }
                    )
                }

                // Engine Choice
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveSmallChip(
                        label = "موتور Kotlin",
                        selected = activeConfig.engineId == BotEngineId.KOTLIN_CUSTOM,
                        accent = accent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_engine_kotlin"),
                        onClick = { updateActive { it.copy(engineId = BotEngineId.KOTLIN_CUSTOM) } }
                    )
                    LiveSmallChip(
                        label = if (uiState.isStockfishAvailable) "Stockfish 17" else "Stockfish (غیرفعال)",
                        selected = activeConfig.engineId == BotEngineId.STOCKFISH_JNI,
                        accent = accent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_engine_stockfish"),
                        onClick = { updateActive { it.copy(engineId = BotEngineId.STOCKFISH_JNI) } }
                    )
                }

                // Strength Tier Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "سطح قدرت: ${AdaptiveMoveResponsePolicy.tierTitleFa(activeConfig.strengthTier)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmIvory
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "~${AdaptiveMoveResponsePolicy.approximateEloForTier(activeConfig.strengthTier)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Slider(
                        value = activeConfig.strengthTier.toFloat(),
                        onValueChange = { v -> updateActive { it.copy(strengthTier = v.roundToInt()) } },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = WalnutOutline
                        ),
                        modifier = Modifier.testTag("live_tier_slider")
                    )
                }

                // Resource Profile
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EngineResourceProfile.entries.forEach { profile ->
                        LiveSmallChip(
                            label = profile.displayNameFa,
                            selected = activeConfig.resourceProfile == profile,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { updateActive { it.withResourceProfile(profile, uiState.maxSafeThreads) } }
                        )
                    }
                }

                // Think Time
                Text(
                    text = "زمان تفکر هر حرکت",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmIvoryMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveThinkOptions.forEach { (ms, label) ->
                        LiveSmallChip(
                            label = label,
                            selected = activeConfig.thinkTimeMs == ms,
                            accent = accent,
                            onClick = { updateActive { it.copy(thinkTimeMs = ms) } }
                        )
                    }
                }

                // Stockfish UCI LimitStrength / Elo quick toggle
                if (activeConfig.engineId == BotEngineId.STOCKFISH_JNI) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WalnutElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "محدودسازی UCI_Elo",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmIvory
                            )
                            Text(
                                text = if (activeConfig.limitStrength) "${activeConfig.uciElo} Elo" else "خاموش (قدرت کامل)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeConfig.limitStrength) AntiqueGoldLight else JadeEmerald
                            )
                        }
                        Switch(
                            checked = activeConfig.limitStrength,
                            onCheckedChange = { enabled -> updateActive { it.copy(limitStrength = enabled) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnGoldDark,
                                checkedTrackColor = accent
                            )
                        )
                    }
                    if (activeConfig.limitStrength) {
                        Slider(
                            value = activeConfig.uciElo.toFloat(),
                            onValueChange = { v ->
                                updateActive { it.copy(uciElo = ((v / 50f).roundToInt() * 50).coerceIn(1320, 3190)) }
                            },
                            valueRange = 1320f..3190f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = WalnutOutline
                            )
                        )
                    }
                }

                // Match Pacing Speed
                Text(
                    text = "سرعت پخش مسابقه",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmIvoryMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LivePacingOptions.forEach { (ms, label) ->
                        LiveSmallChip(
                            label = label,
                            selected = uiState.botMatchPacingMs == ms,
                            accent = AntiqueGold,
                            onClick = { onUpdatePacingMs(ms) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                modifier = Modifier.testTag("close_live_controls_button")
            ) {
                Text("اعمال و بستن", color = OnGoldDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun LiveTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else WalnutElevated)
            .border(1.dp, if (selected) accent else WalnutOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnGoldDark else WarmIvory,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LiveSmallChip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else WalnutElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else WalnutOutline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) WarmIvory else WarmIvoryMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
