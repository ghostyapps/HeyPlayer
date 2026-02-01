package com.ghostyapps.heyplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View // <--- BU IMPORT ÖNEMLİ (Görünürlük ayarı için)
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.ghostyapps.heyplayer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val miniStatusListener: (Boolean) -> Unit = { isPlaying ->
        binding.miniPlayer.btnMiniPlayPause.setImageResource(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private val miniTrackListener: (Song?) -> Unit = {
        refreshMiniPlayer()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- YENİ: SETUP KONTROLÜ ---
        val prefs = getSharedPreferences("HeyPlayerPrefs", MODE_PRIVATE)
        val isSetupDone = prefs.getBoolean("is_setup_done", false)

        if (!isSetupDone) {
            // Kurulum yapılmamış, WelcomeActivity'ye git ve MainActivity'yi kapat
            val intent = Intent(this, WelcomeActivity::class.java)
            startActivity(intent)
            finish()
            return // Aşağıdaki kodların çalışmasını engelle
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requestNotificationPermission()

        window.navigationBarColor = ContextCompat.getColor(this, R.color.mini_player_bg)
        val isNightMode = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !isNightMode

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContainer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            binding.miniPlayer.root.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        setupMiniPlayer()
        updateSystemBarColors()

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, FolderFragment())
                .commit()
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        supportFragmentManager.addOnBackStackChangedListener {
            if (supportFragmentManager.backStackEntryCount == 0) {
                updateTitle("HeyPlayer")
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }
    }

    private fun setupMiniPlayer() {
        val mini = binding.miniPlayer

        ViewCompat.setOnApplyWindowInsetsListener(mini.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, 0, 0, systemBars.bottom)
            val params = v.layoutParams as android.view.ViewGroup.MarginLayoutParams
            params.bottomMargin = 0
            v.layoutParams = params
            insets
        }

        PlayerManager.onStatusChanged = miniStatusListener
        PlayerManager.onTrackChanged = miniTrackListener

        mini.btnMiniPlayPause.setOnClickListener { PlayerManager.togglePlayPause() }
        mini.btnMiniNext.setOnClickListener { PlayerManager.playNext(this) }
        mini.btnMiniBack.setOnClickListener { PlayerManager.handleBackAction(this) }

        mini.root.setOnClickListener {
            val intent = Intent(this, PlayerActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_up, R.anim.no_animation)
        }
    }

    // --- ESKİ 'updateAlbumArtUI' FONKSİYONUNU SİLDİK ---
    // Artık visibility ile yönetiyoruz.

    private fun refreshMiniPlayer() {
        val currentSong = PlayerManager.getCurrentSong()
        val mini = binding.miniPlayer

        if (currentSong != null) {
            // "03. I'm Glad" -> "I'm Glad" olarak temizleyip yazıyoruz
            mini.tvMiniSongName.text = removeTrackPrefix(currentSong.name)

            loadMiniMetadata(currentSong.uri)
        } else {
            mini.tvMiniSongName.text = "Nothing is Playing"
            mini.tvMiniArtistName.text = "Select a track"

            mini.ivMiniAlbumArt.visibility = View.GONE
            mini.ivMiniPlaceholder.visibility = View.VISIBLE
        }

        mini.btnMiniPlayPause.setImageResource(
            if (PlayerManager.isPlaying()) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun loadMiniMetadata(uriString: String) {
        val mini = binding.miniPlayer
        try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(this, android.net.Uri.parse(uriString))

            val artist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
            mini.tvMiniArtistName.text = artist ?: "Unknown Artist"

            val art = retriever.embeddedPicture
            if (art != null) {
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(art, 0, art.size)
                mini.ivMiniAlbumArt.setImageBitmap(bitmap)

                // Kapak bulundu: Kapağı göster, Placeholder'ı gizle
                mini.ivMiniAlbumArt.visibility = View.VISIBLE
                mini.ivMiniPlaceholder.visibility = View.GONE
            } else {
                // Kapak verisi yok: Kapağı gizle, Placeholder'ı göster
                mini.ivMiniAlbumArt.visibility = View.GONE
                mini.ivMiniPlaceholder.visibility = View.VISIBLE
            }
            retriever.release()
        } catch (e: Exception) {
            mini.tvMiniArtistName.text = "Unknown Artist"
            // Hata oldu: Kapağı gizle, Placeholder'ı göster
            mini.ivMiniAlbumArt.visibility = View.GONE
            mini.ivMiniPlaceholder.visibility = View.VISIBLE
        }
    }

    override fun onResume() {
        super.onResume()
        refreshMiniPlayer()
    }

    override fun onDestroy() {
        super.onDestroy()
        PlayerManager.removeStatusListener(miniStatusListener)
        PlayerManager.removeTrackListener(miniTrackListener)
    }

    private fun cleanFileName(fileName: String): String {
        val nameWithoutExtension = fileName.substringBeforeLast(".")
        return nameWithoutExtension
            .replace(Regex("^\\d+[\\s.-]+"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun updateSystemBarColors() {
        val window = window
        val decorView = window.decorView
        val controller = androidx.core.view.WindowInsetsControllerCompat(window, decorView)
        val isDarkMode = (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        controller.isAppearanceLightStatusBars = !isDarkMode
        controller.isAppearanceLightNavigationBars = !isDarkMode
    }

    fun updateTitle(title: String) {
        binding.tvHeaderTitle.text = cleanFileName(title)
    }

    // Bu fonksiyon sadece baştaki "01. " gibi numaraları siler
    private fun removeTrackPrefix(title: String): String {
        return title.replace(Regex("^\\d+\\.\\s+"), "")
    }

    // MainActivity.kt içine ekle

    fun setSettingsVisibility(isVisible: Boolean) {
        // NOT: 'btnSettings' senin layout dosyanındaki Ayarlar butonunun ID'si olmalı.
        // Eğer ViewBinding kullanıyorsan:
        binding.btnSettings.visibility = if (isVisible) android.view.View.VISIBLE else android.view.View.GONE

        // Eğer findViewById kullanıyorsan:
        // findViewById<ImageButton>(R.id.btnSettings).visibility = ...
    }
}