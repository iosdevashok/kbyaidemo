package com.kbyai.idcardrecognition
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import com.kbyai.idsdk.IDSDK
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.platform.PlatformViewRegistry
import io.flutter.embedding.engine.dart.DartExecutor

class MainActivity : FlutterActivity() {

    private val CHANNEL = "idsdk_plugin"

    private lateinit var channel: MethodChannel
    private lateinit var registry: PlatformViewRegistry
    private lateinit var dartExecutor: DartExecutor
    private lateinit var context: Context
    private var activity: Activity? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        context = this.applicationContext
        activity = this
        registry = flutterEngine.platformViewsController.registry
        dartExecutor = flutterEngine.dartExecutor

        // Setup method channel
        channel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
        channel.setMethodCallHandler { call, result ->
            onMethodCall(call, result)
        }

        // ✅ Register your custom platform view here
        registry.registerViewFactory(
            "idcarddetectionview",
            IDCardDetectionViewFactory(
                flutterEngine.dartExecutor.binaryMessenger,
                this // FlutterActivity is also an Activity
            )
        )
    }

    private fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "getPlatformVersion" -> {
                result.success("Android ${android.os.Build.VERSION.RELEASE}")
            }

            "setActivation" -> {
                val license: String? = call.argument("license")
                val ret = IDSDK.setActivation(license)
                result.success(ret)
            }

            "init" -> {
                val ret = IDSDK.init(activity)
                result.success(ret)
            }

            "idcardRecognition" -> {
                val imagePath: String? = call.argument("imagePath")
                val bitmap: Bitmap? = BitmapFactory.decodeFile(imagePath)
                val idResult = IDSDK.idcardRecognition(bitmap)

                val e = HashMap<String, Any>()
                e["results"] = idResult
                e["frameWidth"] = bitmap?.width ?: 0
                e["frameHeight"] = bitmap?.height ?: 0

                result.success(e)
            }

            else -> result.notImplemented()
        }
    }
}
