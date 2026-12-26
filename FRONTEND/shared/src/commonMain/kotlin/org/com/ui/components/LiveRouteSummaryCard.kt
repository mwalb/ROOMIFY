package org.com.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.model.Room
import org.com.network.DirectionTravelMode
import org.com.network.RoadDirectionsService
import org.com.network.RoadRouteOption
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun LiveRouteSummaryCard(
    originLabel: String = "Your location",
    destinationRoom: Room,
    originLat: Double,
    originLng: Double,
    destLat: Double,
    destLng: Double,
    onRecenter: () -> Unit,
    onEndRoute: () -> Unit,
    modifier: Modifier = Modifier,
    destinationTitle: String = destinationRoom.title ?: "Selected Property",
    destinationAddress: String = destinationRoom.locationSummary,
    activeMode: DirectionTravelMode = DirectionTravelMode.BEST,
    routes: List<RoadRouteOption> = emptyList(),
    selectedRouteIndex: Int = 0,
    isLoadingRoutes: Boolean = false,
    driveEtaLabel: String? = null,
    walkEtaLabel: String? = null,
    onModeSelected: (DirectionTravelMode) -> Unit = {},
    onSelectRoute: (Int) -> Unit = {},
    onOriginSubmit: (String) -> Unit = {},
    onUseGpsOrigin: () -> Unit = {},
    onSwapEndpoints: () -> Unit = {},
    onPreviewRoute: (Int) -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    var originInput by remember(originLabel) { mutableStateOf(originLabel) }
    var expandedStepsForIndex by remember(activeMode, routes.size) { mutableStateOf<Int?>(null) }
    var isSheetCollapsed by remember { mutableStateOf(false) }

    val fallbackDriveMins = remember(originLat, originLng, destLat, destLng) {
        val d = calculateDistanceKm(originLat, originLng, destLat, destLng) * 1.28
        max(1, ((d / 28.0) * 60.0).roundToInt())
    }
    val fallbackWalkMins = remember(originLat, originLng, destLat, destLng) {
        val d = calculateDistanceKm(originLat, originLng, destLat, destLng) * 1.28
        max(1, ((d / 4.8) * 60.0).roundToInt())
    }

    val resolvedDriveTab = driveEtaLabel ?: RoadDirectionsService.formatCompactTabDuration(fallbackDriveMins)
    val resolvedWalkTab = walkEtaLabel ?: RoadDirectionsService.formatCompactTabDuration(fallbackWalkMins)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Top Travel Mode Selector Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DirectionModeTab(
                    icon = Icons.Default.Directions,
                    label = "Best",
                    selected = activeMode == DirectionTravelMode.BEST,
                    onClick = { onModeSelected(DirectionTravelMode.BEST) },
                    modifier = Modifier.weight(1f)
                )
                DirectionModeTab(
                    icon = Icons.Default.DirectionsCar,
                    label = resolvedDriveTab,
                    selected = activeMode == DirectionTravelMode.DRIVING,
                    onClick = { onModeSelected(DirectionTravelMode.DRIVING) },
                    modifier = Modifier.weight(1f)
                )
                DirectionModeTab(
                    icon = Icons.Default.DirectionsBus,
                    label = "—",
                    selected = activeMode == DirectionTravelMode.TRANSIT,
                    onClick = { onModeSelected(DirectionTravelMode.TRANSIT) },
                    modifier = Modifier.weight(1f)
                )
                DirectionModeTab(
                    icon = Icons.Default.DirectionsWalk,
                    label = resolvedWalkTab,
                    selected = activeMode == DirectionTravelMode.WALKING,
                    onClick = { onModeSelected(DirectionTravelMode.WALKING) },
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { isSheetCollapsed = !isSheetCollapsed },
                    modifier = Modifier
                        .size(30.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isSheetCollapsed) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isSheetCollapsed) "Expand" else "Collapse",
                        tint = Color(0xFF334155),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onEndRoute,
                    modifier = Modifier
                        .size(30.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                ) {
                    Icon(Icons.Default.Close, "Close Directions", tint = Color(0xFF334155), modifier = Modifier.size(17.dp))
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

            AnimatedVisibility(visible = !isSheetCollapsed) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 2. Origin & Destination Box + Swap
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.width(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .border(2.dp, Color(0xFF475569), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(Color(0xFF94A3B8))
                            )
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFEA4335),
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Editable Origin Field
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = originInput,
                                        onValueChange = { originInput = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = {
                                            if (originInput.isNotBlank()) onOriginSubmit(originInput.trim())
                                        }),
                                        textStyle = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0F172A)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onUseGpsOrigin,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = "Use GPS Location",
                                            tint = Color(0xFF1A73E8),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            // Destination Display
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    val destText = if (destinationAddress.isNotBlank() && !destinationAddress.startsWith("Coordinates:", ignoreCase = true)) {
                                        "$destinationTitle, $destinationAddress"
                                    } else {
                                        destinationTitle
                                    }
                                    Text(
                                        text = destText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onSwapEndpoints,
                            modifier = Modifier
                                .size(32.dp)
                                .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                                .background(Color(0xFFF8FAFC), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Swap Origin and Destination",
                                tint = Color(0xFF334155),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                    // 3. Routes List (with alternatives + expandable turn-by-turn steps)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (isLoadingRoutes) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF1A73E8),
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.2.dp
                                    )
                                    Text(
                                        text = "Finding best road routes...",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                        } else if (routes.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (activeMode == DirectionTravelMode.TRANSIT) {
                                        "Public transit schedule unavailable here. Switch to Drive or Walk above, or open Google Maps."
                                    } else {
                                        "Estimated direct route shown on map."
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        } else {
                            routes.forEachIndexed { idx, route ->
                                val isSelected = idx == selectedRouteIndex
                                val isExpanded = expandedStepsForIndex == idx
                                val modeIcon = when (activeMode) {
                                    DirectionTravelMode.WALKING -> Icons.Default.DirectionsWalk
                                    DirectionTravelMode.TRANSIT -> Icons.Default.DirectionsBus
                                    else -> Icons.Default.DirectionsCar
                                }
                                val durColor = if (activeMode == DirectionTravelMode.WALKING) Color(0xFF047857) else Color(0xFFB45309)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) Color(0xFFF8FAFF) else Color.White)
                                        .clickable { onSelectRoute(idx) }
                                        .height(IntrinsicSize.Min)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(if (isSelected) Color(0xFF1A73E8) else Color.Transparent)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = modeIcon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color(0xFF1A73E8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(18.dp).padding(top = 2.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = route.summary,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF0F172A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = route.subtitle,
                                                        fontSize = 11.5.sp,
                                                        color = Color(0xFF64748B),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = route.durationText,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = durColor
                                                )
                                                Text(
                                                    text = route.distanceText,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.padding(start = 26.dp),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (route.steps.isNotEmpty()) {
                                                Text(
                                                    text = if (isExpanded) "Hide Details" else "Details",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F766E),
                                                    modifier = Modifier.clickable {
                                                        onSelectRoute(idx)
                                                        expandedStepsForIndex = if (isExpanded) null else idx
                                                    }
                                                )
                                            }
                                            Text(
                                                text = "Preview",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1A73E8),
                                                modifier = Modifier.clickable {
                                                    onSelectRoute(idx)
                                                    onPreviewRoute(idx)
                                                }
                                            )
                                        }

                                        if (isExpanded && route.steps.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                                modifier = Modifier.fillMaxWidth().padding(start = 26.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    route.steps.take(12).forEachIndexed { sIdx, st ->
                                                        if (sIdx > 0) {
                                                            HorizontalDivider(
                                                                color = Color(0xFFE2E8F0),
                                                                thickness = 0.5.dp,
                                                                modifier = Modifier.padding(vertical = 4.dp)
                                                            )
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "${sIdx + 1}. ${st.instruction}",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = Color(0xFF334155),
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (st.distanceText.isNotBlank()) {
                                                                Spacer(Modifier.width(6.dp))
                                                                Text(
                                                                    text = st.distanceText,
                                                                    fontSize = 10.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color(0xFF64748B)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (idx < routes.lastIndex) {
                                    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                }
                            }
                        }
                    }

                    // 4. Footer Actions
                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRecenter,
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, null, tint = Color(0xFF142170), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Recenter", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF142170))
                        }

                        Button(
                            onClick = {
                                val gMode = when (activeMode) {
                                    DirectionTravelMode.WALKING -> "walking"
                                    DirectionTravelMode.TRANSIT -> "transit"
                                    else -> "driving"
                                }
                                val url = "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=$gMode"
                                uriHandler.openUri(url)
                            },
                            modifier = Modifier.weight(1.15f).height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF142170)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Map, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Google Maps", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionModeTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) Color(0xFFD2E3FC) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF1A73E8) else Color(0xFF475569),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) Color(0xFF1A73E8) else Color(0xFF64748B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    if (lat1 == 0.0 || lon1 == 0.0 || lat2 == 0.0 || lon2 == 0.0) return 0.0
    val r = 6371.0
    val dLat = (lat2 - lat1) * kotlin.math.PI / 180.0
    val dLon = (lon2 - lon1) * kotlin.math.PI / 180.0
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(lat1 * kotlin.math.PI / 180.0) * kotlin.math.cos(lat2 * kotlin.math.PI / 180.0) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return r * c
}
