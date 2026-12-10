package com.gpsmapcamera.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.gpsmapcamera.app.core.data.GalleryRepository
import com.gpsmapcamera.app.core.settings.AppThemeMode
import com.gpsmapcamera.app.ui.camera.CameraScreen
import com.gpsmapcamera.app.ui.camera.CameraViewModel
import com.gpsmapcamera.app.ui.gallery.GalleryScreen
import com.gpsmapcamera.app.ui.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

enum class AppDestination {
    CAMERA,
    GALLERY,
    SETTINGS
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val cameraViewModel: CameraViewModel by viewModels()

    @Inject
    lateinit var galleryRepository: GalleryRepository

    private val requiredPermissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.RECORD_AUDIO
    )

    private var hasPermissions by mutableStateOf(false)
    private var currentDestination by mutableStateOf(AppDestination.CAMERA)

    private val locationSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            cameraViewModel.onLocationSettingsEnabled()
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val cameraGranted = results[Manifest.permission.CAMERA] == true
        val locationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermissions = cameraGranted && locationGranted
        if (hasPermissions) {
            checkLocationSettingsIfDisabled()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the screen on while camera is active to prevent display sleep / video recording interruption
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        checkAndRequestPermissions()

        setContent {
            val uiState by cameraViewModel.uiState.collectAsState()
            val isDarkTheme = when (uiState.appTheme) {
                AppThemeMode.SYSTEM_DEFAULT -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val colorScheme = if (isDarkTheme) {
                darkColorScheme(
                    background = Color(0xFF0F172A),
                    surface = Color(0xFF1E293B),
                    onBackground = Color.White,
                    onSurface = Color.White,
                    onSurfaceVariant = Color(0xFF94A3B8)
                )
            } else {
                lightColorScheme(
                    background = Color.White,
                    surface = Color.White,
                    onBackground = Color(0xFF111827),
                    onSurface = Color(0xFF111827),
                    onSurfaceVariant = Color(0xFF6B7280)
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    if (hasPermissions) {
                        when (currentDestination) {
                            AppDestination.CAMERA -> {
                                CameraScreen(
                                    viewModel = cameraViewModel,
                                    onOpenGallery = { currentDestination = AppDestination.GALLERY },
                                    onOpenSettings = { currentDestination = AppDestination.SETTINGS },
                                    onPromptLocationSettings = { promptLocationAccuracySettings() }
                                )
                            }
                            AppDestination.GALLERY -> {
                                BackHandler { currentDestination = AppDestination.CAMERA }
                                GalleryScreen(
                                    galleryRepository = galleryRepository,
                                    onBackToCamera = { currentDestination = AppDestination.CAMERA }
                                )
                            }
                            AppDestination.SETTINGS -> {
                                BackHandler { currentDestination = AppDestination.CAMERA }
                                val versionName = remember {
                                    try {
                                        @Suppress("DEPRECATION")
                                        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.3.3"
                                    } catch (_: Exception) {
                                        "1.3.3"
                                    }
                                }
                                SettingsScreen(
                                    uiState = uiState,
                                    appVersionName = versionName,
                                    onSelectAppTheme = { cameraViewModel.setAppTheme(it) },
                                    onSelectPhotoQuality = { cameraViewModel.setPhotoQuality(it) },
                                    onSelectVideoQuality = { cameraViewModel.setVideoQuality(it) },
                                    onSelectVolumeAction = { cameraViewModel.setVolumeButtonAction(it) },
                                    onSelectScreenTapAction = { cameraViewModel.setScreenTapAction(it) },
                                    onSelectStampOrientation = { cameraViewModel.setStampOrientation(it) },
                                    onSelectFlashOption = { cameraViewModel.setFlashOption(it) },
                                    onToggleNightMode = { cameraViewModel.setNightModeEnabled(it) },
                                    onSelectExposure = { cameraViewModel.setExposureLevel(it) },
                                    onToggleQr = { cameraViewModel.setShowQrEnabled(it) },
                                    onToggleDms = { cameraViewModel.setUseDmsEnabled(it) },
                                    onSelectMapTileType = { cameraViewModel.setMapTileType(it) },
                                    onToggleForceOffline = { cameraViewModel.setForceOfflineEnabled(it) },
                                    onCheckForUpdates = { cameraViewModel.checkForUpdatesManual() },
                                    onBack = { currentDestination = AppDestination.CAMERA }
                                )
                            }
                        }
                    } else {
                        PermissionRationaleScreen(
                            onRequestPermissions = { checkAndRequestPermissions() }
                        )
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (hasPermissions && currentDestination == AppDestination.CAMERA) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                if (cameraViewModel.handleVolumeKey(isVolumeUp = true)) return true
            } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if (cameraViewModel.handleVolumeKey(isVolumeUp = false)) return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        if (hasPermissions && currentDestination == AppDestination.CAMERA) {
            checkLocationSettingsIfDisabled()
        }
    }

    fun promptLocationAccuracySettings() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).build()
        val builder = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .setAlwaysShow(true)

        val client = LocationServices.getSettingsClient(this)
        client.checkLocationSettings(builder.build())
            .addOnFailureListener { exception ->
                if (exception is ResolvableApiException) {
                    try {
                        val intentSenderRequest = IntentSenderRequest.Builder(exception.resolution).build()
                        locationSettingsLauncher.launch(intentSenderRequest)
                    } catch (e: Exception) {
                        try {
                            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        } catch (_: Exception) {}
                    }
                } else {
                    try {
                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    } catch (_: Exception) {}
                }
            }
    }

    private fun isLocationDisabled(): Boolean {
        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            !lm.isLocationEnabled
        } else {
            !lm.isProviderEnabled(LocationManager.GPS_PROVIDER) &&
                    !lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    private fun checkLocationSettingsIfDisabled() {
        if (isLocationDisabled()) {
            promptLocationAccuracySettings()
        }
    }

    private fun checkAndRequestPermissions() {
        val allGranted = requiredPermissions.all { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            hasPermissions = true
            checkLocationSettingsIfDisabled()
        } else {
            permissionLauncher.launch(requiredPermissions)
        }
    }
}

@Composable
fun PermissionRationaleScreen(
    onRequestPermissions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "GPS Map Camera",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "This app requires Camera, Audio, and Location permissions to capture photos and videos with burned-in GPS stamps, Plus Codes, and date stamps — both online and in airplane mode.",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                Text("Grant Permissions", fontWeight = FontWeight.Bold)
            }
        }
    }
}
