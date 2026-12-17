package com.samrat.cardboardhands

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.util.Range
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.ImageAnalysis
import java.io.File

/** Turbo: the screen at 120 Hz and the camera at 60 fps, as far as the phone can do either. */
object Turbo {
    // A file, not SharedPreferences: the tracking service lives in another process.
    private fun flag(context: Context) = File(context.filesDir, "turbo")

    fun enabled(context: Context) = flag(context).exists()

    fun set(context: Context, on: Boolean) {
        if (on) flag(context).createNewFile() else flag(context).delete()
        context.sendBroadcast(Intent(Settings.ACTION_APPLY).setPackage(context.packageName))
    }

    /** The back camera's best range ending at 60 fps, or null when it has none. */
    fun cameraRange(context: Context): Range<Int>? = runCatching {
        val manager = context.getSystemService(CameraManager::class.java)
        val id = manager.cameraIdList.first {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        }
        manager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.filter { it.upper == 60 }
            ?.maxByOrNull { it.lower }
    }.getOrNull()

    @OptIn(ExperimentalCamera2Interop::class)
    fun camera(context: Context, builder: ImageAnalysis.Builder) {
        if (!enabled(context)) return
        val range = cameraRange(context) ?: return
        Camera2Interop.Extender(builder)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, range)
    }
}
