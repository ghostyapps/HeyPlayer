package com.ghostyapps.heyplayer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.ghostyapps.heyplayer.databinding.ItemFolderRowBinding

class FolderAdapter(
    private val items: List<FolderItem>,
    private val onItemClick: (FolderItem) -> Unit
) : RecyclerView.Adapter<FolderAdapter.FolderViewHolder>() {

    private var currentPlayingPath: String? = null
    private var isPlayerPlaying: Boolean = false

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val binding = ItemFolderRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FolderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        // Fontları al
        val productsansBold = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.productsans_bold)
        val productsansMedium = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.productsans_medium)
        val productsansRegular = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.productsans_regular)

        holder.binding.tvTitle.text = item.name

        // Şarkı yolu karşılaştırması
        val isActiveSong = !item.isDirectory && item.uri == currentPlayingPath

        // Çizgi kontrolü
        if (position == itemCount - 1) {
            holder.binding.divider.visibility = View.GONE
        } else {
            holder.binding.divider.visibility = View.VISIBLE
        }

        if (item.isDirectory) {
            // --- KLASÖR GÖRÜNÜMÜ ---
            holder.binding.tvDescription.visibility = View.VISIBLE
            holder.binding.tvDescription.text = item.description

            // Sadece Fontu ayarla, RENGE DOKUNMA (XML halledecek)
            holder.binding.tvTitle.typeface = productsansMedium
            holder.binding.tvDescription.typeface = productsansRegular

            holder.binding.lottieAnimation.visibility = View.GONE
            holder.binding.lottieAnimation.cancelAnimation()
        } else {
            // --- ŞARKI GÖRÜNÜMÜ ---
            holder.binding.tvDescription.visibility = View.GONE

            if (isActiveSong) {
                // AKTİF ŞARKI
                // Sadece Fontu Kalın Yap
                holder.binding.tvTitle.typeface = productsansBold

                // Animasyon Kontrolü
                holder.binding.lottieAnimation.visibility = View.VISIBLE
                if (isPlayerPlaying) holder.binding.lottieAnimation.playAnimation()
                else holder.binding.lottieAnimation.pauseAnimation()
            } else {
                // PASİF ŞARKI
                // Fontu Normale Çevir
                holder.binding.tvTitle.typeface = productsansMedium

                holder.binding.lottieAnimation.visibility = View.GONE
                holder.binding.lottieAnimation.cancelAnimation()
            }

            // NOT: setTextColor(...) satırları silindi.
            // Artık item_folder_row.xml içindeki @color/text_primary sayesinde
            // Light Mode -> Siyah, Dark Mode -> Beyaz olacak.
        }

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount() = items.size

    fun updateCurrentPlaying(path: String?, isPlaying: Boolean) {
        currentPlayingPath = path
        isPlayerPlaying = isPlaying
        notifyDataSetChanged()
    }

    inner class FolderViewHolder(val binding: ItemFolderRowBinding) : RecyclerView.ViewHolder(binding.root)
}