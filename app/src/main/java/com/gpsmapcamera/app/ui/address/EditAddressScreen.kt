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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gpsmapcamera.app.core.data.local.CustomAddress
import com.gpsmapcamera.app.core.geocoder.CustomAddressMatcher
import java.util.Locale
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
    savedAddresses: List<CustomAddress>,
    activeCustomAddressId: Long?,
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
            mapThumbnail = mapThumbnail,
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
    mapThumbnail: Bitmap?,
    onSave: (CustomAddress) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var addressName by remember { mutableStateOf(initial.name) }
    var addressLine by remember { mutableStateOf(initial.addressLine) }
    var city by remember { mutableStateOf(initial.city) }
    var state by remember { mutableStateOf(initial.state) }
    var country by remember { mutableStateOf(initial.country.ifBlank { "India" }) }
    var radiusMeters by remember { mutableIntStateOf(initial.radiusMeters) }

    // Coordinates are strictly locked to real hardware GPS (cannot be manually typed!)
    var anchorLat by remember {
        mutableStateOf(if (initial.anchorLatitude != 0.0) initial.anchorLatitude else currentLatitude)
    }
    var anchorLon by remember {
        mutableStateOf(if (initial.anchorLongitude != 0.0) initial.anchorLongitude else currentLongitude)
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
                        text = if (initial.id == 0L) "Add Custom Address" else "Edit Address",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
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
            // 1. Visual Geofence Map Header with Green Radius Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                if (mapThumbnail != null) {
                    Image(
                        bitmap = remember(mapThumbnail) { mapThumbnail.asImageBitmap() },
                        contentDescription = "Location preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 36.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawLine(Color(0x22FFFFFF), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(Color(0x22FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                }

                // Green geofence radius indicator circle
                val circleFraction = when (radiusMeters) {
                    25 -> 0.34f
                    50 -> 0.45f
                    100 -> 0.56f
                    250 -> 0.68f
                    500 -> 0.78f
                    1000 -> 0.88f
                    else -> 0.94f
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radiusPx = (minOf(size.width, size.height) * 0.48f) * circleFraction
                    drawCircle(
                        color = Color(0x4422C55E),
                        radius = radiusPx,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xFF16A34A),
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "GPS Locked Pin",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(34.dp)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xCC0F172A))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AccentYellow,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "GPS Coordinates Locked • Radius ${formatRadius(radiusMeters)}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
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
                    placeholder = { Text("e.g. Site A - Village Tower / Substation") },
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

                // 3. Editable Address Shown on Photos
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
                    label = { Text("Address (Village / Ward / Street / Landmark)") },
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
                        label = { Text("City / Village") },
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
                    text = "Map coordinates (Locked)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                val coordDisplay = if (anchorLat != 0.0 || anchorLon != 0.0) {
                    String.format(Locale.US, "%.6f, %.6f", anchorLat, anchorLon)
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
                    if (anchorLat != 0.0 || anchorLon != 0.0) {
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
                    text = "Coordinates are locked to hardware GPS so stamped photos always record authentic location.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                if (initial.id > 0L && (currentLatitude != 0.0 || currentLongitude != 0.0)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFEFF6FF))
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                            .clickable {
                                anchorLat = currentLatitude
                                anchorLon = currentLongitude
                                Toast.makeText(context, "Updated area center to current live GPS", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = Color(0xFF1D4ED8),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Move area center to my current live GPS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1D4ED8)
                        )
                    }
                }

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
                                anchorLatitude = anchorLat,
                                anchorLongitude = anchorLon,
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

private fun formatRadius(meters: Int): String = when {
    meters <= 0 -> "Always"
    meters >= 1000 -> "${meters / 1000} km"
    else -> "$meters m"
}
