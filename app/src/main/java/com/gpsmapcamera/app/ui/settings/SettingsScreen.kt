package com.gpsmapcamera.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gpsmapcamera.app.core.camera.OrientationLockMode
import com.gpsmapcamera.app.core.connectivity.ConnectivityMode
import com.gpsmapcamera.app.core.overlay.MapTileType
import com.gpsmapcamera.app.core.settings.AppThemeMode
import com.gpsmapcamera.app.core.settings.FlashOption
import com.gpsmapcamera.app.core.settings.PhotoQualityOption
import com.gpsmapcamera.app.core.settings.ScreenTapAction
import com.gpsmapcamera.app.core.settings.VideoQualityOption
import com.gpsmapcamera.app.core.settings.VolumeButtonAction
import com.gpsmapcamera.app.ui.camera.AppFlashMode
import com.gpsmapcamera.app.ui.camera.CameraUiState

private val ActiveYellow = Color(0xFFFACC15)

private enum class SettingsSubPage(val title: String) {
    APP_THEME("App Theme"),
    PHOTO_QUALITY("Photo Quality"),
    VIDEO_QUALITY("Video Quality"),
    VOLUME_ACTION("Volume Button Action"),
    TAP_ACTION("Screen Tap Action"),
    FLASH_MODE("Flash Mode"),
    EXPOSURE("Exposure (EV)"),
    STAMP_ORIENTATION("Stamp Orientation"),
    MAP_TYPE("Map Type")
}

