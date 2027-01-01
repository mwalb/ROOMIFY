package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.model.User
import org.com.model.initials
import org.com.model.isVerified

private val AccountMenuNavy = Color(0xFF1A237E)
private val AccountMenuNavyLight = Color(0xFF3949AB)
private val AccountMenuSlate = Color(0xFF0F172A)
private val AccountMenuMuted = Color(0xFF64748B)
private val AccountMenuBorder = Color(0xFFE2E8F0)
private val AccountMenuOnline = Color(0xFF16A34A)
private val AccountMenuDanger = Color(0xFFDC2626)

/**
 * Modern top-header account menu pill + popover dropdown.
 * Keeps user profile details hidden out of the dashboard sidebar until clicked,
 * matching modern web application headers (avatar trigger -> profile popover).
 */
@Composable
fun DashboardAccountMenu(
    user: User,
    roleLabel: String? = null,
    compact: Boolean = false,
    profileActionLabel: String = "My Profile & Settings",
    logoutActionLabel: String = "Sign Out",
    onOpenProfile: (() -> Unit)? = null,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val displayName = user.name.trim().ifBlank { "Account" }
    val firstName = displayName.substringBefore(" ").ifBlank { displayName }
    val secondaryContact = user.email.trim().ifBlank { user.phone?.trim().orEmpty() }
    val resolvedRole = roleLabel?.takeIf { it.isNotBlank() }
        ?: user.role.replace("_", " ").trim().uppercase().ifBlank { "USER" }

    Box(modifier = modifier) {
        // Compact Top-Header Avatar Trigger Pill
        Surface(
            onClick = { expanded = !expanded },
            shape = CircleShape,
            color = if (expanded) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
            border = BorderStroke(
                width = 1.dp,
                color = if (expanded) AccountMenuNavy.copy(alpha = 0.35f) else AccountMenuBorder
            ),
            shadowElevation = if (expanded) 2.dp else 0.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    start = 4.dp,
                    end = if (compact) 6.dp else 10.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
            ) {
                AccountAvatarWithDot(
                    user = user,
                    sizeDp = 32
                )

                if (!compact) {
                    Text(
                        text = firstName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccountMenuSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 110.dp)
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Account menu",
                    tint = AccountMenuMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Sleek Profile Popover Dropdown
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, AccountMenuBorder),
            modifier = Modifier.widthIn(min = 256.dp, max = 296.dp)
        ) {
            // Account Summary Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountAvatarWithDot(
                    user = user,
                    sizeDp = 44
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccountMenuSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (user.isVerified()) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = AccountMenuNavy,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    if (secondaryContact.isNotBlank()) {
                        Text(
                            text = secondaryContact,
                            fontSize = 12.sp,
                            color = AccountMenuMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Surface(
                        color = Color(0xFFEEF2FF),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = resolvedRole,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AccountMenuNavy,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = AccountMenuBorder, thickness = 1.dp)

            if (onOpenProfile != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = profileActionLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccountMenuSlate
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonOutline,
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
            }

            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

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
private fun AccountAvatarWithDot(
    user: User,
    sizeDp: Int
) {
    val dotSize = if (sizeDp >= 40) 11.dp else 9.dp
    Box(modifier = Modifier.size(sizeDp.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(AccountMenuNavy, AccountMenuNavyLight)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!user.profileImage.isNullOrBlank()) {
                RoomifyImage(
                    url = user.profileImage,
                    contentDescription = user.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    fallbackContent = {
                        Text(
                            text = user.initials,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (sizeDp >= 40) 15.sp else 12.sp
                        )
                    }
                )
            } else {
                Text(
                    text = user.initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (sizeDp >= 40) 15.sp else 12.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(dotSize)
                .clip(CircleShape)
                .background(AccountMenuOnline)
                .border(1.5.dp, Color.White, CircleShape)
        )
    }
}
