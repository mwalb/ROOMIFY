package org.com.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.com.auth.AuthState
import org.com.model.GoogleRegisterRequest
import org.com.ui.AppColors
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.components.LocationPickerModal

private val DialogPrimary = AppColors.SplashGradientStart
private val DialogTextDark = Color(0xFF1E293B)
private val DialogTextSecondary = Color(0xFF475569)
private val DialogBorder = Color(0xFFD5E0F0)

@Composable
fun GoogleRoleSelectionDialog(
    pending: AuthState.RequiresGoogleRoleSelection,
    loading: Boolean,
    authContext: AuthContext = AuthContext.ROOMS,
    initialPhone: String = "",
    initialBusinessName: String = "",
    initialNidaNumber: String = "",
    initialLocalAuthorityName: String = "",
    initialLocalAuthorityPhone: String = "",
    initialLocalAuthorityArea: String = "",
    initialLocalAuthorityVillage: String = "",
    initialLocalAuthorityWard: String = "",
    initialLocalAuthorityDistrict: String = "",
    initialLocalAuthorityRegion: String = "",
    initialLocationArea: String = "",
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    initialMapAddress: String = "",
    onDismiss: () -> Unit,
    onConfirm: (GoogleRegisterRequest) -> Unit
) {
    val defaultRole = when (pending.preferredRole?.lowercase()) {
        "owner" -> if (authContext == AuthContext.ROOMS) "owner" else "furniture_seller"
        "furniture_seller", "seller" -> if (authContext == AuthContext.MARKET) "furniture_seller" else "tenant"
        "fundi", "service_assistant", "service_provider" -> if (authContext == AuthContext.MARKET) "fundi" else "tenant"
        "tenant" -> if (authContext == AuthContext.ROOMS) "tenant" else "furniture_seller"
        else -> if (authContext == AuthContext.MARKET) "furniture_seller" else "tenant"
    }
    var selectedRole by remember(pending.idToken, pending.preferredRole) { mutableStateOf(defaultRole) }

    androidx.compose.runtime.LaunchedEffect(authContext) {
        if (authContext == AuthContext.ROOMS && selectedRole != "tenant" && selectedRole != "owner") {
            selectedRole = "tenant"
        } else if (authContext == AuthContext.MARKET && selectedRole != "furniture_seller" && selectedRole != "fundi") {
            selectedRole = "furniture_seller"
        }
    }
    var phone by remember(pending.idToken) { mutableStateOf(initialPhone) }
    var businessName by remember(pending.idToken) { mutableStateOf(initialBusinessName) }
    var nidaNumber by remember(pending.idToken) { mutableStateOf(initialNidaNumber) }
    var localAuthorityName by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityName) }
    var localAuthorityPhone by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityPhone) }
    var localAuthorityArea by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityArea) }
    var localAuthorityVillage by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityVillage) }
    var localAuthorityWard by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityWard) }
    var localAuthorityDistrict by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityDistrict) }
    var localAuthorityRegion by remember(pending.idToken) { mutableStateOf(initialLocalAuthorityRegion) }
    var locationArea by remember(pending.idToken) { mutableStateOf(initialLocationArea) }
    var selectedLatitude by remember(pending.idToken) { mutableStateOf(initialLatitude) }
    var selectedLongitude by remember(pending.idToken) { mutableStateOf(initialLongitude) }
    var selectedMapAddress by remember(pending.idToken) { mutableStateOf(initialMapAddress) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val effectiveLoading = loading || pending.isSubmitting

    val roleDetailsValid = when (selectedRole) {
        "tenant" -> phone.isNotBlank()
        "furniture_seller", "fundi" -> phone.isNotBlank() && businessName.isNotBlank()
        "owner" -> phone.isNotBlank() &&
                businessName.isNotBlank() &&
                nidaNumber.isNotBlank() &&
                localAuthorityName.isNotBlank() &&
                localAuthorityPhone.isNotBlank() &&
                localAuthorityArea.isNotBlank() &&
                localAuthorityVillage.isNotBlank()
        else -> false
    }

    Dialog(
        onDismissRequest = { if (!effectiveLoading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.94f),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Your Roomify Role",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DialogTextDark
                        )
                        Text(
                            text = "Choose how you want to use Roomify with Google",
                            fontSize = 12.sp,
                            color = DialogTextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !effectiveLoading,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = DialogTextSecondary)
                    }
                }

                // Verified Google Identity Pill
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DialogBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (pending.name.isNotBlank()) {
                                Text(pending.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DialogTextDark)
                            }
                            Text(pending.email, fontSize = 12.sp, color = DialogTextSecondary)
                        }
                    }
                }

                if (!pending.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                            Text(
                                text = pending.errorMessage,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }
                }

                Text(
                    text = "Exact Account Role *",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DialogTextDark
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (authContext == AuthContext.MARKET) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoogleRoleOptionChip(
                                label = "Seller",
                                subtitle = "Furniture shop",
                                icon = Icons.Default.Storefront,
                                selected = selectedRole == "furniture_seller",
                                onClick = { if (!effectiveLoading) selectedRole = "furniture_seller" },
                                modifier = Modifier.weight(1f)
                            )
                            GoogleRoleOptionChip(
                                label = "Fundi",
                                subtitle = "Service / Ufundi",
                                icon = Icons.Default.Build,
                                selected = selectedRole == "fundi",
                                onClick = { if (!effectiveLoading) selectedRole = "fundi" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoogleRoleOptionChip(
                                label = "Tenant",
                                subtitle = "Find rooms",
                                icon = Icons.Default.Person,
                                selected = selectedRole == "tenant",
                                onClick = { if (!effectiveLoading) selectedRole = "tenant" },
                                modifier = Modifier.weight(1f)
                            )
                            GoogleRoleOptionChip(
                                label = "Owner",
                                subtitle = "List rooms",
                                icon = Icons.Default.Business,
                                selected = selectedRole == "owner",
                                onClick = { if (!effectiveLoading) selectedRole = "owner" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Text(
                    text = "Supportive agents (Dalali) are added by Property Owners from the Owner Dashboard.",
                    fontSize = 11.sp,
                    color = DialogTextSecondary
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number *") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = DialogPrimary) },
                    singleLine = true,
                    enabled = !effectiveLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (selectedRole == "furniture_seller" || selectedRole == "fundi") {
                    if (selectedRole == "fundi") {
                        Text(
                            text = "Quick Trade / Huduma Specialty",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DialogTextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Fundi Umeme", "Fundi Bomba", "Fundi Mbao").forEach { trade ->
                                FilterChip(
                                    selected = businessName.contains(trade, ignoreCase = true),
                                    onClick = {
                                        if (!effectiveLoading) {
                                            businessName = if (pending.name.isNotBlank()) "$trade - ${pending.name}" else trade
                                        }
                                    },
                                    label = { Text(trade, fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = {
                            Text(
                                if (selectedRole == "fundi") "Trade / Service Workshop Name *"
                                else "Shop / Business Name *"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (selectedRole == "fundi") Icons.Default.Build else Icons.Default.Storefront,
                                contentDescription = null,
                                tint = DialogPrimary
                            )
                        },
                        singleLine = true,
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedButton(
                        onClick = { showLocationPicker = true },
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = DialogPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (selectedMapAddress.isNotBlank()) "Map: $selectedMapAddress"
                            else if (locationArea.isNotBlank()) "Area: $locationArea"
                            else if (selectedRole == "fundi") "Pin Service Coverage Area on Map (Optional)"
                            else "Pick Shop Location on Map (Optional)",
                            fontSize = 12.5.sp,
                            color = DialogPrimary
                        )
                    }
                }

                if (selectedRole == "owner") {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Business / Property Name *") },
                        leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, tint = DialogPrimary) },
                        singleLine = true,
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = nidaNumber,
                        onValueChange = { nidaNumber = it },
                        label = { Text("NIDA Number *") },
                        singleLine = true,
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = localAuthorityName,
                        onValueChange = { localAuthorityName = it },
                        label = { Text("Mtendaji / Mwenyekiti Name *") },
                        singleLine = true,
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = localAuthorityPhone,
                        onValueChange = { localAuthorityPhone = it },
                        label = { Text("Mtendaji / Mwenyekiti Phone *") },
                        singleLine = true,
                        enabled = !effectiveLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedButton(
                        onClick = { showLocationPicker = true },
                        enabled = !effectiveLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = DialogPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (selectedMapAddress.isNotBlank()) "Pinned: $selectedMapAddress"
                            else "Select Location on Map *",
                            fontSize = 12.5.sp,
                            color = DialogPrimary
                        )
                    }
                    if (localAuthorityArea.isNotBlank() || localAuthorityDistrict.isNotBlank()) {
                        Text(
                            text = "Area: $localAuthorityArea • Street: $localAuthorityVillage • District: $localAuthorityDistrict",
                            fontSize = 11.5.sp,
                            color = Color(0xFF15803D),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !effectiveLoading,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                GoogleRegisterRequest(
                                    idToken = pending.idToken,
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
                                    locationArea = locationArea.trim().ifBlank { null },
                                    latitude = selectedLatitude,
                                    longitude = selectedLongitude
                                )
                            )
                        },
                        enabled = !effectiveLoading && roleDetailsValid,
                        modifier = Modifier.weight(1.4f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DialogPrimary)
                    ) {
                        if (effectiveLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            val roleLabel = when (selectedRole) {
                                "owner" -> "Owner"
                                "furniture_seller" -> "Seller"
                                "fundi" -> "Fundi"
                                else -> "Tenant"
                            }
                            Text("Continue as $roleLabel", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showLocationPicker) {
        val pickerTitle = if (selectedRole == "furniture_seller" || selectedRole == "fundi") {
            "Select Shop / Workshop Location"
        } else {
            "Select Property Location"
        }
        LocationPickerModal(
            currentLat = selectedLatitude?.toString(),
            currentLng = selectedLongitude?.toString(),
            initialSearch = selectedMapAddress.ifBlank {
                listOf(localAuthorityArea, localAuthorityDistrict, localAuthorityRegion, locationArea)
                    .firstOrNull { it.isNotBlank() }
            },
            title = pickerTitle,
            onConfirmed = { addressResult ->
                val resolved = PlaceSuggestionEngine.resolveLocationDetails(addressResult)
                selectedLatitude = resolved.latitude
                selectedLongitude = resolved.longitude
                selectedMapAddress = resolved.displayAddress
                locationArea = resolved.displayAddress
                localAuthorityArea = resolved.area
                localAuthorityVillage = resolved.villageOrStreet
                localAuthorityWard = resolved.ward
                localAuthorityDistrict = resolved.district
                localAuthorityRegion = resolved.region
                showLocationPicker = false
            },
            onDismiss = { showLocationPicker = false }
        )
    }
}

@Composable
private fun GoogleRoleOptionChip(
    label: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DialogPrimary.copy(alpha = 0.1f) else Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) DialogPrimary else DialogBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) DialogPrimary else DialogTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) DialogPrimary else DialogTextDark
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = DialogTextSecondary
            )
        }
    }
}