@Composable
fun SettingsScreen(
    uiState: CameraUiState,
    appVersionName: String,
    onSelectAppTheme: (AppThemeMode) -> Unit,
    onSelectPhotoQuality: (PhotoQualityOption) -> Unit,
    onSelectVideoQuality: (VideoQualityOption) -> Unit,
    onSelectVolumeAction: (VolumeButtonAction) -> Unit,
    onSelectScreenTapAction: (ScreenTapAction) -> Unit,
    onSelectStampOrientation: (OrientationLockMode) -> Unit,
    onSelectFlashOption: (FlashOption) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onSelectExposure: (Int) -> Unit,
    onToggleQr: (Boolean) -> Unit,
    onToggleDms: (Boolean) -> Unit,
    onSelectMapTileType: (MapTileType) -> Unit,
    onToggleForceOffline: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit
) {
    var activeSubPage by remember { mutableStateOf<SettingsSubPage?>(null) }

    BackHandler(enabled = activeSubPage != null) {
        activeSubPage = null
    }

    val subPage = activeSubPage
    if (subPage != null) {
        when (subPage) {
            SettingsSubPage.APP_THEME -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = AppThemeMode.entries.map { it to it.label },
                    selected = uiState.appTheme,
                    onSelect = { onSelectAppTheme(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.PHOTO_QUALITY -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = PhotoQualityOption.entries.map { it to it.label },
                    selected = uiState.photoQuality,
                    onSelect = { onSelectPhotoQuality(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.VIDEO_QUALITY -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = VideoQualityOption.entries.map { it to it.label },
                    selected = uiState.videoQuality,
                    onSelect = { onSelectVideoQuality(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.VOLUME_ACTION -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = VolumeButtonAction.entries.map { it to it.label },
                    selected = uiState.volumeButtonAction,
                    onSelect = { onSelectVolumeAction(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.TAP_ACTION -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = ScreenTapAction.entries.map { it to it.label },
                    selected = uiState.screenTapAction,
                    onSelect = { onSelectScreenTapAction(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.FLASH_MODE -> {
                val currentFlash = when (uiState.flashMode) {
                    AppFlashMode.AUTO -> FlashOption.AUTO
                    AppFlashMode.ON -> FlashOption.ON
                    AppFlashMode.TORCH -> FlashOption.TORCH
                    AppFlashMode.OFF -> FlashOption.OFF
                }
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = FlashOption.entries.map { it to it.label },
                    selected = currentFlash,
                    onSelect = { onSelectFlashOption(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.EXPOSURE -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = listOf(-2, -1, 0, 1, 2).map { ev ->
                        val label = if (ev > 0) "+$ev EV" else if (ev < 0) "$ev EV" else "0 (Default)"
                        ev to label
                    },
                    selected = uiState.exposureCompensation,
                    onSelect = { onSelectExposure(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.STAMP_ORIENTATION -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = listOf(
                        OrientationLockMode.AUTO to "Automatic",
                        OrientationLockMode.PORTRAIT to "Portrait",
                        OrientationLockMode.LANDSCAPE to "Landscape"
                    ),
                    selected = uiState.stampOrientation,
                    onSelect = { onSelectStampOrientation(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
            SettingsSubPage.MAP_TYPE -> {
                SingleChoiceSettingsPage(
                    title = subPage.title,
                    options = listOf(
                        MapTileType.GOOGLE_STREET to "Google Street",
                        MapTileType.GOOGLE_HYBRID to "Google Satellite"
                    ),
                    selected = uiState.mapTileType,
                    onSelect = { onSelectMapTileType(it); activeSubPage = null },
                    onBack = { activeSubPage = null }
                )
            }
        }
        return
    }

    val orientationLabel = when (uiState.stampOrientation) {
        OrientationLockMode.AUTO -> "Automatic"
        OrientationLockMode.PORTRAIT -> "Portrait"
        OrientationLockMode.LANDSCAPE -> "Landscape"
    }
    val flashLabel = when (uiState.flashMode) {
        AppFlashMode.AUTO -> "Auto"
        AppFlashMode.ON -> "On"
        AppFlashMode.TORCH -> "Torch"
        AppFlashMode.OFF -> "Off"
    }
    val evLabel = when {
        uiState.exposureCompensation > 0 -> "+${uiState.exposureCompensation} EV"
        uiState.exposureCompensation < 0 -> "${uiState.exposureCompensation} EV"
        else -> "0"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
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
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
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
                .navigationBarsPadding()
        ) {
            SectionHeader("GENERAL")

            NavigationSettingRow(
                icon = Icons.Rounded.Brightness6,
                title = "App Theme",
                value = uiState.appTheme.label,
                onClick = { activeSubPage = SettingsSubPage.APP_THEME }
            )
            ItemDivider()
            SwitchSettingRow(
                icon = Icons.Rounded.WifiOff,
                title = "Offline Mode (Forced)",
                subtitle = "Use on-device Assam, Manipur & NE address DB",
                checked = uiState.connectivityMode == ConnectivityMode.FORCE_OFFLINE,
                onCheckedChange = onToggleForceOffline
            )

            SectionHeader("CAMERA")

            NavigationSettingRow(
                icon = Icons.Rounded.PhotoSizeSelectLarge,
                title = "Photo Quality",
                value = uiState.photoQuality.label,
                onClick = { activeSubPage = SettingsSubPage.PHOTO_QUALITY }
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.Videocam,
                title = "Video Quality",
                value = uiState.videoQuality.label,
                onClick = { activeSubPage = SettingsSubPage.VIDEO_QUALITY }
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.VolumeUp,
                title = "Volume Button Action",
                value = uiState.volumeButtonAction.label,
                onClick = { activeSubPage = SettingsSubPage.VOLUME_ACTION }
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.CenterFocusStrong,
                title = "Screen Tap Action",
                value = uiState.screenTapAction.label,
                onClick = { activeSubPage = SettingsSubPage.TAP_ACTION }
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.FlashOn,
                title = "Flash Mode",
                value = flashLabel,
                onClick = { activeSubPage = SettingsSubPage.FLASH_MODE }
            )
            ItemDivider()
            SwitchSettingRow(
                icon = Icons.Rounded.NightsStay,
                title = "Night Mode",
                subtitle = "Low-light enhancement during photo capture",
                checked = uiState.isNightMode,
                onCheckedChange = onToggleNightMode
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.Exposure,
                title = "Exposure (EV)",
                value = evLabel,
                onClick = { activeSubPage = SettingsSubPage.EXPOSURE }
            )

            SectionHeader("STAMP")

            NavigationSettingRow(
                icon = Icons.Rounded.ScreenRotation,
                title = "Stamp Orientation",
                value = orientationLabel,
                onClick = { activeSubPage = SettingsSubPage.STAMP_ORIENTATION }
            )
            ItemDivider()
            NavigationSettingRow(
                icon = Icons.Rounded.Map,
                title = "Map Type",
                value = uiState.mapTileType.label,
                onClick = { activeSubPage = SettingsSubPage.MAP_TYPE }
            )
            ItemDivider()
            SwitchSettingRow(
                icon = Icons.Rounded.QrCode2,
                title = "Show QR Code",
                subtitle = "Embed Google Maps location QR on stamps",
                checked = uiState.showQr,
                onCheckedChange = onToggleQr
            )
            ItemDivider()
            SwitchSettingRow(
                icon = Icons.Rounded.CompassCalibration,
                title = "DMS Coordinates",
                subtitle = "Display coordinates in Degrees/Minutes/Seconds",
                checked = uiState.useDms,
                onCheckedChange = onToggleDms
            )

            SectionHeader("ABOUT")

            NavigationSettingRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "Check for Updates",
                value = "v$appVersionName",
                onClick = {
                    onCheckForUpdates()
                    onBack()
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun ItemDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun NavigationSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SwitchSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF0F172A)
            )
        )
    }
}

@Composable
private fun <T> SingleChoiceSettingsPage(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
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
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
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
                .navigationBarsPadding()
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            options.forEachIndexed { index, (value, label) ->
                val isSelected = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(value) }
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 16.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(ActiveYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (index < options.size - 1) {
                    ItemDivider()
                }
            }
        }
    }
}
