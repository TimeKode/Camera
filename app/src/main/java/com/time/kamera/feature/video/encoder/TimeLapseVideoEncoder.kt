package com.time.kamera.feature.video.encoder

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.view.Surface
import com.time.kamera.core.camera.media.PhotoMediaStore
import com.time.kamera.feature.video.logic.RecordingTimerFormatter
import java.io.File

class TimeLapseVideoEncoder(
    private val context: Context,
    private val width: Int = 1280,
    private val height: Int = 720,
    private val playbackFps: Int = RecordingTimerFormatter.TIME_LAPSE_PLAYBACK_FPS,
    private val bitRate: Int = 8_000_000,
) {
    private val lock = Any()
    private var codec: MediaCodec? = null
    private var inputSurface: Surface? = null
    private var muxer: MediaMuxer? = null
    private var tempFile: File? = null
    private var trackIndex: Int = -1
    private var muxerStarted: Boolean = false
    private var frameCount: Int = 0
    private var writtenSampleCount: Long = 0L
    private var isStarted: Boolean = false

    fun start() {
        synchronized(lock) {
            if (isStarted) return
            val safeW = (width / 16) * 16
            val safeH = (height / 16) * 16
            val outFile = File(context.cacheDir, "timelapse_${System.currentTimeMillis()}.mp4")
            val format =
                MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
                    setInteger(
                        MediaFormat.KEY_COLOR_FORMAT,
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
                    )
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                    setInteger(MediaFormat.KEY_FRAME_RATE, playbackFps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = encoder.createInputSurface()
            encoder.start()

            codec = encoder
            inputSurface = surface
            tempFile = outFile
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            trackIndex = -1
            muxerStarted = false
            frameCount = 0
            writtenSampleCount = 0L
            isStarted = true
        }
    }

    fun appendFrame(
        sourceBitmap: Bitmap,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean,
    ): Int {
        synchronized(lock) {
            if (!isStarted) return frameCount
            val surface = inputSurface ?: return frameCount
            val encoder = codec ?: return frameCount
            val prepared = prepareBitmap(sourceBitmap, rotationDegrees, mirrorHorizontal)
            try {
                val canvas = surface.lockHardwareCanvas()
                try {
                    val dstRect = Rect(0, 0, canvas.width, canvas.height)
                    val srcRect = centerCropRect(prepared.width, prepared.height, canvas.width, canvas.height)
                    canvas.drawBitmap(prepared, srcRect, dstRect, null)
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
                frameCount++
                drainEncoder(encoder, endOfStream = false)
            } finally {
                if (prepared !== sourceBitmap) {
                    prepared.recycle()
                }
            }
            return frameCount
        }
    }

    fun stopAndSave(): Uri? {
        synchronized(lock) {
            if (!isStarted) return null
            isStarted = false
            val encoder = codec
            val currentMuxer = muxer
            val file = tempFile
            val captured = frameCount

            try {
                if (encoder != null && captured > 0) {
                    encoder.signalEndOfInputStream()
                    drainEncoder(encoder, endOfStream = true)
                }
            } finally {
                runCatching { encoder?.stop() }
                runCatching { encoder?.release() }
                runCatching { inputSurface?.release() }
                if (muxerStarted) {
                    runCatching { currentMuxer?.stop() }
                }
                runCatching { currentMuxer?.release() }
                codec = null
                inputSurface = null
                muxer = null
                muxerStarted = false
                trackIndex = -1
            }

            if (file == null || !file.exists() || captured <= 0) {
                file?.delete()
                return null
            }

            return runCatching {
                PhotoMediaStore.saveVideoFileToMediaStore(
                    context = context,
                    sourceFile = file,
                    prefix = "TLAPSE",
                )
            }.getOrNull().also {
                file.delete()
            }
        }
    }

    fun abort() {
        synchronized(lock) {
            if (!isStarted) return
            isStarted = false
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            tempFile?.delete()
            codec = null
            inputSurface = null
            muxer = null
            tempFile = null
            muxerStarted = false
            trackIndex = -1
            frameCount = 0
            writtenSampleCount = 0L
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        endOfStream: Boolean,
    ) {
        val bufferInfo = MediaCodec.BufferInfo()
        val currentMuxer = muxer ?: return
        val timeoutUs = if (endOfStream) 10_000L else 0L

        while (true) {
            val status = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                }

                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = currentMuxer.addTrack(encoder.outputFormat)
                        currentMuxer.start()
                        muxerStarted = true
                    }
                }

                status >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(status)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        if (!isConfig) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            val ptsUs = (writtenSampleCount * 1_000_000L) / playbackFps.toLong()
                            val adjustedInfo =
                                MediaCodec.BufferInfo().apply {
                                    set(bufferInfo.offset, bufferInfo.size, ptsUs, bufferInfo.flags)
                                }
                            currentMuxer.writeSampleData(trackIndex, encodedData, adjustedInfo)
                            writtenSampleCount++
                        }
                    }
                    encoder.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        return
                    }
                }
            }
        }
    }

    private fun prepareBitmap(
        source: Bitmap,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean,
    ): Bitmap {
        val matrix = Matrix()
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat())
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }
        return if (matrix.isIdentity) {
            source
        } else {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }
    }

    private fun centerCropRect(
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
    ): Rect {
        val srcAspect = srcW.toFloat() / srcH.toFloat()
        val dstAspect = dstW.toFloat() / dstH.toFloat()
        return if (srcAspect > dstAspect) {
            val cropW = (srcH * dstAspect).toInt().coerceAtMost(srcW)
            val left = (srcW - cropW) / 2
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / dstAspect).toInt().coerceAtMost(srcH)
            val top = (srcH - cropH) / 2
            Rect(0, top, srcW, top + cropH)
        }
    }
}
