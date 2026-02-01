package com.ghostyapps.heyplayer

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghostyapps.heyplayer.databinding.FragmentFolderBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class FolderFragment : Fragment() {

    private var _binding: FragmentFolderBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FolderViewModel by viewModels()
    private lateinit var folderAdapter: FolderAdapter
    private val itemList = mutableListOf<FolderItem>()

    // Listener'lar
    private val trackListener: (Song?) -> Unit = { song ->
        if (isAdded && _binding != null) {
            val path = song?.uri?.let { Uri.parse(it).path }
            folderAdapter.updateCurrentPlaying(path, PlayerManager.isPlaying())
        }
    }

    private val statusListener: (Boolean) -> Unit = { isPlaying ->
        if (isAdded && _binding != null) {
            val path = PlayerManager.getCurrentSong()?.uri?.let { Uri.parse(it).path }
            folderAdapter.updateCurrentPlaying(path, isPlaying)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFolderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()

        val folderPath = arguments?.getString("FOLDER_PATH")

        if (folderPath != null) {
            startNavigation(folderPath)
        } else {
            val sharedPrefs = requireContext().getSharedPreferences("HeyPlayerPrefs", AppCompatActivity.MODE_PRIVATE)
            val defaultPath = File(android.os.Environment.getExternalStorageDirectory(), "Music").absolutePath
            val savedPath = sharedPrefs.getString("selected_folder_uri", defaultPath)

            savedPath?.let { startNavigation(it) }
        }
    }

    private fun setupRecyclerView() {
        folderAdapter = FolderAdapter(itemList) { item ->
            if (item.isDirectory) {
                // Klasöre tıklandığında
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, FolderFragment().apply {
                        arguments = Bundle().apply {
                            putString("FOLDER_PATH", item.uri)
                            putString("FOLDER_NAME", item.name)
                        }
                    })
                    .addToBackStack(null)
                    .commit()
            } else {
                // Şarkıya tıklandığında
                val songList = itemList.filter { !it.isDirectory }.map { Song(it.name, it.uri) }
                val index = songList.indexOfFirst { it.uri == item.uri }

                // PlayerManager'a URI formatında gönder
                val uriList = songList.map {
                    val file = File(it.uri)
                    Song(it.name, Uri.fromFile(file).toString())
                }

                PlayerManager.playPlaylist(requireContext(), uriList, index)

                val intent = Intent(requireContext(), PlayerActivity::class.java)
                startActivity(intent)
                requireActivity().overridePendingTransition(R.anim.slide_up, R.anim.no_animation)
            }
        }

        binding.rvFolder.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = folderAdapter
        }

        val currentUri = PlayerManager.getCurrentSong()?.uri
        folderAdapter.updateCurrentPlaying(
            currentUri?.let { Uri.parse(it).path },
            PlayerManager.isPlaying()
        )

        PlayerManager.onTrackChanged = trackListener
        PlayerManager.onStatusChanged = statusListener
    }

    private fun startNavigation(path: String) {
        val titleTextView = activity?.findViewById<android.widget.TextView>(R.id.tvTitle)
        val passedName = arguments?.getString("FOLDER_NAME")

        val displayTitle = passedName ?: File(path).name
        titleTextView?.text = if (displayTitle == "0") "Internal Storage" else displayTitle

        val cachedData = viewModel.getCachedFolder(path)
        if (cachedData != null) {
            itemList.clear()
            itemList.addAll(cachedData)
            folderAdapter.notifyDataSetChanged()
        } else {
            lifecycleScope.launch {
                scanFolder(File(path))
            }
        }
    }

    private suspend fun scanFolder(directory: File) {
        withContext(Dispatchers.IO) {
            val folderList = mutableListOf<FolderItem>()
            val songTempList = mutableListOf<Triple<String, String, Int>>()

            val files = directory.listFiles()

            files?.forEach { file ->
                if (!file.name.startsWith(".")) {
                    if (file.isDirectory) {
                        // --- GÜNCELLENDİ: Açıklamayı hesapla ---
                        val desc = getFolderDescription(file)
                        folderList.add(FolderItem(file.name, file.absolutePath, true, desc))
                    } else if (isAudioFile(file.name)) {
                        val cleanName = cleanFileName(file.name)

                        val trackNum = try {
                            getTrackNumber(requireContext(), file) ?: 0
                        } catch (e: Exception) { 0 }

                        songTempList.add(Triple(cleanName, file.absolutePath, trackNum))
                    }
                }
            }

            folderList.sortBy { it.name.lowercase(Locale.ROOT) }

            songTempList.sortWith(compareBy<Triple<String, String, Int>> {
                if (it.third > 0) it.third else Int.MAX_VALUE
            }.thenBy { it.first })

            val finalSongList = songTempList.map { (name, path, track) ->
                val displayName = if (track > 0) "%02d. %s".format(track, name) else name
                FolderItem(displayName, path, false)
            }

            withContext(Dispatchers.Main) {
                val completeList = mutableListOf<FolderItem>()
                completeList.addAll(folderList)
                completeList.addAll(finalSongList)

                viewModel.putFolderToCache(directory.absolutePath, completeList)
                itemList.clear()
                itemList.addAll(completeList)
                folderAdapter.notifyDataSetChanged()
            }
        }
    }

    // --- GÜNCELLENEN FONKSİYON: İçerik Sayma ---
    private fun getFolderDescription(folder: File): String {
        val list = folder.listFiles() ?: return "Empty"

        // Klasör Sayısı
        val folderCount = list.count { it.isDirectory && !it.name.startsWith(".") }

        if (folderCount > 0) {
            return "$folderCount Folder${if (folderCount > 1) "s" else ""}"
        }

        // Eğer klasör yoksa (Albüm klasörü ise), şarkı sayısını göster
        val songCount = list.count { it.isFile && isAudioFile(it.name) }
        if (songCount > 0) {
            return "$songCount Song${if (songCount > 1) "s" else ""}"
        }

        return "Empty"
    }

    private fun getTrackNumber(context: Context, file: File): Int? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val trackRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            trackRaw?.substringBefore("/")?.trim()?.toIntOrNull()
        } catch (e: Exception) {
            null
        } finally {
            try { retriever.release() } catch (e: Exception) {}
        }
    }

    private fun isAudioFile(name: String): Boolean {
        val extensions = listOf(".mp3", ".wav", ".flac", ".m4a", ".opus", ".ogg")
        return extensions.any { name.lowercase(Locale.ROOT).endsWith(it) }
    }

    private fun cleanFileName(fileName: String): String {
        val nameWithoutExtension = fileName.substringBeforeLast(".")
        return nameWithoutExtension
            .replace(Regex("^\\d+[\\s.-]+"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    override fun onResume() {
        super.onResume()

        // 1. Argüman kontrolü: Eğer FOLDER_PATH boşsa, demek ki Ana Sayfadayız (Root).
        val folderPath = arguments?.getString("FOLDER_PATH")
        val isRoot = folderPath == null

        // 2. MainActivity'deki butonu buna göre aç veya kapat
        (activity as? MainActivity)?.setSettingsVisibility(isRoot)

        // --- Başlık Güncelleme Kodları (Aynen Kalıyor) ---
        val prefs = requireContext().getSharedPreferences("HeyPlayerPrefs", AppCompatActivity.MODE_PRIVATE)
        val defaultPath = File(android.os.Environment.getExternalStorageDirectory(), "Music").absolutePath
        val savedPath = prefs.getString("selected_folder_uri", defaultPath)

        val activePath = folderPath ?: savedPath

        if (activePath != null) {
            val name = File(activePath).name
            (activity as? MainActivity)?.updateTitle(if(name == "0") "Internal Storage" else name)
        }

        // --- Durum Güncelleme (Aynen Kalıyor) ---
        val currentUri = PlayerManager.getCurrentSong()?.uri
        folderAdapter.updateCurrentPlaying(
            currentUri?.let { Uri.parse(it).path },
            PlayerManager.isPlaying()
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        PlayerManager.removeTrackListener(trackListener)
        PlayerManager.removeStatusListener(statusListener)
        _binding = null
    }
}