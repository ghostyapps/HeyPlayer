package com.ghostyapps.heyplayer

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghostyapps.heyplayer.databinding.FragmentAlbumListBinding

class AlbumListFragment : Fragment() {

    private var _binding: FragmentAlbumListBinding? = null
    private val binding get() = _binding!!
    private val albumList = mutableListOf<Album>()
    private lateinit var albumAdapter: AlbumAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAlbumListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        loadSavedFolderAndScan()
    }

    private fun setupRecyclerView() {
        albumAdapter = AlbumAdapter(albumList) { selectedAlbum ->
            // Şarkı listesi Fragment'ına geçiş
            val fragment = SongListFragment().apply {
                arguments = Bundle().apply {
                    putString("ALBUM_NAME", selectedAlbum.name)
                    putString("FOLDER_URI", selectedAlbum.folderUri)
                }
            }

            (activity as? MainActivity)?.updateTitle(selectedAlbum.name)

            parentFragmentManager.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = albumAdapter
    }

    private fun loadSavedFolderAndScan() {
        val sharedPrefs = requireContext().getSharedPreferences("HeyPlayerPrefs", AppCompatActivity.MODE_PRIVATE)
        val savedUriString = sharedPrefs.getString("selected_folder_uri", null)

        if (savedUriString != null) {
            scanSelectedFolder(Uri.parse(savedUriString))
        }
    }

    private fun scanSelectedFolder(rootUri: Uri) {
        albumList.clear()
        val rootDoc = DocumentFile.fromTreeUri(requireContext(), rootUri)
        rootDoc?.listFiles()?.forEach { file ->
            if (file.isDirectory && file.name?.startsWith(".") == false) {
                val audioCount = file.listFiles().count { isAudioFile(it.name) }
                albumList.add(Album(file.name ?: "Unknown", file.uri.toString(), audioCount))
            }
        }
        albumAdapter.notifyDataSetChanged()
    }

    private fun isAudioFile(fileName: String?): Boolean {
        val extensions = listOf(".mp3", ".wav", ".flac", ".m4a", ".aac", ".opus", ".ogg")
        return extensions.any { fileName?.lowercase()?.endsWith(it) == true }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}