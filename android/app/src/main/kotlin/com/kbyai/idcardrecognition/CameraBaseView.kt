package com.kbyai.idcardrecognition

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Bitmap
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RelativeLayout
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.core.Preview
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.graphics.ImageFormat
import android.graphics.YuvImage
import android.graphics.Rect
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import io.flutter.plugin.common.PluginRegistry

class CameraBaseView(private val activity: Activity) : LifecycleOwner,
    PluginRegistry.RequestPermissionsResultListener {

    private var cameraLens = CameraSelector.LENS_FACING_FRONT
    private var cameraViewInterface: CameraViewInterface? = null
    private var linearLayout: FrameLayout
    private var dummyLayout: FrameLayout
    private var previewView: PreviewView
    private val lifecycleRegistry = LifecycleRegistry(this)
    private var cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    init {
        linearLayout = FrameLayout(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
        }

        previewView = PreviewView(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        linearLayout.addView(previewView)

        dummyLayout = FrameLayout(activity).apply {
            layoutParams = FrameLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
        }
        linearLayout.addView(dummyLayout)

        // Set initial lifecycle state
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    // 🔑 Correct implementation of LifecycleOwner
    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    fun setCameraViewInterface(cameraViewInterface: CameraViewInterface) {
        this.cameraViewInterface = cameraViewInterface
    }

    fun getContext(): Context = activity

    fun startCamera(lens: Int) {
        cameraLens = if (lens == 1) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK

        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_DENIED
        ) {
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.CAMERA), 1)
        } else {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            bindCamera()
        }
    }

    private fun bindCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(activity)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(cameraExecutor) { image ->
                processFrame(image)
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.Builder().requireLensFacing(cameraLens).build(),
                    preview,
                    analysis
                )
            } catch (exc: Exception) {
                Log.e("CameraBaseView", "Camera binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(activity))
    }

    private fun processFrame(image: ImageProxy) {
        try {
            val buffer: ByteBuffer = image.planes[0].buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)

            val bitmap = yuvToBitmap(image)

            if (bitmap == null || bitmap.width == 0 || bitmap.height == 0 || bitmap.isRecycled) {
                Log.w("CameraBaseView", "Skipping invalid bitmap frame")
                return
            }

            activity.runOnUiThread { dummyLayout.visibility = View.INVISIBLE }

            cameraViewInterface?.onFrame(bitmap)

            // Recycle only after processing
            bitmap.recycle()
        } catch (e: Exception) {
            Log.e("CameraBaseView", "Frame processing error: ${e.message}")
        } finally {
            image.close()
        }
    }

    fun stopCamera() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        dummyLayout.visibility = View.VISIBLE
    }

    fun getView(): View = linearLayout

    fun dispose() {
        stopCamera()
        cameraExecutor.shutdown()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode == 1 &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            bindCamera()
        }
        return true
    }
    private fun yuvToBitmap(image: ImageProxy): Bitmap? {
        return try {
            val yBuffer = image.planes[0].buffer // Y
            val uBuffer = image.planes[1].buffer // U
            val vBuffer = image.planes[2].buffer // V

            val ySize = yBuffer.remaining()
            val uSize = uBuffer.remaining()
            val vSize = vBuffer.remaining()

            val nv21 = ByteArray(ySize + uSize + vSize)

            // U and V are swapped in Android's YUV_420_888
            yBuffer.get(nv21, 0, ySize)
            vBuffer.get(nv21, ySize, vSize)
            uBuffer.get(nv21, ySize + vSize, uSize)

            val yuvImage = YuvImage(
                nv21,
                ImageFormat.NV21,
                image.width,
                image.height,
                null
            )

            val out = ByteArrayOutputStream()
            yuvImage.compressToJpeg(
                Rect(0, 0, image.width, image.height),
                100, // JPEG quality
                out
            )

            val imageBytes = out.toByteArray()
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        } catch (e: Exception) {
            Log.e("CameraBaseView", "Custom yuvToBitmap failed: ${e.message}")
            null
        }
    }

}
