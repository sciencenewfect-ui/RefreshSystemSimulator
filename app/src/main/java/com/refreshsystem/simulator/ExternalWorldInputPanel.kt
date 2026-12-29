package com.refreshsystem.simulator

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * Opt-in sensor observation only. Frames and audio are processed on-device;
 * nothing is saved or uploaded. The values are neutral observations, not
 * semantic interpretations of the external world.
 */
@Composable
fun ExternalWorldInputPanel(openSnapshot: OpenSnapshot, onObservation: (WorldObservation) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var active by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var micGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var brightness by remember { mutableFloatStateOf(0f) }
    var visualChange by remember { mutableFloatStateOf(0f) }
    var soundLevel by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("कैमरा और माइक्रोफोन बंद हैं।") }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var useFrontCamera by remember { mutableStateOf(false) }
    val latestSnapshot by rememberUpdatedState(openSnapshot)
    val latestObservationCallback by rememberUpdatedState(onObservation)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true
        micGranted = result[Manifest.permission.RECORD_AUDIO] == true
        if (cameraGranted && micGranted) {
            active = true
            status = "बाहरी सूचना का स्थानीय अवलोकन चालू है।"
        } else {
            active = false
            status = "दोनों अनुमतियाँ आवश्यक हैं; सेंसर बंद रखे गए हैं।"
        }
    }

    DisposableEffect(active, cameraGranted, lifecycleOwner, previewView, useFrontCamera) {
        val view = previewView
        if (!active || !cameraGranted || view == null) return@DisposableEffect onDispose { }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()
        var provider: ProcessCameraProvider? = null
        var previous = -1f
        val listener = Runnable {
            try {
                val cameraProvider = providerFuture.get()
                provider = cameraProvider
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(view.surfaceProvider)
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { image ->
                    try {
                        val plane = image.planes.firstOrNull()
                        if (plane != null) {
                            val buffer = plane.buffer
                            var sum = 0L
                            var count = 0
                            while (buffer.hasRemaining()) {
                                sum += (buffer.get().toInt() and 0xff)
                                count++
                            }
                            if (count > 0) {
                                val value = sum.toFloat() / count / 255f
                                brightness = value
                                visualChange = if (previous < 0f) 0f else kotlin.math.abs(value - previous)
                                previous = value
                                val s = latestSnapshot
                                val m = s.metrics
                                latestObservationCallback(WorldObservation(value, visualChange, soundLevel, m.inside.toFloat(), m.patternWidth, m.patternHeight, m.systemCenterX, m.systemCenterY, m.refreshedPercent, android.os.SystemClock.elapsedRealtimeNanos(), m.links, m.patternInternalRearrangementPerStep, m.topologyRenewalPercent, s.particles.toList(), s.links.toList()))
                            }
                        }
                    } finally { image.close() }
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (_: Exception) {
                status = "कैमरा शुरू नहीं हो सका।"
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            try { provider?.unbindAll() } catch (_: Exception) { }
            executor.shutdown()
        }
    }

    LaunchedEffect(active, micGranted) {
        if (!active || !micGranted) {
            soundLevel = 0f
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuffer <= 0) return@withContext
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC, sampleRate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, 2048)
            )
            val samples = ShortArray(1024)
            try {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    while (isActive) {
                        val read = recorder.read(samples, 0, samples.size)
                        if (read > 0) {
                            var sum = 0.0
                            for (i in 0 until read) {
                                val v = samples[i].toDouble() / 32768.0
                                sum += v * v
                            }
                            soundLevel = sqrt(sum / read).toFloat()
                            val s = latestSnapshot
                            val m = s.metrics
                            latestObservationCallback(WorldObservation(brightness, visualChange, soundLevel, m.inside.toFloat(), m.patternWidth, m.patternHeight, m.systemCenterX, m.systemCenterY, m.refreshedPercent, android.os.SystemClock.elapsedRealtimeNanos(), m.links, m.patternInternalRearrangementPerStep, m.topologyRenewalPercent, s.particles.toList(), s.links.toList()))
                        }
                        delay(80)
                    }
                }
            } catch (_: SecurityException) {
                status = "माइक्रोफोन अनुमति उपलब्ध नहीं है।"
            } finally {
                try { if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop() } catch (_: Exception) { }
                recorder.release()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("बाहरी दुनिया से सूचना", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("कैमरा दृश्य की रोशनी/बदलाव और माइक्रोफोन ध्वनि-स्तर का केवल स्थानीय माप लेता है। यह अभी वस्तुओं या आवाज़ों का अर्थ नहीं समझता। कोई रिकॉर्डिंग सेव या अपलोड नहीं होती।", style = MaterialTheme.typography.bodySmall)
        if (active && cameraGranted) {
            AndroidView(
                factory = { ctx -> PreviewView(ctx).also { previewView = it } },
                modifier = Modifier.fillMaxWidth().height(190.dp)
            )
        }
        if (active && cameraGranted) {
            OutlinedButton(onClick = { useFrontCamera = !useFrontCamera }) {
                Text(if (useFrontCamera) "पीछे का कैमरा इस्तेमाल करें" else "आगे का कैमरा इस्तेमाल करें")
            }
        }
        Text(if (active) "वर्तमान कैमरा: ${if (useFrontCamera) "आगे" else "पीछे"}" else "कैमरा अभी बंद है।", style = MaterialTheme.typography.bodySmall)
        Text(status, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (active) {
                    active = false
                    status = "सेंसर बंद हैं।"
                } else if (!cameraGranted || !micGranted) {
                    permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                } else {
                    active = true
                    status = "बाहरी सूचना का स्थानीय अवलोकन चालू है।"
                }
            }) { Text(if (active) "अवलोकन बंद करें" else "कैमरा + माइक्रोफोन चालू करें") }
        }
        Text("दृश्य औसत रोशनी: %.3f".format(brightness), style = MaterialTheme.typography.bodySmall)
        Text("दृश्य बदलाव: %.4f".format(visualChange), style = MaterialTheme.typography.bodySmall)
        Text("ध्वनि स्तर (RMS): %.4f".format(soundLevel), style = MaterialTheme.typography.bodySmall)
        Text("ये कच्चे संकेत हैं। Internal World का संगठन अभी इनसे स्वतः विकसित हुआ साबित नहीं होता; अगला चरण इन्हें Open System के मापों के साथ समयानुसार जोड़कर जाँचना होगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    }
}
