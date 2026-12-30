package com.refreshsystem.simulator

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

@Composable
fun IndependentSensorControls() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraEnabled by remember { mutableStateOf(false) }
    var microphoneEnabled by remember { mutableStateOf(false) }
    var cameraStatus by remember { mutableStateOf("OFF") }
    var microphoneStatus by remember { mutableStateOf("OFF") }
    var audioLevel by remember { mutableFloatStateOf(0f) }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraEnabled = granted
        cameraStatus = if (granted) "ON — camera preview active" else "Permission denied"
    }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        microphoneEnabled = granted
        microphoneStatus = if (granted) "ON — microphone level measured" else "Permission denied"
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(cameraEnabled) {
        if (cameraEnabled) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        preview
                    )
                    cameraStatus = "ON — front camera streaming"
                } catch (error: Exception) {
                    cameraEnabled = false
                    cameraStatus = "Camera unavailable: ${error.javaClass.simpleName}"
                }
            }, ContextCompat.getMainExecutor(context))
        } else {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
                // Camera may not have been initialized.
            }
            cameraStatus = "OFF"
        }
    }

    LaunchedEffect(microphoneEnabled) {
        if (!microphoneEnabled) {
            audioLevel = 0f
            microphoneStatus = "OFF"
            return@LaunchedEffect
        }

        val sampleRate = 16000
        val minimumBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minimumBuffer <= 0) {
            microphoneEnabled = false
            microphoneStatus = "Microphone initialization failed"
            return@LaunchedEffect
        }

        try {
            withContext(Dispatchers.IO) {
                val recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minimumBuffer, sampleRate / 2)
                )

                try {
                    recorder.startRecording()
                    val buffer = ShortArray(maxOf(minimumBuffer / 2, 512))
                    while (microphoneEnabled && recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        val count = recorder.read(buffer, 0, buffer.size)
                        if (count > 0) {
                            var sumSquares = 0.0
                            for (i in 0 until count) {
                                val sample = buffer[i].toDouble() / 32768.0
                                sumSquares += sample * sample
                            }
                            val rms = sqrt(sumSquares / count).toFloat().coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) {
                                audioLevel = rms
                                microphoneStatus = "ON — input level ${(rms * 100).toInt()}%"
                            }
                        } else {
                            delay(40)
                        }
                    }
                } finally {
                    try {
                        if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            recorder.stop()
                        }
                    } catch (_: Exception) {
                    }
                    recorder.release()
                }
            }
        } catch (error: SecurityException) {
            microphoneEnabled = false
            microphoneStatus = "Microphone permission denied"
        } catch (error: Exception) {
            microphoneEnabled = false
            microphoneStatus = "Microphone unavailable: ${error.javaClass.simpleName}"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Camera and microphone are independent. Either can run without the other.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Camera", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(cameraStatus, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = cameraEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        cameraEnabled = false
                    } else if (ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        cameraEnabled = true
                    } else {
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                }
            )
        }

        if (cameraEnabled) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            )
        }

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Microphone", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(microphoneStatus, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = microphoneEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        microphoneEnabled = false
                    } else if (ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        microphoneEnabled = true
                    } else {
                        microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )
        }

        if (microphoneEnabled) {
            LinearProgressIndicator(
                progress = { audioLevel },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            "Sensor state: Camera ${if (cameraEnabled) "ON" else "OFF"} | Microphone ${if (microphoneEnabled) "ON" else "OFF"}",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "Note: sensor readings are shown separately; they do not modify Refresh Engine calculations.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
