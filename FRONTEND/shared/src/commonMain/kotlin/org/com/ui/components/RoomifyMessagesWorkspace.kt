package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.model.Conversation
import org.com.model.User
import org.com.ui.ChatScreen
import org.com.util.formatConversationTime

private val MsgNavy = Color(0xFF142170)
private val MsgAmber = Color(0xFFD97706)
private val MsgAmberSoft = Color(0xFFFDE68A)
private val MsgGreen = Color(0xFF16A34A)
private val MsgBorder = Color(0xFFE2E8F0)
private val MsgSlate = Color(0xFF0F172A)
private val MsgMuted = Color(0xFF64748B)

/**
 * Unified smart messaging workspace styled after the Fundi messaging hub:
 * - Expanded screens: 38% bordered conversation list + 62% navy-header embedded live thread.
 * - Compact screens: Crisp Fundi-style bordered cards with timestamps, green unread badges,
 *   amber topic line, and primary Open Chat action button.
 */
@Composable
fun RoomifyMessagesWorkspace(
    conversations: List<Conversation>,
    currentUser: User?,
    isExpanded: Boolean,
    listTitle: String = "Conversations",
    defaultTopicLabel: String = "Property Inquiry",
    openChatLabel: String = "Open Chat",
    emptyTitle: String = "No messages yet",
    emptySubtitle: String = "Your conversations will appear here.",
    selectPrompt: String = "Select a conversation to reply",
    onOpenChat: (Conversation) -> Unit,
    headerActions: (@Composable RowScope.(Conversation) -> Unit)? = null,
    compactExtraActions: (@Composable RowScope.(Conversation) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredConversations = remember(conversations, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) conversations
        else conversations.filter {
            it.otherPartyName.contains(q, ignoreCase = true) ||
                it.roomTitle.contains(q, ignoreCase = true) ||
                it.lastMessage.contains(q, ignoreCase = true)
        }
    }

    fun conversationKey(conv: Conversation): String =
        "${conv.conversationId}_${conv.otherPartyId}_${conv.roomId}"

    var selectedConversationKey by remember { mutableStateOf<String?>(null) }
    val selectedConversation = remember(filteredConversations, conversations, selectedConversationKey) {
        conversations.firstOrNull { conversationKey(it) == selectedConversationKey }
            ?: filteredConversations.firstOrNull()
            ?: conversations.firstOrNull()
    }

    if (conversations.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, MsgBorder)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MsgNavy.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Chat, null, tint = MsgNavy, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        text = emptyTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MsgSlate,
                        textAlign = TextAlign.Center
                    )
                    if (emptySubtitle.isNotBlank()) {
                        Text(
                            text = emptySubtitle,
                            fontSize = 13.sp,
                            color = MsgMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        return
    }

    if (isExpanded && currentUser != null) {
        val totalUnread = remember(conversations) { conversations.sumOf { it.unreadCount } }

        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Conversation List Pane (38%)
            Surface(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MsgBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$listTitle (${conversations.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MsgSlate
                        )
                        if (totalUnread > 0) {
                            Surface(
                                color = MsgGreen,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (totalUnread > 99) "99+ new" else "$totalUnread new",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (conversations.size >= 4) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search messages...", fontSize = 12.5.sp) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, null, tint = MsgMuted, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MsgNavy,
                                unfocusedBorderColor = MsgBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 10.dp)
                        )
                    }

                    HorizontalDivider(color = MsgBorder)

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredConversations, key = { conversationKey(it) }) { conv ->
                            val convKey = conversationKey(conv)
                            val isSelected = selectedConversation != null &&
                                conversationKey(selectedConversation) == convKey
                            val timeLabel = formatConversationTime(conv.lastMessageTime)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedConversationKey = convKey },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MsgNavy.copy(alpha = 0.09f) else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MsgNavy.copy(alpha = 0.22f)) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MsgNavy else MsgNavy.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = conv.otherPartyName.ifBlank { "U" }.take(1).uppercase(),
                                            color = if (isSelected) Color.White else MsgNavy,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = conv.otherPartyName.ifBlank { "User" },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = MsgSlate,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (timeLabel.isNotBlank()) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = timeLabel,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (conv.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (conv.unreadCount > 0) MsgGreen else MsgMuted
                                                )
                                            }
                                        }

                                        Text(
                                            text = conv.roomTitle.ifBlank { defaultTopicLabel },
                                            fontSize = 11.sp,
                                            color = MsgAmber,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = conv.lastMessage.ifBlank { "Tap to chat" },
                                                fontSize = 12.sp,
                                                color = if (conv.unreadCount > 0) MsgSlate else MsgMuted,
                                                fontWeight = if (conv.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (conv.unreadCount > 0) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = MsgGreen,
                                                    shape = CircleShape,
                                                    modifier = Modifier.defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = if (conv.unreadCount > 99) "99+" else conv.unreadCount.toString(),
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right Live Thread Pane (62%) with Fundi Navy Header
            Surface(
                modifier = Modifier.weight(0.62f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MsgBorder)
            ) {
                val activeConv = selectedConversation
                if (activeConv != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MsgNavy)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeConv.otherPartyName.ifBlank { "U" }.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeConv.otherPartyName.ifBlank { "User" },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeConv.roomTitle.ifBlank { defaultTopicLabel },
                                    color = MsgAmberSoft,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (headerActions != null) {
                                headerActions(activeConv)
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ChatScreen(
                                currentUser = currentUser,
                                otherUserName = activeConv.otherPartyName,
                                otherUserId = activeConv.otherPartyId,
                                roomId = activeConv.roomId,
                                roomTitle = activeConv.roomTitle,
                                embedded = true,
                                onBack = {}
                            )
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(selectPrompt, color = MsgMuted, fontSize = 14.sp)
                    }
                }
            }
        }
    } else {
        // Compact / Mobile Fundi-Style Message Cards
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(conversations, key = { conversationKey(it) }) { conv ->
                val timeLabel = formatConversationTime(conv.lastMessageTime)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (conv.unreadCount > 0) MsgGreen.copy(alpha = 0.35f) else MsgBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChat(conv) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MsgNavy.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conv.otherPartyName.ifBlank { "U" }.take(1).uppercase(),
                                    color = MsgNavy,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = conv.otherPartyName.ifBlank { "User" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MsgSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (timeLabel.isNotBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = timeLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (conv.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                                            color = if (conv.unreadCount > 0) MsgGreen else MsgMuted
                                        )
                                    }
                                }

                                Text(
                                    text = conv.roomTitle.ifBlank { defaultTopicLabel },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MsgAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = conv.lastMessage.ifBlank { "Tap to chat" },
                                        fontSize = 12.5.sp,
                                        color = if (conv.unreadCount > 0) MsgSlate else MsgMuted,
                                        fontWeight = if (conv.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (conv.unreadCount > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = MsgGreen,
                                            shape = CircleShape,
                                            modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (conv.unreadCount > 99) "99+" else conv.unreadCount.toString(),
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenChat(conv) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MsgNavy),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(openChatLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            if (compactExtraActions != null) {
                                compactExtraActions(conv)
                            }
                        }
                    }
                }
            }
        }
    }
}
