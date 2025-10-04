package com.kbyai.idcardrecognition
import android.graphics.Bitmap

interface CameraViewInterface {
    fun onFrame(bitmap: Bitmap)
}