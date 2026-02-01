package com.ghostyapps.heyplayer

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.documentfile.provider.DocumentFile
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghostyapps.heyplayer.databinding.ActivitySongListBinding

class SongListActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySongListBinding
    private val songList = mutableListOf<Song>()
    private lateinit var songAdapter: SongAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivitySongListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContainer) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        val albumName = intent.getStringExtra("ALBUM_NAME") ?: "Songs"
        val folderUri = intent.getStringExtra("FOLDER_URI")
        binding.tvAlbumTitle.text = albumName

        setupRecyclerView()
        setupMiniPlayer() // Mini Player'ı bağla

        folderUri?.let {
            scanSongs(Uri.parse(it))
        }

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(songList) { song ->
            val index = songList.indexOf(song)
            PlayerManager.playPlaylist(this, songList, index)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = songAdapter
    }

    private fun scanSongs(folderUri: Uri) {
        songList.clear()
        val folderDoc = DocumentFile.fromTreeUri(this, folderUri)

        folderDoc?.listFiles()?.forEach { file ->
            // Dosya olduğundan ve gizli olmadığından emin ol
            if (file.isFile && file.name?.startsWith(".") == false) {
                if (isAudioFile(file.name)) {
                    songList.add(Song(file.name ?: "Unknown", file.uri.toString()))
                }
            }
        }
        songAdapter.notifyDataSetChanged()
    }

    private fun isAudioFile(fileName: String?): Boolean {
        if (fileName == null) return false
        val extensions = listOf(".mp3", ".wav", ".flac", ".m4a", ".aac", ".opus", ".ogg")
        return extensions.any { fileName.lowercase().endsWith(it) }
    }

    private fun setupMiniPlayer() {
        val mini = binding.miniPlayer
        PlayerManager.onTrackChanged = { song ->
            mini.tvMiniSongName.text = song?.name ?: "Nothing is Playing"
        }
        PlayerManager.onStatusChanged = { isPlaying ->
            mini.btnMiniPlayPause.setImageResource(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
        }
        mini.btnMiniPlayPause.setOnClickListener { PlayerManager.togglePlayPause() }
        mini.btnMiniNext.setOnClickListener { PlayerManager.playNext(this) }
        mini.btnMiniBack.setOnClickListener { PlayerManager.handleBackAction(this) }

        PlayerManager.getCurrentSong()?.let {
            mini.tvMiniSongName.text = it.name
            mini.btnMiniPlayPause.setImageResource(
                if (PlayerManager.isPlaying()) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
        }
    }
}