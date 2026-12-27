package org.com.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.com.auth.AuthState
import org.com.auth.rememberGoogleSignInLauncher
import org.com.i18n.LocalRoomifyStrings
import org.com.model.GoogleRegisterRequest
import org.com.model.RegisterRequest
import org.com.ui.AppColors
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.components.LocationPickerModal


/* ============================================================
   AUTH CONTEXT (ROOMS VS FURNITURE MARKET)
   ============================================================ */

enum class AuthContext {
    ROOMS,
    MARKET
}

/* ============================================================
   ROOMIFY COLORS - HIGH CONTRAST & CLEAR READABILITY
   ============================================================ */

private object RegisterColors {
    val GradientStart = AppColors.SplashGradientStart   // #1A237E
    val GradientEnd = AppColors.SplashGradientEnd       // #3949AB

    val White = Color(0xFFFFFFFF)
    val Surface = Color.White
    
    // High contrast text colors
    val TextDark = Color(0xFF111827)       // Very crisp dark grey/black
    val TextSecondary = Color(0xFF374151)  // Dark slate (high contrast, 7:1)
    val PlaceholderText = Color(0xFF4B5563)// High readability grey placeholder
    val Border = Color(0xFF6B7280)         // Visible border

    val Error = Color(0xFFDC2626)
    val ErrorBackground = Color(0xFFFEF2F2)
    val ChipBackground = Color(0xFFF3F4F6)

    val InfoBackground = Color(0xFFEEF2FF)
    val InfoText = Color(0xFF1A237E)
}


/* ============================================================
   REGISTER SCREEN
   ============================================================ */

