package com.time.kamera.feature.photo.hardware

import android.media.MediaActionSound
import android.os.Build
import androidx.annotation.RequiresApi

class ShutterSoundPlayer {
    private var mediaActionSound: MediaActionSound? = null

    val mustPlayShutterSound: Boolean
        get() =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mustPlayShutterSoundApi33()
            } else {
                false
            }

    val canToggleShutterSound: Boolean
        get() = !mustPlayShutterSound

    fun preload() {
        if (mediaActionSound == null) {
            mediaActionSound =
                runCatching {
                    MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
                }.getOrNull()
        }
    }

    fun playIfAllowed(userEnabled: Boolean) {
        if (!userEnabled && !mustPlayShutterSound) return
        preload()
        runCatching { mediaActionSound?.play(MediaActionSound.SHUTTER_CLICK) }
    }

    fun release() {
        runCatching { mediaActionSound?.release() }
        mediaActionSound = null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun mustPlayShutterSoundApi33(): Boolean = MediaActionSound.mustPlayShutterSound()
}
