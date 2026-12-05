package com.coorlay.coolray

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Bundle
import android.os.SystemClock
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.atomic.AtomicBoolean

class LocalAvcDiagnosticActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var status: TextView
    private var activeRun: AtomicBoolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            textSize = 17f
            text = "Preparing local 1920 × 720 AVC test"
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status)
            addView(AvcPreview(this@LocalAvcDiagnosticActivity).apply {
                video.holder.addCallback(this@LocalAvcDiagnosticActivity)
            }, LinearLayout.LayoutParams(-1, 0, 1f))
        })
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        val cancelled = AtomicBoolean(false)
        activeRun = cancelled
        val surface = holder.surface
        Thread({
            OkavangoDiagnosticLog.record("Starting local 1920 × 720 AVC test with $MTK_AVC_DECODER")
            val summary = runCatching { decodeLocalAvc(resources, surface, cancelled) }
                .fold(
                    { if (it == null) null else "MediaTek AVC decode passed · ${it.frames} frames · ${it.elapsedMs} ms" },
                    { "MediaTek AVC decode failed · ${it.javaClass.simpleName}: ${it.message.orEmpty()}" },
                )
            if (summary != null && !cancelled.get()) {
                OkavangoDiagnosticLog.record(summary)
                runOnUiThread { if (activeRun === cancelled && !isDestroyed) status.text = summary }
            }
        }, "okavango-local-avc").start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        activeRun?.set(true)
        activeRun = null
    }
}

private class AvcPreview(context: Context) : FrameLayout(context) {
    val video = SurfaceView(context).apply { holder.setFixedSize(1920, 720) }

    init {
        addView(video, LayoutParams(0, 0, Gravity.CENTER))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val fitWidth = minOf(width, height * 8 / 3)
        video.layoutParams.width = fitWidth
        video.layoutParams.height = fitWidth * 3 / 8
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

private const val MTK_AVC_DECODER = "OMX.MTK.VIDEO.DECODER.AVC"
private const val EXPECTED_FRAMES = 60
private const val WAIT_US = 10_000L
private const val TIMEOUT_MS = 15_000L

private data class AvcDecodeResult(val frames: Int, val elapsedMs: Long)

private fun decodeLocalAvc(
    resources: Resources,
    surface: Surface,
    cancelled: AtomicBoolean,
): AvcDecodeResult? {
    val extractor = MediaExtractor()
    try {
        checkNotNull(resources.openRawResourceFd(R.raw.okavango_avc_test)).use { file ->
            extractor.setDataSource(file.fileDescriptor, file.startOffset, file.length)
        }
        val track = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) == "video/avc"
        }
        val format = extractor.getTrackFormat(track)
        check(format.getInteger(MediaFormat.KEY_WIDTH) == 1920 && format.getInteger(MediaFormat.KEY_HEIGHT) == 720) {
            "Unexpected AVC fixture dimensions"
        }
        extractor.selectTrack(track)
        if (cancelled.get() || !surface.isValid) return null

        val codec = MediaCodec.createByCodecName(MTK_AVC_DECODER)
        try {
            val start = SystemClock.elapsedRealtime()
            codec.configure(format, surface, null, 0)
            codec.start()
            val frames = consumeAvc(extractor, codec, surface, cancelled, start + TIMEOUT_MS) ?: return null
            check(frames == EXPECTED_FRAMES) { "Decoded $frames of $EXPECTED_FRAMES frames" }
            return AvcDecodeResult(frames, SystemClock.elapsedRealtime() - start)
        } finally {
            // release() also stops a started codec when configuration or decoding fails.
            codec.release()
        }
    } finally {
        extractor.release()
    }
}

private fun consumeAvc(
    extractor: MediaExtractor,
    codec: MediaCodec,
    surface: Surface,
    cancelled: AtomicBoolean,
    deadline: Long,
): Int? {
    val info = MediaCodec.BufferInfo()
    var inputEnded = false
    var frames = 0
    while (!cancelled.get() && surface.isValid) {
        check(SystemClock.elapsedRealtime() < deadline) { "Timed out after $frames decoded frames" }
        if (!inputEnded) {
            val inputIndex = codec.dequeueInputBuffer(WAIT_US)
            if (inputIndex >= 0) {
                val buffer = checkNotNull(codec.getInputBuffer(inputIndex))
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) {
                    codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    inputEnded = true
                } else {
                    codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
        }
        val outputIndex = codec.dequeueOutputBuffer(info, WAIT_US)
        if (outputIndex < 0) continue
        val ended = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
        val codecConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
        // Some Surface decoders report an opaque frame with a zero byte count.
        val frame = !codecConfig && (!ended || info.size > 0)
        val render = frame && !cancelled.get() && surface.isValid
        codec.releaseOutputBuffer(outputIndex, render)
        if (render) frames++
        if (ended) return frames
    }
    return null
}
