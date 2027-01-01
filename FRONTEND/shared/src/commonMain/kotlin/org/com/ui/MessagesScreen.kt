package org.com.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.com.model.Conversation
import org.com.model.User
import org.com.ui.components.RoomifyMessagesWorkspace
import org.com.ui.components.roomifyAmbientBackground

private val PrimaryColor = Color(0xFF142170)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    conversations: List<Conversation> = emptyList(),
    currentUser: User? = null,
    onBack: () -> Unit,
    onConversationClick: (Conversation) -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Messages", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .roomifyAmbientBackground(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isExpanded = maxWidth >= 820.dp
            RoomifyMessagesWorkspace(
                conversations = conversations,
                currentUser = currentUser,
                isExpanded = isExpanded,
                listTitle = "Messages",
                defaultTopicLabel = "Property Inquiry",
                openChatLabel = "Open Chat",
                emptyTitle = "No messages yet",
                emptySubtitle = "Your conversations will appear here.",
                selectPrompt = "Select a conversation to reply",
                onOpenChat = onConversationClick,
                modifier = Modifier
                    .widthIn(max = if (isExpanded && currentUser != null) 1200.dp else 820.dp)
                    .fillMaxSize()
                    .padding(16.dp)
            )
        }
    }
}
