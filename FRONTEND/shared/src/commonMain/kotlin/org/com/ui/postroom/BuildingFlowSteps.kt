package org.com.ui.postroom

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.data.TanzaniaLocations
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Room
import org.com.ui.AddressResult
import org.com.ui.BooleanChoiceField
import org.com.ui.ChipSelectionGroup
import org.com.ui.DropdownSelector
import org.com.ui.NumericCounterField
import org.com.ui.PropertyFormState
import org.com.ui.SectionTitle
import org.com.ui.SingleRoomStep2Photos
import org.com.ui.SummaryRow
import org.com.ui.ValidationErrorText
import org.com.ui.components.LocationPickerModal
import org.com.ui.theme.LocalReducedMotion
import org.com.ui.theme.RoomifyMotion
import org.com.ui.theme.pressScale
import org.com.util.CurrencyUtils

private val BuildingNavy = Color(0xFF142170)
private val BuildingBlue = Color(0xFF1E3A8A)
private val BuildingGold = Color(0xFFF59E0B)
private val BuildingGreen = Color(0xFF10B981)
private val BuildingBorder = Color(0xFFE2E8F0)
private val BuildingTextDark = Color(0xFF0F172A)
private val BuildingTextMuted = Color(0xFF64748B)
private val BuildingSurfaceMuted = Color(0xFFF8FAFC)

/**
 * Interactive badge with crisp hover styling (animated color, border, subtle lift & hand cursor).
 * Can also inherit a parent row's hover state so every badge in a hovered list item pops cleanly.
 */
