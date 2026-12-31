package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val DesktopMarketNavy = Color(0xFF142170)

@Composable
actual fun MarketMapComponent(
    marketMarkers: List<MarketMapMarker>,
    selectedMarketMarker: MarketMapMarker?,
    userLocationLat: Double?,
    userLocationLng: Double?,
    activeRadiusKm: Double?,
    isLoading: Boolean,
    isNearbyActive: Boolean,
    isViewportVisible: Boolean,
    viewportLeftDp: Float,
    viewportTopDp: Float,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    emptyTitle: String,
    emptySubtitle: String,
    clearFilterLabel: String,
    errorMessage: String?,
    isMobileViewport: Boolean,
    hasActiveFilters: Boolean,
    retryLabel: String,
    backToMarketLabel: String,
    onRetry: () -> Unit,
    onOpenMobileDrawer: () -> Unit,
    onBackToMarket: () -> Unit,
    onActivateNearby: (Double?, Double?) -> Unit,
    onClearFilters: () -> Unit,
    onClearNearby: () -> Unit,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit,
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .roomifyAmbientBackground()
            .padding(16.dp)
    ) {
        if (marketMarkers.isEmpty()) {
            Spacer(Modifier.fillMaxSize())
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 270.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(marketMarkers, key = { it.id }) { marker ->
                    DesktopMarketMarkerCard(
                        marker = marker,
                        selected = selectedMarketMarker?.id == marker.id,
                        onClick = { onMarketMarkerSelected(marker) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopMarketMarkerCard(
    marker: MarketMapMarker,
    selected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val kindLabel = when (marker.type.uppercase()) {
        "ITEM" -> strings.marketMapKindItem
        "FUNDI" -> strings.marketMapKindFundi
        else -> strings.marketMapKindShop
    }
    val kindIcon = when (marker.type.uppercase()) {
        "ITEM" -> Icons.Rounded.Chair
        "FUNDI" -> Icons.Rounded.Handyman
        else -> Icons.Rounded.Storefront
    }
    val accentColor = if (marker.boosted) Color(0xFFD97706) else Color(0xFFF59E0B)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) DesktopMarketNavy else RoomifyColors.CardBorder
        ),
        shadowElevation = if (selected) 8.dp else 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoomifyColors.SurfaceTint),
                contentAlignment = Alignment.Center
            ) {
                val imgUrl = marker.fullImageUrl
                if (!imgUrl.isNullOrBlank()) {
                    org.com.ui.components.RoomifyImage(
                        url = imgUrl,
                        contentDescription = marker.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(kindIcon, contentDescription = null, tint = accentColor.copy(alpha = 0.45f), modifier = Modifier.size(42.dp))
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor
                    ) {
                        Text(
                            kindLabel,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (marker.boosted) {
                        Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFFEF3C7)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFB45309), modifier = Modifier.size(11.dp))
                                Text(strings.marketSponsoredBadge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        marker.name.ifBlank { "Market Listing" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (marker.verified) {
                        Icon(
                            Icons.Rounded.Verified,
                            contentDescription = if (marker.physicalLocationVerified) strings.physicalShopVerifiedBadge else strings.workshopVerifiedShort,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    marker.category.ifBlank { kindLabel },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DesktopMarketNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.LocationOn, null, tint = RoomifyColors.TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        marker.area.ifBlank { "Dar es Salaam" },
                        fontSize = 12.sp,
                        color = RoomifyColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (marker.price > 0) {
                        if (marker.priceMode.equals("STARTING_FROM", true)) strings.formatStartingFrom(marker.formattedPrice)
                        else marker.formattedPrice
                    } else strings.marketMapInquireLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = if (marker.price > 0) DesktopMarketNavy else RoomifyColors.TextSecondary
                )
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DesktopMarketNavy),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(strings.marketMapOpenBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
