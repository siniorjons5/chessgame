package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.arena.ArenaBotConfig
import com.example.bot.arena.ArenaMatchPreset
import com.example.bot.core.BotEngineId
import com.example.bot.core.EngineResourceProfile
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.components.ChessPieceIcon
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState
import kotlin.math.roundToInt

private val ArenaThinkTimeOptions = listOf(
    0L to "خودکار",
    300L to "0.3s",
    500L to "0.5s",
    1000L to "1s",
    2000L to "2s",
    3000L to "3s",
    5000L to "5s"
)

private val ArenaPacingOptions = listOf(
    150L to "سریع (0.15s)",
    500L to "عادی (0.5s)",
    1200L to "تحلیلی (1.2s)",
    2000L to "آهسته (2s)"
)

private val ArenaTimeControlOptions = listOf(
    0 to "نامحدود",
    60 to "۱ دقیقه",
    180 to "۳ دقیقه",
    300 to "۵ دقیقه",
    600 to "۱۰ دقیقه"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotVsBotSetupScreen(
    uiState: ChessUiState,
    onUpdateWhiteConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit,
    onUpdateBlackConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit,
    onSwapConfigs: () -> Unit,
    onApplyPreset: (ArenaMatchPreset) -> Unit,
    onUpdatePacingMs: (Long) -> Unit,
    onSelectTimeControl: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
    ) {
        // Subtle brass & emerald arena glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(AntiqueGold.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.maxDimension * 0.48f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(JadeEmerald.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.45f),
                    radius = size.maxDimension * 0.45f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 540.dp)) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("bot_vs_bot_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.back_action),
                                tint = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.bot_vs_bot_setup_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = WarmIvory
                        )
                    }

                    IconButton(
                        onClick = onSwapConfigs,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(WalnutElevated)
                            .border(1.dp, AntiqueGold.copy(alpha = 0.45f), CircleShape)
                            .testTag("swap_arena_bots_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "جابه‌جایی تنظیمات سفید و سیاه",
                            tint = AntiqueGoldLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Matchup Preview Banner (White vs Black)
                MatchupPreviewBanner(
                    whiteLabel = uiState.whiteBotConfig.displayLabel(),
                    blackLabel = uiState.blackBotConfig.displayLabel(),
                    onSwap = onSwapConfigs
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Presets Row
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "چیدمان‌های آماده مسابقه",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArenaMatchPreset.entries.forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WalnutElevated)
                                        .border(1.dp, AntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .clickable { onApplyPreset(preset) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("arena_preset_${preset.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AntiqueGoldLight,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // White Bot Config Card
                ArenaBotConfigCard(
                    color = PieceColor.WHITE,
                    title = "ربات سفید (شروع‌کننده)",
                    accentColor = AntiqueGold,
                    config = uiState.whiteBotConfig,
                    tagPrefix = "white_bot",
                    onUpdate = onUpdateWhiteConfig
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Black Bot Config Card
                ArenaBotConfigCard(
                    color = PieceColor.BLACK,
                    title = "ربات سیاه (پاسخ‌دهنده)",
                    accentColor = JadeEmerald,
                    config = uiState.blackBotConfig,
                    tagPrefix = "black_bot",
                    onUpdate = onUpdateBlackConfig
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Match Pacing & Time Control Card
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
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "سرعت نمایش حرکات",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArenaPacingOptions.forEach { (ms, label) ->
                                ArenaChoiceChip(
                                    label = label,
                                    selected = uiState.botMatchPacingMs == ms,
                                    accentColor = AntiqueGold,
                                    testTag = "arena_pacing_$ms",
                                    onClick = { onUpdatePacingMs(ms) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = JadeEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.time_control),
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArenaTimeControlOptions.forEach { (sec, label) ->
                                ArenaChoiceChip(
                                    label = label,
                                    selected = uiState.timeControlSeconds == sec,
                                    accentColor = JadeEmerald,
                                    testTag = "arena_time_$sec",
                                    onClick = { onSelectTimeControl(sec) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Start Bot vs Bot Match Primary CTA
                Button(
                    onClick = onStartMatch,
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("start_bot_vs_bot_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = OnGoldDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.start_bot_vs_bot),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnGoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun MatchupPreviewBanner(
    whiteLabel: String,
    blackLabel: String,
    onSwap: () -> Unit
) {
    Surface(
        color = WalnutContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF3E2C5))
                        .border(1.5.dp, AntiqueGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(piece = ChessPiece(PieceType.KING, PieceColor.WHITE), size = 26.dp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = whiteLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmIvory,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSwap)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "VS",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AntiqueGoldLight
                    )
                }
                Text(
                    text = "جابه‌جایی",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmIvoryMuted
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1512))
                        .border(1.5.dp, JadeEmerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(piece = ChessPiece(PieceType.KING, PieceColor.BLACK), size = 26.dp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = blackLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmIvory,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArenaBotConfigCard(
    color: PieceColor,
    title: String,
    accentColor: Color,
    config: ArenaBotConfig,
    tagPrefix: String,
    onUpdate: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit
) {

    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .testTag("${tagPrefix}_config_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (color == PieceColor.WHITE) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                            .border(1.5.dp, accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = ChessPiece(PieceType.KING, color),
                            size = 24.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = config.displayLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Modular Pure Kotlin Engine Selector (extensible to Gen 2+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotEngineId.entries.forEach { engine ->
                    val tag = if (engine == BotEngineId.KOTLIN_CUSTOM) {
                        "${tagPrefix}_engine_kotlin"
                    } else {
                        "${tagPrefix}_engine_${engine.name.lowercase()}"
                    }
                    ArenaEnginePill(
                        title = engine.shortLabelFa,
                        subtitle = engine.subtitleFa,
                        selected = config.engineId == engine,
                        accentColor = accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tag),
                        onClick = { onUpdate { it.copy(engineId = engine) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Strength Tier Slider (1..10)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سطح قدرت: ${AdaptiveMoveResponsePolicy.tierTitleFa(config.strengthTier)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmIvory
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "~${AdaptiveMoveResponsePolicy.approximateEloForTier(config.strengthTier)} Elo",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
            Slider(
                value = config.strengthTier.toFloat(),
                onValueChange = { value -> onUpdate { it.copy(strengthTier = value.roundToInt()) } },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = WalnutOutline
                ),
                modifier = Modifier.testTag("${tagPrefix}_tier_slider")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Resource Profile (Efficient vs Maximum Strength)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EngineResourceProfile.entries.forEach { profile ->
                    val selected = config.resourceProfile == profile
                    val isMax = profile == EngineResourceProfile.MAXIMUM_STRENGTH
                    val chipAccent = if (isMax) AntiqueGold else JadeEmerald
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) chipAccent.copy(alpha = 0.2f) else WalnutElevated)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) chipAccent else WalnutOutline.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onUpdate { it.withResourceProfile(profile) }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("${tagPrefix}_profile_${profile.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isMax) Icons.Default.Bolt else Icons.Default.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (selected) chipAccent else WarmIvoryMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = profile.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) WarmIvory else WarmIvoryMuted,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Think Time per Move
            Text(
                text = "زمان تفکر هر حرکت",
                style = MaterialTheme.typography.labelLarge,
                color = WarmIvory
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArenaThinkTimeOptions.forEach { (ms, label) ->
                    ArenaChoiceChip(
                        label = label,
                        selected = config.thinkTimeMs == ms,
                        accentColor = accentColor,
                        mono = ms > 0L,
                        testTag = "${tagPrefix}_think_$ms",
                        onClick = { onUpdate { it.copy(thinkTimeMs = ms) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaEnginePill(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accentColor.copy(alpha = 0.18f) else WalnutElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else WalnutOutline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) WarmIvory else WarmIvoryMuted,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accentColor else WarmIvoryMuted.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArenaChoiceChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    mono: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) accentColor else WalnutElevated)
                .border(
                    width = 1.dp,
                    color = if (selected) accentColor else WalnutOutline.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) OnGoldDark else WarmIvory
            )
        }
    }

    if (mono) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            content()
        }
    } else {
        content()
    }
}
