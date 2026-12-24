package org.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.com.model.ChatMessage
import org.com.model.User

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3949AB)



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
                    val newMessages = response.data!!
                    if (newMessages.size != messages.size) {
                        messages.clear()
                        messages.addAll(newMessages)
                    }
                }
            } catch (e: Exception) {
                println("ChatScreen: Error fetching history: ${e.message}")
            }
            kotlinx.coroutines.delay(3000L) // Poll every 3 seconds for real-time synchronization
        }
    }

    val listState = rememberLazyListState()
    
    // Auto-scroll to bottom when new messages arrive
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

        // Full-bleed on phones for maximum space with soft keyboard; centered card on tablet/desktop
        Card(
            modifier = if (isPhone) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 480.dp)
                    .fillMaxHeight(0.85f)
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = PrimaryColor, modifier = Modifier.size(22.dp))
                    }
                    
                    Spacer(Modifier.width(8.dp))
                    
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PrimaryColor.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(otherUserName.take(1).uppercase(), fontWeight = FontWeight.Black, color = PrimaryColor, fontSize = 14.sp)
                    }
                    
                    Spacer(Modifier.width(12.dp))
                    
                    Column {
                        Text(otherUserName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1A1A1A))
                        if (roomTitle != null) {
                            Text(roomTitle, fontSize = 11.sp, color = PrimaryColor, fontWeight = FontWeight.ExtraBold)
                        } else {
                            Text("Online", fontSize = 11.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Medium)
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
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        val isMine = msg.senderId == currentUser.id
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                color = if (isMine) PrimaryColor else Color(0xFFF0F2F5),
                                contentColor = if (isMine) Color.White else Color.Black,
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isMine) 16.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 16.dp
                                )
                            ) {
                                Text(
                                    text = msg.content,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                // Input Area - Reference style (compact)
                HorizontalDivider(color = Color(0xFFF0F0F0))
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Type a message...", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp, max = 100.dp),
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
                            if (messageText.isNotBlank()) {
                                val newMsg = ChatMessage(
                                    senderId = currentUser.id,
                                    content = messageText,
                                    timestamp = "now",
                                    isRead = false,
                                    roomId = roomId,
                                    roomTitle = roomTitle
                                )
                                
                                val msgToSend = ChatMessage(
                                    senderId = currentUser.id,
                                    content = messageText,
                                    roomId = roomId,
                                    roomTitle = roomTitle
                                ).copy(messageId = otherUserId) // Reusing field for receiverId in simple DTO if needed or update DTO
                                
                                // Proper way: update ChatMessage to have receiverId or send as is if backend handles it
                                // For now, we use a simple approach:
                                scope.launch {
                                    try {
                                        // The backend ChatController expects ChatMessage with receiverId
                                        // We need to make sure our frontend model matches or use a wrapper
                                        val chatMsg = org.com.model.ChatMessage(
                                            senderId = currentUser.id,
                                            receiverId = otherUserId,
                                            content = messageText,
                                            roomId = roomId,
                                            roomTitle = roomTitle
                                        )
                                        
                                        messages.add(newMsg)
                                        messageText = ""
                                        
                                        org.com.network.RoomifyApi.sendMessage(chatMsg)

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
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
