package com.gpsmapcamera.app.ui.camera

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.gpsmapcamera.app.core.camera.CameraController
import com.gpsmapcamera.app.core.camera.OrientationLockMode
import com.gpsmapcamera.app.core.camera.NightEnhancer
import com.gpsmapcamera.app.core.connectivity.ConnectivityMode
import com.gpsmapcamera.app.core.connectivity.NetworkObserver
import com.gpsmapcamera.app.core.connectivity.NetworkStatus
import com.gpsmapcamera.app.core.data.GalleryRepository
import com.gpsmapcamera.app.core.data.MediaStorageManager
import com.gpsmapcamera.app.core.geocoder.AddressRepository
import com.gpsmapcamera.app.core.location.GpsData
import com.gpsmapcamera.app.core.location.LocationTracker
import com.gpsmapcamera.app.core.overlay.BrandLogo
import com.gpsmapcamera.app.core.overlay.MapTileManager
import com.gpsmapcamera.app.core.overlay.MapTileType
import com.gpsmapcamera.app.core.overlay.PhotoStampRenderer
import com.gpsmapcamera.app.core.overlay.StampPreview
import com.gpsmapcamera.app.core.settings.AppSettings
import com.gpsmapcamera.app.core.settings.AppSettingsRepository
import com.gpsmapcamera.app.core.settings.AppThemeMode
import com.gpsmapcamera.app.core.settings.FlashOption
import com.gpsmapcamera.app.core.settings.PhotoQualityOption
import com.gpsmapcamera.app.core.settings.ScreenTapAction
import com.gpsmapcamera.app.core.settings.VideoQualityOption
import com.gpsmapcamera.app.core.settings.VolumeButtonAction
import com.gpsmapcamera.app.core.update.AppUpdateManager
import com.gpsmapcamera.app.core.update.UpdateState
import com.gpsmapcamera.app.core.video.StampSample
import com.gpsmapcamera.app.core.video.VideoStampTransformer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.abs

enum class CameraMode {
    PHOTO,
    VIDEO
}

enum class AppFlashMode {
    OFF,
    AUTO,
    ON,
    TORCH
}

data class CameraUiState(
    val cameraMode: CameraMode = CameraMode.PHOTO,
    val gpsData: GpsData = GpsData(),
    val networkStatus: NetworkStatus = NetworkStatus.OFFLINE,
    val connectivityMode: ConnectivityMode = ConnectivityMode.AUTO,
    val mapThumbnail: Bitmap? = null,
    val mapTileType: MapTileType = MapTileType.GOOGLE_STREET,
    val currentZoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 0.5f,
    val maxZoomRatio: Float = 10.0f,
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingDurationSeconds: Int = 0,
    val lastCapturedUri: Uri? = null,
    val lastCapturedIsVideo: Boolean = false,
    val showQr: Boolean = true,
    val useDms: Boolean = false,
    val flashMode: AppFlashMode = AppFlashMode.AUTO,
    val isNightMode: Boolean = false,
    val isScreenFlashing: Boolean = false,
    val exposureCompensation: Int = 0,
    val isMockLocationDetected: Boolean = false,
    val appTheme: AppThemeMode = AppThemeMode.SYSTEM_DEFAULT,
    val photoQuality: PhotoQualityOption = PhotoQualityOption.HIGH,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    val volumeButtonAction: VolumeButtonAction = VolumeButtonAction.PHOTO_CAPTURE,
    val screenTapAction: ScreenTapAction = ScreenTapAction.FOCUS,
    val stampOrientation: OrientationLockMode = OrientationLockMode.PORTRAIT,
    val updateState: UpdateState = UpdateState.Idle,
    val errorMessage: String? = null
) {
    val isTorchOn: Boolean
        get() = flashMode == AppFlashMode.TORCH

    val isEffectiveOnline: Boolean
        get() = connectivityMode == ConnectivityMode.AUTO && networkStatus == NetworkStatus.ONLINE
}

