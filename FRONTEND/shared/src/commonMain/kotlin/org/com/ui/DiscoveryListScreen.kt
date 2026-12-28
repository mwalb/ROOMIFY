package org.com.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.model.Room
import org.com.network.ApiClient
import org.com.ui.components.EmptyState
import org.com.ui.components.RoomifyImage
import org.com.ui.components.SkeletonRoomList
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors
import org.com.viewmodel.RoomViewModel

@Composable
fun DiscoveryListScreen(
    viewModel: RoomViewModel,
    onViewProperty: (Room) -> Unit,
    onNavigate: (String) -> Unit
) {
    val rooms = viewModel.filteredRooms
    val isLoading = viewModel.isLoading
    val error = viewModel.error

    Column(modifier = Modifier.fillMaxSize().roomifyAmbientBackground()) {
        // Simple Top Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = RoomifyColors.Primary,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Explore Rooms",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onNavigate("discovery") }) {
                    Icon(Icons.Default.Tune, "Filters", tint = Color.White)
                }
            }
        }

        if (isLoading) {
            SkeletonRoomList()
        } else if (error != null) {
            EmptyState(
                icon = Icons.Default.CloudOff,
                title = "Couldn't load rooms",
                subtitle = error,
                modifier = Modifier.fillMaxSize()
            )
        } else if (rooms.isEmpty()) {
            EmptyState(
                icon = Icons.Default.SearchOff,
                title = "No rooms found",
                subtitle = "Try changing your filters or searching a different area.",
                modifier = Modifier.fillMaxSize(),
                actionLabel = "Adjust filters",
                onAction = { onNavigate("discovery") }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(rooms, key = { it.id ?: it.hashCode() }) { room ->
                    RoomListItem(room, onClick = { onViewProperty(room) })
                }
            }
        }
    }
}

@Composable
private fun RoomListItem(room: Room, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                if (room.firstImageUrl != null) {
                    RoomifyImage(
                        url = ApiClient.resolveUrl(room.firstImageUrl),
                        contentDescription = room.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color.LightGray), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Image, null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                    }
                }
                
                Surface(
                    modifier = Modifier.padding(12.dp).align(Alignment.TopEnd),
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        org.com.util.CurrencyManager.formatPrice(room.price),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Column(Modifier.padding(16.dp)) {
                Text(room.title ?: "Room", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Spacer(Modifier.width(4.dp))
                    Text(room.address ?: "Dar es Salaam", fontSize = 12.sp, color = Color.Gray)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bed, null, modifier = Modifier.size(16.dp), tint = Color(0xFF1A237E))
                        Spacer(Modifier.width(4.dp))
                        Text("${room.roomsCount} Beds", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bathtub, null, modifier = Modifier.size(16.dp), tint = Color(0xFF1A237E))
                        Spacer(Modifier.width(4.dp))
                        Text("${room.bathroomsCount} Baths", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
