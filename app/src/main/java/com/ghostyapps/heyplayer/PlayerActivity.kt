package com.ghostyapps.heyplayer

import android.animation.ObjectAnimator
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View // <--- BU IMPORT ÖNEMLİ
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat // <--- BU EKLENDİ (Renk almak için)
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ghostyapps.heyplayer.databinding.ActivityPlayerBinding

class PlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerBinding
    private val handler = Handler(Looper.getMainLooper())

    private var initialTouchY = 0f

    private val statusListener: (Boolean) -> Unit = { isPlaying ->
        updatePlayPauseStatus(isPlaying)
    }

    private val trackListener: (Song?) -> Unit = {
        refreshSongInfo()
    }

    private val updateProgressWork = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateSystemBarColors()
        setupUI()
        setupListeners()
        setupSwipeGesture()
        startUpdatingProgress()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                closeWithAnimation()
            }
        })
    }

    private fun setupSwipeGesture() {
        binding.root.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = event.rawY - initialTouchY
                    if (deltaY > 0) {
                        v.translationY = deltaY
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val deltaY = event.rawY - initialTouchY
                    if (deltaY > v.height / 4) {
                        closeWithAnimation()
                    } else {
                        ObjectAnimator.ofFloat(v, "translationY", 0f).apply {
                            duration = 200
                            start()
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { closeWithAnimation() }
        refreshSongInfo()

        // --- GÜNCELLENEN KISIM ---
        // Artık metin rengini değil, özel tanımladığımız seekbar rengini alıyoruz
        val waveColor = ContextCompat.getColor(this, R.color.seekbar_active_color)
        binding.wavySeekBar.setWaveColor(waveColor)
        // -------------------------

        binding.ivPlayerPlayPause.setOnClickListener {
            PlayerManager.togglePlayPause()
        }

        binding.btnNext.setOnClickListener { PlayerManager.playNext(this) }
        binding.btnPrev.setOnClickListener { PlayerManager.handleBackAction(this) }

        binding.wavySeekBar.onSeekListener = { seekTarget ->
            PlayerManager.seekTo(seekTarget)
        }
    }

    private fun setupListeners() {
        PlayerManager.onStatusChanged = statusListener
        PlayerManager.onTrackChanged = trackListener
    }

    private fun refreshSongInfo() {
        PlayerManager.getCurrentSong()?.let { song ->
            binding.tvPlayerSongName.text = removeTrackPrefix(song.name)

            loadMetadata(song.uri)

            val duration = PlayerManager.getDuration()
            binding.tvTotalTime.text = formatTime(duration)
            binding.wavySeekBar.setMax(duration)
            updatePlayPauseStatus(PlayerManager.isPlaying())
        }
    }

    private fun loadMetadata(uriString: String) {
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(this, Uri.parse(uriString))
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            binding.tvPlayerFolderName.text = artist ?: "Unknown Artist"

            val art = retriever.embeddedPicture
            if (art != null) {
                val bitmap = BitmapFactory.decodeByteArray(art, 0, art.size)
                binding.ivBigAlbumArt.setImageBitmap(bitmap)
                binding.ivBigAlbumArt.visibility = View.VISIBLE
                binding.ivBigPlaceholder.visibility = View.GONE
            } else {
                binding.ivBigAlbumArt.visibility = View.GONE
                binding.ivBigPlaceholder.visibility = View.VISIBLE
            }
            retriever.release()
        } catch (e: Exception) {
            binding.tvPlayerFolderName.text = "Unknown Artist"
            binding.ivBigAlbumArt.visibility = View.GONE
            binding.ivBigPlaceholder.visibility = View.VISIBLE
        }
    }

    private fun updateProgress() {
        val current = PlayerManager.getCurrentPosition()
        val total = PlayerManager.getDuration()
        binding.wavySeekBar.setProgress(current, total)
        binding.tvCurrentTime.text = formatTime(current)

        if (binding.tvTotalTime.text == "0:00" && total > 0) {
            binding.tvTotalTime.text = formatTime(total)
            binding.wavySeekBar.setMax(total)
        }
    }

    private fun updatePlayPauseStatus(isPlaying: Boolean) {
        binding.wavySeekBar.isPlaying = isPlaying
        binding.ivPlayerPlayPause.setImageResource(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun updateSystemBarColors() {
        val window = window
        val decorView = window.decorView
        val controller = WindowInsetsControllerCompat(window, decorView)
        val isDarkMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        controller.isAppearanceLightStatusBars = !isDarkMode
        controller.isAppearanceLightNavigationBars = !isDarkMode
    }

    private fun startUpdatingProgress() {
        handler.post(updateProgressWork)
    }

    private fun formatTime(ms: Int): String {
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format("%d:%02d", min, sec)
    }

    private fun closeWithAnimation() {
        finish()
        overridePendingTransition(R.anim.no_animation, R.anim.slide_down)
    }

    private fun cleanFileName(fileName: String): String {
        val nameWithoutExtension = fileName.substringBeforeLast(".")
        return nameWithoutExtension
            .replace(Regex("^\\d+[\\s.-]+"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateProgressWork)
        PlayerManager.removeStatusListener(statusListener)
        PlayerManager.removeTrackListener(trackListener)
    }

    private fun removeTrackPrefix(title: String): String {
        return title.replace(Regex("^\\d+\\.\\s+"), "")
    }
}