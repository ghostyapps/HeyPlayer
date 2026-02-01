package com.ghostyapps.heyplayer

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ghostyapps.heyplayer.databinding.ItemSongCardBinding

class SongAdapter(
    private val songs: List<Song>,
    private val onItemClick: (Song) -> Unit
) : RecyclerView.Adapter<SongAdapter.SongViewHolder>() {

    // Şu an çalan şarkıyı tutacağımız değişken
    private var currentPlayingSong: Song? = null

    inner class SongViewHolder(val binding: ItemSongCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val binding = ItemSongCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SongViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = songs[position]

        // Şarkı ismini yaz
        holder.binding.songName.text = song.name

        // --- KONTROL MEKANİZMASI ---
        // Eğer bu satırdaki şarkı, şu an çalan şarkı ise:
        if (song == currentPlayingSong) {
            // 1. İsmi Kalın Yap
            holder.binding.songName.setTypeface(null, Typeface.BOLD)

            // 2. Rengi değiştir (İstersen aktif rengi yapabilirsin)
            // holder.binding.songName.setTextColor(Color.BLUE)

            // 3. Lottie Animasyonunu Göster ve Oynat
            holder.binding.lottieAnimation.visibility = View.VISIBLE
            holder.binding.lottieAnimation.playAnimation()
        } else {
            // Değilse her şeyi normale döndür
            holder.binding.songName.setTypeface(null, Typeface.NORMAL)
            holder.binding.lottieAnimation.visibility = View.GONE
            holder.binding.lottieAnimation.cancelAnimation()
        }

        holder.itemView.setOnClickListener { onItemClick(song) }
    }

    override fun getItemCount() = songs.size

    // Aktiviteden bu fonksiyonu çağırarak çalan şarkıyı güncelleyeceğiz
    fun updateCurrentSong(song: Song?) {
        currentPlayingSong = song
        notifyDataSetChanged() // Listeyi yenile
    }
}