@Composable
fun RegisterScreen(
    authState: AuthState,
    context: AuthContext = AuthContext.ROOMS,
    initialRole: String? = null,
    onRegister: (RegisterRequest) -> Unit,
    onGoogleRegister: (GoogleRegisterRequest) -> Unit,
    onGoogleLogin: (String, String?) -> Unit = { _, _ -> },
    onDismissGoogleRoleSelection: () -> Unit = {},
    onLoginClick: () -> Unit,
    onBack: () -> Unit
) {

    val defaultRole = initialRole ?: when (context) {
        AuthContext.ROOMS -> "tenant"
        AuthContext.MARKET -> "furniture_seller"
    }

    var selectedRole by remember(context, initialRole) { mutableStateOf(defaultRole) }

    androidx.compose.runtime.LaunchedEffect(context, initialRole) {
        if (context == AuthContext.ROOMS && selectedRole != "tenant" && selectedRole != "owner") {
            selectedRole = "tenant"
        } else if (context == AuthContext.MARKET && selectedRole != "furniture_seller" && selectedRole != "fundi") {
            selectedRole = initialRole ?: "furniture_seller"
        }
    }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    // Common Identity Field
    var nidaNumber by remember { mutableStateOf("") }

    // Owner fields (Mtendaji / Mwenyekiti wa Mtaa)
    var businessName by remember { mutableStateOf("") }
    var localAuthorityName by remember { mutableStateOf("") }
    var localAuthorityPhone by remember { mutableStateOf("") }
    var localAuthorityArea by remember { mutableStateOf("") }
    var localAuthorityVillage by remember { mutableStateOf("") }
    var localAuthorityWard by remember { mutableStateOf("") }
    var localAuthorityDistrict by remember { mutableStateOf("") }
    var localAuthorityRegion by remember { mutableStateOf("") }

    // Dalali & Map location fields
    var licenseNumber by remember { mutableStateOf("") }
    var locationArea by remember { mutableStateOf("") }
    var selectedLatitude by remember { mutableStateOf<Double?>(null) }
    var selectedLongitude by remember { mutableStateOf<Double?>(null) }
    var selectedMapAddress by remember { mutableStateOf("") }
    var showLocationPicker by remember { mutableStateOf(false) }

    val loading = authState is AuthState.Loading
    var googleSignInError by remember { mutableStateOf<String?>(null) }
    val googleSignInLauncher = rememberGoogleSignInLauncher()
    val errorMessage = googleSignInError ?: (authState as? AuthState.Error)?.message

    val passwordsMatch = password == confirmPassword

    val basicFieldsValid = name.isNotBlank() &&
            email.isNotBlank() &&
            phone.isNotBlank() &&
            password.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            passwordsMatch

    val roleFieldsValid = when (selectedRole) {
        "tenant" -> true
        "furniture_seller", "fundi" -> businessName.isNotBlank()
        "owner" -> businessName.isNotBlank() &&
                nidaNumber.isNotBlank() &&
                localAuthorityName.isNotBlank() &&
                localAuthorityPhone.isNotBlank() &&
                localAuthorityArea.isNotBlank() &&
                localAuthorityVillage.isNotBlank()
        else -> false
    }

    val formValid = basicFieldsValid && roleFieldsValid

    if (authState is AuthState.RequiresGoogleRoleSelection) {
        GoogleRoleSelectionDialog(
            pending = authState,
            loading = loading,
            authContext = context,
            initialPhone = phone,
            initialBusinessName = businessName,
            initialNidaNumber = nidaNumber,
            initialLocalAuthorityName = localAuthorityName,
            initialLocalAuthorityPhone = localAuthorityPhone,
            initialLocalAuthorityArea = localAuthorityArea,
            initialLocalAuthorityVillage = localAuthorityVillage,
            initialLocalAuthorityWard = localAuthorityWard,
            initialLocalAuthorityDistrict = localAuthorityDistrict,
            initialLocalAuthorityRegion = localAuthorityRegion,
            initialLocationArea = locationArea,
            initialLatitude = selectedLatitude,
            initialLongitude = selectedLongitude,
            initialMapAddress = selectedMapAddress,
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
                        RegisterColors.GradientStart,
                        RegisterColors.GradientEnd
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 460.dp
        val outerPadding = if (isCompact) 12.dp else 20.dp
        val innerPadding = if (isCompact) 18.dp else 32.dp
        val cardWidth = maxWidth.coerceAtMost(440.dp)
        val contentWidth = (cardWidth - outerPadding * 2 - innerPadding * 2).coerceIn(220.dp, 360.dp)

        // Decorative circles
        Box(
            modifier = Modifier
                .size(200.dp)
                .offset(x = (-100).dp, y = (-100).dp)
                .alpha(0.06f)
                .background(Color.White, shape = CircleShape)
                .align(Alignment.TopStart)
        )

        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = 140.dp, y = 140.dp)
                .alpha(0.06f)
                .background(Color.White, shape = CircleShape)
                .align(Alignment.BottomEnd)
        )

        // Main Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(outerPadding),
            shape = RoundedCornerShape(if (isCompact) 20.dp else 24.dp),
            colors = CardDefaults.cardColors(
                containerColor = RegisterColors.Surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 12.dp
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // Logo
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    RegisterColors.GradientStart,
                                    RegisterColors.GradientEnd
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (context == AuthContext.MARKET) Icons.Default.Storefront else Icons.Default.Home,
                        contentDescription = if (context == AuthContext.MARKET) "Roomify Market" else "Roomify",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Title
                Text(
                    text = "Create Account",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterColors.TextDark
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (context == AuthContext.MARKET) "Register your shop or craft on Roomify Market" else "Sign up to get started",
                    fontSize = 14.sp,
                    color = RegisterColors.TextSecondary,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // NAME
                RegisterTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Full Name",
                    icon = Icons.Default.Person,
                    enabled = !loading,
                    contentWidth = contentWidth
                )

                Spacer(modifier = Modifier.height(12.dp))

                // EMAIL
                RegisterTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Email Address",
                    icon = Icons.Default.Email,
                    enabled = !loading,
                    contentWidth = contentWidth
                )

                Spacer(modifier = Modifier.height(12.dp))

                // PHONE
                RegisterTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = "Phone Number",
                    icon = Icons.Default.Phone,
                    enabled = !loading,
                    contentWidth = contentWidth
                )

                Spacer(modifier = Modifier.height(12.dp))

                // PASSWORD
                RegisterPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Password",
                    visible = showPassword,
                    onToggle = { showPassword = !showPassword },
                    enabled = !loading,
                    contentWidth = contentWidth
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Password Strength
                AnimatedVisibility(
                    visible = password.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    PasswordStrengthIndicator(
                        password = password,
                        contentWidth = contentWidth
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // CONFIRM PASSWORD
                RegisterPasswordField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = "Confirm Password",
                    visible = showConfirmPassword,
                    onToggle = { showConfirmPassword = !showConfirmPassword },
                    enabled = !loading,
                    contentWidth = contentWidth
                )

                // Password error
                AnimatedVisibility(
                    visible = confirmPassword.isNotBlank() && !passwordsMatch,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .width(contentWidth)
                            .padding(top = 6.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = RegisterColors.Error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Passwords do not match",
                            color = RegisterColors.Error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ROLE LABEL
                Text(
                    text = "Sign up as",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterColors.TextDark,
                    modifier = Modifier
                        .width(contentWidth)
                        .padding(start = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ROLE CHIPS (Filtered by AuthContext)
                Column(
                    modifier = Modifier.width(contentWidth),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (context == AuthContext.ROOMS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RegisterRoleChip(
                                label = "Tenant",
                                icon = Icons.Default.Person,
                                isSelected = selectedRole == "tenant",
                                onClick = { selectedRole = "tenant" },
                                modifier = Modifier.weight(1f)
                            )

                            RegisterRoleChip(
                                label = "Owner",
                                icon = Icons.Default.Business,
                                isSelected = selectedRole == "owner",
                                onClick = { selectedRole = "owner" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RegisterRoleChip(
                                label = "Seller",
                                icon = Icons.Default.Storefront,
                                isSelected = selectedRole == "furniture_seller",
                                onClick = { selectedRole = "furniture_seller" },
                                modifier = Modifier.weight(1f)
                            )

                            RegisterRoleChip(
                                label = "Fundi",
                                icon = Icons.Default.Build,
                                isSelected = selectedRole == "fundi",
                                onClick = { selectedRole = "fundi" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Role-specific fields
                AnimatedVisibility(
                    visible = selectedRole == "tenant",
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                    exit = fadeOut()
                ) {
                    RoleWelcomeCard(
                        icon = Icons.Default.Home,
                        title = "Tenant Account",
                        description = "Find rooms, apartments and comfortable places to stay.",
                        contentWidth = contentWidth
                    )
                }

                AnimatedVisibility(
                    visible = selectedRole == "furniture_seller",
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                    exit = fadeOut()
                ) {
                    FurnitureSellerDetailsSection(
                        businessName = businessName,
                        onBusinessNameChange = { businessName = it },
                        locationArea = locationArea,
                        selectedLatitude = selectedLatitude,
                        selectedLongitude = selectedLongitude,
                        onOpenMapPicker = { showLocationPicker = true },
                        loading = loading,
                        contentWidth = contentWidth
                    )
                }

                AnimatedVisibility(
                    visible = selectedRole == "fundi",
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                    exit = fadeOut()
                ) {
                    FundiDetailsSection(
                        businessName = businessName,
                        onBusinessNameChange = { businessName = it },
                        locationArea = locationArea,
                        selectedLatitude = selectedLatitude,
                        selectedLongitude = selectedLongitude,
                        onOpenMapPicker = { showLocationPicker = true },
                        loading = loading,
                        contentWidth = contentWidth
                    )
                }

                AnimatedVisibility(
                    visible = selectedRole == "owner",
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                    exit = fadeOut()
                ) {
                    OwnerDetailsSection(
                        businessName = businessName,
                        onBusinessNameChange = { businessName = it },
                        phone = phone,
                        onPhoneChange = { phone = it },
                        nidaNumber = nidaNumber,
                        onNidaNumberChange = { nidaNumber = it },
                        licenseNumber = licenseNumber,
                        onLicenseNumberChange = { licenseNumber = it },
                        localAuthorityName = localAuthorityName,
                        onLocalAuthorityNameChange = { localAuthorityName = it },
                        localAuthorityPhone = localAuthorityPhone,
                        onLocalAuthorityPhoneChange = { localAuthorityPhone = it },
                        localAuthorityArea = localAuthorityArea,
                        localAuthorityVillage = localAuthorityVillage,
                        localAuthorityWard = localAuthorityWard,
                        localAuthorityDistrict = localAuthorityDistrict,
                        localAuthorityRegion = localAuthorityRegion,
                        selectedLatitude = selectedLatitude,
                        selectedLongitude = selectedLongitude,
                        selectedMapAddress = selectedMapAddress,
                        onOpenMapPicker = { showLocationPicker = true },
                        loading = loading,
                        contentWidth = contentWidth
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Error Message
                if (errorMessage != null) {
                    ErrorMessageRegister(
                        message = errorMessage,
                        contentWidth = contentWidth
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // REGISTER BUTTON
                Button(
                    onClick = {
                        val request = when (selectedRole) {
                            "tenant" -> RegisterRequest.createTenant(
                                name = name.trim(),
                                email = email.trim(),
                                password = password,
                                phone = phone.trim()
                            )
                            "furniture_seller" -> RegisterRequest.createFurnitureSeller(
                                name = name.trim(),
                                email = email.trim(),
                                password = password,
                                phone = phone.trim(),
                                businessName = businessName.trim(),
                                locationArea = locationArea.trim(),
                                latitude = selectedLatitude,
                                longitude = selectedLongitude
                            )
                            "fundi" -> RegisterRequest.createFundi(
                                name = name.trim(),
                                email = email.trim(),
                                password = password,
                                phone = phone.trim(),
                                businessName = businessName.trim(),
                                locationArea = locationArea.trim(),
                                latitude = selectedLatitude,
                                longitude = selectedLongitude
                            )
                            "owner" -> RegisterRequest.createOwner(
                                name = name.trim(),
                                email = email.trim(),
                                password = password,
                                businessName = businessName.trim(),
                                phone = phone.trim(),
                                nidaNumber = nidaNumber.trim(),
                                localAuthorityName = localAuthorityName.trim(),
                                localAuthorityPhone = localAuthorityPhone.trim(),
                                localAuthorityArea = localAuthorityArea.trim(),
                                localAuthorityVillage = localAuthorityVillage.trim(),
                                localAuthorityWard = localAuthorityWard.trim(),
                                localAuthorityDistrict = localAuthorityDistrict.trim(),
                                localAuthorityRegion = localAuthorityRegion.trim(),
                                licenseNumber = licenseNumber.trim(),
                                latitude = selectedLatitude,
                                longitude = selectedLongitude
                            )
                            else -> RegisterRequest.createTenant(
                                name = name.trim(),
                                email = email.trim(),
                                password = password,
                                phone = phone.trim()
                            )
                        }
                        onRegister(request)
                    },
                    enabled = !loading && formValid,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RegisterColors.GradientStart,
                        disabledContainerColor = RegisterColors.Border
                    )
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "SIGN UP",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // DIVIDER
                Row(
                    modifier = Modifier.width(contentWidth),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = RegisterColors.Border
                    )
                    Text(
                        text = "OR",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RegisterColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = RegisterColors.Border
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // GOOGLE BUTTON
                val googleSectionError = googleSignInError ?: (authState as? AuthState.Error)?.message
                if (googleSectionError != null) {
                    ErrorMessageRegister(
                        message = googleSectionError,
                        contentWidth = contentWidth
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = {
                        googleSignInError = null
                        googleSignInLauncher.launchGoogleSignIn { idToken ->
                            if (idToken.isNullOrBlank()) {
                                googleSignInError = "Google sign-in was cancelled or could not be started."
                            } else if (phone.isNotBlank() && roleFieldsValid) {
                                onGoogleRegister(
                                    GoogleRegisterRequest(
                                        idToken = idToken,
                                        role = selectedRole,
                                        phone = phone.trim(),
                                        nidaNumber = nidaNumber.trim().ifBlank { null },
                                        businessName = businessName.trim().ifBlank { null },
                                        localAuthorityName = localAuthorityName.trim().ifBlank { null },
                                        localAuthorityPhone = localAuthorityPhone.trim().ifBlank { null },
                                        localAuthorityArea = localAuthorityArea.trim().ifBlank { null },
                                        localAuthorityVillage = localAuthorityVillage.trim().ifBlank { null },
                                        localAuthorityWard = localAuthorityWard.trim().ifBlank { null },
                                        localAuthorityDistrict = localAuthorityDistrict.trim().ifBlank { null },
                                        localAuthorityRegion = localAuthorityRegion.trim().ifBlank { null },
                                        licenseNumber = licenseNumber.trim().ifBlank { null },
                                        locationArea = locationArea.trim().ifBlank { null },
                                        latitude = selectedLatitude,
                                        longitude = selectedLongitude
                                    )
                                )
                            } else {
                                onGoogleLogin(idToken, selectedRole)
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RegisterColors.Border)
                ) {
                    Text(
                        text = "G",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RegisterColors.TextDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val googleRoleLabel = when (selectedRole) {
                        "owner" -> "Owner"
                        "furniture_seller" -> "Seller"
                        "fundi" -> "Fundi"
                        else -> "Tenant"
                    }
                    Text(
                        text = "Continue with Google as $googleRoleLabel",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = RegisterColors.TextDark
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // LOGIN LINK
                Row(
                    modifier = Modifier.width(contentWidth),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account?",
                        color = RegisterColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(
                        onClick = onLoginClick,
                        enabled = !loading,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "Login",
                            color = RegisterColors.GradientStart,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // BACK
                TextButton(
                    onClick = onBack,
                    enabled = !loading,
                    modifier = Modifier
                        .width(contentWidth)
                        .height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = RegisterColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Back",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RegisterColors.TextSecondary
                    )
                }
            }
        }
    }

    // Loading Overlay
    AnimatedVisibility(
        visible = loading,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 260.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 15.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = RegisterColors.GradientStart,
                        strokeWidth = 4.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Creating your account...",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RegisterColors.TextDark
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Please wait",
                        fontSize = 12.sp,
                        color = RegisterColors.TextSecondary
                    )
                }
            }
        }
    }

    if (showLocationPicker) {
        LocationPickerModal(
            currentLat = selectedLatitude?.toString(),
            currentLng = selectedLongitude?.toString(),
            initialSearch = selectedMapAddress.ifBlank {
                listOf(localAuthorityArea, localAuthorityDistrict, localAuthorityRegion, locationArea)
                    .firstOrNull { it.isNotBlank() }
            },
            onConfirmed = { result ->
                val resolved = PlaceSuggestionEngine.resolveLocationDetails(result)
                selectedLatitude = resolved.latitude
                selectedLongitude = resolved.longitude
                selectedMapAddress = resolved.displayAddress
                if (selectedRole == "furniture_seller" || selectedRole == "fundi") {
                    locationArea = resolved.displayAddress
                } else {
                    localAuthorityArea = resolved.area
                    localAuthorityVillage = resolved.villageOrStreet
                    localAuthorityWard = resolved.ward
                    localAuthorityDistrict = resolved.district
                    localAuthorityRegion = resolved.region
                    locationArea = resolved.displayAddress
                }
                showLocationPicker = false
            },
            onDismiss = { showLocationPicker = false }
        )
    }
}


// ============================================================
// COMPONENTS - HIGH CONTRAST & READABILITY
// ============================================================

@Composable
private fun RegisterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    enabled: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .width(contentWidth)
            .height(60.dp),
        placeholder = {
            Text(
                text = placeholder,
                color = RegisterColors.PlaceholderText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RegisterColors.GradientStart,
                modifier = Modifier.size(18.dp)
            )
        },
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = RegisterColors.TextDark,
            unfocusedTextColor = RegisterColors.TextDark,
            focusedBorderColor = RegisterColors.GradientStart,
            focusedLabelColor = RegisterColors.GradientStart,
            unfocusedBorderColor = RegisterColors.Border,
            unfocusedLabelColor = RegisterColors.TextSecondary,
            cursorColor = RegisterColors.GradientStart
        )
    )
}


@Composable
private fun RegisterPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visible: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .width(contentWidth)
            .height(60.dp),
        placeholder = {
            Text(
                text = placeholder,
                color = RegisterColors.PlaceholderText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = RegisterColors.GradientStart,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            IconButton(
                onClick = onToggle,
                enabled = enabled,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide" else "Show",
                    tint = RegisterColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = RegisterColors.TextDark,
            unfocusedTextColor = RegisterColors.TextDark,
            focusedBorderColor = RegisterColors.GradientStart,
            focusedLabelColor = RegisterColors.GradientStart,
            unfocusedBorderColor = RegisterColors.Border,
            unfocusedLabelColor = RegisterColors.TextSecondary,
            cursorColor = RegisterColors.GradientStart
        )
    )
}


@Composable
private fun RegisterRoleChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier.height(38.dp),
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
        },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = RegisterColors.ChipBackground,
            labelColor = RegisterColors.TextDark,
            iconColor = RegisterColors.TextDark,
            selectedContainerColor = RegisterColors.GradientStart.copy(alpha = 0.16f),
            selectedLabelColor = RegisterColors.GradientStart,
            selectedLeadingIconColor = RegisterColors.GradientStart
        )
    )
}


@Composable
private fun PasswordStrengthIndicator(
    password: String,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    val strength = when {
        password.length < 6 -> 0.25f
        password.length < 8 -> 0.50f
        password.any { it.isDigit() } && password.any { it.isUpperCase() } && password.length >= 8 -> 1f
        else -> 0.75f
    }

    val label = when {
        strength <= 0.25f -> "Weak"
        strength <= 0.50f -> "Fair"
        strength <= 0.75f -> "Good"
        else -> "Strong"
    }

    Column(
        modifier = Modifier
            .width(contentWidth)
            .padding(top = 4.dp, start = 4.dp, end = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Password strength",
                fontSize = 11.sp,
                color = RegisterColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = RegisterColors.GradientStart
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { strength },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = RegisterColors.GradientStart,
            trackColor = RegisterColors.Border
        )
    }
}


@Composable
private fun RoleWelcomeCard(
    icon: ImageVector,
    title: String,
    description: String,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Card(
        modifier = Modifier
            .width(contentWidth)
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = RegisterColors.InfoBackground
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RegisterColors.GradientStart.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RegisterColors.GradientStart,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterColors.InfoText
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = RegisterColors.TextSecondary
                )
            }
        }
    }
}


@Composable
private fun FurnitureSellerDetailsSection(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    locationArea: String,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    onOpenMapPicker: () -> Unit,
    loading: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier.width(contentWidth),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RoleWelcomeCard(
            icon = Icons.Default.Storefront,
            title = "Official Furniture & Shop Seller",
            description = "Open your official seller dashboard to manage your shop, inventory, pricing, boosts & buyer inquiries.",
            contentWidth = contentWidth
        )
        RegisterTextField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            placeholder = "Shop / Business Name *",
            icon = Icons.Default.Storefront,
            enabled = !loading,
            contentWidth = contentWidth
        )
        MapLocationPickerCard(
            title = "Business Map Location (Optional)",
            emptyHint = "Pin your shop or showroom location on the map.",
            selectedAddress = locationArea,
            area = locationArea,
            village = "",
            ward = "",
            district = "",
            region = "",
            latitude = selectedLatitude,
            longitude = selectedLongitude,
            enabled = !loading,
            onPickLocation = onOpenMapPicker,
            contentWidth = contentWidth
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundiDetailsSection(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    locationArea: String,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    onOpenMapPicker: () -> Unit,
    loading: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    val trades = listOf(
        "Fundi Umeme",
        "Fundi Bomba",
        "Fundi Mbao",
        "Paka Rangi",
        "Mapambo / Decor",
        "AC & Fridge"
    )
    Column(
        modifier = Modifier.width(contentWidth),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RoleWelcomeCard(
            icon = Icons.Default.Build,
            title = "Official Fundi & Service Assistant",
            description = "Get your dedicated Fundi workspace to manage services, rate cards, Market Map visibility, and direct client chats.",
            contentWidth = contentWidth
        )
        Text(
            text = "Select Trade / Service Specialty",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = RegisterColors.TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            trades.forEach { trade ->
                val isSelected = businessName.contains(trade, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onBusinessNameChange(trade) },
                    label = { Text(trade, fontSize = 11.sp) }
                )
            }
        }
        RegisterTextField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            placeholder = "Service Specialty / Workshop Name *",
            icon = Icons.Default.Build,
            enabled = !loading,
            contentWidth = contentWidth
        )
        MapLocationPickerCard(
            title = "Service Coverage Location (Optional)",
            emptyHint = "Pin your base area on the map so nearby clients can find and message you.",
            selectedAddress = locationArea,
            area = locationArea,
            village = "",
            ward = "",
            district = "",
            region = "",
            latitude = selectedLatitude,
            longitude = selectedLongitude,
            enabled = !loading,
            onPickLocation = onOpenMapPicker,
            contentWidth = contentWidth
        )
    }
}

@Composable
private fun OwnerDetailsSection(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    nidaNumber: String,
    onNidaNumberChange: (String) -> Unit,
    licenseNumber: String,
    onLicenseNumberChange: (String) -> Unit,
    localAuthorityName: String,
    onLocalAuthorityNameChange: (String) -> Unit,
    localAuthorityPhone: String,
    onLocalAuthorityPhoneChange: (String) -> Unit,
    localAuthorityArea: String,
    localAuthorityVillage: String,
    localAuthorityWard: String,
    localAuthorityDistrict: String,
    localAuthorityRegion: String,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    selectedMapAddress: String,
    onOpenMapPicker: () -> Unit,
    loading: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier.width(contentWidth)
    ) {
        // Business Name
        RegisterTextField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            placeholder = "Business / Company Name",
            icon = Icons.Default.Business,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Phone
        RegisterTextField(
            value = phone,
            onValueChange = onPhoneChange,
            placeholder = "Owner Phone Number",
            icon = Icons.Default.Phone,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        // NIDA Number
        RegisterTextField(
            value = nidaNumber,
            onValueChange = onNidaNumberChange,
            placeholder = "NIDA Number",
            icon = Icons.Default.Badge,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Licence Number (optional)
        RegisterTextField(
            value = licenseNumber,
            onValueChange = onLicenseNumberChange,
            placeholder = "Licence Number (optional)",
            icon = Icons.Default.Badge,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(16.dp))

        LocalAuthorityVerificationCard(
            subtitle = "Property location verification",
            localAuthorityName = localAuthorityName,
            onLocalAuthorityNameChange = onLocalAuthorityNameChange,
            localAuthorityPhone = localAuthorityPhone,
            onLocalAuthorityPhoneChange = onLocalAuthorityPhoneChange,
            localAuthorityArea = localAuthorityArea,
            localAuthorityVillage = localAuthorityVillage,
            localAuthorityWard = localAuthorityWard,
            localAuthorityDistrict = localAuthorityDistrict,
            localAuthorityRegion = localAuthorityRegion,
            selectedLatitude = selectedLatitude,
            selectedLongitude = selectedLongitude,
            selectedMapAddress = selectedMapAddress,
            onOpenMapPicker = onOpenMapPicker,
            loading = loading,
            contentWidth = contentWidth
        )
    }
}

@Composable
private fun LocalAuthorityVerificationCard(
    subtitle: String,
    localAuthorityName: String,
    onLocalAuthorityNameChange: (String) -> Unit,
    localAuthorityPhone: String,
    onLocalAuthorityPhoneChange: (String) -> Unit,
    localAuthorityArea: String,
    localAuthorityVillage: String,
    localAuthorityWard: String,
    localAuthorityDistrict: String,
    localAuthorityRegion: String,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    selectedMapAddress: String,
    onOpenMapPicker: () -> Unit,
    loading: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Card(
        modifier = Modifier
            .width(contentWidth)
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = RegisterColors.InfoBackground
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = "Mtendaji/Mwenyekiti wa Mtaa Details",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = RegisterColors.InfoText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = RegisterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            RegisterTextField(
                value = localAuthorityName,
                onValueChange = onLocalAuthorityNameChange,
                placeholder = "Full Name",
                icon = Icons.Default.Person,
                enabled = !loading,
                contentWidth = contentWidth
            )
            Spacer(modifier = Modifier.height(8.dp))

            RegisterTextField(
                value = localAuthorityPhone,
                onValueChange = onLocalAuthorityPhoneChange,
                placeholder = "Phone Number",
                icon = Icons.Default.ContactPhone,
                enabled = !loading,
                contentWidth = contentWidth
            )
            Spacer(modifier = Modifier.height(10.dp))

            MapLocationPickerCard(
                title = "Location on Map *",
                emptyHint = "Select property / Mtaa location on the map to auto-fill area, street, ward, district & region.",
                selectedAddress = selectedMapAddress.ifBlank {
                    listOf(localAuthorityArea, localAuthorityDistrict, localAuthorityRegion)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                },
                area = localAuthorityArea,
                village = localAuthorityVillage,
                ward = localAuthorityWard,
                district = localAuthorityDistrict,
                region = localAuthorityRegion,
                latitude = selectedLatitude,
                longitude = selectedLongitude,
                enabled = !loading,
                onPickLocation = onOpenMapPicker,
                contentWidth = contentWidth
            )
        }
    }
}

@Composable
private fun MapLocationPickerCard(
    title: String,
    emptyHint: String,
    selectedAddress: String,
    area: String,
    village: String,
    ward: String,
    district: String,
    region: String,
    latitude: Double?,
    longitude: Double?,
    enabled: Boolean,
    onPickLocation: () -> Unit,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    val hasLocation = selectedAddress.isNotBlank() || (area.isNotBlank() && village.isNotBlank())

    Surface(
        modifier = Modifier.width(contentWidth),
        shape = RoundedCornerShape(12.dp),
        color = if (hasLocation) Color(0xFFECFDF5) else Color.White,
        border = BorderStroke(
            1.dp,
            if (hasLocation) Color(0xFF34D399) else RegisterColors.Border
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (hasLocation) Icons.Default.CheckCircle else Icons.Default.Map,
                    contentDescription = null,
                    tint = if (hasLocation) Color(0xFF059669) else RegisterColors.GradientStart,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasLocation) Color(0xFF065F46) else RegisterColors.TextDark
                )
            }

            if (hasLocation) {
                Text(
                    text = selectedAddress.ifBlank { area },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF064E3B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val summaryParts = listOfNotNull(
                    area.takeIf { it.isNotBlank() }?.let { "Area: $it" },
                    village.takeIf { it.isNotBlank() }?.let { "Street: $it" },
                    ward.takeIf { it.isNotBlank() }?.let { "Ward: $it" },
                    district.takeIf { it.isNotBlank() }?.let { "District: $it" },
                    region.takeIf { it.isNotBlank() }?.let { "Region: $it" }
                )
                if (summaryParts.isNotEmpty()) {
                    Text(
                        text = summaryParts.joinToString(" • "),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = Color(0xFF047857)
                    )
                }

                if (latitude != null && longitude != null) {
                    val shortLat = ((latitude * 10000.0).roundToInt() / 10000.0)
                    val shortLng = ((longitude * 10000.0).roundToInt() / 10000.0)
                    Text(
                        text = "GPS: $shortLat, $shortLng",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF059669)
                    )
                }
            } else {
                Text(
                    text = emptyHint,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = RegisterColors.TextSecondary
                )
            }

            OutlinedButton(
                onClick = onPickLocation,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RegisterColors.GradientStart)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = RegisterColors.GradientStart,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasLocation) "Change Map Location" else "Pick Location on Map",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegisterColors.GradientStart
                )
            }
        }
    }
}

