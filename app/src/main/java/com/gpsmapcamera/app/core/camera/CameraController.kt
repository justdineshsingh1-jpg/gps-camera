package com.gpsmapcamera.app.core.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Range
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import android.view.OrientationEventListener
import android.view.Surface
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import kotlin.math.abs
import kotlin.math.roundToInt
import com.gpsmapcamera.app.core.settings.VideoQualityOption
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OrientationLockMode {
    PORTRAIT,
    AUTO,
    LANDSCAPE
}

@Singleton
class CameraController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var extensionsManager: ExtensionsManager? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var preview: Preview? = null
    private var activeRecording: Recording? = null
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    var lensFacing: Int = CameraSelector.LENS_FACING_BACK
        private set
    var flashMode: Int = ImageCapture.FLASH_MODE_AUTO
        private set
    var isNightMode: Boolean = false
        private set
    var isVideoMode: Boolean = false
        private set
    var videoQualityOption: VideoQualityOption = VideoQualityOption.FHD
        private set
    var photoJpegQuality: Int = 98
        private set
    private var desiredZoomRatio: Float = 1.0f
    private var isTorchEnabled: Boolean = false
    private var currentExposureStep: Int = 0
    private var ultraWideBackCameraId: String? = null
    private var usingUltraWideLens: Boolean = false
    private var boundLifecycleOwner: LifecycleOwner? = null
    private var boundPreviewView: PreviewView? = null
    private val _zoomRange = MutableStateFlow(1.0f to 10.0f)
    val zoomRange: StateFlow<Pair<Float, Float>> = _zoomRange.asStateFlow()
    private var observedCamera: Camera? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val torchRetryRunnable = Runnable {
        applyTorchToCamera(isTorchEnabled)
    }
    private val zoomObserver = Observer<ZoomState> {
        _zoomRange.value = minZoomRatio to maxZoomRatio
    }

    private var orientationEventListener: OrientationEventListener? = null
    private val _orientationLock = MutableStateFlow(OrientationLockMode.PORTRAIT)
    val orientationLock: StateFlow<OrientationLockMode> = _orientationLock.asStateFlow()

    private val _deviceRotation = MutableStateFlow(Surface.ROTATION_0)
    val deviceRotation: StateFlow<Int> = _deviceRotation.asStateFlow()
    val currentTargetRotation: Int get() = _deviceRotation.value

    private val _deviceRotationDegrees = MutableStateFlow(0f)
    val deviceRotationDegrees: StateFlow<Float> = _deviceRotationDegrees.asStateFlow()

    fun setOrientationLock(mode: OrientationLockMode) {
        _orientationLock.value = mode
        when (mode) {
            OrientationLockMode.PORTRAIT -> updateRotation(Surface.ROTATION_0, 0f)
            OrientationLockMode.LANDSCAPE -> updateRotation(Surface.ROTATION_90, 270f)
            OrientationLockMode.AUTO -> {
                // Maintained until sensor orientation updates
            }
        }
    }

    fun cycleOrientationLock(): OrientationLockMode {
        val next = when (_orientationLock.value) {
            OrientationLockMode.PORTRAIT -> OrientationLockMode.AUTO
            OrientationLockMode.AUTO -> OrientationLockMode.LANDSCAPE
            OrientationLockMode.LANDSCAPE -> OrientationLockMode.PORTRAIT
        }
        setOrientationLock(next)
        return next
    }

    private fun updateRotation(rotation: Int, degrees: Float) {
        if (rotation != _deviceRotation.value) {
            _deviceRotation.value = rotation
            _deviceRotationDegrees.value = degrees
            imageCapture?.targetRotation = rotation
            try {
                videoCapture?.targetRotation = rotation
            } catch (_: Exception) {}
        }
    }

    fun setupOrientationListener(lifecycleOwner: LifecycleOwner) {
        if (orientationEventListener != null) return

        orientationEventListener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (_orientationLock.value != OrientationLockMode.AUTO) return

                if (orientation == ORIENTATION_UNKNOWN) {
                    // Default to portrait when phone is held flat or unknown
                    updateRotation(Surface.ROTATION_0, 0f)
                    return
                }

                // Strict landscape thresholds (must be clearly turned sideways by >= 65 degrees)
                val rotation = when (orientation) {
                    in 65..115 -> Surface.ROTATION_270
                    in 245..295 -> Surface.ROTATION_90
                    else -> Surface.ROTATION_0
                }

                val degrees = when (rotation) {
                    Surface.ROTATION_90 -> 270f
                    Surface.ROTATION_270 -> 90f
                    else -> 0f
                }

                updateRotation(rotation, degrees)
            }
        }

        lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                orientationEventListener?.enable()
                if (isTorchEnabled) {
                    mainHandler.removeCallbacks(torchRetryRunnable)
                    mainHandler.postDelayed(torchRetryRunnable, 180L)
                }
            }
            override fun onPause(owner: LifecycleOwner) {
                orientationEventListener?.disable()
                mainHandler.removeCallbacks(torchRetryRunnable)
            }
        })
        orientationEventListener?.enable()
    }

    suspend fun initializeCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView
    ) = suspendCancellableCoroutine { continuation ->
        setupOrientationListener(lifecycleOwner)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider
                detectUltraWideBackCamera(provider)

                val extFuture = ExtensionsManager.getInstanceAsync(context, provider)
                extFuture.addListener({
                    try {
                        extensionsManager = extFuture.get()
                    } catch (e: Exception) {
                        extensionsManager = null
                    }
                    bindCameraUseCases(lifecycleOwner, previewView)
                    if (continuation.isActive) continuation.resume(Unit)
                }, ContextCompat.getMainExecutor(context))

            } catch (e: Exception) {
                if (continuation.isActive) continuation.resumeWithException(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun detectUltraWideBackCamera(provider: ProcessCameraProvider) {
        ultraWideBackCameraId = try {
            val backCameras = provider.availableCameraInfos.mapNotNull { info ->
                val c2 = Camera2CameraInfo.from(info)
                val facing = c2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
                val focals = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                val minZoom = info.zoomState.value?.minZoomRatio ?: 1.0f
                if (facing == CameraCharacteristics.LENS_FACING_BACK && focals != null && focals.isNotEmpty()) {
                    Triple(c2.cameraId, focals.minOrNull() ?: 4.0f, minZoom)
                } else null
            }
            val defaultLogicalHasWide = backCameras.any { it.third <= 0.7f }
            if (defaultLogicalHasWide || backCameras.size < 2) {
                null
            } else {
                val sorted = backCameras.sortedBy { it.second }
                val widest = sorted.first()
                val main = sorted.last()
                if (widest.second < main.second * 0.8f) widest.first else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setVideoMode(videoMode: Boolean, lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        if (isVideoMode == videoMode &&
            ((videoMode && videoCapture != null) || (!videoMode && imageCapture != null))
        ) {
            return
        }
        isVideoMode = videoMode
        bindCameraUseCases(lifecycleOwner, previewView)
    }

    fun setVideoQuality(option: VideoQualityOption) {
        if (videoQualityOption == option) return
        videoQualityOption = option
        val owner = boundLifecycleOwner
        val pv = boundPreviewView
        if (isVideoMode && activeRecording == null && owner != null && pv != null) {
            bindCameraUseCases(owner, pv)
        }
    }

    fun setPhotoJpegQuality(jpegQuality: Int) {
        photoJpegQuality = jpegQuality.coerceIn(70, 100)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCameraUseCases(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView
    ) {
        val provider = cameraProvider ?: return
        boundLifecycleOwner = lifecycleOwner
        boundPreviewView = previewView

        val targetUltraWideId = if (lensFacing == CameraSelector.LENS_FACING_BACK && usingUltraWideLens) {
            ultraWideBackCameraId
        } else null

        val selectorBuilder = CameraSelector.Builder().requireLensFacing(lensFacing)
        if (targetUltraWideId != null) {
            selectorBuilder.addCameraFilter { infos ->
                val matched = infos.filter { Camera2CameraInfo.from(it).cameraId == targetUltraWideId }
                matched.ifEmpty { infos }
            }
        }
        val baseSelector = selectorBuilder.build()

        // 1. Configure Preview with the exact same aspect ratio as capture (4:3 for Photo, 16:9 for Video)
        // so preview framing matches the final saved image pixel-for-pixel (no hidden left/right crops).
        val previewAspectStrategy = if (!isVideoMode) {
            AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        } else {
            AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        }
        val previewResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(previewAspectStrategy)
            .build()
        preview = Preview.Builder()
            .setResolutionSelector(previewResolutionSelector)
            .build()
            .also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

        // Bind strictly the active mode's use cases (2 streams instead of 3) so hardware
        // ImageCapture keeps full sensor resolution, ZSL, and multi-frame HDR/denoise without
        // CameraX StreamSharing downgrading photos to 720p video buffers.
        try {
            observedCamera?.cameraInfo?.zoomState?.removeObserver(zoomObserver)
            provider.unbindAll()
            if (!isVideoMode) {
                val photoResolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()

                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setResolutionSelector(photoResolutionSelector)
                    .setJpegQuality(photoJpegQuality)
                    .setFlashMode(flashMode)
                    .setTargetRotation(currentTargetRotation)
                    .build()
                videoCapture = null

                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    baseSelector,
                    preview,
                    imageCapture
                )
            } else {
                val qualitySelector = when (videoQualityOption) {
                    VideoQualityOption.UHD -> QualitySelector.from(Quality.UHD, FallbackStrategy.lowerQualityThan(Quality.UHD))
                    VideoQualityOption.FHD -> QualitySelector.from(Quality.FHD, FallbackStrategy.higherQualityOrLowerThan(Quality.HD))
                    VideoQualityOption.HD -> QualitySelector.from(Quality.HD, FallbackStrategy.higherQualityOrLowerThan(Quality.SD))
                    VideoQualityOption.SD -> QualitySelector.from(Quality.SD, FallbackStrategy.higherQualityOrLowerThan(Quality.SD))
                }
                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                videoCapture = VideoCapture.Builder(recorder)
                    .setTargetRotation(currentTargetRotation)
                    .build()
                imageCapture = null

                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    baseSelector,
                    preview,
                    videoCapture
                )
            }

            observedCamera = camera
            camera?.cameraInfo?.zoomState?.observe(lifecycleOwner, zoomObserver)
            _zoomRange.value = minZoomRatio to maxZoomRatio
            applyZoomDirectly(desiredZoomRatio)
            setExposureCompensation(currentExposureStep)
            imageCapture?.flashMode = flashMode
            mainHandler.removeCallbacks(torchRetryRunnable)
            applyTorchToCamera(isTorchEnabled)
            if (isTorchEnabled) {
                mainHandler.postDelayed(torchRetryRunnable, 180L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun hasFlashUnit(): Boolean {
        return camera?.cameraInfo?.hasFlashUnit() ?: (lensFacing == CameraSelector.LENS_FACING_BACK)
    }

    fun switchCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        desiredZoomRatio = 1.0f
        usingUltraWideLens = false
        if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            isTorchEnabled = false
        }
        bindCameraUseCases(lifecycleOwner, previewView)
    }

    fun setFlashMode(mode: Int) {
        flashMode = mode
        imageCapture?.flashMode = mode
    }

    fun toggleTorch(enable: Boolean) {
        isTorchEnabled = enable
        mainHandler.removeCallbacks(torchRetryRunnable)
        applyTorchToCamera(enable)
        if (enable) {
            // Secondary confirmation after Camera2 control session settles
            mainHandler.postDelayed(torchRetryRunnable, 150L)
        }
    }

    private fun applyTorchToCamera(enable: Boolean) {
        val cam = camera ?: return
        try {
            if (enable && !cam.cameraInfo.hasFlashUnit()) return
            val future = cam.cameraControl.enableTorch(enable)
            future.addListener({
                try {
                    future.get()
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
        } catch (_: Exception) {
        }
    }

    fun setNightMode(enable: Boolean, lifecycleOwner: LifecycleOwner? = null, previewView: PreviewView? = null) {
        isNightMode = enable
    }

    fun setLinearZoom(zoom: Float) {
        camera?.cameraControl?.setLinearZoom(zoom.coerceIn(0f, 1f))
    }

    val minZoomRatio: Float
        get() {
            if (lensFacing == CameraSelector.LENS_FACING_BACK && ultraWideBackCameraId != null) {
                return 0.5f
            }
            return (camera?.cameraInfo?.zoomState?.value?.minZoomRatio ?: 1.0f).coerceAtLeast(0.5f)
        }

    val maxZoomRatio: Float
        get() = (camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 10.0f).coerceAtMost(10.0f)

    fun setZoomRatio(ratio: Float) {
        val safeMin = minZoomRatio
        val safeMax = maxZoomRatio.coerceAtLeast(1.0f)
        val clamped = ratio.coerceIn(safeMin, safeMax)
        desiredZoomRatio = clamped

        // Handle physical ultra-wide lens handoff on devices where default back camera doesn't go below 1.0x
        if (lensFacing == CameraSelector.LENS_FACING_BACK && ultraWideBackCameraId != null && activeRecording == null) {
            val shouldUseWide = clamped < 0.85f
            if (shouldUseWide != usingUltraWideLens) {
                usingUltraWideLens = shouldUseWide
                val owner = boundLifecycleOwner
                val pv = boundPreviewView
                if (owner != null && pv != null) {
                    bindCameraUseCases(owner, pv)
                    return
                }
            }
        }

        applyZoomDirectly(clamped)
    }

    private fun applyZoomDirectly(ratio: Float) {
        val zoomState = camera?.cameraInfo?.zoomState?.value ?: return
        val hwRatio = if (usingUltraWideLens) {
            // Map 0.5x..0.85x onto the ultra-wide sensor's native range (1.0x..1.7x)
            (ratio / 0.5f).coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        } else {
            ratio.coerceIn(zoomState.minZoomRatio, minOf(10.0f, zoomState.maxZoomRatio))
        }
        try {
            camera?.cameraControl?.setZoomRatio(hwRatio)
        } catch (_: Exception) {}
    }

    fun getZoomRatio(): Float {
        return desiredZoomRatio.coerceIn(minZoomRatio, maxZoomRatio.coerceAtLeast(1.0f))
    }

    /**
     * 3A Tap-to-Focus and Tap-to-Expose:
     * Focuses and recalculates Auto-Exposure & Auto-White-Balance for the tapped subject (e.g. human face).
     */
    fun focusAndExposeOnPoint(x: Float, y: Float, previewWidth: Float, previewHeight: Float) {
        val factory = SurfaceOrientedMeteringPointFactory(previewWidth, previewHeight)
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
        )
        .setAutoCancelDuration(3, TimeUnit.SECONDS)
        .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    /**
     * Maps the user-facing [-4..+4] brightness/exposure scale smoothly across the full hardware
     * Camera2 [exposureCompensationRange] so both preview and captured photos brighten/darken clearly.
     */
    fun setExposureCompensation(uiStep: Int) {
        val clampedStep = uiStep.coerceIn(-4, 4)
        currentExposureStep = clampedStep
        try {
            val cam = camera ?: return
            val state = cam.cameraInfo.exposureState
            if (!state.isExposureCompensationSupported) return
            val range = state.exposureCompensationRange
            val hwIndex = when {
                clampedStep == 0 -> 0
                clampedStep > 0 -> ((clampedStep / 4.0) * range.upper).roundToInt()
                else -> ((abs(clampedStep) / 4.0) * abs(range.lower)).roundToInt() * -1
            }.coerceIn(range.lower, range.upper)
            cam.cameraControl.setExposureCompensationIndex(hwIndex)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getExposureCompensationRange(): Range<Int>? {
        return camera?.cameraInfo?.exposureState?.exposureCompensationRange
    }

    suspend fun capturePhoto(fallbackBitmap: Bitmap? = null): Bitmap = suspendCancellableCoroutine { continuation ->
        val capture = imageCapture ?: run {
            val recovered = fallbackBitmap?.let { rotateFallbackIfNeeded(it) }
                ?: Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
            continuation.resume(recovered)
            return@suspendCancellableCoroutine
        }

        // Silent Shutter: Mute system stream during photo capture so no click sound is emitted
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val originalSystemVolume = try {
            audioManager?.getStreamVolume(AudioManager.STREAM_SYSTEM)
        } catch (e: Exception) {
            null
        }

        try {
            audioManager?.setStreamVolume(AudioManager.STREAM_SYSTEM, 0, 0)
        } catch (e: Exception) {
            // Ignore if notification/DND policy restricts stream modification
        }

        fun restoreVolume() {
            try {
                if (originalSystemVolume != null) {
                    audioManager?.setStreamVolume(AudioManager.STREAM_SYSTEM, originalSystemVolume, 0)
                }
            } catch (e: Exception) {
            }
        }

        fun attemptCapture(retriesLeft: Int) {
            capture.takePicture(
                cameraExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        restoreVolume()
                        if (isTorchEnabled) {
                            mainHandler.postDelayed(torchRetryRunnable, 120L)
                        }
                        try {
                            val rotationDegrees = image.imageInfo.rotationDegrees
                            val bitmap = imageProxyToBitmap(image, rotationDegrees, lensFacing == CameraSelector.LENS_FACING_FRONT)
                            image.close()
                            if (continuation.isActive) continuation.resume(bitmap)
                        } catch (e: Throwable) {
                            image.close()
                            val recovered = fallbackBitmap?.let { rotateFallbackIfNeeded(it) }
                                ?: Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
                            if (continuation.isActive) continuation.resume(recovered)
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (retriesLeft > 0) {
                            attemptCapture(retriesLeft - 1)
                            return
                        }
                        restoreVolume()
                        if (isTorchEnabled) {
                            mainHandler.postDelayed(torchRetryRunnable, 120L)
                        }
                        val recovered = fallbackBitmap?.let { rotateFallbackIfNeeded(it) }
                            ?: Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
                        if (continuation.isActive) continuation.resume(recovered)
                    }
                }
            )
        }

        attemptCapture(retriesLeft = 1)
    }

    private fun rotateFallbackIfNeeded(bitmap: Bitmap): Bitmap {
        val degrees = when (currentTargetRotation) {
            Surface.ROTATION_90 -> 270f
            Surface.ROTATION_270 -> 90f
            Surface.ROTATION_180 -> 180f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        outputFile: File,
        enableAudio: Boolean = true,
        onEvent: (VideoRecordEvent) -> Unit
    ) {
        val capture = videoCapture ?: return
        val outputOptions = FileOutputOptions.Builder(outputFile).build()

        var pending = capture.output.prepareRecording(context, outputOptions)
        if (enableAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            onEvent(event)
        }
    }

    fun pauseRecording() {
        activeRecording?.pause()
    }

    fun resumeRecording() {
        activeRecording?.resume()
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    private fun imageProxyToBitmap(image: ImageProxy, rotationDegrees: Int, isFrontCamera: Boolean): Bitmap {
        val planeProxy = image.planes[0]
        val buffer: ByteBuffer = planeProxy.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)

        val needsTransform = rotationDegrees != 0 || isFrontCamera

        fun decodeWithSampleSize(sampleSize: Int): Bitmap {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = !needsTransform
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: throw IllegalStateException("Failed to decode captured JPEG")

            if (!needsTransform) {
                return decoded
            }

            val matrix = Matrix().apply {
                if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
                if (isFrontCamera) postScale(-1f, 1f)
            }
            val transformed = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true
            )
            if (transformed !== decoded) {
                decoded.recycle()
            }
            return transformed
        }

        return try {
            decodeWithSampleSize(1)
        } catch (oom: OutOfMemoryError) {
            System.gc()
            decodeWithSampleSize(2)
        }
    }
}
