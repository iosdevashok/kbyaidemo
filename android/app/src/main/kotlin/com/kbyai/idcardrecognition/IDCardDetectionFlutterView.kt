package com.kbyai.idcardrecognition

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Message
import android.view.View
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.platform.PlatformView
import com.kbyai.idsdk.IDSDK
import android.app.Activity
import io.flutter.plugin.common.BinaryMessenger
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat


class IDCardDetectionView(
    private val activity: Activity,
    messenger: BinaryMessenger,
    viewId: Int
) : PlatformView, MethodChannel.MethodCallHandler, CameraViewInterface {

    private val channel: MethodChannel =
        MethodChannel(messenger, "idcarddetectionview_$viewId")
    private var cameraView: CameraBaseView? = null

    private val REQUEST_CODE_PERMISSIONS = 1001
    private val REQUIRED_PERMISSIONS =
        mutableListOf(
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()

    // Handler to send recognition results back to Flutter
    private val channelHandler = @SuppressLint("HandlerLeak")
    object : Handler() {
        override fun handleMessage(msg: Message) {
            if (msg.what == 1) {
                @Suppress("UNCHECKED_CAST")
                val e = msg.obj as HashMap<String, Any>
                channel.invokeMethod("onIDCardResult", e)
            }
        }
    }

    init {
        channel.setMethodCallHandler(this)

        if (cameraView == null) {
            cameraView = CameraBaseView(activity)
            cameraView?.setCameraViewInterface(this)
        }
    }

    private fun getCameraView(): CameraBaseView? = cameraView

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "startCamera" -> {
                if (allPermissionsGranted()) {
                    val cameraLens = call.argument<Int>("cameraLens") ?: 0
                    getCameraView()?.startCamera(cameraLens)
                    result.success(null)
                } else {
                    requestPermissions()
                    result.success(null)
                }
            }
            "stopCamera" -> {
                getCameraView()?.stopCamera()
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }

    override fun getView(): View? = getCameraView()?.getView()

    override fun dispose() {
        getCameraView()?.dispose()
    }

    override fun onFrame(bitmap: Bitmap) {
        // Null or invalid bitmap check
        if (bitmap.width != 0 || bitmap.height != 0) {

            try {
            val result = IDSDK.idcardRecognition(bitmap)

            // Null or empty recognition result
            if (result == null || result.isEmpty()) {
                Log.w("IDCardDetectionView", "Recognition returned null or empty result")
                return
            }

            val e = hashMapOf<String, Any>(
                "results" to result,
                "frameWidth" to bitmap.width,
                "frameHeight" to bitmap.height
            )

            val message = Message.obtain().apply {
                what = 1
                obj = e
            }
            channelHandler.sendMessage(message)
            } catch (e: Exception) {
                Log.e("IDCardDetectionView", "Invalid bitmap frame: ${e.message}", e)
                return
            }
        }else{
            Log.e("IDCardDetectionView", "Invalid bitmap frame")
        }
    }

    // 🔑 Permission helpers
    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(activity, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            activity,
            REQUIRED_PERMISSIONS,
            REQUEST_CODE_PERMISSIONS
        )
    }

    fun onRequestPermissionsResult(
        requestCode: Int
    ) {
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                getCameraView()?.startCamera(0) // default to back camera
            } else {
                Log.e("IDCardDetectionView", "Permissions not granted by the user.")
            }
        }
    }
}
