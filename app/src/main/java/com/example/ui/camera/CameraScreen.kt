package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.CaptureMode
import com.example.model.FlashModeOption
import com.example.model.LocationStatus
import com.example.model.LogoPosition
import com.example.model.SelfTimerOption
import com.example.model.StampPosition
import com.example.model.StampStyle
import com.example.model.VideoQualityOption
import com.example.model.formatAccuracy
import com.example.model.sanitizeFilePrefix
import com.example.ui.components.HorizonLevelBar
import com.example.ui.components.RuleOfThirdsGrid
import com.example.ui.components.StampLogoBadge
import com.example.ui.components.StampOverlay
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HazardRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateOutline
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: SiteStampViewModel,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTags: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val config by viewModel.stampConfig.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetryState.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val isFrontCamera by viewModel.isFrontCamera.collectAsStateWithLifecycle()
    val captureMode by viewModel.captureMode.collectAsStateWithLifecycle()
    val isRecordingVideo by viewModel.isRecordingVideo.collectAsStateWithLifecycle()
    val isVideoPaused by viewModel.isVideoPaused.collectAsStateWithLifecycle()
    val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
    val latestPhoto by viewModel.latestPhoto.collectAsStateWithLifecycle()
    val allPhotos by viewModel.allPhotos.collectAsStateWithLifecycle()
    val captionPresets by viewModel.captionPresets.collectAsStateWithLifecycle()
    val projectPresets by viewModel.projectPresets.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()

    // Atomic snapshots read by CameraX OverlayEffect worker thread for real-time video stamp burn-in
    val liveConfigRef = remember { AtomicReference(config) }
    val liveTelemetryRef = remember { AtomicReference(telemetry) }
    LaunchedEffect(config) { liveConfigRef.set(config) }
    LaunchedEffect(telemetry) { liveTelemetryRef.set(telemetry) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var showCaptionSheet by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(4f) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var activeOverlayEffect by remember { mutableStateOf<OverlayEffect?>(null) }
    var segmentStartMs by remember { mutableStateOf(0L) }
    var accumulatedElapsedMs by remember { mutableStateOf(0L) }
    var pendingVideoFileName by remember { mutableStateOf("") }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }
    var selfTimerCountdown by remember { mutableIntStateOf(0) }
    var timerJob by remember { mutableStateOf<Job?>(null) }

    val flashAlpha = remember { Animatable(0f) }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val overlayThread = remember { HandlerThread("VideoStampOverlay").apply { start() } }
    val overlayHandler = remember { Handler(overlayThread.looper) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onLocationPermissionResult()
    }

    val initialPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionResult()
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording() {
        val vc = videoCapture ?: run {
            scope.launch { snackbarHostState.showSnackbar("Video recorder unavailable") }
            return
        }
        val ts = System.currentTimeMillis()
        val dateTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(ts))
        val safePrefix = sanitizeFilePrefix(config.filePrefix)
        val fileName = "${safePrefix}_VID_$dateTag.mp4"
        pendingVideoFileName = fileName

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SiteStamp")
            }
        }
        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        )
            .setContentValues(values)
            .build()

        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        accumulatedElapsedMs = 0L
        segmentStartMs = ts
        val pending = vc.output.prepareRecording(context, outputOptions).apply {
            if (hasAudio && config.recordVideoAudio) {
                withAudioEnabled()
            }
        }
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    segmentStartMs = System.currentTimeMillis()
                    accumulatedElapsedMs = 0L
                    viewModel.setRecordingState(recording = true, elapsedSeconds = 0, paused = false)
                }
                is VideoRecordEvent.Pause -> {
                    val now = System.currentTimeMillis()
                    accumulatedElapsedMs += (now - segmentStartMs).coerceAtLeast(0L)
                    val sec = (accumulatedElapsedMs / 1000L).toInt()
                    viewModel.setRecordingState(recording = true, elapsedSeconds = sec, paused = true)
                }
                is VideoRecordEvent.Resume -> {
                    segmentStartMs = System.currentTimeMillis()
                    val sec = (accumulatedElapsedMs / 1000L).toInt()
                    viewModel.setRecordingState(recording = true, elapsedSeconds = sec, paused = false)
                }
                is VideoRecordEvent.Finalize -> {
                    val totalMs = if (viewModel.isVideoPaused.value) {
                        accumulatedElapsedMs
                    } else {
                        accumulatedElapsedMs + (System.currentTimeMillis() - segmentStartMs).coerceAtLeast(0L)
                    }
                    val elapsed = (totalMs / 1000L).toInt().coerceAtLeast(1)
                    viewModel.setRecordingState(recording = false, elapsedSeconds = 0, paused = false)
                    activeRecording = null
                    accumulatedElapsedMs = 0L
                    if (!event.hasError()) {
                        val uri = event.outputResults.outputUri
                        viewModel.recordVideoSaved(uri, pendingVideoFileName, elapsed)
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Video recording failed: ${event.error}")
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Record with audio if granted, silently otherwise
        startVideoRecording()
    }

    fun toggleVideoRecording() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val rec = activeRecording
        if (rec != null) {
            rec.stop()
            return
        }
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (config.recordVideoAudio && !hasAudio) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            startVideoRecording()
        }
    }

    fun togglePauseResumeVideo() {
        val rec = activeRecording ?: return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isVideoPaused) {
            rec.resume()
        } else {
            rec.pause()
        }
    }

    // Live recording timer ticker (respects pause/resume)
    LaunchedEffect(isRecordingVideo, isVideoPaused) {
        while (isRecordingVideo && !isVideoPaused) {
            val totalMs = accumulatedElapsedMs + (System.currentTimeMillis() - segmentStartMs).coerceAtLeast(0L)
            viewModel.setRecordingState(true, (totalMs / 1000L).toInt(), paused = false)
            delay(400L)
        }
    }

    // Request camera + location on first launch if not already granted
    LaunchedEffect(Unit) {
        val toRequest = mutableListOf<String>()
        if (!hasCameraPermission) toRequest.add(Manifest.permission.CAMERA)
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            toRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            toRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (toRequest.isNotEmpty()) {
            initialPermissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    // Keep screen awake during field inspections & video recording
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Lifecycle sensor management & resume permission refresh
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasCameraPermission = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.startSensors()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    timerJob?.cancel()
                    selfTimerCountdown = 0
                    activeRecording?.stop()
                    isTorchOn = false
                    viewModel.stopSensors()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            timerJob?.cancel()
            activeRecording?.stop()
            activeOverlayEffect?.close()
            activeOverlayEffect = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopSensors()
            captureExecutor.shutdown()
            overlayThread.quitSafely()
        }
    }

    // Listen for save/error events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CameraEvent.PhotoSaved -> snackbarHostState.showSnackbar(event.message)
                is CameraEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    // Update flash mode dynamically when config changes
    LaunchedEffect(config.flashMode, imageCapture) {
        imageCapture?.flashMode = when (config.flashMode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    // Auto-hide focus reticle
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1100L)
            focusPoint = null
        }
    }

    // Bind CameraX whenever camera permission, lens, mode, video quality, or burn-in option changes
    LaunchedEffect(
        hasCameraPermission,
        isFrontCamera,
        captureMode,
        config.videoQuality,
        config.burnVideoStamp,
        previewViewRef,
    ) {
        val previewView = previewViewRef ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val displayRot = view.display?.rotation ?: Surface.ROTATION_0
                val preview = Preview.Builder()
                    .setTargetRotation(displayRot)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val selector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                // Safely close any previous overlay effect before rebinding
                activeOverlayEffect?.close()
                activeOverlayEffect = null
                isTorchOn = false

                cameraProvider.unbindAll()

                val camera = if (captureMode == CaptureMode.VIDEO) {
                    val orderedQualities = when (config.videoQuality) {
                        VideoQualityOption.SD -> listOf(Quality.SD, Quality.HD, Quality.FHD)
                        VideoQualityOption.HD -> listOf(Quality.HD, Quality.SD, Quality.FHD)
                        VideoQualityOption.FHD -> listOf(Quality.FHD, Quality.HD, Quality.SD)
                    }
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.fromOrderedList(orderedQualities))
                        .build()
                    val vc = VideoCapture.Builder(recorder)
                        .setTargetRotation(displayRot)
                        .build()
                    videoCapture = vc
                    imageCapture = null

                    if (config.burnVideoStamp) {
                        val overlay = OverlayEffect(
                            CameraEffect.VIDEO_CAPTURE,
                            0,
                            overlayHandler,
                        ) { err ->
                            scope.launch {
                                snackbarHostState.showSnackbar("Video stamp overlay error: ${err.localizedMessage ?: "fallback active"}")
                            }
                        }
                        overlay.setOnDrawListener { frame ->
                            val canvas = frame.overlayCanvas
                            val cfg = liveConfigRef.get()
                            val tel = liveTelemetryRef.get()
                            viewModel.stampRenderer.drawVideoFrameOverlay(
                                targetCanvas = canvas,
                                bufferWidth = frame.size.width,
                                bufferHeight = frame.size.height,
                                cropRect = frame.cropRect,
                                rotationDegrees = frame.rotationDegrees,
                                isMirroring = frame.isMirroring,
                                config = cfg,
                                telemetry = tel,
                                timestampMillis = System.currentTimeMillis(),
                            )
                            true
                        }
                        val boundWithEffect = runCatching {
                            val group = UseCaseGroup.Builder()
                                .addUseCase(preview)
                                .addUseCase(vc)
                                .addEffect(overlay)
                                .build()
                            activeOverlayEffect = overlay
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, group)
                        }
                        boundWithEffect.getOrElse {
                            overlay.close()
                            activeOverlayEffect = null
                            scope.launch {
                                snackbarHostState.showSnackbar("Burn-in video stamp unsupported on this camera, recording raw video.")
                            }
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
                        }
                    } else {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
                    }
                } else {
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setTargetRotation(displayRot)
                        .setFlashMode(
                            when (config.flashMode) {
                                FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
                                FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
                                FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
                            }
                        )
                        .build()
                    imageCapture = capture
                    videoCapture = null
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                }

                activeCamera = camera
                cameraError = null

                camera.cameraInfo.zoomState.observe(lifecycleOwner) { zs ->
                    if (zs != null) {
                        minZoom = zs.minZoomRatio
                        maxZoom = zs.maxZoomRatio.coerceAtMost(8f)
                        currentZoom = zs.zoomRatio
                    }
                }
            }.onFailure { err ->
                cameraError = err.localizedMessage ?: "Camera unavailable"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun executeImmediateCapture() {
        val capture = imageCapture ?: return
        if (isCapturing) return
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            flashAlpha.snapTo(0.85f)
            flashAlpha.animateTo(0f, tween(220))
        }
        capture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rot = image.imageInfo.rotationDegrees
                    val bmp = runCatching { image.toBitmap() }.getOrNull()
                    image.close()
                    if (bmp != null) {
                        viewModel.processCapturedBitmap(
                            bitmap = bmp,
                            rotationDegrees = rot,
                            mirrorHorizontally = isFrontCamera,
                        )
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Could not process captured image")
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            exception.message ?: "Capture failed"
                        )
                    }
                }
            },
        )
    }

    fun triggerCapture() {
        if (isCapturing) return
        if (selfTimerCountdown > 0) {
            timerJob?.cancel()
            selfTimerCountdown = 0
            return
        }
        val seconds = config.selfTimer.seconds
        if (seconds <= 0) {
            executeImmediateCapture()
        } else {
            timerJob = scope.launch {
                for (rem in seconds downTo 1) {
                    selfTimerCountdown = rem
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    delay(1000L)
                }
                selfTimerCountdown = 0
                executeImmediateCapture()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // TOP INSTRUMENT BAR — always pinned on top with zIndex and compact flexible GPS pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
                    .background(AsphaltBlack)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                GpsStatusPill(
                    status = telemetry.location.status,
                    accuracyMeters = telemetry.location.accuracyMeters,
                    unit = config.unit,
                    modifier = Modifier.weight(1f, fill = false),
                    onClick = {
                        if (telemetry.location.status == LocationStatus.NO_PERMISSION) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        } else {
                            onOpenSettings()
                        }
                    },
                )

                Spacer(modifier = Modifier.weight(1f))

                if (captureMode == CaptureMode.PHOTO) {
                    IconButton(
                        onClick = { viewModel.cycleFlashMode() },
                        modifier = Modifier.testTag("flash_toggle_button"),
                    ) {
                        val icon = when (config.flashMode) {
                            FlashModeOption.OFF -> Icons.Filled.FlashOff
                            FlashModeOption.AUTO -> Icons.Filled.FlashAuto
                            FlashModeOption.ON -> Icons.Filled.FlashOn
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(R.string.cd_flash_mode),
                            tint = if (config.flashMode == FlashModeOption.OFF) {
                                Color.White.copy(alpha = 0.78f)
                            } else SafetyAmber,
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            val next = !isTorchOn
                            activeCamera?.cameraControl?.enableTorch(next)
                            isTorchOn = next
                        },
                        enabled = !isFrontCamera && activeCamera != null,
                        modifier = Modifier.testTag("video_torch_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            contentDescription = "Toggle flashlight",
                            tint = if (isTorchOn) SafetyAmber else Color.White.copy(alpha = 0.78f),
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.updateConfig { it.copy(showGrid = !it.showGrid) } },
                    modifier = Modifier.testTag("grid_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (config.showGrid) Icons.Outlined.GridOn else Icons.Outlined.GridOff,
                        contentDescription = stringResource(R.string.cd_toggle_grid),
                        tint = if (config.showGrid) SafetyAmber else Color.White.copy(alpha = 0.7f),
                    )
                }

                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isRecordingVideo) { viewModel.cycleAspectRatio() }
                        .testTag("aspect_ratio_button"),
                ) {
                    Text(
                        text = config.aspectRatio.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    enabled = !isRecordingVideo,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color.White,
                    )
                }
            }

            // BOUNDED VIEWFINDER FRAME — BoxWithConstraints + clipToBounds prevents ANY overflow over top bar!
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                val frameModifier = if (config.aspectRatio == AspectRatioOption.FULL) {
                    Modifier.fillMaxSize()
                } else {
                    val targetRatio = config.aspectRatio.ratio // width / height
                    val availableRatio = maxWidth / maxHeight
                    if (availableRatio > targetRatio) {
                        val fitHeight = maxHeight
                        val fitWidth = fitHeight * targetRatio
                        Modifier.size(width = fitWidth, height = fitHeight)
                    } else {
                        val fitWidth = maxWidth
                        val fitHeight = fitWidth / targetRatio
                        Modifier.size(width = fitWidth, height = fitHeight)
                    }
                }

                Box(
                    modifier = frameModifier
                        .clip(
                            if (config.aspectRatio == AspectRatioOption.FULL) {
                                RoundedCornerShape(0.dp)
                            } else RoundedCornerShape(14.dp)
                        )
                        .background(Color(0xFF060709))
                        .border(
                            width = if (config.aspectRatio == AspectRatioOption.FULL) 0.dp else 1.dp,
                            color = SlateOutline.copy(alpha = 0.6f),
                            shape = if (config.aspectRatio == AspectRatioOption.FULL) {
                                RoundedCornerShape(0.dp)
                            } else RoundedCornerShape(14.dp),
                        ),
                ) {
                    if (hasCameraPermission && cameraError == null) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    previewViewRef = this
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeCamera) {
                                    detectTapGestures { offset ->
                                        val cam = activeCamera ?: return@detectTapGestures
                                        val pv = previewViewRef ?: return@detectTapGestures
                                        focusPoint = offset
                                        val factory = pv.meteringPointFactory
                                        val pt = factory.createPoint(offset.x, offset.y)
                                        val action = FocusMeteringAction.Builder(pt)
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        cam.cameraControl.startFocusAndMetering(action)
                                    }
                                }
                                .pointerInput(activeCamera, minZoom, maxZoom) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        val cam = activeCamera ?: return@detectTransformGestures
                                        if (zoom != 1f) {
                                            val target = (currentZoom * zoom).coerceIn(minZoom, maxZoom)
                                            currentZoom = target
                                            cam.cameraControl.setZoomRatio(target)
                                        }
                                    }
                                },
                        )
                    } else {
                        CameraPermissionCard(
                            errorMessage = cameraError,
                            onRequestPermission = {
                                initialPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    )
                                )
                            },
                            onOpenAppSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                )
                            },
                        )
                    }

                    if (config.showGrid && hasCameraPermission && cameraError == null) {
                        RuleOfThirdsGrid()
                    }

                    if (config.showLevelGauge && telemetry.compass.isAvailable && hasCameraPermission) {
                        HorizonLevelBar(
                            rollDegrees = telemetry.compass.rollDegrees,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    focusPoint?.let { pt ->
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset((pt.x - 28.dp.toPx()).roundToInt(), (pt.y - 28.dp.toPx()).roundToInt())
                                }
                                .size(56.dp)
                                .border(1.5.dp, SafetyAmber, RoundedCornerShape(4.dp)),
                        )
                    }

                    // Recording / Paused badge while capturing video
                    if (isRecordingVideo) {
                        val badgeColor = if (isVideoPaused) SafetyAmber else HazardRed
                        Surface(
                            color = Color.Black.copy(alpha = 0.78f),
                            shape = CircleShape,
                            border = BorderStroke(1.2.dp, badgeColor),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%s %02d:%02d",
                                        if (isVideoPaused) "PAUSED" else "REC",
                                        recordingSeconds / 60,
                                        recordingSeconds % 60,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                if (config.burnVideoStamp) {
                                    Text(
                                        text = "• STAMP",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = SafetyAmber,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Self-timer countdown overlay
                    if (selfTimerCountdown > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(2.5.dp, SafetyAmber, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = selfTimerCountdown.toString(),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = SafetyAmber,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    // Live WYSIWYG Stamp Overlay
                    StampOverlay(
                        config = config,
                        telemetry = telemetry,
                        modifier = Modifier.align(
                            if (config.position == StampPosition.BOTTOM) {
                                Alignment.BottomCenter
                            } else {
                                Alignment.TopCenter
                            }
                        ),
                    )

                    // Floating Company Logo Badge
                    if (config.showLogo && config.logoPosition != LogoPosition.STAMP_HEADER) {
                        val logoAlign = when {
                            config.logoPosition == LogoPosition.TOP_LEFT && config.position == StampPosition.BOTTOM -> Alignment.TopStart
                            config.logoPosition == LogoPosition.TOP_RIGHT && config.position == StampPosition.BOTTOM -> Alignment.TopEnd
                            config.logoPosition == LogoPosition.TOP_LEFT -> Alignment.BottomStart
                            else -> Alignment.BottomEnd
                        }
                        StampLogoBadge(
                            config = config,
                            baseHeight = 28.dp,
                            modifier = Modifier
                                .align(logoAlign)
                                .padding(10.dp),
                        )
                    }

                    // Glove-friendly quick zoom presets (1x / 2x / max)
                    if (hasCameraPermission && cameraError == null && maxZoom > 1.2f) {
                        val logoOnRight = config.showLogo && config.logoPosition == LogoPosition.TOP_RIGHT
                        val zoomAlign = when {
                            config.position == StampPosition.BOTTOM && logoOnRight -> Alignment.TopStart
                            config.position == StampPosition.BOTTOM -> Alignment.TopEnd
                            logoOnRight -> Alignment.BottomStart
                            else -> Alignment.BottomEnd
                        }
                        val zoomSteps = remember(minZoom, maxZoom) {
                            buildList {
                                add(1f.coerceIn(minZoom, maxZoom))
                                if (maxZoom >= 2f) add(2f)
                                if (maxZoom >= 4f) add(4f)
                            }.distinct()
                        }
                        Row(
                            modifier = Modifier
                                .align(zoomAlign)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            zoomSteps.forEach { step ->
                                val isCurrent = kotlin.math.abs(currentZoom - step) < 0.35f
                                Surface(
                                    color = if (isCurrent) SafetyAmber else Color.Black.copy(alpha = 0.58f),
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (isCurrent) SafetyAmber else Color.White.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            currentZoom = step
                                            activeCamera?.cameraControl?.setZoomRatio(step)
                                        }
                                        .testTag("zoom_pill_${step.roundToInt()}x"),
                                ) {
                                    Text(
                                        text = "${step.roundToInt()}x",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = if (isCurrent) AsphaltBlack else Color.White,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Compass badge when dial is hidden
                    if (!config.showCompassDial && telemetry.compass.isAvailable) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(
                                    if (config.position == StampPosition.BOTTOM) {
                                        Alignment.TopStart
                                    } else {
                                        Alignment.BottomStart
                                    }
                                )
                                .padding(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Explore,
                                    contentDescription = null,
                                    tint = SafetyAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${telemetry.compass.normalizedAzimuth}° ${telemetry.compass.cardinalDirection}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                )
                            }
                        }
                    }

                    if (flashAlpha.value > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(flashAlpha.value)
                                .background(Color.White),
                        )
                    }
                }
            }

            // QUICK CAPTION, TAGS & STYLE STRIP
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
                    .background(AsphaltBlack),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (config.caption.isNotBlank() || config.projectName.isNotBlank() || config.weatherTagName.isNotBlank()) {
                                SafetyAmber.copy(alpha = 0.65f)
                            } else SlateOutline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRecordingVideo) { showCaptionSheet = true }
                            .testTag("quick_caption_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = stringResource(R.string.cd_open_caption),
                                tint = SafetyAmber,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = buildString {
                                    if (config.projectName.isNotBlank()) append(config.projectName)
                                    if (config.weatherTagName.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(config.weatherTagName)
                                    }
                                    if (config.caption.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(config.caption)
                                    }
                                    if (isEmpty()) append("Caption, tags & cuaca…")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (config.caption.isNotBlank() || config.projectName.isNotBlank() || config.weatherTagName.isNotBlank()) {
                                    Color.White
                                } else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRecordingVideo) {
                                viewModel.updateConfig { cur ->
                                    val next = when (cur.style) {
                                        StampStyle.SITE_BAR -> StampStyle.BLUEPRINT
                                        StampStyle.BLUEPRINT -> StampStyle.MINIMAL
                                        StampStyle.MINIMAL -> StampStyle.SITE_BAR
                                    }
                                    cur.copy(style = next)
                                }
                            }
                            .testTag("cycle_style_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Style,
                                contentDescription = "Cycle stamp style",
                                tint = SafetyAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = config.style.label,
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                            )
                        }
                    }
                }

                // PHOTO / VIDEO MODE SWITCHER + FIELD QUICK TOGGLES
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left quick chip: Timer (Photo) or Stamp Burn-In status (Video)
                    if (captureMode == CaptureMode.PHOTO) {
                        val timerActive = config.selfTimer != SelfTimerOption.OFF
                        Surface(
                            color = if (timerActive) SafetyAmber.copy(alpha = 0.2f) else GraphiteCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (timerActive) SafetyAmber else SlateOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { viewModel.cycleSelfTimer() }
                                .testTag("self_timer_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = "Self timer",
                                    tint = if (timerActive) SafetyAmber else Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = config.selfTimer.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (timerActive) SafetyAmber else Color.White.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = if (config.burnVideoStamp) SafetyAmber.copy(alpha = 0.2f) else GraphiteCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (config.burnVideoStamp) SafetyAmber else SlateOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = !isRecordingVideo) {
                                    viewModel.updateConfig { it.copy(burnVideoStamp = !it.burnVideoStamp) }
                                }
                                .testTag("toggle_burn_video_stamp_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = "Burn stamp into video",
                                    tint = if (config.burnVideoStamp) SafetyAmber else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (config.burnVideoStamp) "STAMP" else "RAW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (config.burnVideoStamp) SafetyAmber else Color.White.copy(alpha = 0.75f),
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CaptureMode.entries.forEach { mode ->
                            val active = captureMode == mode
                            Surface(
                                color = if (active) {
                                    if (mode == CaptureMode.VIDEO) HazardRed.copy(alpha = 0.22f) else SafetyAmber.copy(alpha = 0.2f)
                                } else Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(enabled = !isRecordingVideo) { viewModel.setCaptureMode(mode) }
                                    .testTag("mode_${mode.name.lowercase()}_button"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            active && mode == CaptureMode.VIDEO -> HazardRed
                                            active -> SafetyAmber
                                            else -> Color.White.copy(alpha = 0.6f)
                                        },
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Right quick chip: Mic mute (Video) or Quality badge (Photo spacer keeps symmetry)
                    if (captureMode == CaptureMode.VIDEO) {
                        Surface(
                            color = if (config.recordVideoAudio) GraphiteCard else HazardRed.copy(alpha = 0.18f),
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (config.recordVideoAudio) SlateOutline else HazardRed.copy(alpha = 0.65f),
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = !isRecordingVideo) {
                                    viewModel.updateConfig { it.copy(recordVideoAudio = !it.recordVideoAudio) }
                                }
                                .testTag("video_mic_toggle_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (config.recordVideoAudio) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    contentDescription = "Toggle video audio",
                                    tint = if (config.recordVideoAudio) Color.White else HazardRed,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = config.videoQuality.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(64.dp))
                    }
                }

                // BOTTOM SHUTTER / RECORD DECK
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Gallery thumbnail
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GraphiteCard)
                            .border(1.5.dp, SlateOutline, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isRecordingVideo) { onOpenGallery() }
                            .testTag("open_gallery_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (latestPhoto != null) {
                            if (latestPhoto?.mediaType == "VIDEO") {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = stringResource(R.string.cd_open_gallery),
                                    tint = SafetyAmber,
                                    modifier = Modifier.size(26.dp),
                                )
                            } else {
                                AsyncImage(
                                    model = latestPhoto?.uriString,
                                    contentDescription = stringResource(R.string.cd_open_gallery),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (allPhotos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(SafetyAmber)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = allPhotos.size.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AsphaltBlack,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_open_gallery),
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    // Tactile Shutter (Photo) or Record/Stop (Video) button
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.88f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "shutter_scale",
                    )

                    val isVideo = captureMode == CaptureMode.VIDEO
                    val ringColor = if (isVideo) HazardRed else SafetyAmber

                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .border(3.dp, ringColor, CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !hasCameraPermission || cameraError != null -> SlateOutline
                                    isVideo -> Color.Transparent
                                    else -> Color.White
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = hasCameraPermission && cameraError == null && (isVideo || !isCapturing),
                            ) {
                                if (isVideo) toggleVideoRecording() else triggerCapture()
                            }
                            .testTag(if (isVideo) "record_video_button" else "shutter_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isVideo) {
                            Box(
                                modifier = Modifier
                                    .size(if (isRecordingVideo) 28.dp else 56.dp)
                                    .clip(RoundedCornerShape(if (isRecordingVideo) 6.dp else 28.dp))
                                    .background(HazardRed),
                            )
                        } else {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isCapturing,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = AsphaltBlack,
                                    strokeWidth = 3.dp,
                                )
                            }
                        }
                    }

                    // Right action: Pause/Resume while recording video, otherwise Switch Camera Lens
                    if (isRecordingVideo) {
                        Surface(
                            color = if (isVideoPaused) SafetyAmber else GraphiteCard,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, if (isVideoPaused) SafetyAmber else SlateOutline),
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable { togglePauseResumeVideo() }
                                .testTag("pause_resume_video_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideoPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (isVideoPaused) "Resume recording" else "Pause recording",
                                    tint = if (isVideoPaused) AsphaltBlack else Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = GraphiteCard,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, SlateOutline),
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.toggleCameraLens() }
                                .testTag("switch_camera_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_switch_camera),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 160.dp, start = 16.dp, end = 16.dp),
        )
    }

    if (showCaptionSheet) {
        CaptionEditorSheet(
            config = config,
            captionPresets = captionPresets,
            projectPresets = projectPresets,
            allTags = allTags,
            onDismiss = { showCaptionSheet = false },
            onManageTags = onOpenTags,
            onApply = { project, caption, inspector, phaseName, phaseShort, phaseColor, weatherName, weatherColor ->
                viewModel.saveCaptionFields(
                    project, caption, inspector,
                    phaseName, phaseShort, phaseColor,
                    weatherName, weatherColor,
                )
            },
            onSaveCaptionPreset = { text, phaseName ->
                viewModel.addCaptionPreset(text, phaseName)
            },
            onSaveProjectPreset = { text ->
                viewModel.addProjectPreset(text)
            },
        )
    }
}

