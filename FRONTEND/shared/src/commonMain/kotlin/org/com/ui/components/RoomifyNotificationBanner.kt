package org.com.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.com.model.Conversation

private val AlertGreen = Color(0xFF16A34A)
private val AlertGreenBg = Color(0xFFDCFCE7)
private val AlertNavy = Color(0xFF1A237E)
private val AlertAmber = Color(0xFFD97706)
private val AlertAmberBg = Color(0xFFFEF3C7)
private val AlertSlate = Color(0xFF0F172A)
private val AlertMuted = Color(0xFF475569)

data class RoomifyHeadsUpAlert(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val isMessage: Boolean = true,
    val conversation: Conversation? = null,
    val notificationId: Long? = null
)

/**
 * WhatsApp-style floating heads-up notification banner shown over any route
 * whenever a new message or notification arrives.
 */
@Composable
fun RoomifyNotificationBanner(
    alert: RoomifyHeadsUpAlert?,
    onOpen: (RoomifyHeadsUpAlert) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(alert?.id) {
        if (alert != null) {
            delay(5800L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .widthIn(max = 430.dp)
            .fillMaxWidth()
    ) {
        alert?.let { current ->
            val accentColor = if (current.isMessage) AlertGreen else AlertAmber
            val badgeBg = if (current.isMessage) AlertGreenBg else AlertAmberBg

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(current) },
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 14.dp,
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar / Icon with vibrant WhatsApp-style status ring
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (current.isMessage) AlertNavy else badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (current.isMessage && current.title.isNotBlank()) {
                            Text(
                                text = current.title.trim().take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp
                            )
                        } else {
                            Icon(
                                imageVector = if (current.isMessage) Icons.Rounded.ChatBubble else Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (current.isMessage) "NEW MESSAGE" else "ALERT",
                                        color = accentColor,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = current.title,
                                    color = AlertSlate,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (current.timeLabel.isNotBlank()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = current.timeLabel,
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = current.body,
                            color = AlertMuted,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 17.sp
                        )

                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = if (current.isMessage) AlertNavy else badgeBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (current.isMessage) "Tap to reply" else "View details",
                                    color = if (current.isMessage) Color.White else accentColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