@Composable
internal fun HoverableBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    hoverContainerColor: Color = containerColor,
    hoverContentColor: Color = contentColor,
    borderColor: Color = Color.Transparent,
    hoverBorderColor: Color = contentColor.copy(alpha = 0.55f),
    icon: ImageVector? = null,
    dotColor: Color? = null,
    parentHovered: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(50),
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val selfHovered by interactionSource.collectIsHoveredAsState()
    val effectiveHover = selfHovered || parentHovered
    val reducedMotion = LocalReducedMotion.current

    val animBg by animateColorAsState(
        targetValue = if (effectiveHover) hoverContainerColor else containerColor,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val animFg by animateColorAsState(
        targetValue = if (effectiveHover) hoverContentColor else contentColor,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val animBorder by animateColorAsState(
        targetValue = if (effectiveHover) hoverBorderColor else borderColor,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val animElevation by animateDpAsState(
        targetValue = if (selfHovered) 3.dp else if (parentHovered) 1.dp else 0.dp,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val animScale by animateFloatAsState(
        targetValue = if (selfHovered && !reducedMotion) 1.04f else 1f,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )

    val interactiveModifier = modifier
        .graphicsLayer {
            scaleX = animScale
            scaleY = animScale
        }
        .hoverable(interactionSource = interactionSource)
        .pointerHoverIcon(PointerIcon.Hand)
        .let { base ->
            if (onClick != null) {
                base.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            } else {
                base
            }
        }

    Surface(
        color = animBg,
        shape = shape,
        shadowElevation = animElevation,
        border = BorderStroke(if (effectiveHover) 1.5.dp else 1.dp, animBorder),
        modifier = interactiveModifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = animFg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                color = animFg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun BuildingUnitStatusBadge(
    status: String,
    parentHovered: Boolean = false
) {
    val normalized = status.uppercase()
    val (bg, hoverBg, fg, dot, label) = when (normalized) {
        "AVAILABLE" -> FiveTuple(
            Color(0xFFDCFCE7), Color(0xFFBBF7D0), Color(0xFF15803D), Color(0xFF16A34A), "Available"
        )
        "RESERVED" -> FiveTuple(
            Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFB45309), Color(0xFFD97706), "Reserved"
        )
        "RENTED" -> FiveTuple(
            Color(0xFFE0E7FF), Color(0xFFC7D2FE), Color(0xFF3730A3), Color(0xFF4F46E5), "Rented"
        )
        else -> FiveTuple(
            Color(0xFFF1F5F9), Color(0xFFE2E8F0), Color(0xFF475569), Color(0xFF64748B), status
        )
    }

    HoverableBadge(
        text = label,
        containerColor = bg,
        contentColor = fg,
        hoverContainerColor = hoverBg,
        hoverContentColor = fg,
        borderColor = fg.copy(alpha = 0.22f),
        hoverBorderColor = fg.copy(alpha = 0.65f),
        dotColor = dot,
        parentHovered = parentHovered
    )
}

private data class FiveTuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

/**
 * Unit row inside the Building Unit Table with crisp hover highlights across the row and every badge.
 */
@Composable
internal fun BuildingUnitListRow(
    unit: Room,
    extraPhotoCount: Int = 0,
    isSelected: Boolean,
    isExpanded: Boolean,
    onToggleSelect: () -> Unit,
    onAddPhotos: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val isHovered by rowInteraction.collectIsHoveredAsState()

    val rowBg by animateColorAsState(
        targetValue = when {
            isSelected && isHovered -> Color(0xFFE0E7FF)
            isSelected -> Color(0xFFEEF2FF)
            isHovered -> Color(0xFFF0F5FF)
            else -> Color.White
        },
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val rowBorder by animateColorAsState(
        targetValue = when {
            isSelected -> BuildingNavy
            isHovered -> BuildingNavy.copy(alpha = 0.55f)
            else -> BuildingBorder
        },
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )
    val rowElevation by animateDpAsState(
        targetValue = if (isHovered) 4.dp else 0.dp,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast)
    )

    val unitNum = unit.unitNumber?.takeIf { it.isNotBlank() } ?: "—"
    val floorNum = unit.floorNumber ?: 1
    val category = unit.category?.takeIf { it.isNotBlank() } ?: unit.propertyType?.takeIf { it.isNotBlank() } ?: "Single Room"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        shadowElevation = rowElevation,
        border = BorderStroke(if (isSelected || isHovered) 1.5.dp else 1.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interactionSource = rowInteraction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = rowInteraction, indication = null, onClick = onToggleSelect)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(checkedColor = BuildingNavy),
                    modifier = Modifier.size(22.dp)
                )

                // Unit Number Badge (highlights to solid navy when row or badge is hovered)
                HoverableBadge(
                    text = unitNum,
                    containerColor = BuildingNavy.copy(alpha = 0.10f),
                    contentColor = BuildingNavy,
                    hoverContainerColor = BuildingNavy,
                    hoverContentColor = Color.White,
                    borderColor = BuildingNavy.copy(alpha = 0.28f),
                    hoverBorderColor = BuildingNavy,
                    icon = Icons.Rounded.MeetingRoom,
                    parentHovered = isHovered,
                    shape = RoundedCornerShape(8.dp),
                    onClick = onEdit
                )

                // Floor Badge
                HoverableBadge(
                    text = "F$floorNum",
                    containerColor = Color(0xFFEEF2FF),
                    contentColor = Color(0xFF3730A3),
                    hoverContainerColor = Color(0xFFE0E7FF),
                    hoverContentColor = Color(0xFF1E1B4B),
                    borderColor = Color(0xFFC7D2FE),
                    hoverBorderColor = Color(0xFF6366F1),
                    icon = Icons.Rounded.Layers,
                    parentHovered = isHovered,
                    shape = RoundedCornerShape(8.dp)
                )

                // Category Badge (on expanded screens inline; on compact screens shown below)
                if (isExpanded) {
                    HoverableBadge(
                        text = category,
                        containerColor = Color(0xFFF1F5F9),
                        contentColor = BuildingTextDark,
                        hoverContainerColor = Color(0xFFE2E8F0),
                        hoverContentColor = BuildingNavy,
                        borderColor = BuildingBorder,
                        hoverBorderColor = BuildingNavy.copy(alpha = 0.4f),
                        parentHovered = isHovered
                    )
                }

                Spacer(Modifier.weight(1f))

                // Monthly Rent or Missing Rent badge
                if (unit.price > 0.0) {
                    Text(
                        text = "${CurrencyUtils.formatTzs(unit.price)}/mo",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHovered) BuildingNavy else BuildingTextDark
                    )
                } else {
                    HoverableBadge(
                        text = "Set rent",
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = Color(0xFFDC2626),
                        hoverContainerColor = Color(0xFFFEE2E2),
                        hoverContentColor = Color(0xFFB91C1C),
                        borderColor = Color(0xFFFECACA),
                        hoverBorderColor = Color(0xFFDC2626),
                        icon = Icons.Rounded.Warning,
                        parentHovered = isHovered,
                        onClick = onEdit
                    )
                }

                if (isExpanded) {
                    BuildingUnitStatusBadge(status = unit.status, parentHovered = isHovered)
                }

                if (extraPhotoCount > 0) {
                    HoverableBadge(
                        text = "+$extraPhotoCount",
                        containerColor = Color(0xFFECFDF5),
                        contentColor = Color(0xFF047857),
                        hoverContainerColor = Color(0xFFD1FAE5),
                        hoverContentColor = Color(0xFF065F46),
                        borderColor = Color(0xFF6EE7B7),
                        icon = Icons.Rounded.PhotoCamera,
                        parentHovered = isHovered,
                        onClick = onAddPhotos
                    )
                }

                // Optional extra photos, Edit & Delete quick actions
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onAddPhotos,
                        modifier = Modifier
                            .size(32.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .background(
                                if (isHovered) Color(0xFFECFDF5) else Color.Transparent,
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Rounded.AddAPhoto,
                            contentDescription = "Add extra photos for unit $unitNum",
                            tint = Color(0xFF047857),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(32.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .background(
                                if (isHovered) BuildingNavy.copy(alpha = 0.1f) else Color.Transparent,
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit unit $unitNum",
                            tint = BuildingNavy,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(32.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .background(
                                if (isHovered) Color(0xFFFEF2F2) else Color.Transparent,
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete unit $unitNum",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (!isExpanded) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HoverableBadge(
                        text = category,
                        containerColor = Color(0xFFF1F5F9),
                        contentColor = BuildingTextDark,
                        hoverContainerColor = Color(0xFFE2E8F0),
                        hoverContentColor = BuildingNavy,
                        borderColor = BuildingBorder,
                        hoverBorderColor = BuildingNavy.copy(alpha = 0.4f),
                        parentHovered = isHovered
                    )
                    BuildingUnitStatusBadge(status = unit.status, parentHovered = isHovered)
                }
            }
        }
    }
}

// =============================================================================
// BUILDING STEP 1: BUILDING BASICS, FLOORS & AREA
// =============================================================================

@Composable
internal fun BuildingStep1Basics(
    state: PropertyFormState,
    isExpanded: Boolean,
    onPropertyNameChange: (String) -> Unit,
    onNumFloorsChange: (String) -> Unit,
    onAdvanceMonthsSelected: (Int) -> Unit,
    onCustomAdvanceMonthsChange: (String) -> Unit,
    onRegionSelected: (String) -> Unit,
    onDistrictSelected: (String) -> Unit,
    onMtaaSelected: (String) -> Unit,
    onDistanceFromRoadChanged: (String) -> Unit,
    onLocationSelected: (AddressResult) -> Unit,
    onClearLocation: () -> Unit,
    onContactPhoneChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onHasViewingFeeChanged: (Boolean) -> Unit,
    onViewingFeeChanged: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    var regionDropdownExpanded by remember { mutableStateOf(false) }
    var districtDropdownExpanded by remember { mutableStateOf(false) }
    var showMapPickerModal by remember { mutableStateOf(false) }
    var showOptionalFields by remember { mutableStateOf(false) }

    val regions = remember { TanzaniaLocations.getRegions() }
    val districtsForRegion = remember(state.region) {
        if (state.region.isNotBlank()) TanzaniaLocations.getDistricts(state.region) else emptyList()
    }
    val popularMitaa = remember(state.district) {
        if (state.district.isNotBlank()) TanzaniaLocations.getMtaaList(state.district) else emptyList()
    }
    val currentFloorsInt = (state.numFloors.toIntOrNull() ?: state.buildingFloors.size).coerceIn(1, 30)

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Building Name & Number of Floors
        SectionTitle(
            title = strings.postBuildingStep1Title,
            subtitle = strings.postBuildingStep1Subtitle,
            icon = Icons.Rounded.Apartment
        )
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = state.propertyName,
            onValueChange = onPropertyNameChange,
            label = { Text(strings.buildingNameLabel) },
            placeholder = { Text(strings.buildingNamePlaceholder, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Domain, null, tint = BuildingNavy) },
            isError = state.showValidationErrors && state.step1Errors.containsKey("buildingName"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("buildingName")) {
            ValidationErrorText(strings.errBuildingNameRequired)
        }

        Spacer(Modifier.height(14.dp))

        // Number of Floors stepper + input
        Text(
            text = strings.numberOfFloorsLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = BuildingTextDark
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = { onNumFloorsChange((currentFloorsInt - 1).coerceAtLeast(1).toString()) },
                modifier = Modifier
                    .size(46.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.Remove, null, tint = BuildingNavy)
            }

            OutlinedTextField(
                value = state.numFloors,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }
                    val clamped = filtered.toIntOrNull()?.coerceAtMost(30)?.toString() ?: filtered
                    onNumFloorsChange(clamped)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = state.showValidationErrors && state.step1Errors.containsKey("numFloors"),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { onNumFloorsChange((currentFloorsInt + 1).coerceAtMost(30).toString()) },
                modifier = Modifier
                    .size(46.dp)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.Add, null, tint = BuildingNavy)
            }

            HoverableBadge(
                text = "$currentFloorsInt ${strings.floorsCountLabel}",
                containerColor = BuildingNavy.copy(alpha = 0.08f),
                contentColor = BuildingNavy,
                hoverContainerColor = BuildingNavy,
                hoverContentColor = Color.White,
                borderColor = BuildingNavy.copy(alpha = 0.25f),
                icon = Icons.Rounded.Layers
            )
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("numFloors")) {
            ValidationErrorText(strings.errFloorsRequired)
        }

        Spacer(Modifier.height(18.dp))

        // 2. Rent Advance Period
        Text(
            text = if (isSwahili) "Muda wa Kodi ya Mbele (Advance)" else "Rent Advance Period",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = BuildingTextDark
        )
        Spacer(Modifier.height(8.dp))

        val advanceOptions = listOf(
            1 to if (isSwahili) "Mwezi 1" else "1 Month",
            3 to if (isSwahili) "Miezi 3" else "3 Months",
            6 to if (isSwahili) "Miezi 6" else "6 Months",
            12 to if (isSwahili) "Mwaka 1 (12)" else "12 Months",
            -1 to if (isSwahili) "Muda Mwingine" else "Custom"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(advanceOptions) { (months, label) ->
                val isSelected = if (months == -1) state.isCustomAdvance else (!state.isCustomAdvance && state.advanceMonths == months)
                Surface(
                    onClick = { onAdvanceMonthsSelected(months) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) BuildingNavy else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isSelected) BuildingNavy else BuildingBorder),
                    modifier = Modifier.height(40.dp).pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else BuildingTextDark,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
        if (state.isCustomAdvance) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.customAdvanceMonths,
                onValueChange = onCustomAdvanceMonthsChange,
                label = { Text(if (isSwahili) "Miezi mingapi ya advance?" else "Custom advance months") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("advanceMonths")) {
            ValidationErrorText(strings.errAdvanceRequired)
        }

        Spacer(Modifier.height(22.dp))
        HorizontalDivider(color = BuildingBorder)
        Spacer(Modifier.height(18.dp))

        // 3. Location / Area
        SectionTitle(
            title = strings.location,
            subtitle = if (isSwahili) "Mkoa, Wilaya na Mtaa wa jengo" else "Region, District and Area of the building",
            icon = Icons.Rounded.LocationOn
        )
        Spacer(Modifier.height(12.dp))

        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DropdownSelector(
                        label = if (isSwahili) "Mkoa (Region) *" else "Region *",
                        selectedText = state.region.ifBlank { if (isSwahili) "Chagua Mkoa" else "Select Region" },
                        isExpanded = regionDropdownExpanded,
                        onExpandChange = { regionDropdownExpanded = it },
                        items = regions,
                        onItemSelected = {
                            onRegionSelected(it)
                            regionDropdownExpanded = false
                        },
                        isError = state.showValidationErrors && state.step1Errors.containsKey("region")
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DropdownSelector(
                        label = if (isSwahili) "Wilaya (District) *" else "District *",
                        selectedText = state.district.ifBlank { if (isSwahili) "Chagua Wilaya" else "Select District" },
                        isExpanded = districtDropdownExpanded,
                        onExpandChange = { districtDropdownExpanded = it },
                        items = districtsForRegion,
                        enabled = districtsForRegion.isNotEmpty(),
                        onItemSelected = {
                            onDistrictSelected(it)
                            districtDropdownExpanded = false
                        },
                        isError = state.showValidationErrors && state.step1Errors.containsKey("district")
                    )
                }
            }
        } else {
            DropdownSelector(
                label = if (isSwahili) "Mkoa (Region) *" else "Region *",
                selectedText = state.region.ifBlank { if (isSwahili) "Chagua Mkoa" else "Select Region" },
                isExpanded = regionDropdownExpanded,
                onExpandChange = { regionDropdownExpanded = it },
                items = regions,
                onItemSelected = {
                    onRegionSelected(it)
                    regionDropdownExpanded = false
                },
                isError = state.showValidationErrors && state.step1Errors.containsKey("region")
            )
            Spacer(Modifier.height(10.dp))
            DropdownSelector(
                label = if (isSwahili) "Wilaya (District) *" else "District *",
                selectedText = state.district.ifBlank { if (isSwahili) "Chagua Wilaya" else "Select District" },
                isExpanded = districtDropdownExpanded,
                onExpandChange = { districtDropdownExpanded = it },
                items = districtsForRegion,
                enabled = districtsForRegion.isNotEmpty(),
                onItemSelected = {
                    onDistrictSelected(it)
                    districtDropdownExpanded = false
                },
                isError = state.showValidationErrors && state.step1Errors.containsKey("district")
            )
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("region")) {
            ValidationErrorText(strings.errRegionRequired)
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("district")) {
            ValidationErrorText(strings.errDistrictRequired)
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = state.mtaa,
            onValueChange = onMtaaSelected,
            label = { Text(if (isSwahili) "Mtaa / Eneo *" else "Street / Neighborhood *") },
            placeholder = { Text("Sinza, Kijitonyama, Mikocheni...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.MyLocation, null, tint = BuildingNavy) },
            isError = state.showValidationErrors && state.step1Errors.containsKey("mtaa"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("mtaa")) {
            ValidationErrorText(strings.errMtaaRequired)
        }

        if (popularMitaa.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(popularMitaa) { mtaaName ->
                    val isSelected = state.mtaa.equals(mtaaName, ignoreCase = true)
                    HoverableBadge(
                        text = mtaaName,
                        containerColor = if (isSelected) BuildingNavy else Color(0xFFF1F5F9),
                        contentColor = if (isSelected) Color.White else BuildingTextDark,
                        hoverContainerColor = if (isSelected) BuildingBlue else Color(0xFFE0E7FF),
                        hoverContentColor = if (isSelected) Color.White else BuildingNavy,
                        borderColor = if (isSelected) BuildingNavy else BuildingBorder,
                        onClick = { onMtaaSelected(mtaaName) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showMapPickerModal = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).pointerHoverIcon(PointerIcon.Hand)
            ) {
                Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.selectedAddress.isNotBlank() && state.selectedAddress != "No location selected") {
                        state.selectedAddress
                    } else {
                        if (isSwahili) "Chagua kwenye Ramani (Hiari)" else "Pin on Map (Optional)"
                    },
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (state.selectedAddress.isNotBlank() && state.selectedAddress != "No location selected") {
                IconButton(
                    onClick = onClearLocation,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(Icons.Rounded.Clear, null, tint = BuildingTextMuted)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = BuildingBorder)
        Spacer(Modifier.height(18.dp))

        // 4. Required Contact Phone (pre-filled from profile, never fake)
        SectionTitle(
            title = strings.contactPhoneRequiredLabel,
            subtitle = if (isSwahili) "Namba ambayo wapangaji watakupigia au kukutumia ujumbe" else "Phone number tenants will use to reach you",
            icon = Icons.Rounded.Phone
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = state.contactPhone,
            onValueChange = onContactPhoneChange,
            label = { Text(strings.phoneNumber) },
            placeholder = { Text("07XXXXXXXX / +2557XXXXXXXX", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Call, null, tint = BuildingNavy) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            isError = state.showValidationErrors && state.step1Errors.containsKey("contactPhone"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("contactPhone")) {
            ValidationErrorText(strings.errPhoneRequired)
        }

        Spacer(Modifier.height(18.dp))

        // 5. Optional Building Notes / Viewing Fee / Distance from road
        Surface(
            onClick = { showOptionalFields = !showOptionalFields },
            shape = RoundedCornerShape(12.dp),
            color = BuildingSurfaceMuted,
            border = BorderStroke(1.dp, BuildingBorder),
            modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.moreDetailsOptional,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BuildingTextDark
                    )
                    Text(
                        text = if (isSwahili) "Maelezo ya jengo, umbali kutoka barabara kuu na ada ya kuona" else "Building description, distance from main road & viewing fee",
                        fontSize = 11.5.sp,
                        color = BuildingTextMuted
                    )
                }
                Icon(
                    if (showOptionalFields) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    null,
                    tint = BuildingNavy
                )
            }
        }

        AnimatedVisibility(visible = showOptionalFields) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChange,
                    label = { Text(if (isSwahili) "Maelezo ya Jengo (Hiari)" else "Building Description (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.distanceFromRoad,
                    onValueChange = { onDistanceFromRoadChanged(it.filter { c -> c.isDigit() }) },
                    label = { Text(if (isSwahili) "Umbali kutoka barabara kuu (mita)" else "Distance from main road (meters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                BooleanChoiceField(
                    title = if (isSwahili) "Kuna ada ya kuona vyumba? (Viewing Fee)" else "Is there a viewing fee?",
                    subtitle = if (isSwahili) "Ada ya dalali au ya kutembelea jengo" else "Facilitation or viewing fee",
                    value = state.hasViewingFee,
                    onChange = onHasViewingFeeChanged
                )
                if (state.hasViewingFee == true) {
                    OutlinedTextField(
                        value = state.viewingFee,
                        onValueChange = { onViewingFeeChanged(it.filter { c -> c.isDigit() }) },
                        label = { Text(if (isSwahili) "Kiasi cha ada (TZS)" else "Viewing Fee (TZS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = state.showValidationErrors && state.step1Errors.containsKey("viewingFee"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.showValidationErrors && state.step1Errors.containsKey("viewingFee")) {
                        ValidationErrorText(strings.errViewingFeeRequired)
                    }
                }
            }
        }
    }

    if (showMapPickerModal) {
        LocationPickerModal(
            currentLat = state.latitude.takeIf { it.isNotBlank() },
            currentLng = state.longitude.takeIf { it.isNotBlank() },
            initialSearch = listOf(state.mtaa, state.district, state.region)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .takeIf { it.isNotBlank() },
            onDismiss = { showMapPickerModal = false },
            onConfirmed = { result ->
                onLocationSelected(result)
                showMapPickerModal = false
            }
        )
    }
}

// =============================================================================
// BUILDING STEP 2: FLOORS, ROOM TYPES & LIVE UNIT TABLE WITH BULK EDIT
// =============================================================================

@Composable
internal fun BuildingStep2FloorsAndUnits(
    state: PropertyFormState,
    isExpanded: Boolean,
    onUpdateFloorPrefix: (Int, String) -> Unit,
    onAddFloorRoomType: (Int) -> Unit,
    onUpdateFloorRoomType: (Int, String, String?, Int?, String?) -> Unit,
    onRemoveFloorRoomType: (Int, String) -> Unit,
    onCopyFloor1ToAllFloors: () -> Unit,
    onToggleUnitSelection: (Int) -> Unit,
    onSelectAllUnits: () -> Unit,
    onClearUnitSelection: () -> Unit,
    onBulkUpdateUnits: (String?, String?, String?) -> Unit,
    onDeleteSelectedUnits: () -> Unit,
    onOpenEditUnitModal: (Int) -> Unit,
    onDeleteUnitAt: (Int) -> Unit,
    onAddUnitPhotos: (Int) -> Unit = {},
    onUnitSearchQueryChange: (String) -> Unit,
    onUnitFilterFloorChange: (Int?) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    var bulkRentInput by remember { mutableStateOf("") }
    var bulkStatusSelected by remember { mutableStateOf<String?>(null) }
    var bulkCategorySelected by remember { mutableStateOf<String?>(null) }
    var bulkCategoryExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = strings.postBuildingStep2Title,
            subtitle = strings.postBuildingStep2Subtitle,
            icon = Icons.Rounded.Layers
        )
        Spacer(Modifier.height(14.dp))

        // Per-floor configuration cards
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.buildingFloors.sortedBy { it.floorNumber }.forEach { floor ->
                FloorConfigurationCard(
                    floor = floor,
                    showCopyToAll = floor.floorNumber == 1 && state.buildingFloors.size > 1,
                    isExpanded = isExpanded,
                    showValidationErrors = state.showValidationErrors,
                    errors = state.step2Errors,
                    onPrefixChange = { onUpdateFloorPrefix(floor.floorNumber, it) },
                    onCopyFloor1ToAll = onCopyFloor1ToAllFloors,
                    onAddRoomType = { onAddFloorRoomType(floor.floorNumber) },
                    onUpdateRoomType = { entryId, cat, count, rent ->
                        onUpdateFloorRoomType(floor.floorNumber, entryId, cat, count, rent)
                    },
                    onRemoveRoomType = { entryId ->
                        onRemoveFloorRoomType(floor.floorNumber, entryId)
                    }
                )
            }
        }

        if (state.showValidationErrors && state.step2Errors.containsKey("generatedUnits")) {
            Spacer(Modifier.height(8.dp))
            ValidationErrorText(strings.errBuildingUnitsRequired)
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = BuildingBorder)
        Spacer(Modifier.height(20.dp))

        // Live Unit Table Header + KPI Summary Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTitle(
                title = strings.unitTableTitle,
                subtitle = strings.unitTableSubtitle,
                icon = Icons.Rounded.ViewList
            )
            HoverableBadge(
                text = "${state.generatedUnits.size} ${strings.unitsCountLabel}",
                containerColor = BuildingNavy,
                contentColor = Color.White,
                hoverContainerColor = BuildingBlue,
                hoverContentColor = Color.White,
                icon = Icons.Rounded.MeetingRoom
            )
        }

        Spacer(Modifier.height(12.dp))

        // KPI Badges Strip
        val totalMonthlyRent = state.generatedUnits.sumOf { it.price }
        val availableCount = state.generatedUnits.count { it.status.equals("AVAILABLE", ignoreCase = true) }
        val reservedCount = state.generatedUnits.count { it.status.equals("RESERVED", ignoreCase = true) }
        val rentedCount = state.generatedUnits.count { it.status.equals("RENTED", ignoreCase = true) }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HoverableBadge(
                text = "${state.buildingFloors.size} ${strings.floorsCountLabel}",
                containerColor = Color(0xFFEEF2FF),
                contentColor = Color(0xFF3730A3),
                hoverContainerColor = Color(0xFFE0E7FF),
                hoverContentColor = Color(0xFF1E1B4B),
                borderColor = Color(0xFFC7D2FE),
                icon = Icons.Rounded.Layers
            )
            HoverableBadge(
                text = "$availableCount Available",
                containerColor = Color(0xFFDCFCE7),
                contentColor = Color(0xFF15803D),
                hoverContainerColor = Color(0xFFBBF7D0),
                hoverContentColor = Color(0xFF14532D),
                borderColor = Color(0xFF86EFAC),
                dotColor = Color(0xFF16A34A)
            )
            if (reservedCount > 0) {
                HoverableBadge(
                    text = "$reservedCount Reserved",
                    containerColor = Color(0xFFFEF3C7),
                    contentColor = Color(0xFFB45309),
                    hoverContainerColor = Color(0xFFFDE68A),
                    hoverContentColor = Color(0xFF92400E),
                    borderColor = Color(0xFFFCD34D),
                    dotColor = Color(0xFFD97706)
                )
            }
            if (rentedCount > 0) {
                HoverableBadge(
                    text = "$rentedCount Rented",
                    containerColor = Color(0xFFE0E7FF),
                    contentColor = Color(0xFF3730A3),
                    hoverContainerColor = Color(0xFFC7D2FE),
                    hoverContentColor = Color(0xFF1E1B4B),
                    borderColor = Color(0xFFA5B4FC),
                    dotColor = Color(0xFF4F46E5)
                )
            }
            HoverableBadge(
                text = "${CurrencyUtils.formatTzs(totalMonthlyRent)}/mo",
                containerColor = Color(0xFFF0FDF4),
                contentColor = Color(0xFF166534),
                hoverContainerColor = Color(0xFFDCFCE7),
                hoverContentColor = Color(0xFF14532D),
                borderColor = Color(0xFFBBF7D0),
                icon = Icons.Rounded.Payments
            )
        }

        Spacer(Modifier.height(12.dp))

        // Floor Filter Pills + Search Box
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allSelected = state.unitFilterFloor == null
            HoverableBadge(
                text = strings.allFloorsLabel,
                containerColor = if (allSelected) BuildingNavy else Color(0xFFF1F5F9),
                contentColor = if (allSelected) Color.White else BuildingTextDark,
                hoverContainerColor = if (allSelected) BuildingBlue else Color(0xFFE0E7FF),
                hoverContentColor = if (allSelected) Color.White else BuildingNavy,
                borderColor = if (allSelected) BuildingNavy else BuildingBorder,
                onClick = { onUnitFilterFloorChange(null) }
            )
            state.buildingFloors.sortedBy { it.floorNumber }.forEach { floor ->
                val isSelected = state.unitFilterFloor == floor.floorNumber
                val floorCount = state.generatedUnits.count { (it.floorNumber ?: 1) == floor.floorNumber }
                HoverableBadge(
                    text = "${strings.floorLabel} ${floor.floorNumber} · $floorCount",
                    containerColor = if (isSelected) BuildingNavy else Color(0xFFF1F5F9),
                    contentColor = if (isSelected) Color.White else BuildingTextDark,
                    hoverContainerColor = if (isSelected) BuildingBlue else Color(0xFFE0E7FF),
                    hoverContentColor = if (isSelected) Color.White else BuildingNavy,
                    borderColor = if (isSelected) BuildingNavy else BuildingBorder,
                    onClick = { onUnitFilterFloorChange(floor.floorNumber) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = state.unitSearchQuery,
            onValueChange = onUnitSearchQueryChange,
            placeholder = {
                Text(
                    if (isSwahili) "Tafuta namba ya chumba au aina (mf. 101, A-202)..." else "Search unit number or category (e.g. 101, A-202)...",
                    fontSize = 12.5.sp
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = BuildingTextMuted, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (state.unitSearchQuery.isNotBlank()) {
                    IconButton(onClick = { onUnitSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, null, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        // Selection Controls + Bulk Edit Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onSelectAllUnits,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(strings.selectAllLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BuildingNavy)
                }
                if (state.selectedUnits.isNotEmpty()) {
                    TextButton(
                        onClick = onClearUnitSelection,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Text(strings.clearSelectionLabel, fontSize = 12.sp, color = BuildingTextMuted)
                    }
                }
            }

            if (state.selectedUnits.isNotEmpty()) {
                HoverableBadge(
                    text = "${state.selectedUnits.size} selected",
                    containerColor = BuildingNavy.copy(alpha = 0.12f),
                    contentColor = BuildingNavy,
                    hoverContainerColor = BuildingNavy,
                    hoverContentColor = Color.White,
                    borderColor = BuildingNavy.copy(alpha = 0.3f),
                    icon = Icons.Rounded.Checklist
                )
            }
        }

        AnimatedVisibility(visible = state.selectedUnits.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEEF2FF),
                border = BorderStroke(1.dp, BuildingNavy.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${strings.bulkEditLabel} (${state.selectedUnits.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BuildingNavy
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = bulkRentInput,
                            onValueChange = { bulkRentInput = it.filter { c -> c.isDigit() } },
                            label = { Text(if (isSwahili) "Kodi Mpya (TZS)" else "New Rent (TZS)", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { bulkCategoryExpanded = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(54.dp).pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Text(
                                    text = bulkCategorySelected ?: if (isSwahili) "Badili Aina" else "Change Type",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Rounded.ArrowDropDown, null)
                            }
                            DropdownMenu(
                                expanded = bulkCategoryExpanded,
                                onDismissRequest = { bulkCategoryExpanded = false }
                            ) {
                                BUILDING_ROOM_CATEGORIES.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat, fontSize = 13.sp) },
                                        onClick = {
                                            bulkCategorySelected = cat
                                            bulkCategoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("AVAILABLE", "RESERVED", "RENTED").forEach { st ->
                            val selected = bulkStatusSelected == st
                            HoverableBadge(
                                text = st,
                                containerColor = if (selected) BuildingNavy else Color.White,
                                contentColor = if (selected) Color.White else BuildingTextDark,
                                hoverContainerColor = if (selected) BuildingBlue else Color(0xFFE0E7FF),
                                hoverContentColor = if (selected) Color.White else BuildingNavy,
                                borderColor = if (selected) BuildingNavy else BuildingBorder,
                                onClick = { bulkStatusSelected = if (selected) null else st }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onBulkUpdateUnits(
                                    bulkRentInput.takeIf { it.isNotBlank() },
                                    bulkStatusSelected,
                                    bulkCategorySelected
                                )
                                bulkRentInput = ""
                                bulkStatusSelected = null
                                bulkCategorySelected = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BuildingNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).pressScale().pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(Icons.Rounded.DoneAll, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.applyToSelectedLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onDeleteSelectedUnits,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSwahili) "Futa" else "Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Filtered Unit Rows (preserving original indices for accurate edit/select/delete)
        val filteredIndexedUnits = state.generatedUnits.mapIndexedNotNull { idx, room ->
            val floorMatch = state.unitFilterFloor == null || (room.floorNumber ?: 1) == state.unitFilterFloor
            val q = state.unitSearchQuery.trim()
            val queryMatch = q.isBlank() ||
                (room.unitNumber ?: "").contains(q, ignoreCase = true) ||
                (room.category ?: room.propertyType ?: "").contains(q, ignoreCase = true) ||
                (room.status).contains(q, ignoreCase = true)
            if (floorMatch && queryMatch) idx to room else null
        }

        if (filteredIndexedUnits.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BuildingSurfaceMuted,
                border = BorderStroke(1.dp, BuildingBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isSwahili) "Hakuna vyumba vinavyolingana na utafutaji." else "No units match the current filter.",
                        fontSize = 13.sp,
                        color = BuildingTextMuted
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredIndexedUnits.forEach { (originalIdx, unit) ->
                    BuildingUnitListRow(
                        unit = unit,
                        extraPhotoCount = state.unitImages[originalIdx]?.size ?: 0,
                        isSelected = originalIdx in state.selectedUnits,
                        isExpanded = isExpanded,
                        onToggleSelect = { onToggleUnitSelection(originalIdx) },
                        onAddPhotos = { onAddUnitPhotos(originalIdx) },
                        onEdit = { onOpenEditUnitModal(originalIdx) },
                        onDelete = { onDeleteUnitAt(originalIdx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloorConfigurationCard(
    floor: BuildingFloorSpec,
    showCopyToAll: Boolean,
    isExpanded: Boolean,
    showValidationErrors: Boolean,
    errors: Map<String, String>,
    onPrefixChange: (String) -> Unit,
    onCopyFloor1ToAll: () -> Unit,
    onAddRoomType: () -> Unit,
    onUpdateRoomType: (String, String?, Int?, String?) -> Unit,
    onRemoveRoomType: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"
    val totalUnitsOnFloor = floor.roomTypes.sumOf { it.count.coerceAtLeast(0) }
    val previewRange = if (totalUnitsOnFloor <= 0) {
        "—"
    } else if (totalUnitsOnFloor == 1) {
        BuildingUnitGenerator.formatUnitNumber(floor.floorNumber, 1, floor.unitPrefix)
    } else {
        "${BuildingUnitGenerator.formatUnitNumber(floor.floorNumber, 1, floor.unitPrefix)}..${BuildingUnitGenerator.formatUnitNumber(floor.floorNumber, totalUnitsOnFloor, floor.unitPrefix)}"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BuildingBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Floor badge, unit number preview badge, Copy Floor 1 button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HoverableBadge(
                        text = "${strings.floorLabel} ${floor.floorNumber}",
                        containerColor = BuildingNavy,
                        contentColor = Color.White,
                        hoverContainerColor = BuildingBlue,
                        hoverContentColor = Color.White,
                        icon = Icons.Rounded.Layers,
                        shape = RoundedCornerShape(8.dp)
                    )
                    HoverableBadge(
                        text = previewRange,
                        containerColor = Color(0xFFEEF2FF),
                        contentColor = Color(0xFF3730A3),
                        hoverContainerColor = Color(0xFFE0E7FF),
                        hoverContentColor = Color(0xFF1E1B4B),
                        borderColor = Color(0xFFC7D2FE),
                        icon = Icons.Rounded.Tag,
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                if (showCopyToAll) {
                    OutlinedButton(
                        onClick = onCopyFloor1ToAll,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.copyFloor1ToAllLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Editable Unit Prefix
            OutlinedTextField(
                value = floor.unitPrefix,
                onValueChange = { if (it.length <= 6) onPrefixChange(it) },
                label = { Text(strings.unitPrefixLabel, fontSize = 12.sp) },
                placeholder = { Text(strings.unitPrefixPlaceholder, fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Room type rows on this floor
            floor.roomTypes.forEach { entry ->
                val rentErrKey = "floorRent_${floor.floorNumber}_${entry.id}"
                val countErrKey = "floorCount_${floor.floorNumber}_${entry.id}"
                val hasRentErr = showValidationErrors && errors.containsKey(rentErrKey)
                val hasCountErr = showValidationErrors && errors.containsKey(countErrKey)

                FloorRoomTypeRow(
                    entry = entry,
                    canDelete = floor.roomTypes.size > 1,
                    isExpanded = isExpanded,
                    hasRentError = hasRentErr,
                    hasCountError = hasCountErr,
                    onCategoryChange = { onUpdateRoomType(entry.id, it, null, null) },
                    onCountChange = { onUpdateRoomType(entry.id, null, it, null) },
                    onRentChange = { onUpdateRoomType(entry.id, null, null, it) },
                    onDelete = { onRemoveRoomType(entry.id) }
                )
                if (hasRentErr) {
                    ValidationErrorText(strings.errFloorRentRequired)
                }
                if (hasCountErr) {
                    ValidationErrorText(if (isSwahili) "Idadi ya vyumba lazima iwe angalau 1." else "Room count must be at least 1.")
                }
            }

            TextButton(
                onClick = onAddRoomType,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Icon(Icons.Rounded.AddCircleOutline, null, tint = BuildingNavy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.addRoomTypeLabel, color = BuildingNavy, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun FloorRoomTypeRow(
    entry: FloorRoomTypeEntry,
    canDelete: Boolean,
    isExpanded: Boolean,
    hasRentError: Boolean,
    hasCountError: Boolean,
    onCategoryChange: (String) -> Unit,
    onCountChange: (Int) -> Unit,
    onRentChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var catMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = BuildingSurfaceMuted,
        border = BorderStroke(1.dp, if (hasRentError || hasCountError) Color(0xFFEF4444) else BuildingBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isExpanded) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category dropdown
                Box(modifier = Modifier.weight(1.3f)) {
                    OutlinedButton(
                        onClick = { catMenuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Text(
                            text = entry.category,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BuildingTextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BuildingTextMuted)
                    }
                    DropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false }
                    ) {
                        BUILDING_ROOM_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, fontSize = 13.sp) },
                                onClick = {
                                    onCategoryChange(cat)
                                    catMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Count stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onCountChange((entry.count - 1).coerceAtLeast(1)) },
                        modifier = Modifier.size(36.dp).background(Color.White, RoundedCornerShape(8.dp)).pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Icon(Icons.Rounded.Remove, null, tint = BuildingNavy, modifier = Modifier.size(16.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BuildingBorder),
                        modifier = Modifier.width(44.dp).height(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${entry.count}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BuildingNavy)
                        }
                    }
                    IconButton(
                        onClick = { onCountChange((entry.count + 1).coerceAtMost(200)) },
                        modifier = Modifier.size(36.dp).background(Color.White, RoundedCornerShape(8.dp)).pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = BuildingNavy, modifier = Modifier.size(16.dp))
                    }
                }

                // Monthly rent input (empty by default, required)
                OutlinedTextField(
                    value = entry.monthlyRent,
                    onValueChange = { onRentChange(it.filter { c -> c.isDigit() }) },
                    label = { Text(strings.monthlyRentLabel, fontSize = 11.sp) },
                    placeholder = { Text("TZS", fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = hasRentError,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.1f)
                )

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp).pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { catMenuExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(
                                text = entry.category,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BuildingTextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BuildingTextMuted)
                        }
                        DropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false }
                        ) {
                            BUILDING_ROOM_CATEGORIES.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat, fontSize = 13.sp) },
                                    onClick = {
                                        onCategoryChange(cat)
                                        catMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onCountChange((entry.count - 1).coerceAtLeast(1)) },
                            modifier = Modifier.size(36.dp).background(Color.White, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.Rounded.Remove, null, tint = BuildingNavy, modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BuildingBorder),
                            modifier = Modifier.width(42.dp).height(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${entry.count}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BuildingNavy)
                            }
                        }
                        IconButton(
                            onClick = { onCountChange((entry.count + 1).coerceAtMost(200)) },
                            modifier = Modifier.size(36.dp).background(Color.White, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = BuildingNavy, modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedTextField(
                        value = entry.monthlyRent,
                        onValueChange = { onRentChange(it.filter { c -> c.isDigit() }) },
                        label = { Text(strings.monthlyRentLabel, fontSize = 11.sp) },
                        placeholder = { Text("TZS", fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = hasRentError,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// =============================================================================
// BUILDING STEP 3: DETAILS PER ROOM TYPE (APPLIED ONLY TO UNITS OF THAT TYPE)
// =============================================================================

@Composable
internal fun BuildingStep3RoomTypeDetails(
    state: PropertyFormState,
    onUpdateCategoryDetails: (String, (CategoryDetails) -> CategoryDetails) -> Unit,
    onToggleAmenity: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    val usedCategories = remember(state.buildingFloors, state.generatedUnits) {
        BuildingUnitGenerator.distinctCategories(state.buildingFloors, state.generatedUnits)
            .ifEmpty { listOf("Single Room") }
    }
    var activeCategory by remember(usedCategories) { mutableStateOf(usedCategories.first()) }
    if (activeCategory !in usedCategories) {
        activeCategory = usedCategories.first()
    }

    val details = state.categoryDetails[activeCategory] ?: CategoryDetails()

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = strings.detailsPerTypeTitle,
            subtitle = strings.detailsPerTypeSubtitle,
            icon = Icons.Rounded.Tune
        )
        Spacer(Modifier.height(14.dp))

        // Hover-polished Category Tabs showing unit counts
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            usedCategories.forEach { cat ->
                val count = state.generatedUnits.count {
                    (it.category ?: it.propertyType).equals(cat, ignoreCase = true)
                }
                val isSelected = activeCategory == cat
                HoverableBadge(
                    text = "$cat · $count",
                    containerColor = if (isSelected) BuildingNavy else Color(0xFFF1F5F9),
                    contentColor = if (isSelected) Color.White else BuildingTextDark,
                    hoverContainerColor = if (isSelected) BuildingBlue else Color(0xFFE0E7FF),
                    hoverContentColor = if (isSelected) Color.White else BuildingNavy,
                    borderColor = if (isSelected) BuildingNavy else BuildingBorder,
                    icon = Icons.Rounded.CheckCircle.takeIf { isSelected },
                    onClick = { activeCategory = cat }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BuildingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeCategory,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = BuildingNavy
                    )
                    Text(
                        text = if (isSwahili) "Hutumika kwa vyumba vya aina hii pekee" else "Applies only to $activeCategory units",
                        fontSize = 11.5.sp,
                        color = BuildingTextMuted
                    )
                }

                when (activeCategory) {
                    "Single Room" -> {
                        ChipSelectionGroup(
                            title = if (isSwahili) "Uwiano wa Choo cha Pamoja" else "Shared Toilet Ratio",
                            subtitle = if (isSwahili) "Idadi ya vyumba kwa choo kimoja" else "Rooms per toilet",
                            options = listOf("1:2", "1:3", "1:4", "1:5+"),
                            selected = details.singleRoomSharedToiletRatio,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(singleRoomSharedToiletRatio = v) } }
                        )
                        ChipSelectionGroup(
                            title = if (isSwahili) "Umeme (LUKU)" else "Electricity (LUKU)",
                            subtitle = if (isSwahili) "Mfumo wa umeme kwa vyumba hivi" else "Electricity arrangement",
                            options = listOf("Shared LUKU", "Independent Submeter", "Included in Rent"),
                            selected = details.singleRoomElectricity,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(singleRoomElectricity = v) } }
                        )
                        ChipSelectionGroup(
                            title = if (isSwahili) "Muda wa Kufunga Geti" else "Gate Curfew",
                            subtitle = if (isSwahili) "Sheria ya muda wa geti" else "Gate closing policy",
                            options = listOf("No Curfew", "10:00 PM", "11:00 PM", "Midnight"),
                            selected = details.singleRoomGateCurfew,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(singleRoomGateCurfew = v) } }
                        )
                        ChipSelectionGroup(
                            title = if (isSwahili) "Chanzo cha Maji" else "Water Source",
                            subtitle = if (isSwahili) "Maji yanayopatikana" else "Primary water supply",
                            options = listOf("DAWASA", "Borehole", "Tank Backup", "DAWASA + Tank"),
                            selected = details.singleRoomWaterSource,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(singleRoomWaterSource = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Mwenye Nyumba Anaishi Hapo?" else "Landlord Lives on Premises?",
                            subtitle = if (isSwahili) "Je, mmiliki anaishi kwenye jengo hili?" else "Is the landlord resident?",
                            value = details.singleRoomLandlordOnPremises,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(singleRoomLandlordOnPremises = v) } }
                        )
                    }

                    "Self-Contained" -> {
                        BooleanChoiceField(
                            title = if (isSwahili) "LUKU ya Kujitegemea" else "Independent LUKU Meter",
                            subtitle = if (isSwahili) "Kila chumba kina mita yake ya umeme" else "Dedicated electricity meter per unit",
                            value = details.selfContainedIndependentLuku,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedIndependentLuku = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Tiles na Gypsum" else "Tiles & Gypsum Ceiling",
                            subtitle = if (isSwahili) "Vyumba vina sakafu ya tiles na gypsum" else "Modern interior finish",
                            value = details.selfContainedTilesAndGypsum,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedTilesAndGypsum = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Kabati la Nguo (Wardrobe)" else "Built-in Wardrobe",
                            subtitle = if (isSwahili) "Kuna kabati la ukutani ndani" else "Built-in closet included",
                            value = details.selfContainedWardrobe,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedWardrobe = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Akiba ya Maji (Tanki/Kisima)" else "Water Backup (Tank/Borehole)",
                            subtitle = if (isSwahili) "Maji ya akiba yanapatikana" else "Continuous water reserve",
                            value = details.selfContainedWaterBackup,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedWaterBackup = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Kuna Fensi / Uzio" else "Fenced Compound",
                            subtitle = if (isSwahili) "Jengo limezungushiwa ukuta/fensi" else "Secured perimeter",
                            value = details.selfContainedIsFenced,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedIsFenced = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Maegesho ya Gari (Parking)" else "Parking Available",
                            subtitle = if (isSwahili) "Nafasi ya kuegesha gari" else "On-site car parking",
                            value = details.selfContainedParking,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(selfContainedParking = v) } }
                        )
                    }

                    "Room & Sitting Room" -> {
                        BooleanChoiceField(
                            title = if (isSwahili) "LUKU ya Kujitegemea" else "Independent LUKU Meter",
                            subtitle = if (isSwahili) "Kila nyumba ina mita yake" else "Dedicated meter per unit",
                            value = details.roomSittingIndependentLuku,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(roomSittingIndependentLuku = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Jiko la Kujitegemea" else "Separate Kitchen",
                            subtitle = if (isSwahili) "Kuna chumba cha jiko ndani" else "Dedicated kitchen area",
                            value = details.roomSittingSeparateKitchen,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(roomSittingSeparateKitchen = v) } }
                        )
                        NumericCounterField(
                            title = if (isSwahili) "Idadi ya Vyoo" else "Number of Toilets",
                            subtitle = if (isSwahili) "Vyoo kwa kila chumba na sebule" else "Toilets per unit",
                            value = details.roomSittingToiletsCount,
                            minValue = 1,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(roomSittingToiletsCount = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Kuna Fensi / Uzio" else "Fenced Compound",
                            subtitle = if (isSwahili) "Eneo lenye uzio wa usalama" else "Secured perimeter",
                            value = details.roomSittingIsFenced,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(roomSittingIsFenced = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Maegesho ya Gari" else "Parking Available",
                            subtitle = if (isSwahili) "Nafasi ya gari ipo" else "On-site parking",
                            value = details.roomSittingParking,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(roomSittingParking = v) } }
                        )
                    }

                    "Apartment" -> {
                        NumericCounterField(
                            title = if (isSwahili) "Vyumba vya Kulala" else "Bedrooms",
                            subtitle = if (isSwahili) "Idadi ya vyumba kwa kila fleti" else "Bedrooms per apartment",
                            value = details.apartmentBedrooms,
                            minValue = 1,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(apartmentBedrooms = v) } }
                        )
                        NumericCounterField(
                            title = if (isSwahili) "Mabafu / Vyoo" else "Bathrooms",
                            subtitle = if (isSwahili) "Idadi ya mabafu kwa kila fleti" else "Bathrooms per apartment",
                            value = details.apartmentBathrooms,
                            minValue = 1,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(apartmentBathrooms = v) } }
                        )
                        ChipSelectionGroup(
                            title = if (isSwahili) "Samani (Furnishing)" else "Furnishing Status",
                            subtitle = if (isSwahili) "Hali ya samani za ndani" else "Furniture included",
                            options = listOf("Unfurnished", "Semi-Furnished", "Fully Furnished"),
                            selected = details.apartmentFurnishing,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(apartmentFurnishing = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Jenereta ya Akiba" else "Standby Generator",
                            subtitle = if (isSwahili) "Umeme wa dharura upo" else "Backup power available",
                            value = details.apartmentGenerator,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(apartmentGenerator = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Kiyoyozi (AC)" else "Air Conditioning (AC)",
                            subtitle = if (isSwahili) "AC imefungwa ndani" else "AC installed",
                            value = details.apartmentAirConditioning,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(apartmentAirConditioning = v) } }
                        )
                    }

                    "House" -> {
                        NumericCounterField(
                            title = if (isSwahili) "Vyumba vya Kulala" else "Bedrooms",
                            subtitle = if (isSwahili) "Jumla ya vyumba vya kulala" else "Total bedrooms",
                            value = details.houseBedrooms,
                            minValue = 1,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(houseBedrooms = v) } }
                        )
                        NumericCounterField(
                            title = if (isSwahili) "Vyumba Master" else "Master Bedrooms",
                            subtitle = if (isSwahili) "Vyumba vyenye choo ndani" else "En-suite bedrooms",
                            value = details.houseMasterBedrooms,
                            minValue = 0,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(houseMasterBedrooms = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Inajitegemea (Standalone)" else "Standalone Compound",
                            subtitle = if (isSwahili) "Nyumba ina uwanja wake pekee" else "Private compound",
                            value = details.houseIsStandalone,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(houseIsStandalone = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "LUKU ya Kujitegemea" else "Independent LUKU",
                            subtitle = if (isSwahili) "Mita ya umeme ya kujitegemea" else "Dedicated LUKU meter",
                            value = details.houseIndependentLuku,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(houseIndependentLuku = v) } }
                        )
                        NumericCounterField(
                            title = if (isSwahili) "Nafasi za Magari (Parking)" else "Parking Capacity",
                            subtitle = if (isSwahili) "Idadi ya magari yanayoweza kuegeshwa" else "Number of cars",
                            value = details.houseParkingCapacity,
                            minValue = 0,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(houseParkingCapacity = v) } }
                        )
                    }

                    else -> {
                        // Office / Frame
                        ChipSelectionGroup(
                            title = if (isSwahili) "Aina ya Eneo la Biashara" else "Space Type",
                            subtitle = if (isSwahili) "Fremu au Ofisi" else "Commercial space style",
                            options = listOf("Frame", "Office Suite", "Shop", "Showroom"),
                            selected = details.officeSpaceType,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(officeSpaceType = v) } }
                        )
                        ChipSelectionGroup(
                            title = if (isSwahili) "Mfumo wa Umeme" else "Electricity Phase",
                            subtitle = if (isSwahili) "Single au Three Phase" else "Power phase",
                            options = listOf("Single Phase", "Three Phase"),
                            selected = details.officeElectricityPhase,
                            onSelect = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(officeElectricityPhase = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Inatazamana na Barabara Kuu" else "Faces Main Road",
                            subtitle = if (isSwahili) "Mwonekano mzuri kwa wateja" else "High foot-traffic frontage",
                            value = details.officeFacesMainRoad,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(officeFacesMainRoad = v) } }
                        )
                        BooleanChoiceField(
                            title = if (isSwahili) "Choo cha Ndani" else "Private Toilet",
                            subtitle = if (isSwahili) "Kina choo ndani ya fremu/ofisi" else "Internal restroom",
                            value = details.officePrivateToilet,
                            onChange = { v -> onUpdateCategoryDetails(activeCategory) { it.copy(officePrivateToilet = v) } }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Shared Building Amenities
        Text(
            text = if (isSwahili) "Huduma za Pamoja za Jengo (Hiari)" else "Shared Building Amenities (Optional)",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = BuildingTextDark
        )
        Spacer(Modifier.height(8.dp))
        val buildingAmenities = listOf(
            "24/7 Water", "DAWASA", "Standby Generator", "24/7 Security Guard",
            "CCTV", "Parking", "Fenced", "WiFi", "Garbage Collection", "Paved Compound"
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            buildingAmenities.forEach { amenity ->
                val isSelected = amenity in state.selectedAmenities
                HoverableBadge(
                    text = amenity,
                    containerColor = if (isSelected) BuildingNavy else Color(0xFFF1F5F9),
                    contentColor = if (isSelected) Color.White else BuildingTextDark,
                    hoverContainerColor = if (isSelected) BuildingBlue else Color(0xFFE0E7FF),
                    hoverContentColor = if (isSelected) Color.White else BuildingNavy,
                    borderColor = if (isSelected) BuildingNavy else BuildingBorder,
                    icon = Icons.Rounded.Check.takeIf { isSelected },
                    onClick = { onToggleAmenity(amenity) }
                )
            }
        }
    }
}

// =============================================================================
// BUILDING STEP 4: BUILDING PHOTOS, LIVE PREVIEW & PUBLISH SUMMARY
// =============================================================================

@Composable
internal fun BuildingStep4MediaReview(
    state: PropertyFormState,
    onAddImages: () -> Unit,
    onRemoveImageAt: (Int) -> Unit,
    onSetCoverImage: (Int) -> Unit,
    onRemoveAllImages: () -> Unit,
    onAddVideo: () -> Unit,
    onRemoveVideo: () -> Unit,
    onAddContract: () -> Unit,
    onRemoveContract: () -> Unit,
    onOwnerAuthorizedChanged: (Boolean) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    val totalPhotos = state.existingImages.size + state.images.size
    val totalUnits = state.generatedUnits.size
    val floorsCount = state.buildingFloors.size
    val categoryBreakdown = state.generatedUnits.groupBy {
        it.category?.takeIf { c -> c.isNotBlank() } ?: it.propertyType?.takeIf { c -> c.isNotBlank() } ?: "Single Room"
    }
    val minRent = state.generatedUnits.mapNotNull { it.price.takeIf { p -> p > 0 } }.minOrNull() ?: 0.0
    val maxRent = state.generatedUnits.mapNotNull { it.price.takeIf { p -> p > 0 } }.maxOrNull() ?: 0.0
    val rentRangeText = when {
        minRent <= 0.0 -> "—"
        minRent == maxRent -> "${CurrencyUtils.formatTzs(minRent)}/mo"
        else -> "${CurrencyUtils.formatTzs(minRent)} – ${CurrencyUtils.formatTzs(maxRent)}/mo"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Shared building media info banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFEEF2FF),
            border = BorderStroke(1.dp, Color(0xFFC7D2FE)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, tint = BuildingNavy, modifier = Modifier.size(18.dp))
                Text(
                    text = strings.buildingSharedPhotosNote,
                    fontSize = 12.sp,
                    color = BuildingNavy,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // 1. Shared Building Photos & Optional Video/Contract
        SingleRoomStep2Photos(
            state = state,
            onAddImages = onAddImages,
            onRemoveImageAt = onRemoveImageAt,
            onSetCoverImage = onSetCoverImage,
            onRemoveAllImages = onRemoveAllImages,
            onAddVideo = onAddVideo,
            onRemoveVideo = onRemoveVideo,
            onAddContract = onAddContract,
            onRemoveContract = onRemoveContract
        )

        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = BuildingBorder)
        Spacer(Modifier.height(20.dp))

        // 2. Live Building Preview Card
        SectionTitle(
            title = strings.livePreviewTitle,
            subtitle = if (isSwahili) "Hivi ndivyo jengo lako na vyumba vyake vitaonekana" else "How your building and units will appear on ROOMIFY",
            icon = Icons.Rounded.Visibility
        )
        Spacer(Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, BuildingNavy.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.propertyName.ifBlank { if (isSwahili) "Jengo Jipya" else "New Building" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BuildingNavy
                    )
                    HoverableBadge(
                        text = "$totalUnits ${strings.unitsCountLabel}",
                        containerColor = Color(0xFFDCFCE7),
                        contentColor = Color(0xFF15803D),
                        hoverContainerColor = Color(0xFFBBF7D0),
                        hoverContentColor = Color(0xFF14532D),
                        borderColor = Color(0xFF86EFAC),
                        icon = Icons.Rounded.Apartment
                    )
                }

                Text(
                    text = "${state.mtaa.ifBlank { "—" }}, ${state.district}, ${state.region}",
                    fontSize = 13.sp,
                    color = BuildingTextMuted
                )

                Text(
                    text = rentRangeText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BuildingTextDark
                )

                if (categoryBreakdown.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoryBreakdown.forEach { (cat, list) ->
                            HoverableBadge(
                                text = "$cat · ${list.size}",
                                containerColor = Color(0xFFEEF2FF),
                                contentColor = Color(0xFF3730A3),
                                hoverContainerColor = BuildingNavy,
                                hoverContentColor = Color.White,
                                borderColor = Color(0xFFC7D2FE)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // 3. Publish Summary Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BuildingSurfaceMuted,
            border = BorderStroke(1.dp, BuildingBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.publishSummaryTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BuildingTextDark
                )
                SummaryRow(strings.buildingNameLabel, state.propertyName.ifBlank { "—" }, BuildingTextDark, true)
                SummaryRow(strings.floorsCountLabel, "$floorsCount", BuildingTextDark, false)
                SummaryRow(strings.unitsCountLabel, "$totalUnits", BuildingNavy, true)
                SummaryRow(
                    if (isSwahili) "Muda wa Advance" else "Rent Advance",
                    if (isSwahili) "Miezi ${state.advanceMonths}" else "${state.advanceMonths} months",
                    BuildingTextDark,
                    false
                )
                SummaryRow(strings.photosCountLabel, "$totalPhotos", if (totalPhotos >= 3) BuildingGreen else Color(0xFFDC2626), true)
                SummaryRow(strings.phoneNumber, state.contactPhone.ifBlank { "—" }, BuildingTextDark, false)
            }
        }

        Spacer(Modifier.height(16.dp))

        // 4. Owner Authorization Confirmation
        Surface(
            onClick = { onOwnerAuthorizedChanged(!state.ownerAuthorized) },
            shape = RoundedCornerShape(12.dp),
            color = if (state.ownerAuthorized) Color(0xFFF0FDF4) else Color.White,
            border = BorderStroke(
                1.dp,
                when {
                    state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized") -> Color(0xFFDC2626)
                    state.ownerAuthorized -> BuildingGreen
                    else -> BuildingBorder
                }
            ),
            modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.ownerAuthorized,
                    onCheckedChange = onOwnerAuthorizedChanged,
                    colors = CheckboxDefaults.colors(checkedColor = BuildingGreen)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSwahili) "Ninatangaza kama mmiliki au mwakilishi aliyeidhinishwa." else "I confirm that I am the owner or authorized representative.",
                    fontSize = 12.5.sp,
                    color = BuildingTextDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) {
            ValidationErrorText(strings.errOwnerAuthRequired)
        }
    }
}
