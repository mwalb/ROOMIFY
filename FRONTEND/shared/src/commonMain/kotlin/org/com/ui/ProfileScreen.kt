package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpCenter
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.*
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.util.NotificationDeepLinkBus
import org.com.util.NotificationLaunchTarget
import org.com.util.PlatformNotifier
import org.com.util.formatChatBubbleTime

private val NavyPrimary = Color(0xFF142170)

@Composable
fun ProfileScreen(
    user: User,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onUpdateUser: (User) -> Unit = {},
    onProfileImageUpdated: (String) -> Unit = {},
    onUserRefreshed: (User) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    embedded: Boolean = false
) {
    val localizationManager = LocalLocalizationManager.current
    val scope = rememberCoroutineScope()
    val context = LocalPlatformContext.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var displayedProfileImage by remember(user.profileImage) { mutableStateOf(user.profileImage) }
    var uploadStatusMessage by remember { mutableStateOf<String?>(null) }
    var uploadIsError by remember { mutableStateOf(false) }

    // Fetch latest profile from backend on open so saved profileImage/phone/bio always appear
    LaunchedEffect(user.id) {
        if (user.id > 0) {
            try {
                val res = RoomifyApi.getUserProfile()
                if (res.success && res.data != null) {
                    displayedProfileImage = res.data.profileImage
                    onUserRefreshed(res.data)
                }
            } catch (e: Exception) {
                println("Profile: Failed to refresh profile: ${e.message}")
            }
        }
    }

    val effectiveUser = remember(user, displayedProfileImage) {
        user.copy(profileImage = displayedProfileImage)
    }

    val imagePicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files ->
            files.firstOrNull()?.let { file ->
                scope.launch {
                    isUploading = true
                    uploadStatusMessage = null
                    uploadIsError = false
                    try {
                        val bytes = file.readByteArray(context)
                        if (bytes.isEmpty()) {
                            uploadIsError = true
                            uploadStatusMessage = "Selected image is empty"
                        } else {
                            val response = RoomifyApi.uploadProfileImage(bytes)
                            if (response.success && !response.data.isNullOrBlank()) {
                                val newImageUrl = response.data
                                displayedProfileImage = newImageUrl
                                onProfileImageUpdated(newImageUrl)
                                uploadIsError = false
                                uploadStatusMessage = "Profile picture updated"
                            } else {
                                uploadIsError = true
                                uploadStatusMessage = response.message.ifBlank { "Failed to upload profile picture" }
                            }
                        }
                    } catch (e: Exception) {
                        println("Profile: Upload failed: ${e.message}")
                        uploadIsError = true
                        uploadStatusMessage = e.message ?: "Upload failed"
                    } finally {
                        isUploading = false
                    }
                }
            }
        }
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentAlignment = Alignment.TopStart
    ) {
        val width = maxWidth
        val isExpanded = width >= 840.dp
        val isMobile = width < 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            if (!embedded) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = if (isMobile) 14.dp else 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onBack,
                                shape = CircleShape,
                                color = Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = NavyPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = "Profile Settings",
                                fontSize = if (isMobile) 18.sp else 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(if (isMobile) 16.dp else 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (embedded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Text(
                            text = "Profile Settings",
                            fontSize = if (isMobile) 19.sp else 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Column: Identity Summary Card
                    Surface(
                        modifier = Modifier
                            .weight(0.38f)
                            .widthIn(min = 300.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AvatarSummary(
                                user = effectiveUser,
                                isUploading = isUploading,
                                uploadStatusMessage = uploadStatusMessage,
                                uploadIsError = uploadIsError,
                                onAvatarUpload = { imagePicker.launch() }
                            )

                            HorizontalDivider(
                                color = Color(0xFFF1F5F9),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )

                            LogoutButton(onClick = onLogout, height = 46.dp)
                        }
                    }

                    // Right Column: Organized Notification Hub & Settings Sections
                    Column(
                        modifier = Modifier.weight(0.62f),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        ProfileNotificationsHub(user = effectiveUser)

                        SettingsSectionCard(
                            headerTitle = "ACCOUNT DETAILS",
                            items = listOf(
                                SettingRowData(
                                    icon = Icons.Default.Edit,
                                    title = "Edit Profile Info",
                                    subtitle = "Name, Phone, Bio",
                                    bgColor = Color(0xFFEEF2FF),
                                    iconColor = NavyPrimary,
                                    onClick = { showEditDialog = true }
                                ),
                                SettingRowData(
                                    icon = Icons.Default.Language,
                                    title = "Language",
                                    subtitle = localizationManager.currentLanguage.displayName,
                                    bgColor = Color(0xFFE6F4F1),
                                    iconColor = Color(0xFF00897B),
                                    onClick = {
                                        val nextLang = if (localizationManager.currentLanguage.code == "en")
                                            Language.SWAHILI
                                        else
                                            Language.ENGLISH
                                        localizationManager.changeLanguage(nextLang)
                                    }
                                )
                            )
                        )

                        SettingsSectionCard(
                            headerTitle = "SECURITY & SETTINGS",
                            items = listOf(
                                SettingRowData(
                                    icon = Icons.Default.Lock,
                                    title = "Change Password",
                                    subtitle = "Update your account password",
                                    bgColor = Color(0xFFFEF3C7),
                                    iconColor = Color(0xFFD97706),
                                    onClick = { showChangePasswordDialog = true }
                                ),
                                SettingRowData(
                                    icon = Icons.AutoMirrored.Filled.HelpCenter,
                                    title = "Help & Support",
                                    subtitle = "Contact support & FAQs",
                                    bgColor = Color(0xFFF3E8FF),
                                    iconColor = Color(0xFF7E57C2),
                                    onClick = { showHelpDialog = true }
                                ),
                                SettingRowData(
                                    icon = Icons.Default.DeleteForever,
                                    title = "Delete Account",
                                    subtitle = "Permanently deactivate your account & data",
                                    bgColor = Color(0xFFFEE2E2),
                                    iconColor = Color(0xFFDC2626),
                                    onClick = { showDeleteAccountDialog = true }
                                )
                            )
                        )

                        AccountActivitySnapshotCard(user = effectiveUser, onNavigate = onNavigate)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AvatarSummary(
                                user = effectiveUser,
                                isUploading = isUploading,
                                uploadStatusMessage = uploadStatusMessage,
                                uploadIsError = uploadIsError,
                                onAvatarUpload = { imagePicker.launch() }
                            )
                        }
                    }

                    ProfileNotificationsHub(user = effectiveUser)

                    SettingsSectionCard(
                        headerTitle = "ACCOUNT DETAILS",
                        items = listOf(
                            SettingRowData(
                                icon = Icons.Default.Edit,
                                title = "Edit Profile Info",
                                subtitle = "Name, Phone, Bio",
                                bgColor = Color(0xFFEEF2FF),
                                iconColor = NavyPrimary,
                                onClick = { showEditDialog = true }
                            ),
                            SettingRowData(
                                icon = Icons.Default.Language,
                                title = "Language",
                                subtitle = localizationManager.currentLanguage.displayName,
                                bgColor = Color(0xFFE6F4F1),
                                iconColor = Color(0xFF00897B),
                                onClick = {
                                    val nextLang = if (localizationManager.currentLanguage.code == "en")
                                        Language.SWAHILI
                                    else
                                        Language.ENGLISH
                                    localizationManager.changeLanguage(nextLang)
                                }
                            )
                        )
                    )

                    SettingsSectionCard(
                        headerTitle = "SECURITY & SETTINGS",
                        items = listOf(
                            SettingRowData(
                                icon = Icons.Default.Lock,
                                title = "Change Password",
                                subtitle = "Update your account password",
                                bgColor = Color(0xFFFEF3C7),
                                iconColor = Color(0xFFD97706),
                                onClick = { showChangePasswordDialog = true }
                            ),
                            SettingRowData(
                                icon = Icons.AutoMirrored.Filled.HelpCenter,
                                title = "Help & Support",
                                subtitle = "Contact support & FAQs",
                                bgColor = Color(0xFFF3E8FF),
                                iconColor = Color(0xFF7E57C2),
                                onClick = { showHelpDialog = true }
                            ),
                            SettingRowData(
                                icon = Icons.Default.DeleteForever,
                                title = "Delete Account",
                                subtitle = "Permanently deactivate your account & data",
                                bgColor = Color(0xFFFEE2E2),
                                iconColor = Color(0xFFDC2626),
                                onClick = { showDeleteAccountDialog = true }
                            )
                        )
                    )

                    AccountActivitySnapshotCard(user = effectiveUser, onNavigate = onNavigate)

                    LogoutButton(onClick = onLogout, height = 48.dp)
                }
            }
        }
        }
    }

    if (showEditDialog) {
        EditProfileModal(
            user = effectiveUser,
            onDismiss = { showEditDialog = false },
            onSave = { updatedUser ->
                onUpdateUser(updatedUser)
                showEditDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordModal(
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (showHelpDialog) {
        HelpSupportModal(
            onDismiss = { showHelpDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountModal(
            onDismiss = { showDeleteAccountDialog = false },
            onAccountDeleted = {
                showDeleteAccountDialog = false
                onLogout()
            }
        )
    }
}

@Composable
private fun AccountActivitySnapshotCard(
    user: User,
    onNavigate: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "ACCOUNT & ACTIVITY SNAPSHOT",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Current Language", fontSize = 12.sp, color = Color(0xFF64748B))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            LocalLocalizationManager.current.currentLanguage.displayName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Account Role", fontSize = 12.sp, color = Color(0xFF64748B))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            user.role.uppercase(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarSummary(
    user: User,
    isUploading: Boolean,
    uploadStatusMessage: String? = null,
    uploadIsError: Boolean = false,
    onAvatarUpload: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                modifier = Modifier
                    .size(104.dp)
                    .border(3.dp, Color.White, CircleShape)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(enabled = !isUploading, onClick = onAvatarUpload),
                shape = CircleShape,
                color = Color(0xFFF1F5F9)
            ) {
                if (isUploading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = NavyPrimary
                        )
                    }
                } else if (!user.profileImage.isNullOrBlank()) {
                    org.com.ui.components.RoomifyImage(
                        url = user.profileImage,
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        fallbackContent = {
                            Text(
                                text = user.initials,
                                color = NavyPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = user.initials,
                            color = NavyPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = onAvatarUpload,
                enabled = !isUploading,
                modifier = Modifier
                    .size(34.dp)
                    .background(NavyPrimary, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Upload Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!uploadStatusMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = uploadStatusMessage,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (uploadIsError) Color(0xFFDC2626) else Color(0xFF15803D),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = user.name,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = user.email,
            fontSize = 13.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center
        )
        if (!user.phone.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = user.phone,
                fontSize = 12.5.sp,
                color = Color(0xFF475569),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
        if (!user.bio.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = user.bio,
                fontSize = 12.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color(0xFFEEF2FF),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFFC7D2FE))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = when (user.role.uppercase()) {
                            "OWNER" -> Icons.Default.Business
                            "DALALI" -> Icons.Default.Handshake
                            else -> Icons.Default.Person
                        },
                        contentDescription = null,
                        tint = Color(0xFF1E3A8A),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = user.role.uppercase(),
                        color = Color(0xFF1E3A8A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (user.isVerified()) {
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "VERIFIED",
                            color = Color(0xFF065F46),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileNotificationsHub(user: User) {
    val scope = rememberCoroutineScope()
    var notifications by remember { mutableStateOf<List<InAppNotification>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf("ALL") }

    fun loadNotifications() {
        if (user.id <= 0L) {
            isLoading = false
            return
        }
        scope.launch {
            isLoading = true
            try {
                val res = RoomifyApi.getInAppNotifications(user.id)
                if (res.success && res.data != null) {
                    notifications = res.data.filter { !it.type.equals("CHAT", ignoreCase = true) }
                }
            } catch (_: Exception) {
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(user.id) {
        loadNotifications()
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    val filtered = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            "ROOMS" -> notifications.filter {
                val t = it.type.uppercase()
                t == "NEARBY_ROOM" || t == "PROPERTY" || t == "PROPERTY_WAITLIST" || t == "OWNER_BROADCAST"
            }
            "BOOKINGS" -> notifications.filter {
                val t = it.type.uppercase()
                t == "BOOKING" || t == "SERVICE_REQUEST"
            }
            "PAYMENTS" -> notifications.filter {
                val t = it.type.uppercase()
                t == "PAYMENT" || t == "ORDER"
            }
            "ACCOUNT" -> notifications.filter {
                val t = it.type.uppercase()
                t == "SYSTEM" || t == "SECURITY" || t == "GENERAL"
            }
            else -> notifications
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "NOTIFICATIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFF94A3B8)
                )
                if (unreadCount > 0) {
                    Surface(
                        color = Color(0xFFEF4444),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else "$unreadCount new",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (unreadCount > 0) {
                TextButton(
                    onClick = {
                        val unreadIds = notifications.filter { !it.isRead }.mapNotNull { it.id }
                        notifications = notifications.map { it.copy(isRead = true) }
                        PlatformNotifier.updateUnreadBadgeCount(0)
                        scope.launch {
                            unreadIds.forEach { id ->
                                try { RoomifyApi.markNotificationAsRead(id) } catch (_: Exception) {}
                            }
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Mark all read",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NavyPrimary
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Organized Category Filter Chips
                val categories = listOf(
                    "ALL" to "All",
                    "ROOMS" to "Rooms",
                    "BOOKINGS" to "Bookings",
                    "PAYMENTS" to "Payments",
                    "ACCOUNT" to "Account"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (key, label) ->
                        val active = selectedFilter == key
                        Surface(
                            onClick = { selectedFilter = key },
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) NavyPrimary else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (active) NavyPrimary else Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Color(0xFF475569),
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = NavyPrimary
                        )
                    }
                } else if (filtered.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "You're all caught up. Background alerts are active.",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.take(12).forEach { notif ->
                            val upperType = notif.type.uppercase()
                            val (icon, tint, bg) = when (upperType) {
                                "NEARBY_ROOM", "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" ->
                                    Triple(Icons.Rounded.HomeWork, Color(0xFF059669), Color(0xFFECFDF5))
                                "BOOKING", "SERVICE_REQUEST" ->
                                    Triple(Icons.Rounded.EventAvailable, Color(0xFFD97706), Color(0xFFFEF3C7))
                                "PAYMENT", "ORDER" ->
                                    Triple(Icons.Rounded.Payments, Color(0xFF0D9488), Color(0xFFCCFBF1))
                                "SECURITY" ->
                                    Triple(Icons.Rounded.Security, Color(0xFFDC2626), Color(0xFFFEE2E2))
                                else ->
                                    Triple(Icons.Rounded.NotificationsActive, NavyPrimary, Color(0xFFEEF2FF))
                            }

                            Surface(
                                onClick = {
                                    val id = notif.id
                                    if (!notif.isRead && id != null) {
                                        notifications = notifications.map {
                                            if (it.id == id) it.copy(isRead = true) else it
                                        }
                                        val remaining = notifications.count { !it.isRead }
                                        PlatformNotifier.updateUnreadBadgeCount(remaining)
                                        scope.launch {
                                            try { RoomifyApi.markNotificationAsRead(id) } catch (_: Exception) {}
                                        }
                                    }
                                    if (upperType == "NEARBY_ROOM" || upperType == "PROPERTY" || upperType == "PROPERTY_WAITLIST") {
                                        notif.referenceId?.let { refId ->
                                            NotificationDeepLinkBus.publish(
                                                NotificationLaunchTarget(
                                                    type = upperType,
                                                    roomId = refId,
                                                    notificationId = id
                                                )
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (notif.isRead) Color(0xFFFAFAFC) else Color(0xFFF0F4FF),
                                border = BorderStroke(
                                    1.dp,
                                    if (notif.isRead) Color(0xFFE2E8F0) else NavyPrimary.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(18.dp)
                                        )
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
                                            Text(
                                                text = notif.title.ifBlank { "Roomify Alert" },
                                                fontSize = 13.5.sp,
                                                fontWeight = if (notif.isRead) FontWeight.SemiBold else FontWeight.Bold,
                                                color = Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val timeLabel = formatChatBubbleTime(notif.createdAt)
                                            if (timeLabel.isNotBlank()) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = timeLabel,
                                                    fontSize = 10.5.sp,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }
                                        Text(
                                            text = notif.message,
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF475569),
                                            lineHeight = 17.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (!notif.isRead) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(NavyPrimary)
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

private data class SettingRowData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val bgColor: Color,
    val iconColor: Color,
    val onClick: () -> Unit
)

@Composable
private fun SettingsSectionCard(
    headerTitle: String,
    items: List<SettingRowData>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = headerTitle.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    GroupedSettingRow(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        bgColor = item.bgColor,
                        iconColor = item.iconColor,
                        onClick = item.onClick
                    )

                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            color = Color(0xFFF1F5F9),
                            thickness = 1.dp,
                            modifier = Modifier.padding(start = 70.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GroupedSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    bgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    var isHovered by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isHovered = true
                            PointerEventType.Exit -> isHovered = false
                        }
                    }
                }
            }
            .clickable { onClick() },
        color = if (isHovered) Color(0xFFF8FAFC) else Color.White
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(bgColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LogoutButton(
    onClick: () -> Unit,
    height: Dp = 46.dp
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFEF2F2),
        border = BorderStroke(1.dp, Color(0xFFFECACA))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Logout",
                color = Color(0xFFDC2626),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun ResponsiveDialogContainer(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun DialogHeader(
    title: String,
    titleColor: Color = Color(0xFF0F172A),
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = Color(0xFF64748B),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EditProfileModal(
    user: User,
    onDismiss: () -> Unit,
    onSave: (User) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var name by remember { mutableStateOf(user.name) }
    var phone by remember { mutableStateOf(user.phone ?: "") }
    var bio by remember { mutableStateOf(user.bio ?: "") }
    var isSaving by remember { mutableStateOf(false) }

    ResponsiveDialogContainer(onDismiss = onDismiss) {
        DialogHeader(title = strings.editProfile, onClose = onDismiss)

        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.fullName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.phoneNumber) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                prefix = {
                    Text("+255 ", color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio (Optional)") },
                minLines = 3,
                maxLines = 4,
                placeholder = { Text("Tell hosts a bit about yourself...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
            ) {
                Text("Cancel", color = Color(0xFF334155), fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    isSaving = true
                    val updated = user.copy(
                        name = name,
                        phone = phone,
                        bio = if (bio.isBlank()) null else bio
                    )
                    onSave(updated)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Save Changes", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ChangePasswordModal(
    onDismiss: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val scope = rememberCoroutineScope()
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var oldPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    val isValid = oldPassword.isNotBlank() && newPassword.length >= 6 && newPassword == confirmPassword

    ResponsiveDialogContainer(onDismiss = { if (!isSubmitting) onDismiss() }) {
        DialogHeader(title = strings.changePassword, onClose = { if (!isSubmitting) onDismiss() })

        Spacer(Modifier.height(16.dp))

        if (successMsg != null) {
            Surface(
                color = Color(0xFFF0FDF4),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = successMsg!!,
                    color = Color(0xFF16A34A),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("OK", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = { Text("Current Password") },
                    singleLine = true,
                    visualTransformation = if (oldPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { oldPasswordVisible = !oldPasswordVisible }) {
                            Icon(
                                imageVector = if (oldPasswordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFF64748B)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                            Icon(
                                imageVector = if (newPasswordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFF64748B)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm New Password") },
                    singleLine = true,
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFF64748B)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = Color(0xFFDC2626),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Cancel", color = Color(0xFF334155), fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (newPassword.length < 6) {
                            errorMsg = "Password must be at least 6 characters"
                            return@Button
                        }
                        if (newPassword != confirmPassword) {
                            errorMsg = "New passwords do not match"
                            return@Button
                        }
                        scope.launch {
                            isSubmitting = true
                            errorMsg = null
                            try {
                                val res = RoomifyApi.changePassword(oldPassword, newPassword)
                                if (res.success) {
                                    successMsg = "Password changed successfully!"
                                } else {
                                    errorMsg = res.message ?: "Failed to change password"
                                }
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Error changing password"
                            } finally {
                                isSubmitting = false
                            }
                        }
                    },
                    enabled = !isSubmitting && isValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        disabledContainerColor = Color(0xFFE2E8F0)
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            "Save Password",
                            color = if (isValid) Color.White else Color(0xFF94A3B8),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpSupportModal(
    onDismiss: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var phoneCopied by remember { mutableStateOf(false) }
    var emailCopied by remember { mutableStateOf(false) }

    ResponsiveDialogContainer(onDismiss = onDismiss) {
        DialogHeader(title = strings.helpSupport, onClose = onDismiss)

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Our customer support team is here to assist you with room listings, bookings, and inquiries.",
            fontSize = 14.sp,
            color = Color(0xFF475569),
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(16.dp))

        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Phone Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "+255 754 000 111 / +255 682 000 222",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString("+255 754 000 111 / +255 682 000 222"))
                            phoneCopied = true
                            scope.launch {
                                delay(2000)
                                phoneCopied = false
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (phoneCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy phone",
                            tint = if (phoneCopied) Color(0xFF16A34A) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Email Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "support@roomify.co.tz",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString("support@roomify.co.tz"))
                            emailCopied = true
                            scope.launch {
                                delay(2000)
                                emailCopied = false
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (emailCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy email",
                            tint = if (emailCopied) Color(0xFF16A34A) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Hours Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Mon - Sat: 8:00 AM - 8:00 PM EAT",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Action Buttons
        Button(
            onClick = { uriHandler.openUri("tel:+255754000111") },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Call Support Now", fontWeight = FontWeight.SemiBold, color = Color.White)
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = { uriHandler.openUri("mailto:support@roomify.co.tz") },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
        ) {
            Icon(Icons.Default.Mail, contentDescription = null, tint = Color(0xFF334155), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Email Support", fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
        }
    }
}

@Composable
private fun DeleteAccountModal(
    onDismiss: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var confirmText by remember { mutableStateOf("") }
    var isDeleting by remember { mutableStateOf(false) }

    val isDeleteEnabled = confirmText.trim() == "DELETE"

    ResponsiveDialogContainer(onDismiss = { if (!isDeleting) onDismiss() }) {
        DialogHeader(
            title = "Delete Account",
            titleColor = Color(0xFFDC2626),
            onClose = { if (!isDeleting) onDismiss() }
        )

        Spacer(Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFEE2E2), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "This action is permanent and cannot be undone.",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF991B1B)
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Are you sure you want to permanently delete your Roomify account? All your personal information, room listings, favorites, and history will be deactivated.",
            fontSize = 14.sp,
            color = Color(0xFF475569),
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it },
            label = { Text("Type DELETE to confirm") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
            ) {
                Text("Cancel", color = Color(0xFF334155), fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    scope.launch {
                        isDeleting = true
                        try {
                            RoomifyApi.deleteAccount()
                            onAccountDeleted()
                        } catch (e: Exception) {
                            println("Delete account error: ${e.message}")
                        } finally {
                            isDeleting = false
                        }
                    }
                },
                enabled = !isDeleting && isDeleteEnabled,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    disabledContainerColor = Color(0xFFE2E8F0)
                )
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        "Delete Permanently",
                        color = if (isDeleteEnabled) Color.White else Color(0xFF94A3B8),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
