package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import org.com.i18n.LocalRoomifyStrings
import org.com.ui.AddressResult
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.PlatformLocationMap
import org.com.ui.isMapPickerSupported

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerModal(
    currentLat: String?,
    currentLng: String?,
    initialSearch: String? = null,
    onConfirmed: (AddressResult) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var tempResult by remember { mutableStateOf<AddressResult?>(null) }
    var fallbackSearchQuery by remember(initialSearch) { mutableStateOf(initialSearch.orEmpty()) }
    val primaryColor = Color(0xFF1A237E)
    val mapSupported = remember { isMapPickerSupported() }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(0.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
            ) {
                // Header
                Surface(tonalElevation = 4.dp, shadowElevation = 4.dp, color = Color.White) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.selectPropertyLocation,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                }

                // Map Area
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (mapSupported) {
                        PlatformLocationMap(
                            latitude = if (!currentLat.isNullOrBlank()) currentLat else null,
                            longitude = if (!currentLng.isNullOrBlank()) currentLng else null,
                            modifier = Modifier.fillMaxSize(),
                            initialSearch = initialSearch,
                            onLocationSelected = { result ->
                                tempResult = result
                            },
                            onLocationConfirmed = { result ->
                                tempResult = result
                                onConfirmed(result)
                            },
                            onDismiss = onDismiss
                        )
                    } else {
                        val suggestionsBundle = remember(fallbackSearchQuery) {
                            PlaceSuggestionEngine.suggest(fallbackSearchQuery)
                        }
                        val suggestionItems = remember(suggestionsBundle) {
                            (suggestionsBundle.primary + suggestionsBundle.related)
                                .filter { it.hasCoordinates }
                                .distinctBy { "${it.name}|${it.lat}|${it.lng}" }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = fallbackSearchQuery,
                                onValueChange = { fallbackSearchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(
                                        if (strings.language == "Swahili") "Tafuta eneo, mtaa au wilaya..."
                                        else "Search area, street, or district..."
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = primaryColor)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Text(
                                text = if (strings.language == "Swahili") "Chagua eneo kwenye orodha au tumia GPS:" else "Select a mapped location or pin current GPS:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF4B5563)
                            )

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(suggestionItems) { item ->
                                    val isSelected = tempResult?.latitude == item.lat && tempResult?.longitude == item.lng
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val formatted = listOf(item.name, item.subtitle)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(", ")
                                                tempResult = AddressResult(
                                                    address = item.name,
                                                    latitude = item.lat,
                                                    longitude = item.lng,
                                                    formattedAddress = formatted
                                                )
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) primaryColor else Color(0xFFE2E8F0)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF111827)
                                                )
                                                if (item.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = item.subtitle,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF4B5563)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = {
                            val targetLat = currentLat?.toDoubleOrNull() ?: -6.7924
                            val targetLng = currentLng?.toDoubleOrNull() ?: 39.2083
                            val resolvedName = PlaceSuggestionEngine.resolvePlaceName(null, targetLat, targetLng)
                            val defaultLoc = AddressResult(resolvedName, targetLat, targetLng, resolvedName)
                            tempResult = defaultLoc
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                        containerColor = Color.White,
                        contentColor = primaryColor,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = strings.myCurrentLocation)
                    }
                }

                // Footer
                Surface(tonalElevation = 8.dp, shadowElevation = 12.dp, color = Color.White) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(if (strings.language == "Swahili") "Mahali palipochaguliwa:" else "Selected location:", fontSize = 12.sp, color = Color(0xFF4B5563))
                        Text(
                            text = tempResult?.address ?: if (strings.language == "Swahili") "Bofya kwenye ramani kuchagua mahali" else "Click on the map to pin the location",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = primaryColor,
                            maxLines = 1
                        )
                        Text(
                            text = tempResult?.formattedAddress ?: "",
                            fontSize = 12.sp,
                            color = Color(0xFF4B5563),
                            maxLines = 1
                        )

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { tempResult?.let { onConfirmed(it) } },
                            enabled = tempResult != null,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                        ) {
                            Text(strings.confirmLocation, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
