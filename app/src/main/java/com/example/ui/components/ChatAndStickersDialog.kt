package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.chess.ChessStickers
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChatMessageItem

private val QuickReplies = listOf(
    "سلام! بازی خوبی داشته باشیم",
    "حرکت عالی بود!",
    "صبر کن دارم فکر می‌کنم",
    "کیش قشنگی بود!",
    "خسته نباشی"
)

@Composable
fun ChatAndStickersDialog(
    messages: List<ChatMessageItem>,
    isWifiGame: Boolean,
    onSendMessage: (String) -> Unit,
    onSendSticker: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var showStickerGrid by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val submitCurrentText = {
        val trimmed = draftText.trim()
        if (trimmed.isNotEmpty()) {
            onSendMessage(trimmed)
            draftText = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = WalnutSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.5.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .testTag("chat_stickers_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "گفتگو و استیکر",
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmIvory
                        )
                        Text(
                            text = if (isWifiGame) "ارسال مستقیم روی وای‌فای به حریف" else "گفتگوی روی صفحه",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWifiGame) JadeEmerald else WarmIvoryMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_chat_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن گفتگو",
                            tint = WarmIvoryMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Message History Box
                Surface(
                    color = EspressoBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .border(1.dp, WalnutOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "هنوز پیامی ارسال نشده؛ پیام بنویسید یا یک استیکر بفرستید!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvoryMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { item ->
                                ChatBubbleRow(item)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Reply Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(QuickReplies) { phrase ->
                        Surface(
                            color = WalnutElevated,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, WalnutOutline, RoundedCornerShape(50))
                                .clickable { onSendMessage(phrase) }
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.labelMedium,
                                color = AntiqueGoldLight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sticker Picker Grid (collapsible)
                if (showStickerGrid) {
                    Surface(
                        color = WalnutElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(ChessStickers.all, key = { it.id }) { sticker ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WalnutContainer)
                                        .clickable {
                                            onSendSticker(sticker.id)
                                            onDismiss()
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("sticker_${sticker.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = sticker.emoji,
                                        fontSize = 26.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = sticker.labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmIvoryMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Message Input Bar + Sticker Toggle + Send Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { showStickerGrid = !showStickerGrid },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (showStickerGrid) AntiqueGold.copy(alpha = 0.22f) else WalnutElevated)
                            .testTag("toggle_stickers_grid_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEmotions,
                            contentDescription = "استیکرها",
                            tint = if (showStickerGrid) AntiqueGold else WarmIvoryMuted
                        )
                    }

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it.take(160) },
                        placeholder = {
                            Text(
                                text = "پیام خود را بنویسید…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvoryMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCurrentText() }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = WalnutOutline,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory,
                            cursorColor = AntiqueGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("chat_message_input")
                    )

                    IconButton(
                        onClick = submitCurrentText,
                        enabled = draftText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (draftText.isNotBlank()) AntiqueGold else WalnutElevated)
                            .testTag("send_chat_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پیام",
                            tint = if (draftText.isNotBlank()) OnGoldDark else WarmIvoryMuted.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(item: ChatMessageItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (item.isFromMe) Arrangement.Start else Arrangement.End
    ) {
        val bubbleBg = if (item.isFromMe) JadeContainer else WalnutContainer
        val borderColor = if (item.isFromMe) JadeEmerald.copy(alpha = 0.55f) else WalnutOutline
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(bubbleBg)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalAlignment = if (item.isFromMe) Alignment.Start else Alignment.End
        ) {
            Text(
                text = item.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = if (item.isFromMe) JadeEmerald else AntiqueGoldLight,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            if (item.sticker != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.sticker.emoji, fontSize = 30.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.sticker.labelFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmIvory
                    )
                }
            } else if (item.text != null) {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory
                )
            }
        }
    }
}
