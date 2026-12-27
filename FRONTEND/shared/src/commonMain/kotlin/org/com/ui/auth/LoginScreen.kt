package org.com.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.auth.AuthState
import org.com.auth.rememberGoogleSignInLauncher
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.GoogleRegisterRequest
import org.com.ui.AppColors

@Composable
private fun CompactAuthLanguageToggle(
    modifier: Modifier = Modifier
) {
    val localizationManager = LocalLocalizationManager.current
    val isSwahili = localizationManager.currentLanguage == Language.SWAHILI

    Surface(
        modifier = modifier,
        color = Color(0xFFF3F4F6),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { localizationManager.changeLanguage(Language.SWAHILI) },
                color = if (isSwahili) LoginColors.GradientStart else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("🇹🇿", fontSize = 11.sp)
                    Text(
                        "Kiswahili",
                        fontSize = 11.sp,
                        fontWeight = if (isSwahili) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSwahili) Color.White else Color(0xFF4B5563)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { localizationManager.changeLanguage(Language.ENGLISH) },
                color = if (!isSwahili) LoginColors.GradientStart else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("🇬🇧", fontSize = 11.sp)
                    Text(
                        "English",
                        fontSize = 11.sp,
                        fontWeight = if (!isSwahili) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isSwahili) Color.White else Color(0xFF4B5563)
                    )
                }
            }
        }
    }
}


/* ============================================================
   ROOMIFY COLORS
   ============================================================ */

private object LoginColors {

    val GradientStart = AppColors.SplashGradientStart
    val GradientEnd = AppColors.SplashGradientEnd

    val White = Color(0xFFFFFFFF)
    val White70 = Color(0xB3FFFFFF)
    val White55 = Color(0x8CFFFFFF)

    val Surface = Color.White
    val TextDark = Color(0xFF111827)
    val TextSecondary = Color(0xFF374151)
    val PlaceholderText = Color(0xFF4B5563)
    val Border = Color(0xFF6B7280)

    val Error = Color(0xFFEF4444)
    val ErrorBackground = Color(0xFFFEF2F2)
    val ChipBackground = Color(0xFFF3F4F6)
}


/* ============================================================
   RESPONSIVE LAYOUT
   ============================================================ */

private enum class LoginLayout {
    MOBILE,
    TABLET,
    DESKTOP
}

private fun currentLoginLayout(): LoginLayout {
    return LoginLayout.DESKTOP
}


/* ============================================================
   MAIN SCREEN
   ============================================================ */