@Composable
private fun DalaliDetailsSection(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    nidaNumber: String,
    onNidaNumberChange: (String) -> Unit,
    locationArea: String,
    licenseNumber: String,
    onLicenseNumberChange: (String) -> Unit,
    localAuthorityName: String,
    onLocalAuthorityNameChange: (String) -> Unit,
    localAuthorityPhone: String,
    onLocalAuthorityPhoneChange: (String) -> Unit,
    localAuthorityArea: String,
    localAuthorityVillage: String,
    localAuthorityWard: String,
    localAuthorityDistrict: String,
    localAuthorityRegion: String,
    selectedLatitude: Double?,
    selectedLongitude: Double?,
    selectedMapAddress: String,
    onOpenMapPicker: () -> Unit,
    loading: Boolean,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier.width(contentWidth)
    ) {
        RegisterTextField(
            value = phone,
            onValueChange = onPhoneChange,
            placeholder = "Phone Number",
            icon = Icons.Default.Phone,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        // NIDA Number
        RegisterTextField(
            value = nidaNumber,
            onValueChange = onNidaNumberChange,
            placeholder = "NIDA Number",
            icon = Icons.Default.Badge,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        RegisterTextField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            placeholder = "Agency / Business Name",
            icon = Icons.Default.Business,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Licence Number (optional)
        RegisterTextField(
            value = licenseNumber,
            onValueChange = onLicenseNumberChange,
            placeholder = "Licence Number (optional)",
            icon = Icons.Default.Badge,
            enabled = !loading,
            contentWidth = contentWidth
        )
        Spacer(modifier = Modifier.height(16.dp))

        LocalAuthorityVerificationCard(
            subtitle = "Agent location verification",
            localAuthorityName = localAuthorityName,
            onLocalAuthorityNameChange = onLocalAuthorityNameChange,
            localAuthorityPhone = localAuthorityPhone,
            onLocalAuthorityPhoneChange = onLocalAuthorityPhoneChange,
            localAuthorityArea = localAuthorityArea,
            localAuthorityVillage = localAuthorityVillage,
            localAuthorityWard = localAuthorityWard,
            localAuthorityDistrict = localAuthorityDistrict,
            localAuthorityRegion = localAuthorityRegion,
            selectedLatitude = selectedLatitude,
            selectedLongitude = selectedLongitude,
            selectedMapAddress = selectedMapAddress.ifBlank { locationArea },
            onOpenMapPicker = onOpenMapPicker,
            loading = loading,
            contentWidth = contentWidth
        )

        Card(
            modifier = Modifier
                .width(contentWidth)
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = RegisterColors.InfoBackground
            )
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = RegisterColors.GradientStart,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Dalali accounts require verification before listing rooms.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = RegisterColors.InfoText,
                    lineHeight = 16.sp
                )
            }
        }
    }
}


