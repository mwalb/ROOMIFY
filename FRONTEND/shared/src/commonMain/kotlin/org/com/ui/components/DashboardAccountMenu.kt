package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.model.User
import org.com.model.initials
import org.com.util.NotificationBadgeBus

private val AccountMenuNavy = Color(0xFF1A237E)
private val AccountMenuNavyLight = Color(0xFF3949AB)
private val AccountMenuSlate = Color(0xFF0F172A)
private val AccountMenuBorder = Color(0xFFE2E8F0)
private val AccountMenuBadgeRed = Color(0xFFEF4444)
private val AccountMenuDanger = Color(0xFFDC2626)

/**
 * Minimal top-header avatar trigger with live unread notification badge.
 * Keeps dashboard headers clean by keeping all personal user details (email, phone, role, bio)
 * and the organized notification center inside the Profile section.
 */
@Composable
fun DashboardAccountMenu(
    user: User,
    roleLabel: String? = null,
    compact: Boolean = false,
    profileActionLabel: String = "Profile & Notifications",
    logoutActionLabel: String = "Sign Out",
    onOpenProfile: (() -> Unit)? = null,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val unreadCount by NotificationBadgeBus.unreadCount.collectAsState()

    Box(modifier = modifier) {
        // Minimal circular avatar trigger with live unread badge
        Box(modifier = Modifier.wrapContentSize()) {
            Surface(
                onClick = { expanded = !expanded },
                shape = CircleShape,
                color = if (expanded) Color(0xFFEEF2FF) else Color.White,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (expanded || unreadCount > 0) AccountMenuNavy.copy(alpha = 0.45f) else AccountMenuBorder
                ),
                shadowElevation = if (expanded) 3.dp else 1.dp
            ) {
                Box(modifier = Modifier.padding(3.dp)) {
                    AccountAvatarMinimal(
                        user = user,
                        sizeDp = if (compact) 34 else 36
                    )
                }
            }

            if (unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = AccountMenuBadgeRed,
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Minimal 2-item dropdown — personal account details stay neatly inside Profile
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, AccountMenuBorder),
            modifier = Modifier.widthIn(min = 224.dp, max = 260.dp)
        ) {
            if (onOpenProfile != null) {
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = profileActionLabel,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccountMenuSlate
                            )
                            if (unreadCount > 0) {
                                Surface(
                                    color = AccountMenuBadgeRed,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (unreadCount > 0) Color(0xFFEEF2FF) else Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unreadCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                tint = AccountMenuNavy,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onOpenProfile()
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                )

                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
            }

            DropdownMenuItem(
                text = {
                    Text(
                        text = logoutActionLabel,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccountMenuDanger
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFEF2F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = AccountMenuDanger,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                },
                onClick = {
                    expanded = false
                    onLogout()
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun AccountAvatarMinimal(
    user: User,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(AccountMenuNavy, AccountMenuNavyLight))),
        contentAlignment = Alignment.Center
    ) {
        if (!user.profileImage.isNullOrBlank()) {
            RoomifyImage(
                url = user.profileImage,
                contentDescription = "Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                fallbackContent = {
                    Text(
                        text = user.initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            )
        } else {
            Text(
                text = user.initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
