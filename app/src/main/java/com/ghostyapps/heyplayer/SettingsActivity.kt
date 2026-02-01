package com.ghostyapps.heyplayer

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.ghostyapps.heyplayer.databinding.ActivitySettingsBinding
import java.io.File

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsContainer) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        binding.btnSelectFolder.setOnClickListener {
            checkPermissionAndShowPicker()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun checkPermissionAndShowPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                // İzin zaten var, direkt listeyi göster
                showCustomFolderListDialog()
            } else {
                // İzin yok, izin ekranına gönder
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.addCategory("android.intent.category.DEFAULT")
                    intent.data = Uri.parse("package:$packageName")
                    startActivityForResult(intent, 100)
                } catch (e: Exception) {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    startActivityForResult(intent, 100)
                }
            }
        } else {
            // Android 10 ve altı (Eski cihazlar için direkt listeyi göster)
            showCustomFolderListDialog()
        }
    }

    // İzin ekranından dönünce çalışır
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (Environment.isExternalStorageManager()) {
                    showCustomFolderListDialog()
                } else {
                    Toast.makeText(this, "İzin verilmedi, klasörleri göremeyiz.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // --- KENDİ BASİT SEÇİCİMİZ ---
    private fun showCustomFolderListDialog() {
        // Telefonun ana dizinine git (/storage/emulated/0)
        val rootDir = Environment.getExternalStorageDirectory()

        // Sadece klasörleri ve gizli olmayanları listele
        val folders = rootDir.listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() }
            ?.toList() ?: emptyList()

        if (folders.isEmpty()) {
            Toast.makeText(this, "Klasör bulunamadı!", Toast.LENGTH_SHORT).show()
            return
        }

        // İsimleri al (Ekranda göstermek için)
        val folderNames = folders.map { it.name }.toTypedArray()

        // AlertDialog ile listeyi göster
        AlertDialog.Builder(this)
            .setTitle("Select Music Folder")
            .setItems(folderNames) { _, which ->
                // Kullanıcı birine tıkladı (Örn: Music)
                val selectedFolder = folders[which]
                savePathAndFinish(selectedFolder.absolutePath)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun savePathAndFinish(path: String) {
        val sharedPrefs = getSharedPreferences("HeyPlayerPrefs", MODE_PRIVATE)
        sharedPrefs.edit().putString("selected_folder_uri", path).apply()

        Toast.makeText(this, "Folder set: ${File(path).name}", Toast.LENGTH_SHORT).show()

        // İşimiz bitti, çıkabiliriz
        finish()
    }
}