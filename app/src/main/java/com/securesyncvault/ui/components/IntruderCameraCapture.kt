package com.securesyncvault.ui.components

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import com.securesyncvault.viewmodel.AuthViewModel
import kotlinx.coroutines.flow.collectLatest
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executor

@Composable
fun IntruderCameraCapture(viewModel: AuthViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val imageCapture = remember { ImageCapture.Builder().build() }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, imageCapture)
            } catch (e: Exception) {
                Log.e("IntruderCapture", "Camera init failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(viewModel) {
        viewModel.intruderCaptureTrigger.collectLatest {
            android.widget.Toast.makeText(context, "⚠️ Intrus détecté ! Capture en cours...", android.widget.Toast.LENGTH_SHORT).show()
            takePicture(context, imageCapture, ContextCompat.getMainExecutor(context))
        }
    }
}

private fun takePicture(context: Context, imageCapture: ImageCapture, executor: Executor) {
    val photoFile = File(
        context.filesDir,
        "intruder_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())}.jpg"
    )

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
    
    imageCapture.takePicture(
        outputOptions,
        executor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                Log.d("IntruderCapture", "Intruder photo saved: ${photoFile.absolutePath}")
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    android.widget.Toast.makeText(context, "✅ Photo de l'intrus sauvegardée !", android.widget.Toast.LENGTH_LONG).show()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("IntruderCapture", "Photo capture failed", exception)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    android.widget.Toast.makeText(context, "❌ Échec de la capture : ${exception.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    )
}
