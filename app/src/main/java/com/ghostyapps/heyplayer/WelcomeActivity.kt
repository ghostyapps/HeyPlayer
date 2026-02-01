package com.ghostyapps.heyplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.ghostyapps.heyplayer.databinding.ActivityWelcomeBinding
import java.io.File

class WelcomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWelcomeBinding
    private var isStorageCheckPending = false // Depolama izninden mi dönüyoruz kontrolü

    // Bildirim İzni İsteyicisi
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        updateUI()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.welcomeContainer) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        setupButtons()
        updateUI()
    }

    private fun setupButtons() {
        // 1. Bildirim İzni Butonu
        binding.btnPermissionNotification.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                Toast.makeText(this, "Not required for this Android version", Toast.LENGTH_SHORT).show()
                updateUI()
            }
        }

        // 2. Depolama İzni Butonu
        binding.btnPermissionStorage.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (!Environment.isExternalStorageManager()) {
                    try {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                        intent.addCategory("android.intent.category.DEFAULT")
                        intent.data = Uri.parse("package:$packageName")
                        isStorageCheckPending = true // Dönüşte kontrol edeceğiz
                        startActivity(intent)
                    } catch (e: Exception) {
                        val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        isStorageCheckPending = true
                        startActivity(intent)
                    }
                } else {
                    // Zaten izin varsa direkt listeyi aç
                    showCustomFolderListDialog()
                }
            } else {
                // Android 10 ve altı
                // Burada eski izin yöntemleri gerekir ama projen Android 11+ odaklı gibi.
                showCustomFolderListDialog()
            }
        }

        // 3. Done Butonu
        binding.btnDone.setOnClickListener {
            if (hasStoragePermission()) {
                // Kurulumun bittiğini kaydet
                val prefs = getSharedPreferences("HeyPlayerPrefs", MODE_PRIVATE)
                prefs.edit().putBoolean("is_setup_done", true).apply()

                // Ana sayfaya git
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Storage permission is required to play music.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Ayarlardan geri dönüldüğünde çalışır
    override fun onResume() {
        super.onResume()
        updateUI()

        // Eğer depolama izni istemeye gittiysek VE izin verilmişse -> POPUP AÇ
        if (isStorageCheckPending && hasStoragePermission()) {
            isStorageCheckPending = false // Tekrar tekrar açılmasın
            showCustomFolderListDialog()
        }
    }

    private fun updateUI() {
        // Bildirim İzni Kontrolü (Renk ve İkon)
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

        if (hasNotif) {
            binding.btnPermissionNotification.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9")) // Açık Yeşil
            binding.btnPermissionNotification.setIconTintResource(R.color.black) // veya yeşil bir renk
            binding.btnPermissionNotification.text = "Notifications Allowed"
            binding.btnPermissionNotification.isEnabled = false // Tekrar basılmasın
        }

        // Depolama İzni Kontrolü
        if (hasStoragePermission()) {
            binding.btnPermissionStorage.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"))
            binding.btnPermissionStorage.setIconTintResource(R.color.black)
            binding.btnPermissionStorage.text = "Storage Access Granted"
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true // Eski sürümler için basitleştirildi
        }
    }

    // --- KLASÖR SEÇİM POPUP (SettingsActivity'deki ile Aynı) ---
    private fun showCustomFolderListDialog() {
        val rootDir = Environment.getExternalStorageDirectory()
        val folders = rootDir.listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() }
            ?.toList() ?: emptyList()

        if (folders.isEmpty()) return

        val folderNames = folders.map { it.name }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Music Folder")
            .setCancelable(false) // Kullanıcı seçmek zorunda olsun
            .setItems(folderNames) { _, which ->
                val selectedFolder = folders[which]

                // Yolu Kaydet
                val sharedPrefs = getSharedPreferences("HeyPlayerPrefs", MODE_PRIVATE)
                sharedPrefs.edit().putString("selected_folder_uri", selectedFolder.absolutePath).apply()

                binding.tvSelectedFolder.text = "Selected: ${selectedFolder.name}"
                binding.tvSelectedFolder.visibility = android.view.View.VISIBLE

                Toast.makeText(this, "${selectedFolder.name} selected!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}