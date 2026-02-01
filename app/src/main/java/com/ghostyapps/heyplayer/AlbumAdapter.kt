package com.ghostyapps.heyplayer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ghostyapps.heyplayer.databinding.ItemAlbumCardBinding

class AlbumAdapter(
    private val albums: List<Album>,
    private val onItemClick: (Album) -> Unit
) : RecyclerView.Adapter<AlbumAdapter.AlbumViewHolder>() {

    // 'binding' önündeki 'private' ibaresini kaldırdık veya
    // doğrudan ViewHolder içinde bir bind fonksiyonu kullandık.
    inner class AlbumViewHolder(val binding: ItemAlbumCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlbumViewHolder {
        val binding = ItemAlbumCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AlbumViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlbumViewHolder, position: Int) {
        val album = albums[position]

        // Verileri bağlama
        holder.binding.albumName.text = album.name
        holder.binding.songCount.text = "${album.fileCount} Audio Files"

        // Kart tıklama olayı
        holder.itemView.setOnClickListener {
            onItemClick(album)
        }
    }

    override fun getItemCount() = albums.size
}