@Composable
fun LoginScreen(
    authState: AuthState,
    onLogin: (String, String) -> Unit,
    onPhoneOtpLogin: (String, String) -> Unit = { _, _ -> },
    onGoogleLogin: (String) -> Unit,
    onGoogleRegister: (GoogleRegisterRequest) -> Unit = {},
    onDismissGoogleRoleSelection: () -> Unit = {},
    onRegisterClick: () -> Unit,
    onBack: () -> Unit,
    onGuestLogin: () -> Unit,
    onForgotPassword: () -> Unit
) {

    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var showPassword by remember {
        mutableStateOf(false)
    }

    var googleSignInError by remember {
        mutableStateOf<String?>(null)
    }

    val googleSignInLauncher = rememberGoogleSignInLauncher()
    val launchGoogleSignIn = {
        googleSignInError = null
        googleSignInLauncher.launchGoogleSignIn { idToken ->
            if (idToken.isNullOrBlank()) {
                googleSignInError = "Google sign-in was cancelled or could not be started."
            } else {
                onGoogleLogin(idToken)
            }
        }
    }

    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var resetMessage by remember { mutableStateOf<String?>(null) }
    var resetStep by remember { mutableStateOf(1) }
    var resetCode by remember { mutableStateOf("") }
    var resetBusy by remember { mutableStateOf(false) }
    var resetIsError by remember { mutableStateOf(false) }

    var showPhoneOtpDialog by remember { mutableStateOf(false) }
    var otpStep by remember { mutableStateOf(1) }
    var otpPhone by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpMessage by remember { mutableStateOf<String?>(null) }
    var otpIsError by remember { mutableStateOf(false) }
    var otpBusy by remember { mutableStateOf(false) }

    val openPhoneOtpDialog = {
        val trimmedId = email.trim()
        if (trimmedId.count { it.isDigit() } >= 9) {
            otpPhone = trimmedId
        }
        otpStep = 1
        otpCode = ""
        otpMessage = null
        otpIsError = false
        showPhoneOtpDialog = true
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(authState) {
        when (authState) {
            is AuthState.Authenticated -> {
                showPhoneOtpDialog = false
                otpStep = 1
                otpCode = ""
                otpMessage = null
                otpIsError = false
            }
            is AuthState.Error -> {
                if (showPhoneOtpDialog) {
                    otpIsError = true
                    otpMessage = authState.message
                }
            }
            else -> {}
        }
    }

    val loading =
        authState is AuthState.Loading

    val errorMessage =
        googleSignInError ?: (authState as? AuthState.Error)?.message

    val formValid =
        email.isNotBlank() &&
                password.isNotBlank()

    val layout =
        currentLoginLayout()

    // Smart auto-login: once a valid email/phone + password are entered and the user
    // pauses typing, sign in automatically (no need to press the LOG IN button).
    var lastAutoAttempt by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(email, password, loading, errorMessage) {
        val id = email.trim()
        val looksLikeEmail = id.contains("@") &&
                id.substringAfter("@").let { it.contains(".") && !it.startsWith(".") && !it.endsWith(".") }
        val looksLikePhone = id.length >= 9 && id.all { it.isDigit() || it == '+' }
        val credentialsReady = (looksLikeEmail || looksLikePhone) && password.length >= 6
        val signature = id + "\u0000" + password
        if (credentialsReady && !loading && signature != lastAutoAttempt) {
            delay(1200)
            lastAutoAttempt = signature
            onLogin(id, password)
        }
    }

    if (showForgotPasswordDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showForgotPasswordDialog = false
                resetStep = 1; resetCode = ""; resetNewPassword = ""; resetMessage = null; resetIsError = false
            },
            title = { Text("Badilisha Nywila (Reset Password)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (resetMessage != null) {
                        Text(
                            resetMessage!!,
                            color = if (resetIsError) Color(0xFFB91C1C) else Color(0xFF15803D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Barua Pepe (Email)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = resetStep == 1 && !resetBusy
                    )
                    if (resetStep == 2) {
                        Text(
                            "Enter the 6-digit code we emailed to your account address.",
                            fontSize = 12.sp,
                            color = Color(0xFF475569)
                        )
                        OutlinedTextField(
                            value = resetCode,
                            onValueChange = { v -> resetCode = v.filter { it.isDigit() }.take(6) },
                            label = { Text("Reset Code") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                        OutlinedTextField(
                            value = resetNewPassword,
                            onValueChange = { resetNewPassword = it },
                            label = { Text("Nywila Mpya (New Password)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !resetBusy && when (resetStep) {
                        1 -> resetEmail.isNotBlank()
                        else -> resetCode.length == 6 && resetNewPassword.length >= 6
                    },
                    onClick = {
                        scope.launch {
                            resetBusy = true
                            try {
                                if (resetStep == 1) {
                                    val res = org.com.network.RoomifyApi.requestForgotPassword(resetEmail.trim())
                                    resetIsError = !res.success
                                    resetMessage = res.message.ifBlank { "Code sent. Check your email." }
                                    if (res.success) resetStep = 2
                                } else {
                                    val res = org.com.network.RoomifyApi.resetPassword(
                                        resetEmail.trim(), resetCode, resetNewPassword
                                    )
                                    resetIsError = !res.success
                                    resetMessage = res.message.ifBlank {
                                        if (res.success) "Nywila imebadilishwa kikamilifu!" else "Failed"
                                    }
                                    if (res.success) {
                                        showForgotPasswordDialog = false
                                        email = resetEmail.trim()
                                        password = ""
                                        resetStep = 1; resetCode = ""; resetNewPassword = ""
                                    }
                                }
                            } catch (e: Exception) {
                                resetIsError = true
                                resetMessage = e.message ?: "Failed"
                            } finally {
                                resetBusy = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text(if (resetStep == 1) "Send Code" else "Hifadhi", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showForgotPasswordDialog = false
                    resetStep = 1; resetCode = ""; resetNewPassword = ""; resetMessage = null; resetIsError = false
                }) {
                    Text("Ghairi")
                }
            }
        )
    }

    if (showPhoneOtpDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                if (!otpBusy && !loading) {
                    showPhoneOtpDialog = false
                    otpStep = 1; otpCode = ""; otpMessage = null; otpIsError = false
                }
            },
            title = { Text("Login with Phone Code", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your registered phone number to get a 6-digit login code (sent via SMS gateway, App Push, or Email).",
                        fontSize = 12.sp,
                        color = Color(0xFF475569)
                    )
                    if (otpMessage != null) {
                        Text(
                            otpMessage!!,
                            color = if (otpIsError) Color(0xFFB91C1C) else Color(0xFF15803D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = otpPhone,
                        onValueChange = { otpPhone = it },
                        label = { Text("Phone Number (e.g. 0712345678)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = otpStep == 1 && !otpBusy && !loading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    if (otpStep == 2) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { v -> otpCode = v.filter { it.isDigit() }.take(6) },
                            label = { Text("6-Digit Verification Code") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !otpBusy && !loading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                enabled = !otpBusy && !loading,
                                onClick = {
                                    otpStep = 1
                                    otpCode = ""
                                    otpMessage = null
                                    otpIsError = false
                                }
                            ) {
                                Text("Change Number", fontSize = 12.sp)
                            }
                            TextButton(
                                enabled = !otpBusy && !loading,
                                onClick = {
                                    scope.launch {
                                        otpBusy = true
                                        try {
                                            val res = org.com.network.RoomifyApi.requestPhoneLoginOtp(otpPhone.trim())
                                            otpIsError = !res.success
                                            otpMessage = res.message.ifBlank {
                                                if (res.success) "Code re-sent." else "Failed to resend code."
                                            }
                                        } catch (e: Exception) {
                                            otpIsError = true
                                            otpMessage = e.message ?: "Failed to resend code."
                                        } finally {
                                            otpBusy = false
                                        }
                                    }
                                }
                            ) {
                                Text("Resend Code", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !otpBusy && !loading && when (otpStep) {
                        1 -> otpPhone.count { it.isDigit() } >= 9
                        else -> otpCode.length == 6
                    },
                    onClick = {
                        if (otpStep == 1) {
                            scope.launch {
                                otpBusy = true
                                otpMessage = null
                                otpIsError = false
                                try {
                                    val res = org.com.network.RoomifyApi.requestPhoneLoginOtp(otpPhone.trim())
                                    otpIsError = !res.success
                                    otpMessage = res.message.ifBlank {
                                        if (res.success) "Code sent." else "Failed to send code."
                                    }
                                    if (res.success) {
                                        otpStep = 2
                                    }
                                } catch (e: Exception) {
                                    otpIsError = true
                                    otpMessage = e.message ?: "Failed to send code."
                                } finally {
                                    otpBusy = false
                                }
                            }
                        } else {
                            otpMessage = null
                            otpIsError = false
                            onPhoneOtpLogin(otpPhone.trim(), otpCode.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text(
                        text = when {
                            otpBusy || loading -> "Please wait..."
                            otpStep == 1 -> "Send Code"
                            else -> "Verify & Sign In"
                        },
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !otpBusy && !loading,
                    onClick = {
                        showPhoneOtpDialog = false
                        otpStep = 1; otpCode = ""; otpMessage = null; otpIsError = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (authState is AuthState.RequiresGoogleRoleSelection) {
        GoogleRoleSelectionDialog(
            pending = authState,
            loading = loading,
            onDismiss = onDismissGoogleRoleSelection,
            onConfirm = onGoogleRegister
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LoginColors.GradientStart,
                        LoginColors.GradientEnd
                    )
                )
            )
    ) {
        val layout = if (maxWidth < 640.dp) LoginLayout.MOBILE else LoginLayout.DESKTOP

        when (layout) {

            LoginLayout.MOBILE -> {

                MobileLoginLayout(
                    loading = loading,
                    errorMessage = errorMessage,
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    showPassword = showPassword,
                    onTogglePassword = {
                        showPassword = !showPassword
                    },
                    formValid = formValid,
                    onLogin = {
                        onLogin(
                            email.trim(),
                            password
                        )
                    },
                    onPhoneOtpClick = openPhoneOtpDialog,
                    onGoogleLogin = launchGoogleSignIn,
                    onRegisterClick = onRegisterClick,
                    onBack = onBack,
                    onGuestLogin = onGuestLogin,
                    onForgotPassword = { showForgotPasswordDialog = true }
                )
            }

            LoginLayout.TABLET,
            LoginLayout.DESKTOP -> {

                DesktopLoginLayout(
                    loading = loading,
                    errorMessage = errorMessage,
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    showPassword = showPassword,
                    onTogglePassword = {
                        showPassword = !showPassword
                    },
                    formValid = formValid,
                    onLogin = {
                        onLogin(
                            email.trim(),
                            password
                        )
                    },
                    onPhoneOtpClick = openPhoneOtpDialog,
                    onGoogleLogin = launchGoogleSignIn,
                    onRegisterClick = onRegisterClick,
                    onBack = onBack,
                    onGuestLogin = onGuestLogin,
                    onForgotPassword = { showForgotPasswordDialog = true }
                )
            }
        }
    }
}


/* ============================================================
   MOBILE LAYOUT
   ============================================================ */

@Composable
private fun MobileLoginLayout(
    loading: Boolean,
    errorMessage: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onTogglePassword: () -> Unit,
    formValid: Boolean,
    onLogin: () -> Unit,
    onPhoneOtpClick: () -> Unit,
    onGoogleLogin: () -> Unit,
    onRegisterClick: () -> Unit,
    onBack: () -> Unit,
    onGuestLogin: () -> Unit,
    onForgotPassword: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState()
            )
            .padding(
                horizontal = 16.dp,
                vertical = 24.dp
            ),
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        LoginBrand(compact = true)

        Spacer(
            modifier = Modifier.height(22.dp)
        )

        LoginFormCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            loading = loading,
            errorMessage = errorMessage,
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = onPasswordChange,
            showPassword = showPassword,
            onTogglePassword = onTogglePassword,
            formValid = formValid,
            onLogin = onLogin,
            onPhoneOtpClick = onPhoneOtpClick,
            onGoogleLogin = onGoogleLogin,
            onRegisterClick = onRegisterClick,
            onBack = onBack,
            onGuestLogin = onGuestLogin,
            onForgotPassword = onForgotPassword
        )
    }
}


/* ============================================================
   DESKTOP / WEB LAYOUT
   ============================================================ */

@Composable
private fun DesktopLoginLayout(
    loading: Boolean,
    errorMessage: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onTogglePassword: () -> Unit,
    formValid: Boolean,
    onLogin: () -> Unit,
    onPhoneOtpClick: () -> Unit,
    onGoogleLogin: () -> Unit,
    onRegisterClick: () -> Unit,
    onBack: () -> Unit,
    onGuestLogin: () -> Unit,
    onForgotPassword: () -> Unit
) {

    /*
     * ========================================================
     * DESKTOP CONTROL WIDTH
     * ========================================================
     *
     * The main card keeps its original size.
     *
     * Card:
     *     max = 440.dp
     *
     * Controls inside:
     *     width = 320.dp
     *
     * Because the parent Column uses:
     *
     *     horizontalAlignment = Alignment.CenterHorizontally
     *
     * the controls are automatically centered.
     *
     * Mobile is NOT affected.
     */

    val contentWidth = 320.dp
    val strings = LocalRoomifyStrings.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LoginColors.GradientStart,
                        LoginColors.GradientEnd
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {

        /* ====================================================
           DECORATIVE CIRCLE - TOP LEFT
           ==================================================== */

        Box(
            modifier = Modifier
                .size(200.dp)
                .offset(
                    x = (-100).dp,
                    y = (-100).dp
                )
                .alpha(0.06f)
                .background(
                    Color.White,
                    shape = CircleShape
                )
                .align(Alignment.TopStart)
        )

        /* ====================================================
           DECORATIVE CIRCLE - BOTTOM RIGHT
           ==================================================== */

        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(
                    x = 140.dp,
                    y = 140.dp
                )
                .alpha(0.06f)
                .background(
                    Color.White,
                    shape = CircleShape
                )
                .align(Alignment.BottomEnd)
        )

        /* ====================================================
           MAIN CARD
           ==================================================== */

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(
                    min = 360.dp,
                    max = 440.dp
                )
                .padding(20.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor =
                    LoginColors.Surface
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 12.dp
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp)
                    .verticalScroll(
                        rememberScrollState()
                    ),
                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {

                /* ====================================================
                   HEADER (TOGGLE & LOGO)
                   ==================================================== */

                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactAuthLanguageToggle(
                        modifier = Modifier.align(Alignment.TopEnd)
                    )

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        LoginColors.GradientStart,
                                        LoginColors.GradientEnd
                                    )
                                )
                            ),
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Icon(
                            imageVector =
                                Icons.Default.Home,
                            contentDescription =
                                "Roomify",
                            tint = Color.White,
                            modifier =
                                Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                /* ====================================================
                   TITLE
                   ==================================================== */

                Text(
                    text = strings.welcomeBack,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = LoginColors.TextDark
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text = strings.signInToAccount,
                    fontSize = 15.sp,
                    color = LoginColors.TextSecondary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
                Text(
                    text = if (isSwahili) "Wapangaji • Wamiliki\nIngia au tumia Google kwenda kwenye akaunti yako." else "Tenants • Owners\nSign in or use Google to go straight to your workspace.",
                    fontSize = 11.5.sp,
                    color = LoginColors.PlaceholderText,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(
                    modifier = Modifier.height(18.dp)
                )

                /* ====================================================
                   EMAIL
                   ==================================================== */

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(60.dp),
                    label = {
                        Text(
                            "Email or Phone Number",
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector =
                                Icons.Default.Email,
                            contentDescription =
                                null,
                            tint =
                                LoginColors.GradientStart,
                            modifier =
                                Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    enabled = !loading,
                    shape =
                        RoundedCornerShape(12.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LoginColors.TextDark,
                            unfocusedTextColor = LoginColors.TextDark,
                            focusedBorderColor = LoginColors.GradientStart,
                            focusedLabelColor = LoginColors.GradientStart,
                            unfocusedBorderColor = LoginColors.Border,
                            unfocusedLabelColor = LoginColors.TextSecondary,
                            cursorColor = LoginColors.GradientStart
                        )
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                /* ====================================================
                   PASSWORD
                   ==================================================== */

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(60.dp),
                    label = {
                        Text(
                            strings.password,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector =
                                Icons.Default.Lock,
                            contentDescription =
                                null,
                            tint =
                                LoginColors.GradientStart,
                            modifier =
                                Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {

                        IconButton(
                            onClick =
                                onTogglePassword,
                            enabled = !loading,
                            modifier =
                                Modifier.size(32.dp)
                        ) {

                            Icon(
                                imageVector =
                                    if (showPassword)
                                        Icons.Default.VisibilityOff
                                    else
                                        Icons.Default.Visibility,
                                contentDescription =
                                    if (showPassword)
                                        "Hide"
                                    else
                                        "Show",
                                tint =
                                    LoginColors.TextSecondary,
                                modifier =
                                    Modifier.size(18.dp)
                            )
                        }
                    },
                    visualTransformation =
                        if (showPassword)
                            VisualTransformation.None
                        else
                            PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (formValid && !loading) onLogin() }
                    ),
                    singleLine = true,
                    enabled = !loading,
                    shape =
                        RoundedCornerShape(12.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LoginColors.TextDark,
                            unfocusedTextColor = LoginColors.TextDark,
                            focusedBorderColor = LoginColors.GradientStart,
                            focusedLabelColor = LoginColors.GradientStart,
                            unfocusedBorderColor = LoginColors.Border,
                            unfocusedLabelColor = LoginColors.TextSecondary,
                            cursorColor = LoginColors.GradientStart
                        )
                )

                /* ====================================================
                   FORGOT PASSWORD
                   ==================================================== */

                Row(
                    modifier = Modifier
                        .width(contentWidth),
                    horizontalArrangement =
                        Arrangement.End
                ) {

                    TextButton(
                        onClick =
                            onForgotPassword,
                        enabled = !loading,
                        modifier =
                            Modifier.height(32.dp)
                    ) {

                        Text(
                            text =
                                strings.forgotPassword,
                            fontSize = 12.sp,
                            fontWeight =
                                FontWeight.SemiBold,
                            color =
                                LoginColors.GradientStart
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                /* ====================================================
                   ERROR
                   ==================================================== */

                if (errorMessage != null) {

                    ErrorMessage(
                        message = errorMessage
                    )

                    Spacer(
                        modifier =
                            Modifier.height(12.dp)
                    )
                }

                /* ====================================================
                   LOGIN BUTTON
                   ==================================================== */

                Button(
                    onClick = onLogin,
                    enabled =
                        !loading && formValid,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(48.dp),
                    shape =
                        RoundedCornerShape(12.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                LoginColors.GradientStart,
                            disabledContainerColor =
                                LoginColors.GradientStart.copy(alpha = 0.45f),
                            disabledContentColor =
                                Color.White.copy(alpha = 0.7f)
                        )
                ) {

                    if (loading) {

                        CircularProgressIndicator(
                            modifier =
                                Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )

                    } else {

                        Text(
                            text = strings.login,
                            fontSize = 14.sp,
                            fontWeight =
                                FontWeight.Bold,
                            color = Color.White,
                            letterSpacing =
                                0.8.sp
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                /* ====================================================
                   DIVIDER
                   ==================================================== */

                Row(
                    modifier = Modifier
                        .width(contentWidth),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    HorizontalDivider(
                        modifier =
                            Modifier.weight(1f),
                        color =
                            LoginColors.Border
                    )

                    Text(
                        text = strings.or,
                        fontSize = 12.sp,
                        color =
                            LoginColors.TextSecondary,
                        modifier =
                            Modifier.padding(
                                horizontal = 14.dp
                            )
                    )

                    HorizontalDivider(
                        modifier =
                            Modifier.weight(1f),
                        color =
                            LoginColors.Border
                    )
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                /* ====================================================
                   GOOGLE BUTTON
                   ==================================================== */

                OutlinedButton(
                    onClick = {
                        onGoogleLogin()
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(44.dp),
                    shape =
                        RoundedCornerShape(12.dp),
                    border =
                        BorderStroke(
                            1.dp,
                            LoginColors.Border
                        )
                ) {

                    Text(
                        text = "G",
                        fontSize = 18.sp,
                        fontWeight =
                            FontWeight.Bold,
                        color =
                            LoginColors.TextDark
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text =
                            strings.continueWithGoogle,
                        fontSize = 13.sp,
                        fontWeight =
                            FontWeight.Medium,
                        color =
                            LoginColors.TextDark
                    )
                }

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                OutlinedButton(
                    onClick = onPhoneOtpClick,
                    enabled = !loading,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(44.dp),
                    shape =
                        RoundedCornerShape(12.dp),
                    border =
                        BorderStroke(
                            1.dp,
                            LoginColors.Border
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = LoginColors.GradientStart,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Phone Code (SMS)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = LoginColors.TextDark
                    )
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                /* ====================================================
                   BOTTOM AUTH ACTIONS (SIGN UP & GUEST LINKS)
                   ==================================================== */

                Row(
                    modifier = Modifier.width(contentWidth),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
                    Text(
                        text = if (isSwahili) "Huna akaunti?" else "Don't have an account?",
                        color = LoginColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(
                        onClick = onRegisterClick,
                        enabled = !loading,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (isSwahili) "Jisajili" else "Sign Up",
                            color = LoginColors.GradientStart,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                TextButton(
                    onClick = onGuestLogin,
                    enabled = !loading,
                    modifier = Modifier.height(32.dp)
                ) {
                    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
                    Text(
                        text = if (isSwahili) "Endelea kama Mgeni" else "Continue as Guest",
                        color = LoginColors.TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                /* ====================================================
                   BACK
                   ==================================================== */

                TextButton(
                    onClick = onBack,
                    enabled = !loading,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(32.dp)
                ) {

                    Icon(
                        imageVector =
                            Icons.Default.ArrowBack,
                        contentDescription =
                            null,
                        modifier =
                            Modifier.size(14.dp),
                        tint =
                            LoginColors.TextSecondary
                    )

                    Spacer(
                        modifier = Modifier.width(4.dp)
                    )

                    Text(
                        text = strings.back,
                        fontSize = 12.sp,
                        color =
                            LoginColors.TextSecondary
                    )
                }
            }
        }
    }
}


/* ============================================================
   BRAND
   ============================================================ */

@Composable
private fun LoginBrand(
    compact: Boolean
) {
    val strings = LocalRoomifyStrings.current

    Column(
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        BrandLogo(
            size =
                if (compact)
                    64.dp
                else
                    80.dp
        )

        Spacer(
            modifier = Modifier.height(10.dp)
        )

        Text(
            text = "Roomify",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = LoginColors.White
        )

        Text(
            text = strings.findYourNextHome,
            fontSize = 12.sp,
            color = LoginColors.White70
        )
    }
}


/* ============================================================
   LOGO
   ============================================================ */

@Composable
private fun BrandLogo(
    size: androidx.compose.ui.unit.Dp
) {

    Box(
        modifier = Modifier
            .size(size)
            .clip(
                RoundedCornerShape(20.dp)
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LoginColors.GradientStart,
                        LoginColors.GradientEnd
                    )
                )
            ),
        contentAlignment =
            Alignment.Center
    ) {

        Icon(
            imageVector = Icons.Default.Home,
            contentDescription =
                "Roomify",
            tint = Color.White,
            modifier =
                Modifier.size(
                    size * 0.45f
                )
        )
    }
}


/* ============================================================
   LOGIN FORM CARD
   MOBILE ONLY
   ============================================================ */

@Composable
private fun LoginFormCard(
    modifier: Modifier,
    loading: Boolean,
    errorMessage: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onTogglePassword: () -> Unit,
    formValid: Boolean,
    onLogin: () -> Unit,
    onPhoneOtpClick: () -> Unit,
    onGoogleLogin: () -> Unit,
    onRegisterClick: () -> Unit,
    onBack: () -> Unit,
    onGuestLogin: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val strings = LocalRoomifyStrings.current

    Card(
        modifier = modifier,
        shape =
            RoundedCornerShape(24.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    LoginColors.Surface
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation =
            CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                CompactAuthLanguageToggle()
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = strings.signIn,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = LoginColors.TextDark
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            Text(
                text = strings.enterDetailsToContinue,
                fontSize = 13.sp,
                color = LoginColors.TextSecondary
            )

            Spacer(
                modifier = Modifier.height(6.dp)
            )

            val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
            Text(
                text = if (isSwahili) "Wapangaji • Wamiliki" else "Tenants • Owners",
                fontSize = 11.5.sp,
                color = LoginColors.PlaceholderText
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            /* EMAIL */

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                label = {
                    Text(
                        "Email or Phone Number",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector =
                            Icons.Default.Email,
                        contentDescription =
                            null,
                        tint =
                            LoginColors.GradientStart,
                        modifier =
                            Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                enabled = !loading,
                shape =
                    RoundedCornerShape(12.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LoginColors.TextDark,
                        unfocusedTextColor = LoginColors.TextDark,
                        focusedBorderColor = LoginColors.GradientStart,
                        focusedLabelColor = LoginColors.GradientStart,
                        unfocusedBorderColor = LoginColors.Border,
                        unfocusedLabelColor = LoginColors.TextSecondary,
                        cursorColor = LoginColors.GradientStart
                    )
            )

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            /* PASSWORD */

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                label = {
                    Text(
                        strings.password,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector =
                            Icons.Default.Lock,
                        contentDescription =
                            null,
                        tint =
                            LoginColors.GradientStart,
                        modifier =
                            Modifier.size(18.dp)
                    )
                },
                trailingIcon = {

                    IconButton(
                        onClick =
                            onTogglePassword,
                        enabled = !loading,
                        modifier =
                            Modifier.size(36.dp)
                    ) {

                        Icon(
                            imageVector =
                                if (showPassword)
                                    Icons.Default.VisibilityOff
                                else
                                    Icons.Default.Visibility,
                            contentDescription =
                                null,
                            tint =
                                LoginColors.TextSecondary,
                            modifier =
                                Modifier.size(18.dp)
                        )
                    }
                },
                visualTransformation =
                    if (showPassword)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (formValid && !loading) onLogin() }
                ),
                singleLine = true,
                enabled = !loading,
                shape =
                    RoundedCornerShape(12.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LoginColors.TextDark,
                        unfocusedTextColor = LoginColors.TextDark,
                        focusedBorderColor = LoginColors.GradientStart,
                        focusedLabelColor = LoginColors.GradientStart,
                        unfocusedBorderColor = LoginColors.Border,
                        unfocusedLabelColor = LoginColors.TextSecondary,
                        cursorColor = LoginColors.GradientStart
                    )
            )

            /* FORGOT PASSWORD */

            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.End
            ) {

                TextButton(
                    onClick =
                        onForgotPassword,
                    enabled = !loading,
                    modifier =
                        Modifier.height(30.dp)
                ) {

                    Text(
                        text = strings.forgot,
                        fontSize = 11.sp,
                        fontWeight =
                            FontWeight.SemiBold,
                        color =
                            LoginColors.GradientStart
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            /* ERROR */

            if (errorMessage != null) {

                ErrorMessage(
                    message = errorMessage
                )

                Spacer(
                    modifier = Modifier.height(10.dp)
                )
            }

            /* LOGIN */

            Button(
                onClick = onLogin,
                enabled =
                    !loading && formValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape =
                    RoundedCornerShape(12.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor =
                            LoginColors.GradientStart,
                        disabledContainerColor =
                            LoginColors.GradientStart.copy(alpha = 0.45f),
                        disabledContentColor =
                            Color.White.copy(alpha = 0.7f)
                    )
            ) {

                if (loading) {

                    CircularProgressIndicator(
                        modifier =
                            Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )

                } else {

                    Text(
                        text = strings.signIn,
                        fontSize = 14.sp,
                        fontWeight =
                            FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(14.dp)
            )

            /* DIVIDER */

            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                HorizontalDivider(
                    modifier =
                        Modifier.weight(1f),
                    color =
                        LoginColors.Border
                )

                Text(
                    text = strings.or,
                    fontSize = 11.sp,
                    color =
                        LoginColors.TextSecondary,
                    modifier =
                        Modifier.padding(
                            horizontal = 12.dp
                        )
                )

                HorizontalDivider(
                    modifier =
                        Modifier.weight(1f),
                    color =
                        LoginColors.Border
                )
            }

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            /* GOOGLE */

            OutlinedButton(
                onClick = {
                    onGoogleLogin()
                },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape =
                    RoundedCornerShape(12.dp),
                border =
                    BorderStroke(
                        1.dp,
                        LoginColors.Border
                    )
            ) {

                Text(
                    text = "G",
                    fontSize = 16.sp,
                    fontWeight =
                        FontWeight.Bold,
                    color =
                        LoginColors.TextDark
                )

                Spacer(
                    modifier = Modifier.width(8.dp)
                )

                Text(
                    text = "Google",
                    fontSize = 13.sp,
                    fontWeight =
                        FontWeight.Medium,
                    color =
                        LoginColors.TextDark
                )
            }

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            OutlinedButton(
                onClick = onPhoneOtpClick,
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LoginColors.Border)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = LoginColors.GradientStart,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Phone Code (SMS)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = LoginColors.TextDark
                )
            }

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            /* BOTTOM AUTH ACTIONS (SIGN UP & GUEST LINKS) */

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
                Text(
                    text = if (isSwahili) "Huna akaunti?" else "Don't have an account?",
                    color = LoginColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                TextButton(
                    onClick = onRegisterClick,
                    enabled = !loading,
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (isSwahili) "Jisajili" else "Sign Up",
                        color = LoginColors.GradientStart,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            TextButton(
                onClick = onGuestLogin,
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
            ) {
                val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
                Text(
                    text = if (isSwahili) "Endelea kama Mgeni" else "Continue as Guest",
                    color = LoginColors.TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            /* BACK */

            TextButton(
                onClick = onBack,
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            ) {

                Icon(
                    imageVector =
                        Icons.Default.ArrowBack,
                    contentDescription =
                        null,
                    modifier =
                        Modifier.size(14.dp),
                    tint =
                        LoginColors.TextSecondary
                )

                Spacer(
                    modifier = Modifier.width(4.dp)
                )

                Text(
                    text = strings.back,
                    fontSize = 12.sp,
                    color =
                        LoginColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun AuthModalDialog(
    onDismiss: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegisterClick: () -> Unit,
    onGoogleLogin: () -> Unit = {}
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sign In to Roomify",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var showPassword by remember { mutableStateOf(false) }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email or Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFF64748B)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { onLogin(email.trim(), password) },
                    enabled = email.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF142170))
                ) {
                    Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onRegisterClick) {
                        Text("Create Account", color = Color(0xFF142170), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    TextButton(onClick = onGoogleLogin) {
                        Text("Continue with Google", color = Color(0xFF475569), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}


/* ============================================================
   ERROR
   ============================================================ */

@Composable
private fun ErrorMessage(
    message: String
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .clip(
                RoundedCornerShape(8.dp)
            )
            .background(
                LoginColors.ErrorBackground
            )
            .padding(10.dp),
        verticalAlignment =
            Alignment.Top
    ) {

        Text(
            text = "!",
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(
                    LoginColors.Error
                        .copy(alpha = 0.12f)
                )
                .padding(top = 1.dp),
            color = LoginColors.Error,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(
            modifier = Modifier.width(6.dp)
        )

        Text(
            text = message,
            color = LoginColors.Error,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}
