package com.gpsmapcamera.app.ui.camera

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import com.gpsmapcamera.app.core.settings.ScreenTapAction
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.gpsmapcamera.app.core.update.UpdateState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gpsmapcamera.app.core.overlay.MapTileType
import com.gpsmapcamera.app.ui.components.StatusIndicators
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onPromptLocationSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val latestUiState by rememberUpdatedState(uiState)
    val previewStamp by viewModel.previewStamp.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var previewView: PreviewView? by remember { mutableStateOf(null) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showBrightnessSlider by remember { mutableStateOf(false) }
    var brightnessInteractionTick by remember { mutableIntStateOf(0) }
    val focusRingScale = remember { Animatable(1.2f) }
    val focusRingAlpha = remember { Animatable(1.0f) }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            focusRingScale.snapTo(1.2f)
            focusRingAlpha.snapTo(1.0f)
            launch {
                focusRingScale.animateTo(1.0f, animationSpec = tween(150))
            }
            delay(350)
            focusRingAlpha.animateTo(0.0f, animationSpec = tween(200))
            focusPoint = null
        }
    }

    LaunchedEffect(showBrightnessSlider, brightnessInteractionTick) {
        if (showBrightnessSlider) {
            delay(3200L)
            showBrightnessSlider = false
        }
    }

    // Newest saved photo/video for the round gallery thumbnail (app start and back from Gallery)
    LaunchedEffect(Unit) {
        viewModel.refreshLastMedia()
    }

    var switchTurns by remember { mutableFloatStateOf(0f) }
    val switchRotation by animateFloatAsState(
        targetValue = switchTurns * 180f,
        animationSpec = tween(350),
        label = "switchCameraRotation"
    )

    val deviceRotationDegrees by viewModel.deviceRotationDegrees.collectAsState()
    val animatedDeviceRotation by animateFloatAsState(
        targetValue = deviceRotationDegrees,
        animationSpec = tween(300),
        label = "deviceRotation"
    )

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { error ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(error, duration = androidx.compose.material3.SnackbarDuration.Short)
            viewModel.clearErrorMessage()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Top Bar: Status Pills + Flash Mode + Night Mode + Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    StatusIndicators(
                        networkStatus = uiState.networkStatus,
                        connectivityMode = uiState.connectivityMode,
                        gpsData = uiState.gpsData,
                        onToggleConnectivityMode = { viewModel.toggleConnectivityMode() },
                        onPromptLocationSettings = onPromptLocationSettings
                    )
                }

                // Flash Mode quick button
                val (flashIcon, flashTint) = when (uiState.flashMode) {
                    AppFlashMode.AUTO -> Icons.Rounded.FlashAuto to CameraColors.Amber
                    AppFlashMode.ON -> Icons.Rounded.FlashOn to Color(0xFFFFEB3B)
                    AppFlashMode.TORCH -> Icons.Rounded.FlashlightOn to CameraColors.Orange
                    AppFlashMode.OFF -> Icons.Rounded.FlashOff to Color.White
                }
                ControlChip(
                    icon = flashIcon,
                    contentDescription = "Flash Mode",
                    tint = flashTint,
                    iconRotation = animatedDeviceRotation,
                    size = 38,
                    iconSize = 20,
                    onClick = { viewModel.cycleFlashMode() }
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Night Mode quick button
                ControlChip(
                    icon = Icons.Rounded.NightsStay,
                    contentDescription = "Night Mode",
                    tint = if (uiState.isNightMode) CameraColors.Moon else Color(0xFFC7D2FE),
                    active = uiState.isNightMode,
                    activeBrush = Brush.linearGradient(listOf(CameraColors.Indigo, Color(0xFF7C3AED))),
                    iconRotation = animatedDeviceRotation,
                    size = 38,
                    iconSize = 20,
                    onClick = { viewModel.toggleNightMode() }
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Settings Gear button
                ControlChip(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    iconRotation = animatedDeviceRotation,
                    size = 38,
                    iconSize = 20,
                    onClick = onOpenSettings
                )
            }

            // Video Recording Banner
            AnimatedVisibility(visible = uiState.isRecording) {
                val mins = uiState.recordingDurationSeconds / 60
                val secs = uiState.recordingDurationSeconds % 60
                val timeStr = String.format(Locale.US, "%02d:%02d", mins, secs)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xCCB71C1C))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isRecordingPaused) Color.Yellow else Color.Red)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isRecordingPaused) "PAUSED $timeStr" else "REC $timeStr",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Exact WYSIWYG Viewfinder Box (3:4 in Photo Mode, 9:16 in Video Mode)
            // Preview matches captured image size & framing 1:1 (no hidden left/right crops!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val targetRatio = if (uiState.cameraMode == CameraMode.PHOTO) 3f / 4f else 9f / 16f
                val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
                val (boxW, boxH) = if (containerRatio > targetRatio) {
                    (maxHeight * targetRatio) to maxHeight
                } else {
                    maxWidth to (maxWidth / targetRatio)
                }

                Box(
                    modifier = Modifier
                        .size(boxW, boxH)
                        .clipToBounds()
                        .onGloballyPositioned { previewSize = it.size }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                this.scaleType = PreviewView.ScaleType.FIT_CENTER
                                this.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                previewView = this
                                viewModel.initializeCamera(lifecycleOwner, this)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { tapOffset ->
                                    val w = if (previewSize.width > 0) previewSize.width.toFloat() else 1080f
                                    val h = if (previewSize.height > 0) previewSize.height.toFloat() else 1440f
                                    when (latestUiState.screenTapAction) {
                                        ScreenTapAction.FOCUS -> {
                                            focusPoint = tapOffset
                                            showBrightnessSlider = true
                                            brightnessInteractionTick++
                                            viewModel.onPreviewTapped(tapOffset.x, tapOffset.y, w, h)
                                        }
                                        ScreenTapAction.CAPTURE -> {
                                            if (latestUiState.cameraMode == CameraMode.PHOTO) {
                                                viewModel.capturePhoto(previewView?.bitmap)
                                            }
                                        }
                                        ScreenTapAction.OFF -> Unit
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    val state = latestUiState
                                    val minR = state.minZoomRatio.coerceAtLeast(0.5f)
                                    val maxR = state.maxZoomRatio.coerceAtMost(10.0f)
                                    val newRatio = (state.currentZoomRatio * zoom).coerceIn(minR, maxR)
                                    viewModel.setZoomRatio(newRatio)
                                }
                            }
                    )

                    // Tap-to-Focus Indicator Ring
                    focusPoint?.let { pt ->
                        val scale = focusRingScale.value
                        val alpha = focusRingAlpha.value
                        val baseSize = 52.dp
                        val currentSize = baseSize * scale
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (pt.x - (currentSize.toPx() / 2)).roundToInt(),
                                        (pt.y - (currentSize.toPx() / 2)).roundToInt()
                                    )
                                }
                                .size(currentSize)
                                .alpha(alpha)
                                .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                        )
                    }

                    // Vertical Brightness / Exposure Scale Slider (shown on screen tap!)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showBrightnessSlider,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(250)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp)
                    ) {
                        VerticalBrightnessSlider(
                            evValue = uiState.exposureCompensation,
                            onEvChange = { nextEv ->
                                brightnessInteractionTick++
                                viewModel.setExposureLevel(nextEv)
                            }
                        )
                    }

                    // Front Camera Display Softbox / Screen Flash Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isScreenFlashing,
                        enter = fadeIn(animationSpec = tween(100)),
                        exit = fadeOut(animationSpec = tween(200))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFFF8E7))
                        )
                    }

                    // Live WYSIWYG GPS Stamp docked at bottom of exact 3:4 / 9:16 camera frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { viewModel.setPreviewStampWidth(it.width) }
                    ) {
                        previewStamp?.let { stamp ->
                            val image = remember(stamp) { stamp.asImageBitmap() }
                            Image(
                                bitmap = image,
                                contentDescription = "Live GPS stamp preview",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3. Bottom Layer: Zoom + Mode Tabs + Shutter Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                // 0.5x - 10x Quick Zoom Pills & Custom Pinch-to-Zoom Dynamic Indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allZoomPresets = listOf(
                        0.5f to "0.5x",
                        1.0f to "1x",
                        2.0f to "2x",
                        5.0f to "5x",
                        10.0f to "10x"
                    )
                    val activePresets = allZoomPresets.filter { (r, _) ->
                        r >= uiState.minZoomRatio * 0.9f && r <= uiState.maxZoomRatio * 1.05f
                    }
                    val isPresetSelected = activePresets.any { kotlin.math.abs(uiState.currentZoomRatio - it.first) < 0.12f }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x99000000))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activePresets.forEach { (ratio, label) ->
                            val isSelected = kotlin.math.abs(uiState.currentZoomRatio - ratio) < 0.12f
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color(0xFFFFD54F) else Color.Transparent)
                                    .clickable { viewModel.setZoomRatio(ratio) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!isPresetSelected) {
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(Color(0xFFFFD54F))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fx", uiState.currentZoomRatio),
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Photo / Video Mode Selector Tabs
                if (!uiState.isRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "PHOTO",
                            color = if (uiState.cameraMode == CameraMode.PHOTO) Color(0xFFFFCC00) else Color(0x99FFFFFF),
                            fontWeight = if (uiState.cameraMode == CameraMode.PHOTO) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clickable { viewModel.setCameraMode(CameraMode.PHOTO, lifecycleOwner, previewView) }
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        Text(
                            text = "VIDEO",
                            color = if (uiState.cameraMode == CameraMode.VIDEO) Color(0xFFFFCC00) else Color(0x99FFFFFF),
                            fontWeight = if (uiState.cameraMode == CameraMode.VIDEO) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clickable { viewModel.setCameraMode(CameraMode.VIDEO, lifecycleOwner, previewView) }
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action Buttons Row (Gallery/Pause, Shutter, Switch Camera)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left slot: Pause/Resume while recording, else round thumbnail of the last capture
                    if (uiState.isRecording) {
                        ControlChip(
                            icon = if (uiState.isRecordingPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (uiState.isRecordingPaused) "Resume recording" else "Pause recording",
                            tint = if (uiState.isRecordingPaused) CameraColors.Emerald else CameraColors.Amber,
                            onClick = { viewModel.pauseResumeVideoRecording() },
                            size = 56,
                            iconSize = 28,
                            iconRotation = animatedDeviceRotation
                        )
                    } else {
                        GalleryThumbnailButton(
                            uri = uiState.lastCapturedUri,
                            isVideo = uiState.lastCapturedIsVideo,
                            modifier = Modifier.rotate(animatedDeviceRotation),
                            onClick = onOpenGallery
                        )
                    }

                    ShutterButton(
                        mode = uiState.cameraMode,
                        isRecording = uiState.isRecording,
                        isCapturing = uiState.isCapturing,
                        modifier = Modifier.rotate(animatedDeviceRotation),
                        onClick = {
                            if (uiState.cameraMode == CameraMode.PHOTO) {
                                viewModel.capturePhoto(previewView?.bitmap)
                            } else {
                                viewModel.toggleVideoRecording()
                            }
                        }
                    )

                    // Switch Camera Button (flips with a half-turn)
                    ControlChip(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = "Switch Camera",
                        tint = Color.White,
                        enabled = !uiState.isRecording,
                        size = 56,
                        iconSize = 28,
                        iconRotation = switchRotation + animatedDeviceRotation,
                        onClick = {
                            previewView?.let {
                                switchTurns += 1f
                                viewModel.switchCamera(lifecycleOwner, it)
                            }
                        }
                    )
                }
            }
        }

        // Snackbar for feedback & alerts
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 150.dp)
        )

        // Mock Location / GPS Spoofing Alert Prompt (Image 2)
        if (uiState.isMockLocationDetected) {
            MockLocationDialog(
                onCloseApp = {
                    (context as? Activity)?.finishAffinity()
                },
                onGoToSettings = {
                    try {
                        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        try {
                            val intent = Intent(Settings.ACTION_SETTINGS)
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                }
            )
        }

        // Over-The-Air (OTA) In-App Auto-Updater Dialogs
        when (val update = uiState.updateState) {
            is UpdateState.UpdateAvailable -> {
                AppUpdateAvailableDialog(
                    version = update.latestVersion,
                    apkSize = update.apkSize,
                    onUpdate = { viewModel.startAppUpdate(update.downloadUrl) },
                    onDismiss = { viewModel.dismissAppUpdate() }
                )
            }
            is UpdateState.NoUpdateAvailable -> {
                LaunchedEffect(Unit) {
                    Toast.makeText(context, "GPS Map Camera is up to date!", Toast.LENGTH_SHORT).show()
                    viewModel.dismissAppUpdate()
                }
            }
            is UpdateState.Error -> {
                LaunchedEffect(update.message) {
                    Toast.makeText(context, update.message, Toast.LENGTH_LONG).show()
                    viewModel.dismissAppUpdate()
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun MockLocationDialog(
    onCloseApp: () -> Unit,
    onGoToSettings: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF151D2A),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Can't Detect Your Real Location",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Your device is using a mock location.\nThis app needs your real location to work properly. Let's fix it together.\n\nOpen Setting -> Developer Options -> Turn Off",
                    color = Color(0xFFCDD5E0),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCloseApp) {
                        Text(
                            text = "CLOSE APP",
                            color = Color(0xFF90CAF9),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onGoToSettings) {
                        Text(
                            text = "GO TO SETTINGS",
                            color = Color(0xFF90CAF9),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUpdateAvailableDialog(
    version: String,
    apkSize: Long,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF151D2A),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Update Available",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                val sizeText = if (apkSize > 0) " (${String.format(java.util.Locale.US, "%.1f MB", apkSize / (1024f * 1024f))})" else ""
                Text(
                    text = "A new version of GPS Map Camera (v$version)$sizeText is available over-the-air with the latest fixes and improvements.\n\nWould you like to download and update now?",
                    color = Color(0xFFCDD5E0),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "LATER",
                            color = Color(0xFF9E9E9E),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onUpdate,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text(
                            text = "UPDATE NOW",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vertical brightness/exposure scale slider shown on tapping the viewfinder, matching reference UX:
 * vertical line with yellow lower active fill, moving Sun thumb, and [-4 .. +4] scale number below.
 */
@Composable
private fun VerticalBrightnessSlider(
    evValue: Int,
    onEvChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnEvChange by rememberUpdatedState(onEvChange)
    val trackHeightDp = 175.dp
    // Map -4 (bottom, 0f) -> +4 (top, 1f)
    val fraction = ((evValue.coerceIn(-4, 4) + 4) / 8f)

    fun yToEv(yPx: Float, totalPx: Float): Int {
        if (totalPx <= 0f) return 0
        val clampedRatio = (1f - (yPx / totalPx)).coerceIn(0f, 1f)
        return ((clampedRatio * 8f) - 4f).roundToInt().coerceIn(-4, 4)
    }

    Column(
        modifier = modifier.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(trackHeightDp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        latestOnEvChange(yToEv(offset.y, size.height.toFloat()))
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        latestOnEvChange(yToEv(change.position.y, size.height.toFloat()))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val padY = 14.dp.toPx()
                val topY = padY
                val bottomY = size.height - padY
                val thumbY = bottomY - (fraction * (bottomY - topY))
                val strokeW = 2.5.dp.toPx()

                // Upper neutral track
                drawLine(
                    color = Color.White,
                    start = Offset(centerX, topY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                // Lower active yellow track
                drawLine(
                    color = Color(0xFFFACC15),
                    start = Offset(centerX, thumbY),
                    end = Offset(centerX, bottomY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            // Sun icon riding along the active point
            val thumbOffsetDp = ((0.5f - fraction) * 147f)
            Box(
                modifier = Modifier
                    .offset(y = thumbOffsetDp.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Brightness $evValue",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (evValue > 0) "+$evValue" else "$evValue",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x88000000))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
