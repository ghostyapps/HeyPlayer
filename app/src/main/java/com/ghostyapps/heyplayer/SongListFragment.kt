package com.ghostyapps.heyplayer

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghostyapps.heyplayer.databinding.FragmentSongListBinding

class SongListFragment : Fragment() {

    private var _binding: FragmentSongListBinding? = null
    private val binding get() = _binding!!
    private val songList = mutableListOf<Song>()
    private lateinit var songAdapter: SongAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSongListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val folderUri = arguments?.getString("FOLDER_URI")

        setupRecyclerView()
        folderUri?.let { scanSongs(Uri.parse(it)) }

        binding.btnBack.setOnClickListener {
            (activity as? MainActivity)?.updateTitle("HeyPlayer")
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(songList) { song ->
            val index = songList.indexOf(song)
            PlayerManager.playPlaylist(requireContext(), songList, index)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = songAdapter
    }

    private fun scanSongs(folderUri: Uri) {
        songList.clear()
        val folderDoc = DocumentFile.fromTreeUri(requireContext(), folderUri)
        folderDoc?.listFiles()?.forEach { file ->
            if (file.isFile && file.name?.startsWith(".") == false && isAudioFile(file.name)) {
                songList.add(Song(file.name ?: "Unknown", file.uri.toString()))
            }
        }
        songAdapter.notifyDataSetChanged()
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