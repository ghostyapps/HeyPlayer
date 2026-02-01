package com.ghostyapps.heyplayer

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.util.AttributeSet

class WavySeekBar(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    // Aktif Çizgi (İlerleyen kısım)
    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK // Varsayılan renk
        style = Paint.Style.STROKE
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }

    // Pasif Çizgi (Arkada kalan gri kısım)
    private val passivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DCDCDC") // Açık gri (Her iki modda da görünür)
        style = Paint.Style.STROKE
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }

    // Başparmak (İlerleme topu)
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK // Varsayılan renk
        style = Paint.Style.FILL
    }

    private var progress = 0f
    private var maxProgress: Int = 100
    var isPlaying = false

    var onSeekListener: ((Int) -> Unit)? = null

    // --- YENİ EKLENEN FONKSİYON: Rengi Dışarıdan Al ---
    fun setWaveColor(color: Int) {
        activePaint.color = color
        thumbPaint.color = color
        invalidate() // Rengi değiştirdikten sonra ekranı tekrar çiz
    }

    fun setMax(max: Int) { this.maxProgress = if (max > 0) max else 1 }

    fun setProgress(current: Int, total: Int) {
        progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                progress = (event.x / width.toFloat()).coerceIn(0f, 1f)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                onSeekListener?.invoke((progress * maxProgress).toInt())
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val centerY = height / 2f
        val startX = paddingLeft.toFloat()
        val endX = width - paddingRight.toFloat()
        val currentX = startX + (endX - startX) * progress

        // Pasif çizgi (Zemin)
        canvas.drawLine(startX, centerY, endX, centerY, passivePaint)
        // Aktif çizgi (Doluluk)
        canvas.drawLine(startX, centerY, currentX, centerY, activePaint)
        // Thumb (Yuvarlak)
        canvas.drawCircle(currentX, centerY, 15f, thumbPaint)
    }
}