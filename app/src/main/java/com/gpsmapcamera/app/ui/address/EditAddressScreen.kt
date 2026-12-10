package com.gpsmapcamera.app.ui.address

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gpsmapcamera.app.core.data.local.CustomAddress
import com.gpsmapcamera.app.core.geocoder.AreaSearchResult
import com.gpsmapcamera.app.core.geocoder.CustomAddressMatcher
import com.gpsmapcamera.app.core.geocoder.ResolvedAddress
import com.gpsmapcamera.app.core.overlay.MapTileProjection
import com.gpsmapcamera.app.core.overlay.MapTileType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

private val AccentYellow = Color(0xFFFACC15)
private val DeepNavy = Color(0xFF0F172A)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF6B7280)
private val SurfaceBg = Color(0xFFF8FAFC)

@Composable
fun EditAddressScreen(
    currentLatitude: Double,
    currentLongitude: Double,
    detectedAddressLine: String?,
    detectedCity: String?,
    detectedState: String?,
    detectedCountry: String?,
    mapThumbnail: Bitmap?,
    initialMapType: MapTileType,
    savedAddresses: List<CustomAddress>,
    activeCustomAddressId: Long?,
    onResolveAddressAtPoint: suspend (Double, Double) -> ResolvedAddress,
    onLoadMapTile: suspend (Int, Int, Int, MapTileType) -> Bitmap?,
    onSearchArea: suspend (String) -> List<AreaSearchResult>,
    onSelectDetected: () -> Unit,
    onSelectCustom: (CustomAddress) -> Unit,
    onSaveCustom: (CustomAddress) -> Unit,
    onDeleteCustom: (CustomAddress) -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<CustomAddress?>(null) }

    if (editingItem != null) {
        CustomAddressEditorView(
            initial = editingItem!!,
            currentLatitude = currentLatitude,
            currentLongitude = currentLongitude,
            initialMapType = initialMapType,
            onResolveAddressAtPoint = onResolveAddressAtPoint,
            onLoadMapTile = onLoadMapTile,
            onSearchArea = onSearchArea,
            onSave = { saved ->
                onSaveCustom(saved)
                editingItem = null
                onBack()
            },
            onBack = { editingItem = null }
        )
    } else {
        AddressListView(
            currentLatitude = currentLatitude,
            currentLongitude = currentLongitude,
            detectedAddressLine = detectedAddressLine,
            detectedCity = detectedCity,
            detectedState = detectedState,
            detectedCountry = detectedCountry,
            mapThumbnail = mapThumbnail,
            savedAddresses = savedAddresses,
            activeCustomAddressId = activeCustomAddressId,
            onSelectDetected = {
                onSelectDetected()
                onBack()
            },
            onSelectCustom = { addr ->
                onSelectCustom(addr)
                onBack()
            },
            onAddNew = {
                editingItem = CustomAddress(
                    id = 0L,
                    name = "",
                    addressLine = detectedAddressLine ?: "",
                    city = detectedCity ?: "",
                    state = detectedState ?: "Manipur",
                    country = detectedCountry ?: "India",
                    anchorLatitude = currentLatitude,
                    anchorLongitude = currentLongitude,
                    radiusMeters = 50
                )
            },
            onEditCustom = { addr -> editingItem = addr },
            onDeleteCustom = onDeleteCustom,
            onBack = onBack
        )
    }
}