@Composable
private fun ErrorMessageRegister(
    message: String,
    contentWidth: androidx.compose.ui.unit.Dp
) {
    Row(
        modifier = Modifier
            .width(contentWidth)
            .clip(RoundedCornerShape(8.dp))
            .background(RegisterColors.ErrorBackground)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "!",
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(RegisterColors.Error.copy(alpha = 0.12f))
                .padding(top = 1.dp),
            color = RegisterColors.Error,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = message,
            color = RegisterColors.Error,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}


/* ============================================================
   CONVENIENCE CONTEXT-AWARE REGISTRATION SCREENS
   ============================================================ */

@Composable
fun RoomsRegisterScreen(
    authState: AuthState,
    onRegister: (RegisterRequest) -> Unit,
    onGoogleRegister: (GoogleRegisterRequest) -> Unit,
    onGoogleLogin: (String, String?) -> Unit = { _, _ -> },
    onDismissGoogleRoleSelection: () -> Unit = {},
    onLoginClick: () -> Unit,
    onBack: () -> Unit
) {
    RegisterScreen(
        authState = authState,
        context = AuthContext.ROOMS,
        onRegister = onRegister,
        onGoogleRegister = onGoogleRegister,
        onGoogleLogin = onGoogleLogin,
        onDismissGoogleRoleSelection = onDismissGoogleRoleSelection,
        onLoginClick = onLoginClick,
        onBack = onBack
    )
}

@Composable
fun MarketRegisterScreen(
    authState: AuthState,
    initialRole: String? = null,
    onRegister: (RegisterRequest) -> Unit,
    onGoogleRegister: (GoogleRegisterRequest) -> Unit,
    onGoogleLogin: (String, String?) -> Unit = { _, _ -> },
    onDismissGoogleRoleSelection: () -> Unit = {},
    onLoginClick: () -> Unit,
    onBack: () -> Unit
) {
    RegisterScreen(
        authState = authState,
        context = AuthContext.MARKET,
        initialRole = initialRole,
        onRegister = onRegister,
        onGoogleRegister = onGoogleRegister,
        onGoogleLogin = onGoogleLogin,
        onDismissGoogleRoleSelection = onDismissGoogleRoleSelection,
        onLoginClick = onLoginClick,
        onBack = onBack
    )
}