@Composable
private fun GpsStatusPill(
    status: LocationStatus,
    accuracyMeters: Float?,
    unit: com.example.model.MeasurementUnit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val (dotColor, label, icon) = when (status) {
        LocationStatus.LOCKED -> Triple(
            SignalEmerald,
            accuracyMeters?.let { formatAccuracy(it, unit) } ?: "GPS",
            Icons.Outlined.LocationOn,
        )
        LocationStatus.SEARCHING -> Triple(
            SafetyAmber,
            "GPS…",
            Icons.Outlined.LocationOn,
        )
        LocationStatus.NO_PERMISSION -> Triple(
            HazardRed,
            "GPS OFF",
            Icons.Outlined.LocationOff,
        )
        LocationStatus.UNAVAILABLE -> Triple(
            HazardRed,
            "NO GPS",
            Icons.Outlined.LocationOff,
        )
    }

    Surface(
        color = GraphiteCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("gps_status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CameraPermissionCard(
    errorMessage: String?,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SafetyAmber.copy(alpha = 0.14f))
                .border(1.dp, SafetyAmber.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                tint = SafetyAmber,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (errorMessage != null) "Camera Unavailable" else stringResource(R.string.camera_permission_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = errorMessage ?: stringResource(R.string.camera_permission_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        if (errorMessage == null) {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyAmber,
                    contentColor = AsphaltBlack,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("grant_camera_button"),
            ) {
                Text(stringResource(R.string.grant_camera))
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenAppSettings,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_app_settings_button"),
            ) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}
