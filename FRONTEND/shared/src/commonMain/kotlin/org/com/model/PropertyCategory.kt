package org.com.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class PropertyCategory(
    val title: String,
    val swahiliTitle: String,
    val subtitle: String,
    val iconName: String
) {
    SINGLE_ROOM(
        title = "Single Room",
        swahiliTitle = "Chumba Kimoja",
        subtitle = "Chumba chenye huduma za pamoja (Shared facilities)",
        iconName = "SingleBed"
    ),
    SELF_CONTAINED(
        title = "Self-Contained",
        swahiliTitle = "Chumba Master",
        subtitle = "Chumba chenye choo na bafu ndani (Master en-suite)",
        iconName = "Bathtub"
    ),
    ROOM_AND_SITTING(
        title = "Room & Sitting Room",
        swahiliTitle = "Sebule na Chumba",
        subtitle = "Sebule, chumba cha kulala na huduma zake",
        iconName = "Weekend"
    ),
    APARTMENT(
        title = "Apartment",
        swahiliTitle = "Fleti / Ghorofa",
        subtitle = "Nyumba ya fleti au ghorofa kamili ya kisasa",
        iconName = "Apartment"
    ),
    HOUSE(
        title = "House",
        swahiliTitle = "Nyumba Nzima",
        subtitle = "Nyumba inayojitegemea (Standalone / Compound)",
        iconName = "Home"
    ),
    OFFICE_FRAME(
        title = "Office / Frame",
        swahiliTitle = "Fremu / Ofisi",
        subtitle = "Fremu ya biashara, ofisi au godown",
        iconName = "Storefront"
    );

    companion object {
        fun fromTitle(title: String?): PropertyCategory {
            if (title == null) return SINGLE_ROOM
            val t = title.trim().lowercase()
            return when {
                t.contains("single") -> SINGLE_ROOM
                t.contains("self-contained") || t.contains("self contained") || t.contains("master") -> SELF_CONTAINED
                t.contains("sitting") || t.contains("sebule") -> ROOM_AND_SITTING
                t.contains("apartment") || t.contains("fleti") -> APARTMENT
                t.contains("house") || t.contains("nyumba nzima") -> HOUSE
                t.contains("office") || t.contains("frame") || t.contains("fremu") || t.contains("godown") -> OFFICE_FRAME
                else -> SINGLE_ROOM
            }
        }

        val allCategories = entries
    }
}