@HiltViewModel
class CameraViewModel @Inject constructor(
    application: Application,
    val cameraController: CameraController,
    private val locationTracker: LocationTracker,
    private val networkObserver: NetworkObserver,
    private val addressRepository: AddressRepository,
    private val mapTileManager: MapTileManager,
    private val mediaStorageManager: MediaStorageManager,
    private val videoStampTransformer: VideoStampTransformer,
    private val galleryRepository: GalleryRepository,
    private val appUpdateManager: AppUpdateManager,
    private val settingsRepository: AppSettingsRepository
) : AndroidViewModel(application) {

    private val brandLogo: Bitmap? by lazy { BrandLogo.bitmap(application) }

    val deviceRotationDegrees: StateFlow<Float> = cameraController.deviceRotationDegrees
    val orientationLock: StateFlow<OrientationLockMode> = cameraController.orientationLock

    // ---- Live preview stamp (WYSIWYG) --------------------------------------------------------
    // The preview shows a bitmap drawn by the same PhotoStampRenderer that burns the saved photo,
    // at the preview's width, so layout, relative size and elements are identical.
    private val previewWidthPx = MutableStateFlow(0)
    private val _previewStamp = MutableStateFlow<Bitmap?>(null)
    val previewStamp: StateFlow<Bitmap?> = _previewStamp.asStateFlow()

    /** Called by the camera screen with the on-screen width (px) of the stamp area. */
    fun setPreviewStampWidth(widthPx: Int) {
        if (widthPx > 0) previewWidthPx.value = widthPx
    }

    private data class PreviewStampKey(
        val widthPx: Int,
        val gps: GpsData,
        val isOnline: Boolean,
        val map: Bitmap?,
        val mapTileType: MapTileType,
        val showQr: Boolean,
        val useDms: Boolean
    )

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var lastGeocodedLat = 0.0
    private var lastGeocodedLon = 0.0
    private var geocodingJob: Job? = null
    private var currentRecordingFile: File? = null
    private var timerJob: Job? = null

    // GPS track captured during video recording, so the burned-in stamp moves with the person.
    private val recordingTrack = mutableListOf<StampSample>()
    private var recordedDurationUs = 0L

    private fun captureTrackSample() {
        val state = _uiState.value
        if (!state.isRecording || state.isRecordingPaused) return
        val gps = state.gpsData
        if (gps.latitude == 0.0 && gps.longitude == 0.0) return
        synchronized(recordingTrack) {
            val last = recordingTrack.lastOrNull()
            // Keep at most one sample per ~500 ms of video, replacing an older one at the same time.
            if (last != null && recordedDurationUs - last.presentationTimeUs < 500_000L) {
                recordingTrack[recordingTrack.size - 1] = last.copy(gpsData = gps, mapThumbnail = state.mapThumbnail)
            } else {
                recordingTrack.add(StampSample(recordedDurationUs, gps, state.mapThumbnail))
            }
        }
    }

    init {
        // Re-render the preview stamp when what it shows changes, at most ~1x per second.
        viewModelScope.launch {
            combine(_uiState, previewWidthPx) { state, width ->
                PreviewStampKey(
                    widthPx = width,
                    gps = StampPreview.displayData(state.gpsData),
                    isOnline = state.isEffectiveOnline,
                    map = state.mapThumbnail,
                    mapTileType = state.mapTileType,
                    showQr = state.showQr,
                    useDms = state.useDms
                )
            }
                .distinctUntilChanged()
                .conflate()
                .collect { key ->
                    if (key.widthPx > 0) {
                        val rendered = withContext(Dispatchers.Default) {
                            try {
                                PhotoStampRenderer.renderStampOverlay(
                                    widthPx = key.widthPx,
                                    gpsData = key.gps,
                                    isOnline = key.isOnline,
                                    mapThumbnail = key.map,
                                    mapTileType = key.mapTileType,
                                    showQr = key.showQr,
                                    useDms = key.useDms,
                                    watermarkText = STAMP_BRAND,
                                    brandLogo = brandLogo
                                )
                            } catch (e: Exception) {
                                null
                            }
                        }
                        if (rendered != null) _previewStamp.value = rendered
                        delay(PREVIEW_STAMP_INTERVAL_MS)
                    }
                }
        }

        // Collect live GPS & Compass coordinates (1s interval)
        viewModelScope.launch {
            locationTracker.getLocationUpdates(1000L).collect { gps ->
                _uiState.update { it.copy(
                    gpsData = it.gpsData.copy(
                        latitude = gps.latitude,
                        longitude = gps.longitude,
                        altitudeMeters = gps.altitudeMeters,
                        accuracyMeters = gps.accuracyMeters,
                        speedMps = gps.speedMps,
                        bearingDegrees = gps.bearingDegrees,
                        compassDegrees = gps.compassDegrees,
                        compassDirection = gps.compassDirection,
                        plusCode = gps.plusCode,
                        timestamp = gps.timestamp,
                        isLocked = gps.isLocked,
                        isMockLocation = gps.isMockLocation
                    ),
                    isMockLocationDetected = gps.isMockLocation
                ) }

                checkAndTriggerGeocoding(gps.latitude, gps.longitude)
                captureTrackSample()
            }
        }

        // Collect real-time network connectivity changes
        viewModelScope.launch {
            networkObserver.observe().collect { status ->
                _uiState.update { it.copy(networkStatus = status) }
                val current = _uiState.value
                if (current.gpsData.latitude != 0.0) {
                    checkAndTriggerGeocoding(current.gpsData.latitude, current.gpsData.longitude, force = true)
                }
            }
        }

        // Sync persisted user settings from DataStore (only apply changed fields cleanly)
        viewModelScope.launch {
            var lastSettings: AppSettings? = null
            settingsRepository.settingsFlow.collect { s ->
                val mappedFlash = when (s.flashOption) {
                    FlashOption.AUTO -> AppFlashMode.AUTO
                    FlashOption.ON -> AppFlashMode.ON
                    FlashOption.TORCH -> AppFlashMode.TORCH
                    FlashOption.OFF -> AppFlashMode.OFF
                }
                if (lastSettings == null || lastSettings?.flashOption != s.flashOption) {
                    applyFlashToController(mappedFlash)
                }
                if (lastSettings == null || lastSettings?.isNightMode != s.isNightMode) {
                    cameraController.setNightMode(s.isNightMode)
                }
                if (lastSettings == null || lastSettings?.exposureCompensation != s.exposureCompensation) {
                    cameraController.setExposureCompensation(s.exposureCompensation)
                }
                if (lastSettings == null || lastSettings?.stampOrientation != s.stampOrientation) {
                    cameraController.setOrientationLock(s.stampOrientation)
                }
                if (lastSettings == null || lastSettings?.videoQuality != s.videoQuality) {
                    cameraController.setVideoQuality(s.videoQuality)
                }
                if (lastSettings == null || lastSettings?.photoQuality != s.photoQuality) {
                    cameraController.setPhotoJpegQuality(s.photoQuality.jpegQuality)
                }

                val prevMode = lastSettings?.connectivityMode
                val prevTile = lastSettings?.mapTileType
                lastSettings = s

                _uiState.update {
                    it.copy(
                        appTheme = s.appTheme,
                        photoQuality = s.photoQuality,
                        videoQuality = s.videoQuality,
                        volumeButtonAction = s.volumeButtonAction,
                        screenTapAction = s.screenTapAction,
                        stampOrientation = s.stampOrientation,
                        flashMode = mappedFlash,
                        isNightMode = s.isNightMode,
                        exposureCompensation = s.exposureCompensation,
                        showQr = s.showQr,
                        useDms = s.useDms,
                        mapTileType = s.mapTileType,
                        connectivityMode = s.connectivityMode
                    )
                }

                if ((prevMode != null && prevMode != s.connectivityMode) ||
                    (prevTile != null && prevTile != s.mapTileType)
                ) {
                    val gps = _uiState.value.gpsData
                    if (gps.latitude != 0.0 || gps.longitude != 0.0) {
                        checkAndTriggerGeocoding(gps.latitude, gps.longitude, force = true)
                    }
                }
            }
        }

        // Observe live hardware zoom range (so 0.5x ultra-wide pill appears whenever back sensor supports it)
        viewModelScope.launch {
            cameraController.zoomRange.collect { (minZ, maxZ) ->
                _uiState.update { it.copy(minZoomRatio = minZ, maxZoomRatio = maxZ) }
            }
        }

        // Collect In-App OTA Update state
        viewModelScope.launch {
            appUpdateManager.updateState.collect { update ->
                _uiState.update { it.copy(updateState = update) }
            }
        }

        // Check for updates silently on app launch
        viewModelScope.launch {
            delay(2000)
            appUpdateManager.checkForUpdates(silent = true)
        }
    }

    private fun checkAndTriggerGeocoding(lat: Double, lon: Double, force: Boolean = false) {
        if (lat == 0.0 && lon == 0.0) return

        val isOnline = _uiState.value.isEffectiveOnline
        // Offline computation is instant (<0.1ms in memory). We use a tighter threshold (~1.1m) so walking even 1-2 steps updates the relative distance/direction immediately.
        val movementThreshold = if (isOnline) 0.00004 else 0.00001
        val moved = abs(lat - lastGeocodedLat) > movementThreshold || abs(lon - lastGeocodedLon) > movementThreshold
        if (moved || force || _uiState.value.gpsData.addressLine == null) {
            lastGeocodedLat = lat
            lastGeocodedLon = lon

            geocodingJob?.cancel()
            geocodingJob = viewModelScope.launch {
                val resolved = addressRepository.resolveAddress(lat, lon, isOnline)
                _uiState.update {
                    it.copy(
                        gpsData = it.gpsData.copy(
                            addressLine = resolved.formattedAddress,
                            city = resolved.city,
                            state = resolved.state,
                            country = resolved.country
                        )
                    )
                }

                // Online: fetch (and cache) the tile. Offline: use a cached tile if this area was seen before.
                val tile = mapTileManager.getMapTileThumbnail(lat, lon, isOnline, tileType = _uiState.value.mapTileType)
                _uiState.update { it.copy(mapThumbnail = tile) }
                captureTrackSample()
            }
        }
    }

    // ---- Settings controls (persisted in DataStore) -----------------------------------------
    fun setAppTheme(theme: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setAppTheme(theme) }
    }

    fun setPhotoQuality(quality: PhotoQualityOption) {
        viewModelScope.launch { settingsRepository.setPhotoQuality(quality) }
    }

    fun setVideoQuality(quality: VideoQualityOption) {
        viewModelScope.launch { settingsRepository.setVideoQuality(quality) }
    }

    fun setVolumeButtonAction(action: VolumeButtonAction) {
        viewModelScope.launch { settingsRepository.setVolumeButtonAction(action) }
    }

    fun setScreenTapAction(action: ScreenTapAction) {
        viewModelScope.launch { settingsRepository.setScreenTapAction(action) }
    }

    fun setStampOrientation(mode: OrientationLockMode) {
        viewModelScope.launch { settingsRepository.setStampOrientation(mode) }
    }

    fun setFlashOption(flash: FlashOption) {
        val effectiveFlash = if (flash == FlashOption.TORCH && !cameraController.hasFlashUnit()) {
            FlashOption.OFF
        } else {
            flash
        }
        val mapped = when (effectiveFlash) {
            FlashOption.AUTO -> AppFlashMode.AUTO
            FlashOption.ON -> AppFlashMode.ON
            FlashOption.TORCH -> AppFlashMode.TORCH
            FlashOption.OFF -> AppFlashMode.OFF
        }
        applyFlashToController(mapped)
        val notice = when {
            flash == FlashOption.TORCH && effectiveFlash != FlashOption.TORCH -> "Front camera has no LED torch"
            mapped == AppFlashMode.AUTO -> "Flash: Auto"
            mapped == AppFlashMode.ON -> "Flash: On"
            mapped == AppFlashMode.TORCH -> "Torch: ON"
            else -> "Flash: Off"
        }
        _uiState.update { it.copy(flashMode = mapped, errorMessage = notice) }
        viewModelScope.launch { settingsRepository.setFlashOption(effectiveFlash) }
    }

    fun setNightModeEnabled(enabled: Boolean) {
        cameraController.setNightMode(enabled)
        _uiState.update { it.copy(isNightMode = enabled) }
        viewModelScope.launch { settingsRepository.setNightMode(enabled) }
    }

    fun setExposureLevel(ev: Int) {
        val clamped = ev.coerceIn(-4, 4)
        cameraController.setExposureCompensation(clamped)
        _uiState.update { it.copy(exposureCompensation = clamped) }
        viewModelScope.launch { settingsRepository.setExposureCompensation(clamped) }
    }

    fun setShowQrEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowQr(enabled) }
    }

    fun setUseDmsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUseDms(enabled) }
    }

    fun setMapTileType(type: MapTileType) {
        viewModelScope.launch { settingsRepository.setMapTileType(type) }
    }

    fun setForceOfflineEnabled(forced: Boolean) {
        val nextMode = if (forced) ConnectivityMode.FORCE_OFFLINE else ConnectivityMode.AUTO
        geocodingJob?.cancel()
        lastGeocodedLat = 0.0
        lastGeocodedLon = 0.0
        viewModelScope.launch { settingsRepository.setConnectivityMode(nextMode) }
    }

    fun handleVolumeKey(isVolumeUp: Boolean): Boolean {
        val state = _uiState.value
        return when (state.volumeButtonAction) {
            VolumeButtonAction.OFF -> false
            VolumeButtonAction.ZOOM -> {
                val step = if (isVolumeUp) 0.5f else -0.5f
                setZoomRatio(state.currentZoomRatio + step)
                true
            }
            VolumeButtonAction.PHOTO_CAPTURE -> {
                if (state.cameraMode == CameraMode.PHOTO) {
                    capturePhoto()
                } else {
                    if (state.isRecording) stopVideoRecording() else startVideoRecording()
                }
                true
            }
        }
    }

    /** Loads the newest photo/video saved by the app, for the round gallery thumbnail. */
    fun refreshLastMedia() {
        viewModelScope.launch {
            val latest = try {
                galleryRepository.getLatestMedia()
            } catch (e: Exception) {
                null
            }
            _uiState.update {
                it.copy(lastCapturedUri = latest?.uri, lastCapturedIsVideo = latest?.isVideo == true)
            }
        }
    }

    fun setZoomRatio(ratio: Float) {
        val min = cameraController.minZoomRatio
        val max = cameraController.maxZoomRatio
        val clamped = ratio.coerceIn(min, max)
        cameraController.setZoomRatio(clamped)
        _uiState.update { it.copy(currentZoomRatio = clamped, minZoomRatio = min, maxZoomRatio = max) }
    }

    fun onLocationSettingsEnabled() {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = "Location accuracy enabled") }
            delay(1500L)
            _uiState.update { if (it.errorMessage == "Location accuracy enabled") it.copy(errorMessage = null) else it }
        }
    }

    fun cycleMapTileType() {
        val nextType = when (_uiState.value.mapTileType) {
            MapTileType.GOOGLE_STREET -> MapTileType.GOOGLE_HYBRID
            MapTileType.GOOGLE_HYBRID -> MapTileType.GOOGLE_STREET
        }
        _uiState.update { it.copy(mapTileType = nextType) }

        val lat = _uiState.value.gpsData.latitude
        val lon = _uiState.value.gpsData.longitude
        if (lat != 0.0 || lon != 0.0) {
            viewModelScope.launch {
                val tile = mapTileManager.getMapTileThumbnail(lat, lon, _uiState.value.isEffectiveOnline, tileType = nextType)
                _uiState.update { it.copy(mapThumbnail = tile) }
            }
        }
    }

    fun setCameraMode(
        mode: CameraMode,
        lifecycleOwner: LifecycleOwner? = null,
        previewView: PreviewView? = null
    ) {
        if (_uiState.value.isRecording) return
        _uiState.update { it.copy(cameraMode = mode) }
        if (lifecycleOwner != null && previewView != null) {
            cameraController.setVideoMode(mode == CameraMode.VIDEO, lifecycleOwner, previewView)
            _uiState.update {
                it.copy(
                    minZoomRatio = cameraController.minZoomRatio,
                    maxZoomRatio = cameraController.maxZoomRatio,
                    currentZoomRatio = cameraController.getZoomRatio()
                )
            }
        }
    }

    fun initializeCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        viewModelScope.launch {
            try {
                cameraController.initializeCamera(lifecycleOwner, previewView)
                applyFlashToController(_uiState.value.flashMode)
                _uiState.update {
                    it.copy(
                        minZoomRatio = cameraController.minZoomRatio,
                        maxZoomRatio = cameraController.maxZoomRatio
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Camera initialization failed: ${e.message}") }
            }
        }
    }

    fun switchCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        if (_uiState.value.isRecording) return
        cameraController.switchCamera(lifecycleOwner, previewView)
        if (cameraController.lensFacing == CameraSelector.LENS_FACING_FRONT && _uiState.value.flashMode == AppFlashMode.TORCH) {
            setFlashOption(FlashOption.AUTO)
        } else {
            applyFlashToController(_uiState.value.flashMode)
        }
        _uiState.update {
            it.copy(
                currentZoomRatio = 1.0f,
                minZoomRatio = cameraController.minZoomRatio,
                maxZoomRatio = cameraController.maxZoomRatio
            )
        }
    }

    fun toggleConnectivityMode() {
        val forced = _uiState.value.connectivityMode == ConnectivityMode.AUTO
        setForceOfflineEnabled(forced)
        val modeNotice = if (forced) {
            "Forced Offline Mode: On-Device Regional Database"
        } else {
            "Auto / Online Mode: Live Geocoder"
        }
        _uiState.update { it.copy(errorMessage = modeNotice) }
    }

    private fun applyFlashToController(mode: AppFlashMode) {
        when (mode) {
            AppFlashMode.AUTO -> {
                cameraController.toggleTorch(false)
                cameraController.setFlashMode(ImageCapture.FLASH_MODE_AUTO)
            }
            AppFlashMode.ON -> {
                cameraController.toggleTorch(false)
                cameraController.setFlashMode(ImageCapture.FLASH_MODE_ON)
            }
            AppFlashMode.TORCH -> {
                cameraController.setFlashMode(ImageCapture.FLASH_MODE_OFF)
                cameraController.toggleTorch(true)
            }
            AppFlashMode.OFF -> {
                cameraController.toggleTorch(false)
                cameraController.setFlashMode(ImageCapture.FLASH_MODE_OFF)
            }
        }
    }

    fun cycleFlashMode() {
        val state = _uiState.value
        val nextOption = if (state.cameraMode == CameraMode.VIDEO) {
            // In Video mode, toggle directly between Torch Light ON and OFF
            if (state.flashMode == AppFlashMode.TORCH) FlashOption.OFF else FlashOption.TORCH
        } else {
            when (state.flashMode) {
                AppFlashMode.AUTO -> FlashOption.ON
                AppFlashMode.ON -> if (cameraController.hasFlashUnit()) FlashOption.TORCH else FlashOption.OFF
                AppFlashMode.TORCH -> FlashOption.OFF
                AppFlashMode.OFF -> FlashOption.AUTO
            }
        }
        setFlashOption(nextOption)
    }

    fun toggleTorch() {
        cycleFlashMode()
    }

    fun toggleNightMode() {
        setNightModeEnabled(!_uiState.value.isNightMode)
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun adjustExposure(delta: Int) {
        val newIndex = (_uiState.value.exposureCompensation + delta).coerceIn(-4, 4)
        setExposureLevel(newIndex)
    }

    fun onPreviewTapped(x: Float, y: Float, width: Float, height: Float) {
        cameraController.focusAndExposeOnPoint(x, y, width, height)
    }

    fun capturePhoto(fallbackBitmap: Bitmap? = null) {
        val currentState = _uiState.value
        if (currentState.isMockLocationDetected) {
            _uiState.update { it.copy(errorMessage = "Mock location detected. Real location required.") }
            return
        }
        if (currentState.isCapturing || currentState.isRecording) return

        _uiState.update { it.copy(isCapturing = true, errorMessage = null) }

        viewModelScope.launch {
            val isFrontCamera = cameraController.lensFacing == CameraSelector.LENS_FACING_FRONT
            val shouldScreenFlash = isFrontCamera && (currentState.flashMode == AppFlashMode.ON || currentState.flashMode == AppFlashMode.AUTO)

            try {
                // If front camera in selfie mode with flash, trigger display softbox flash
                if (shouldScreenFlash) {
                    _uiState.update { it.copy(isScreenFlashing = true) }
                    delay(250) // Allow front sensor auto-exposure to adapt to bright screen
                }

                var rawBitmap = cameraController.capturePhoto(fallbackBitmap)
                if (currentState.isNightMode) {
                    val enhanced = NightEnhancer.enhanceLowLight(rawBitmap)
                    if (enhanced !== rawBitmap) {
                        rawBitmap.recycle()
                        rawBitmap = enhanced
                    }
                }

                // Scale photo to configured Photo Quality (High = native full res, Medium = 2560px, Low = 1600px)
                val maxEdge = currentState.photoQuality.maxDimensionPx
                if (maxEdge > 0 && maxOf(rawBitmap.width, rawBitmap.height) > maxEdge) {
                    val scale = maxEdge.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat()
                    val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
                    if (scaled !== rawBitmap) {
                        rawBitmap.recycle()
                        rawBitmap = scaled
                    }
                }

                // Immediately resolve address right before stamping to ensure freshest location stamp
                val freshGpsData = if (currentState.gpsData.latitude != 0.0) {
                    val resolved = addressRepository.resolveAddress(
                        currentState.gpsData.latitude,
                        currentState.gpsData.longitude,
                        currentState.isEffectiveOnline
                    )
                    currentState.gpsData.copy(
                        addressLine = resolved.formattedAddress,
                        city = resolved.city,
                        state = resolved.state,
                        country = resolved.country
                    )
                } else {
                    currentState.gpsData
                }

                val stampedBitmap = PhotoStampRenderer.createStampedBitmap(
                    sourceBitmap = rawBitmap,
                    gpsData = freshGpsData,
                    isOnline = currentState.isEffectiveOnline,
                    mapThumbnail = currentState.mapThumbnail,
                    mapTileType = currentState.mapTileType,
                    showQr = currentState.showQr,
                    useDms = currentState.useDms,
                    watermarkText = STAMP_BRAND,
                    brandLogo = brandLogo,
                    allowInPlace = true
                )

                val saveResult = mediaStorageManager.saveStampedPhoto(
                    stampedBitmap,
                    freshGpsData,
                    quality = currentState.photoQuality.jpegQuality
                )

                if (saveResult.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            lastCapturedUri = saveResult.getOrNull(),
                            lastCapturedIsVideo = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            errorMessage = saveResult.exceptionOrNull()?.message ?: "Save failed"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        errorMessage = "Capture failed: ${e.message}"
                    )
                }
            } finally {
                if (shouldScreenFlash) {
                    _uiState.update { it.copy(isScreenFlashing = false) }
                }
            }
        }
    }

    fun toggleVideoRecording() {
        if (_uiState.value.isRecording) {
            stopVideoRecording()
        } else {
            startVideoRecording()
        }
    }

    private fun startVideoRecording() {
        val currentState = _uiState.value
        if (currentState.isMockLocationDetected) {
            _uiState.update { it.copy(errorMessage = "Mock location detected. Real location required.") }
            return
        }
        if (currentState.isRecording || currentState.isCapturing) return

        val rawVideoFile = File(getApplication<Application>().cacheDir, "raw_video_${System.currentTimeMillis()}.mp4")
        currentRecordingFile = rawVideoFile
        synchronized(recordingTrack) { recordingTrack.clear() }
        recordedDurationUs = 0L

        _uiState.update {
            it.copy(
                isRecording = true,
                isRecordingPaused = false,
                recordingDurationSeconds = 0,
                errorMessage = null
            )
        }

        // Start duration timer
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (!_uiState.value.isRecordingPaused) {
                    _uiState.update { it.copy(recordingDurationSeconds = it.recordingDurationSeconds + 1) }
                }
            }
        }

        captureTrackSample() // first stamp at 0:00

        cameraController.startVideoRecording(rawVideoFile, enableAudio = true) { event ->
            // Recorded duration excludes pauses, so it matches the video's own timeline.
            recordedDurationUs = event.recordingStats.recordedDurationNanos / 1000L
            when (event) {
                is VideoRecordEvent.Finalize -> {
                    timerJob?.cancel()
                    if (event.hasError()) {
                        // Even if CameraX reported an error (e.g. ERROR_SOURCE_INACTIVE code 4 when screen turns off / app pauses),
                        // if recorded video data exists on disk (>50KB), ensure it is saved so user never loses their recording!
                        if (rawVideoFile.exists() && rawVideoFile.length() > 50_000L) {
                            burnStampAndSaveVideo(rawVideoFile)
                        } else {
                            _uiState.update {
                                it.copy(
                                    isRecording = false,
                                    isRecordingPaused = false,
                                    errorMessage = "Recording error code: ${event.error}"
                                )
                            }
                        }
                    } else {
                        burnStampAndSaveVideo(rawVideoFile)
                    }
                }
            }
        }
    }

    fun pauseResumeVideoRecording() {
        val currentState = _uiState.value
        if (!currentState.isRecording) return

        if (currentState.isRecordingPaused) {
            cameraController.resumeRecording()
            _uiState.update { it.copy(isRecordingPaused = false) }
        } else {
            cameraController.pauseRecording()
            _uiState.update { it.copy(isRecordingPaused = true) }
        }
    }

    private fun stopVideoRecording() {
        timerJob?.cancel()
        cameraController.stopRecording()
    }

    private fun burnStampAndSaveVideo(rawFile: File) {
        val currentState = _uiState.value
        val track = synchronized(recordingTrack) { recordingTrack.toList().also { recordingTrack.clear() } }
        _uiState.update { it.copy(isCapturing = true, isRecording = false) }

        viewModelScope.launch {
            try {
                val outputVideoFile = File(getApplication<Application>().cacheDir, "stamped_${System.currentTimeMillis()}.mp4")

                val stampedFile = videoStampTransformer.burnStampIntoVideo(
                    rawVideoFile = rawFile,
                    outputVideoFile = outputVideoFile,
                    gpsData = currentState.gpsData,
                    isOnline = currentState.isEffectiveOnline,
                    mapThumbnail = currentState.mapThumbnail,
                    showQr = currentState.showQr,
                    useDms = currentState.useDms,
                    samples = track
                )

                val saveResult = mediaStorageManager.saveStampedVideo(stampedFile, System.currentTimeMillis())

                rawFile.delete()
                outputVideoFile.delete()

                if (saveResult.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            lastCapturedUri = saveResult.getOrNull(),
                            lastCapturedIsVideo = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            errorMessage = saveResult.exceptionOrNull()?.message ?: "Failed to save video"
                        )
                    }
                }
            } catch (e: Exception) {
                // Safety fallback: save raw recorded video so user never loses their recording
                val fallbackSave = mediaStorageManager.saveStampedVideo(rawFile, System.currentTimeMillis())
                _uiState.update {
                    it.copy(
                        isCapturing = false,
                        lastCapturedUri = fallbackSave.getOrNull() ?: it.lastCapturedUri,
                        lastCapturedIsVideo = if (fallbackSave.isSuccess) true else it.lastCapturedIsVideo,
                        errorMessage = "Video saved (stamp note: ${e.message})"
                    )
                }
            }
        }
    }

    // ---- In-App OTA Update controls ---------------------------------------------------------
    fun startAppUpdate(downloadUrl: String) {
        appUpdateManager.startDownload(downloadUrl)
    }

    fun dismissAppUpdate() {
        appUpdateManager.dismiss()
    }

    fun checkForUpdatesManual() {
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(silent = false)
        }
    }

    companion object {
        const val STAMP_BRAND = "GPS Map Camera"
        private const val PREVIEW_STAMP_INTERVAL_MS = 1000L
    }
}
