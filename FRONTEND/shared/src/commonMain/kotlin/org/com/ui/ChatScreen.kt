package org.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.com.model.ChatMessage
import org.com.model.User
import org.com.util.currentLocalIsoTimestamp
import org.com.util.formatChatBubbleTime
import org.com.util.formatChatDayLabel

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3949AB)
private val ChatBgTint = Color(0xFFF4F6FB)
private val ReadTickBlue = Color(0xFF93C5FD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    currentUser: User,
    otherUserName: String,
    otherUserId: Long,
    roomId: Long? = null,
    roomTitle: String? = null,
    onBack: () -> Unit
) {
    var messageText by remember(otherUserId, roomId) { mutableStateOf("") }
    val messages = remember(otherUserId, roomId) { mutableStateListOf<ChatMessage>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(otherUserId, roomId) {
        while (true) {
            try {
                val response = org.com.network.RoomifyApi.getChatHistory(currentUser.id, otherUserId, roomId)
                if (response.success && response.data != null) {
                    val serverMessages = response.data!!
                    val needsUpdate = serverMessages.size != messages.size ||
                        messages.any { it.messageId == 0L } ||
                        serverMessages.lastOrNull()?.messageId != messages.lastOrNull()?.messageId ||
                        serverMessages.lastOrNull()?.timestamp != messages.lastOrNull()?.timestamp ||
                        serverMessages.lastOrNull()?.isRead != messages.lastOrNull()?.isRead
                    if (needsUpdate) {
                        messages.clear()
                        messages.addAll(serverMessages)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("ChatScreen: Error fetching history: ${e.message}")
            }
            delay(3000L)
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight))),
        contentAlignment = Alignment.Center
    ) {
        val isPhone = maxWidth < 600.dp

        Card(
            modifier = if (isPhone) {
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            } else {
                Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .fillMaxHeight(0.86f)
                    .padding(vertical = 16.dp)
            },
            shape = if (isPhone) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isPhone) 0.dp else 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PrimaryColor.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            otherUserName.take(1).uppercase(),
                            fontWeight = FontWeight.Black,
                            color = PrimaryColor,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            otherUserName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = Color(0xFF0F172A)
                        )
                        if (!roomTitle.isNullOrBlank()) {
                            Text(
                                roomTitle,
                                fontSize = 11.5.sp,
                                color = PrimaryColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                                Text(
                                    "Online",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF16A34A),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Chat Messages Area
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ChatBgTint)
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(messages) { index, msg ->
                        val dayLabel = formatChatDayLabel(msg.timestamp)
                        val prevDayLabel = if (index > 0) formatChatDayLabel(messages[index - 1].timestamp) else ""
                        if (dayLabel.isNotEmpty() && dayLabel != prevDayLabel) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = dayLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF475569),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val isMine = msg.senderId == currentUser.id
                        val formattedTime = formatChatBubbleTime(msg.timestamp)

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                color = if (isMine) PrimaryColor else Color.White,
                                contentColor = if (isMine) Color.White else Color(0xFF0F172A),
                                shadowElevation = 1.dp,
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isMine) 16.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 16.dp
                                ),
                                modifier = Modifier.widthIn(min = 78.dp, max = 320.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 12.dp,
                                        end = 10.dp,
                                        top = 8.dp,
                                        bottom = 6.dp
                                    )
                                ) {
                                    Text(
                                        text = msg.content,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = formattedTime,
                                            fontSize = 10.5.sp,
                                            color = if (isMine) Color.White.copy(alpha = 0.78f) else Color(0xFF64748B)
                                        )
                                        if (isMine) {
                                            Icon(
                                                imageVector = if (msg.messageId == 0L) Icons.Rounded.Schedule else Icons.Rounded.DoneAll,
                                                contentDescription = if (msg.isRead) "Read" else "Sent",
                                                tint = when {
                                                    msg.messageId == 0L -> Color.White.copy(alpha = 0.65f)
                                                    msg.isRead -> ReadTickBlue
                                                    else -> Color.White.copy(alpha = 0.85f)
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Area
                HorizontalDivider(color = Color(0xFFE2E8F0))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Type a message...", fontSize = 13.5.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp, max = 104.dp),
                        shape = RoundedCornerShape(22.dp),
                        maxLines = 4,
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = PrimaryColor
                        )
                    )

                    Spacer(Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            val trimmed = messageText.trim()
                            if (trimmed.isNotEmpty()) {
                                val sentAtIso = currentLocalIsoTimestamp()
                                val optimisticMsg = ChatMessage(
                                    messageId = 0L,
                                    senderId = currentUser.id,
                                    receiverId = otherUserId,
                                    content = trimmed,
                                    timestamp = sentAtIso,
                                    isRead = false,
                                    roomId = roomId,
                                    roomTitle = roomTitle
                                )
                                messages.add(optimisticMsg)
                                val optimisticIndex = messages.lastIndex
                                messageText = ""

                                scope.launch {
                                    try {
                                        val response = org.com.network.RoomifyApi.sendMessage(
                                            ChatMessage(
                                                senderId = currentUser.id,
                                                receiverId = otherUserId,
                                                content = trimmed,
                                                roomId = roomId,
                                                roomTitle = roomTitle
                                            )
                                        )
                                        val saved = response.data
                                        if (response.success && saved != null) {
                                            val resolved = if (saved.timestamp.isBlank()) {
                                                saved.copy(timestamp = sentAtIso)
                                            } else {
                                                saved
                                            }
                                            if (optimisticIndex in messages.indices && messages[optimisticIndex] == optimisticMsg) {
                                                messages[optimisticIndex] = resolved
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        println("ChatScreen: Send error: ${e.message}")
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PrimaryColor)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