@Composable
private fun AddressListView(
    currentLatitude: Double,
    currentLongitude: Double,
    detectedAddressLine: String?,
    detectedCity: String?,
    detectedState: String?,
    detectedCountry: String?,
    mapThumbnail: Bitmap?,
    savedAddresses: List<CustomAddress>,
    activeCustomAddressId: Long?,
    onSelectDetected: () -> Unit,
    onSelectCustom: (CustomAddress) -> Unit,
    onAddNew: () -> Unit,
    onEditCustom: (CustomAddress) -> Unit,
    onDeleteCustom: (CustomAddress) -> Unit,
    onBack: () -> Unit
) {
    val isDetectedActive = activeCustomAddressId == null
    val detectedHeadline = listOfNotNull(
        detectedCity?.takeIf { it.isNotBlank() },
        detectedState?.takeIf { it.isNotBlank() },
        detectedCountry?.takeIf { it.isNotBlank() }
    ).joinToString(", ").ifBlank { "Detecting location..." }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "Edit Address",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNew,
                containerColor = AccentYellow,
                contentColor = DeepNavy,
                shape = CircleShape,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Custom Address",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Detected Address Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDetected() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE2E8F0)),
                    contentAlignment = Alignment.Center
                ) {
                    if (mapThumbnail != null) {
                        Image(
                            bitmap = remember(mapThumbnail) { mapThumbnail.asImageBitmap() },
                            contentDescription = "Detected map",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Detected address",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detectedHeadline,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Text(
                        text = detectedAddressLine ?: "Acquiring GPS...",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                    if (currentLatitude != 0.0 || currentLongitude != 0.0) {
                        Text(
                            text = String.format(Locale.US, "Lat %.5f Long %.5f (Locked)", currentLatitude, currentLongitude),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isDetectedActive) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AccentYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Text(
                text = "Saved addresses",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )

            if (savedAddresses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Tap ",
                                fontSize = 15.sp,
                                color = Color(0xFF4B5563)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(AccentYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = DeepNavy,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = " to edit the detected address shown",
                                fontSize = 15.sp,
                                color = Color(0xFF4B5563)
                            )
                        }
                        Text(
                            text = "on your photos and save it for reuse.",
                            fontSize = 15.sp,
                            color = Color(0xFF4B5563),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedAddresses, key = { it.id }) { item ->
                        val isActive = activeCustomAddressId == item.id
                        val hasCoords = currentLatitude != 0.0 || currentLongitude != 0.0
                        val distM = if (hasCoords && (item.anchorLatitude != 0.0 || item.anchorLongitude != 0.0)) {
                            CustomAddressMatcher.distanceMeters(
                                currentLatitude,
                                currentLongitude,
                                item.anchorLatitude,
                                item.anchorLongitude
                            ).roundToInt()
                        } else null
                        val inRange = item.radiusMeters <= 0 || (distM != null && distM <= item.radiusMeters)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) Color(0xFFFEFCE8) else SurfaceBg)
                                .border(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) AccentYellow else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectCustom(item) }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    if (item.name.isNotBlank()) {
                                        Text(
                                            text = item.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8)
                                        )
                                    }
                                    val headline = listOf(item.city, item.state, item.country)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                    Text(
                                        text = headline.ifBlank { "Custom Location" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                }

                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(AccentYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditCustom(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Saved Address",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustom(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete Saved Address",
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = item.addressLine,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val radiusLabel = formatRadius(item.radiusMeters)
                                Text(
                                    text = "Radius: $radiusLabel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary
                                )
                                if (distM != null) {
                                    val distFormatted = if (distM < 1000) "${distM}m away" else String.format(Locale.US, "%.1f km away", distM / 1000.0)
                                    Text(
                                        text = "• $distFormatted" + if (inRange) " (In range)" else " (Out of range)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (inRange) Color(0xFF15803D) else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CustomAddressEditorView(
    initial: CustomAddress,
    currentLatitude: Double,
    currentLongitude: Double,
    initialMapType: MapTileType,
    onResolveAddressAtPoint: suspend (Double, Double) -> ResolvedAddress,
    onLoadMapTile: suspend (Int, Int, Int, MapTileType) -> Bitmap?,
    onSearchArea: suspend (String) -> List<AreaSearchResult>,
    onSave: (CustomAddress) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Locked hardware GPS coordinates: NEVER modified by panning or searching the map!
    val lockedLat = remember(currentLatitude, initial.anchorLatitude) {
        if (currentLatitude != 0.0) currentLatitude else initial.anchorLatitude
    }
    val lockedLon = remember(currentLongitude, initial.anchorLongitude) {
        if (currentLongitude != 0.0) currentLongitude else initial.anchorLongitude
    }

    var addressName by remember { mutableStateOf(initial.name) }
    var addressLine by remember { mutableStateOf(initial.addressLine) }
    var city by remember { mutableStateOf(initial.city) }
    var state by remember { mutableStateOf(initial.state) }
    var country by remember { mutableStateOf(initial.country.ifBlank { "India" }) }
    var radiusMeters by remember { mutableIntStateOf(initial.radiusMeters) }

    // Interactive map camera center (user can pan anywhere to inspect & auto-fill address)
    var mapCenterLat by remember {
        mutableDoubleStateOf(
            when {
                lockedLat != 0.0 -> lockedLat
                else -> 24.8089 // Imphal fallback if GPS not locked yet
            }
        )
    }
    var mapCenterLon by remember {
        mutableDoubleStateOf(
            when {
                lockedLon != 0.0 -> lockedLon
                else -> 93.9421
            }
        )
    }
    var mapZoom by remember { mutableIntStateOf(18) }
    var mapType by remember { mutableStateOf(initialMapType) }
    var hasUserMovedMap by remember { mutableStateOf(false) }
    var isResolvingAddress by remember { mutableStateOf(false) }

    // Area search state
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<AreaSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Automatically resolve Address / City / State / Country when user moves on the map
    LaunchedEffect(mapCenterLat, mapCenterLon, hasUserMovedMap) {
        if (!hasUserMovedMap) return@LaunchedEffect
        isResolvingAddress = true
        delay(380L)
        val resolved = onResolveAddressAtPoint(mapCenterLat, mapCenterLon)
        if (resolved.formattedAddress.isNotBlank() && resolved.formattedAddress != "Acquiring GPS...") {
            addressLine = resolved.formattedAddress
            resolved.city?.let { city = it }
            resolved.state?.let { state = it }
            resolved.country?.let { country = it }
        }
        isResolvingAddress = false
    }

    // Live area search suggestions
    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length < 2) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350L)
        searchResults = onSearchArea(searchQuery)
        isSearching = false
    }

    val radiusOptions = listOf(25, 50, 100, 250, 500, 1000, 0)

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = if (initial.id == 0L) "Edit Address" else "Edit Saved Address",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isResolvingAddress) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                            color = AccentYellow
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Interactive Pannable Slippy Map Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
                    .background(Color(0xFF1E293B))
            ) {
                InteractiveSlippyMap(
                    centerLat = mapCenterLat,
                    centerLon = mapCenterLon,
                    lockedLat = lockedLat,
                    lockedLon = lockedLon,
                    zoom = mapZoom,
                    radiusMeters = radiusMeters,
                    mapType = mapType,
                    onLoadMapTile = onLoadMapTile,
                    onPanBy = { newLat, newLon ->
                        mapCenterLat = newLat
                        mapCenterLon = newLon
                        hasUserMovedMap = true
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top "Search for area" floating bar + dropdown
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search area",
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search for area (online & offline)",
                                        color = TextSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            searchQuery = ""
                                            searchResults = emptyList()
                                        }
                                )
                            }
                        }
                    }

                    if (searchResults.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column {
                                searchResults.take(5).forEachIndexed { idx, res ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                mapCenterLat = res.latitude
                                                mapCenterLon = res.longitude
                                                hasUserMovedMap = true
                                                searchQuery = ""
                                                searchResults = emptyList()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = res.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (res.subtitle.isNotBlank()) {
                                            Text(
                                                text = res.subtitle,
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (idx < minOf(4, searchResults.size - 1)) {
                                        HorizontalDivider(color = Color(0xFFF1F5F9))
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom-left Zoom + / - controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { if (mapZoom < 19) mapZoom++ }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { if (mapZoom > 13) mapZoom-- }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Bottom-right Map Layer Toggle & Snap-to-Locked-GPS controls (matches screenshot)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                                mapType = if (mapType == MapTileType.GOOGLE_HYBRID) {
                                    MapTileType.GOOGLE_STREET
                                } else {
                                    MapTileType.GOOGLE_HYBRID
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Toggle Satellite / Street",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                                if (lockedLat != 0.0 || lockedLon != 0.0) {
                                    mapCenterLat = lockedLat
                                    mapCenterLon = lockedLon
                                    hasUserMovedMap = true
                                    scope.launch {
                                        isResolvingAddress = true
                                        val resolved = onResolveAddressAtPoint(lockedLat, lockedLon)
                                        if (resolved.formattedAddress.isNotBlank()) {
                                            addressLine = resolved.formattedAddress
                                            resolved.city?.let { city = it }
                                            resolved.state?.let { state = it }
                                            resolved.country?.let { country = it }
                                        }
                                        isResolvingAddress = false
                                    }
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Snap back to locked GPS",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Helpful status hint directly under map
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isResolvingAddress) {
                        "Updating address from map..."
                    } else {
                        "Drag map to auto-update address • GPS coordinates stay locked"
                    },
                    fontSize = 11.sp,
                    color = if (isResolvingAddress) Color(0xFF1D4ED8) else TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // 2. Reference Address Name
                Text(
                    text = "Address name",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = addressName,
                    onValueChange = { addressName = it },
                    placeholder = { Text("e.g. Client - Site Pole 4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "For reference only. Not shown on stamp.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 3. Address Shown on Photos (auto-updates as user moves on map, plus manually editable!)
                Text(
                    text = "Address shown on photos",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it },
                    label = { Text("Address") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text("State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 4. Map Coordinates (Strictly Read-Only / Hardware GPS Locked)
                Text(
                    text = "Map coordinates",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                val coordDisplay = if (lockedLat != 0.0 || lockedLon != 0.0) {
                    String.format(Locale.US, "%.6f, %.6f", lockedLat, lockedLon)
                } else {
                    "Waiting for hardware GPS lock..."
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = coordDisplay,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF334155),
                        modifier = Modifier.weight(1f)
                    )
                    if (lockedLat != 0.0 || lockedLon != 0.0) {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("GPS Coordinates", coordDisplay))
                                Toast.makeText(context, "Coordinates copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Coordinates",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "GPS coordinates stay locked to real device location even when moving on the map.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 5. Address Radius Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Address radius",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = formatRadius(radiusMeters),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF15803D)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    radiusOptions.forEach { r ->
                        val selected = radiusMeters == r
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) AccentYellow else Color(0xFFF1F5F9))
                                .border(
                                    1.dp,
                                    if (selected) Color(0xFFEAB308) else Color(0xFFCBD5E1),
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable { radiusMeters = r }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = formatRadius(r),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) DeepNavy else TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val trimmedAddr = addressLine.trim()
                        if (trimmedAddr.isEmpty()) {
                            Toast.makeText(context, "Please enter the address shown on photos", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onSave(
                            CustomAddress(
                                id = initial.id,
                                name = addressName.trim(),
                                addressLine = trimmedAddr,
                                city = city.trim(),
                                state = state.trim(),
                                country = country.trim().ifBlank { "India" },
                                anchorLatitude = lockedLat,
                                anchorLongitude = lockedLon,
                                radiusMeters = radiusMeters
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .navigationBarsPadding(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentYellow,
                        contentColor = DeepNavy
                    )
                ) {
                    Text(
                        text = "Save & Use Address",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InteractiveSlippyMap(
    centerLat: Double,
    centerLon: Double,
    lockedLat: Double,
    lockedLon: Double,
    zoom: Int,
    radiusMeters: Int,
    mapType: MapTileType,
    onLoadMapTile: suspend (Int, Int, Int, MapTileType) -> Bitmap?,
    onPanBy: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val tilePx = 256f * density * 1.15f
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap?>() }

    // Keep fresh reference to latest centerLat/Lon without restarting pointerInput mid-drag!
    val currentCenterLat by rememberUpdatedState(centerLat)
    val currentCenterLon by rememberUpdatedState(centerLon)

    val (centerWorldX, centerWorldY) = MapTileProjection.latLonToWorldPx(centerLat, centerLon, zoom, tilePx)

    val halfW = viewport.width / 2.0
    val halfH = viewport.height / 2.0
    val minTx = floor((centerWorldX - halfW) / tilePx).toInt()
    val maxTx = floor((centerWorldX + halfW) / tilePx).toInt()
    val minTy = floor((centerWorldY - halfH) / tilePx).toInt()
    val maxTy = floor((centerWorldY + halfH) / tilePx).toInt()

    LaunchedEffect(minTx, maxTx, minTy, maxTy, zoom, mapType, viewport) {
        if (viewport.width <= 0 || viewport.height <= 0) return@LaunchedEffect
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val key = "${mapType.name}_${zoom}_${tx}_${ty}"
                if (!loadedTiles.containsKey(key)) {
                    launch {
                        val bmp = onLoadMapTile(tx, ty, zoom, mapType)
                        if (bmp != null) {
                            loadedTiles[key] = bmp
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewport = it }
            .pointerInput(zoom, tilePx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val (wx, wy) = MapTileProjection.latLonToWorldPx(
                        currentCenterLat, currentCenterLon, zoom, tilePx
                    )
                    val (nextLat, nextLon) = MapTileProjection.worldPxToLatLon(
                        wx - dragAmount.x, wy - dragAmount.y, zoom, tilePx
                    )
                    onPanBy(nextLat, nextLon)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle offline grid canvas behind tiles
            val gridStep = 36.dp.toPx()
            var gx = 0f
            while (gx < size.width) {
                drawLine(Color(0x18FFFFFF), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(Color(0x18FFFFFF), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += gridStep
            }

            // Render visible Google Street/Satellite tiles
            if (size.width > 0 && size.height > 0) {
                val tileSizeInt = tilePx.roundToInt().coerceAtLeast(1)
                for (ty in minTy..maxTy) {
                    for (tx in minTx..maxTx) {
                        val key = "${mapType.name}_${zoom}_${tx}_${ty}"
                        val bmp = loadedTiles[key] ?: continue
                        val left = ((tx * tilePx) - (centerWorldX - size.width / 2.0)).roundToInt()
                        val top = ((ty * tilePx) - (centerWorldY - size.height / 2.0)).roundToInt()
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(left, top),
                            dstSize = IntSize(tileSizeInt + 1, tileSizeInt + 1)
                        )
                    }
                }
            }

            // Locked Hardware GPS red pin marker (shows physical position on the map as user pans!)
            if (lockedLat != 0.0 || lockedLon != 0.0) {
                val (gpsWx, gpsWy) = MapTileProjection.latLonToWorldPx(lockedLat, lockedLon, zoom, tilePx)
                val pinX = (gpsWx - (centerWorldX - size.width / 2.0)).toFloat()
                val pinY = (gpsWy - (centerWorldY - size.height / 2.0)).toFloat()
                if (pinX in -40f..(size.width + 40f) && pinY in -40f..(size.height + 40f)) {
                    drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(pinX, pinY))
                    drawCircle(Color(0xFFDC2626), radius = 6.5.dp.toPx(), center = Offset(pinX, pinY))
                }
            }

            // Center Green Geofence Circle (scaled cleanly to radiusMeters at current map zoom)
            val mpp = MapTileProjection.metersPerPixel(centerLat, zoom, tilePx).coerceAtLeast(0.05)
            val effectiveRadiusM = if (radiusMeters > 0) radiusMeters.toDouble() else 120.0
            val geofencePx = (effectiveRadiusM / mpp).toFloat()
                .coerceIn(22.dp.toPx(), minOf(size.width, size.height) * 0.44f)

            drawCircle(
                color = Color(0x4022C55E),
                radius = geofencePx,
                center = center
            )
            drawCircle(
                color = Color(0xFF16A34A),
                radius = geofencePx,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Center Yellow Target Crosshair (shows which building/street is being reverse-geocoded)
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 7.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 2.5.dp.toPx(),
                center = center
            )
        }
    }
}

private fun formatRadius(meters: Int): String = when {
    meters <= 0 -> "Always"
    meters >= 1000 -> "${meters / 1000} km"
    else -> "$meters m"
}
