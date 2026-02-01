package com.ghostyapps.heyplayer

import android.content.Context
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSessionService
// BU IMPORTLAR EKLENDİ (Coroutines için)
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object PlayerManager {
    private var exoPlayer: ExoPlayer? = null
    private var currentPlaylist: List<Song> = listOf()
    private var currentIndex: Int = -1

    private val statusListeners = mutableSetOf<(Boolean) -> Unit>()
    private val trackListeners = mutableSetOf<(Song?) -> Unit>()

    var onStatusChanged: ((Boolean) -> Unit)? = null
        set(value) {
            value?.let {
                statusListeners.add(it)
                it(isPlaying())
            }
        }

    var onTrackChanged: ((Song?) -> Unit)? = null
        set(value) {
            value?.let {
                trackListeners.add(it)
                it(getCurrentSong())
            }
        }

    // --- DÜZELTİLEN FONKSİYON ---
    fun playPlaylist(context: Context, songs: List<Song>, startIndex: Int) {
        if (exoPlayer == null) {
            setupPlayer(context)
        }

        currentPlaylist = songs
        currentIndex = startIndex

        // UI donmasın diye işlemi arka plana atıyoruz (IO Thread)
        CoroutineScope(Dispatchers.IO).launch {

            // Hazırlanan MediaItem listesi
            val mediaItems = mutableListOf<MediaItem>()

            songs.forEach { song ->
                var displayTitle = cleanFileName(song.name)
                var displayArtist = "Unknown Artist"
                var artworkData: ByteArray? = null

                try {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, android.net.Uri.parse(song.uri))

                    val metaTitle = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                    val metaArtist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    val art = retriever.embeddedPicture

                    if (!metaTitle.isNullOrEmpty()) displayTitle = metaTitle
                    if (!metaArtist.isNullOrEmpty()) displayArtist = metaArtist
                    if (art != null) artworkData = art

                    retriever.release()
                } catch (e: Exception) {
                    // Hata durumunda devam et
                }

                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(displayTitle)
                    .setArtist(displayArtist)
                    .setArtworkUri(android.net.Uri.parse(song.uri))

                if (artworkData != null) {
                    metadataBuilder.setArtworkData(artworkData, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }

                val mediaItem = MediaItem.Builder()
                    .setUri(song.uri)
                    .setMediaMetadata(metadataBuilder.build())
                    .build()

                mediaItems.add(mediaItem)
            }

            // İşlem bitince Player'ı güncellemek için tekrar Ana Ekrana (Main Thread) dönüyoruz
            withContext(Dispatchers.Main) {
                exoPlayer?.let { player ->
                    player.stop()
                    player.clearMediaItems()
                    player.addMediaItems(mediaItems) // Hepsini tek seferde ekle

                    player.seekTo(startIndex, 0L)
                    player.prepare()
                    player.play()

                    val intent = Intent(context, PlaybackService::class.java)
                    intent.action = androidx.media3.session.MediaSessionService.SERVICE_INTERFACE
                    context.startForegroundService(intent)

                    val current = getCurrentSong()
                    trackListeners.forEach { listener -> listener(current) }
                }
            }
        }
    }

    fun getExoPlayer(context: Context): ExoPlayer {
        if (exoPlayer == null) {
            setupPlayer(context)
        }
        return exoPlayer!!
    }

    private fun setupPlayer(context: Context) {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    statusListeners.forEach { it(isPlaying) }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentIndex = currentMediaItemIndex
                    val current = getCurrentSong()
                    trackListeners.forEach { it(current) }
                }
            })
        }
    }

    fun togglePlayPause() {
        exoPlayer?.let {
            if (it.isPlaying) it.pause() else it.play()
        }
    }

    fun playNext(context: Context) {
        exoPlayer?.let {
            if (it.hasNextMediaItem()) it.seekToNext()
        }
    }

    fun handleBackAction(context: Context) {
        exoPlayer?.let {
            if (it.currentPosition > 3000) {
                it.seekTo(0)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPrevious()
            }
        }
    }

    fun isPlaying(): Boolean = exoPlayer?.isPlaying == true

    fun getCurrentSong(): Song? {
        val index = exoPlayer?.currentMediaItemIndex ?: currentIndex
        return if (index in currentPlaylist.indices) currentPlaylist[index] else null
    }

    fun getDuration(): Int = exoPlayer?.duration?.toInt() ?: 0
    fun getCurrentPosition(): Int = exoPlayer?.currentPosition?.toInt() ?: 0
    fun seekTo(position: Int) { exoPlayer?.seekTo(position.toLong()) }
    fun removeStatusListener(listener: (Boolean) -> Unit) { statusListeners.remove(listener) }
    fun removeTrackListener(listener: (Song?) -> Unit) { trackListeners.remove(listener) }

    fun cleanFileName(fileName: String): String {
        val nameWithoutExtension = fileName.substringBeforeLast(".")
        return nameWithoutExtension
            .replace(Regex("^\\d+[\\s.-]+"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}