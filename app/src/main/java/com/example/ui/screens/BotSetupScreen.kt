package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.adaptive.BotDifficultyMode
import com.example.bot.core.BotEngineId
import com.example.bot.core.EngineResourceProfile
import com.example.data.local.BotGameRecordEntity
import com.example.ui.components.StockfishGplLicenseDialog
import com.example.ui.components.StockfishGplNoticeButton
import com.example.ui.components.StockfishUciSettingsCard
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
import java.util.Locale
import kotlin.math.roundToInt

private val BotTimeOptions = listOf(
    0 to "نامحدود",
    180 to "۳ دقیقه",
    300 to "۵ دقیقه",
    600 to "۱۰ دقیقه",
    900 to "۱۵ دقیقه"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotSetupScreen(
    uiState: ChessUiState,
    onSelectEngine: (BotEngineId) -> Unit,
    onSelectDifficultyMode: (BotDifficultyMode) -> Unit,
    onSelectFixedTier: (Int) -> Unit,
    onSelectResourceProfile: (EngineResourceProfile) -> Unit,
    onUpdateUciThreads: (Int) -> Unit,
    onUpdateUciHashMb: (Int) -> Unit,
    onUpdateUciMultiPv: (Int) -> Unit,
    onUpdateUciThinkTimeMs: (Long) -> Unit,
    onToggleUciLimitStrength: (Boolean) -> Unit,
    onUpdateUciTargetElo: (Int) -> Unit,
    onLoadGplLicenseText: () -> String,
    onSelectColor: (ColorPreference) -> Unit,
    onSelectTime: (Int) -> Unit,
    onStartBotGame: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showGplDialog by remember { mutableStateOf(false) }
    val gplText = remember(showGplDialog) {
        if (showGplDialog) onLoadGplLicenseText() else ""
    }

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
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bot_setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.back_action),
                            tint = WarmIvory
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.bot_setup_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = WarmIvory
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Player Elo & Move Quality Summary Card (from Room)
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatMetricBlock(
                            label = "ریتینگ شما",
                            value = uiState.playerElo.toString(),
                            accent = AntiqueGoldLight,
                            mono = true
                        )
                        StatMetricBlock(
                            label = "میانگین حرکت",
                            value = if (uiState.averageMoveQuality > 0f) {
                                String.format(Locale.US, "%.1f/10", uiState.averageMoveQuality)
                            } else "—",
                            accent = JadeEmerald,
                            mono = true
                        )
                        StatMetricBlock(
                            label = "برد / مساوی / باخت",
                            value = "${uiState.botWins}/${uiState.botDraws}/${uiState.botLosses}",
                            accent = WarmIvory,
                            mono = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Engine Selector Card (Phase 1 Kotlin Active + Phase 2 Stockfish 17 Slot)
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "موتور شطرنج",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EngineChoiceCard(
                                title = "موتور Kotlin",
                                subtitle = "آفلاین و سریع (فعال)",
                                selected = uiState.selectedEngineId == BotEngineId.KOTLIN_CUSTOM,
                                available = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("engine_kotlin_option"),
                                onClick = { onSelectEngine(BotEngineId.KOTLIN_CUSTOM) }
                            )
                            EngineChoiceCard(
                                title = "Stockfish 17",
                                subtitle = if (uiState.isStockfishAvailable) "بومی + NNUE رسمی (فعال)" else "غیرفعال — برگشت به Kotlin",
                                selected = uiState.selectedEngineId == BotEngineId.STOCKFISH_JNI,
                                available = uiState.isStockfishAvailable,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("engine_stockfish_option"),
                                onClick = { onSelectEngine(BotEngineId.STOCKFISH_JNI) }
                            )
                        }
                        if (!uiState.isStockfishAvailable && !uiState.stockfishDiagnosticNote.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = uiState.stockfishDiagnosticNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = RubyCrimson,
                                modifier = Modifier.testTag("stockfish_diagnostic_note")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bot Difficulty Mode (Adaptive 1..10 vs Fixed 1..10)
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = JadeEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "حالت قدرت ربات",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotDifficultyMode.entries.forEach { mode ->
                                val selected = uiState.botDifficultyMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) AntiqueGold else WalnutElevated)
                                        .border(
                                            1.dp,
                                            if (selected) AntiqueGoldLight else WalnutOutline,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectDifficultyMode(mode) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("bot_mode_${mode.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (mode == BotDifficultyMode.ADAPTIVE) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (selected) OnGoldDark else JadeEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = mode.displayNameFa,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) OnGoldDark else WarmIvory,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.botDifficultyMode.subtitleFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmIvoryMuted
                        )

                        if (uiState.botDifficultyMode == BotDifficultyMode.FIXED) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AdaptiveMoveResponsePolicy.tierTitleFa(uiState.fixedBotTier),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AntiqueGoldLight
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "~${AdaptiveMoveResponsePolicy.approximateEloForTier(uiState.fixedBotTier)} Elo",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = JadeEmerald
                                    )
                                }
                            }
                            Slider(
                                value = uiState.fixedBotTier.toFloat(),
                                onValueChange = { onSelectFixedTier(it.roundToInt().coerceIn(1, 10)) },
                                valueRange = 1f..10f,
                                steps = 8,
                                colors = SliderDefaults.colors(
                                    thumbColor = AntiqueGold,
                                    activeTrackColor = AntiqueGold,
                                    inactiveTrackColor = WalnutOutline
                                ),
                                modifier = Modifier.testTag("fixed_bot_tier_slider")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Resource Profile Selector: Efficient Strength vs Maximum Strength
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "مدیریت منابع و پردازش",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EngineResourceProfile.entries.forEach { resProfile ->
                                val selected = uiState.engineResourceProfile == resProfile
                                val icon = if (resProfile == EngineResourceProfile.EFFICIENT_STRENGTH) {
                                    Icons.Default.BatteryChargingFull
                                } else {
                                    Icons.Default.Bolt
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) WalnutContainer else WalnutElevated)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) JadeEmerald else WalnutOutline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectResourceProfile(resProfile) }
                                        .padding(12.dp)
                                        .testTag("resource_profile_${resProfile.name.lowercase()}")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) JadeEmerald else WarmIvoryMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = resProfile.displayNameFa,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) WarmIvory else WarmIvoryMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = resProfile.descriptionFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmIvoryMuted
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.selectedEngineId == BotEngineId.STOCKFISH_JNI) {
                    Spacer(modifier = Modifier.height(14.dp))
                    StockfishUciSettingsCard(
                        uiState = uiState,
                        onUpdateThreads = onUpdateUciThreads,
                        onUpdateHashMb = onUpdateUciHashMb,
                        onUpdateMultiPv = onUpdateUciMultiPv,
                        onUpdateThinkTimeMs = onUpdateUciThinkTimeMs,
                        onToggleLimitStrength = onToggleUciLimitStrength,
                        onUpdateTargetElo = onUpdateUciTargetElo
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Color & Time Control Card
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.choose_color),
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                ColorPreference.WHITE to stringResource(R.string.color_white),
                                ColorPreference.BLACK to stringResource(R.string.color_black),
                                ColorPreference.RANDOM to stringResource(R.string.color_random)
                            ).forEach { (pref, label) ->
                                val selected = uiState.colorPreference == pref
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) AntiqueGold else WalnutElevated)
                                        .border(1.dp, if (selected) AntiqueGoldLight else WalnutOutline, RoundedCornerShape(14.dp))
                                        .clickable { onSelectColor(pref) }
                                        .testTag("bot_color_${pref.name.lowercase()}"),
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
                        }

                        Spacer(modifier = Modifier.height(14.dp))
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
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BotTimeOptions.forEach { (sec, label) ->
                                val selected = uiState.timeControlSeconds == sec
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) AntiqueGold else WalnutElevated)
                                        .border(1.dp, if (selected) AntiqueGoldLight else WalnutOutline, RoundedCornerShape(12.dp))
                                        .clickable { onSelectTime(sec) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("bot_time_$sec"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) OnGoldDark else WarmIvory,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Start Bot Match Primary CTA
                Button(
                    onClick = onStartBotGame,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("start_bot_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = OnGoldDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.start_bot_game),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnGoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Recent Bot Match History (persisted in Room)
                if (uiState.recentBotGames.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        color = WalnutSurface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WalnutOutline.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "آخرین بازی‌های شما با ربات",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.recentBotGames.take(5).forEach { game ->
                                    RecentBotGameRow(game)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                StockfishGplNoticeButton(onClick = { showGplDialog = true })

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        if (showGplDialog) {
            StockfishGplLicenseDialog(
                licenseText = gplText,
                onDismiss = { showGplDialog = false }
            )
        }
    }
}

@Composable
private fun StatMetricBlock(
    label: String,
    value: String,
    accent: Color,
    mono: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmIvoryMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = value,
                fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.titleMedium.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun EngineChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    available: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = when {
        selected -> AntiqueGold
        !available -> WalnutOutline.copy(alpha = 0.45f)
        else -> WalnutOutline
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) WalnutContainer else WalnutElevated)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (available) WarmIvory else WarmIvoryMuted,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                selected && available -> JadeEmerald
                !available -> AntiqueGold.copy(alpha = 0.75f)
                else -> WarmIvoryMuted
            }
        )
    }
}

@Composable
private fun RecentBotGameRow(game: BotGameRecordEntity) {
    val (resultFa, badgeBg, badgeColor) = when (game.result) {
        "WIN" -> Triple("برد", JadeContainer, JadeEmerald)
        "DRAW" -> Triple("مساوی", WalnutContainer, AntiqueGoldLight)
        else -> Triple("باخت", RubyContainer, RubyCrimson)
    }
    val deltaStr = if (game.eloDelta >= 0) "+${game.eloDelta}" else "${game.eloDelta}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WalnutElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = resultFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (game.difficultyMode == "ADAPTIVE") "ربات تطبیقی" else "سطح ${game.averageBotTier.toInt()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmIvory
                )
                Text(
                    text = "میانگین حرکت: ${String.format(Locale.US, "%.1f", game.averageMoveQuality)}/10 • ${game.movesCount} حرکت",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmIvoryMuted
                )
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = "$deltaStr Elo",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }
    }
}
