package com.ghostyapps.heyplayer

import androidx.lifecycle.ViewModel

class FolderViewModel : ViewModel() {

    fun getCachedFolder(uri: String): List<FolderItem>? {
        // ViewModel artık veriyi doğrudan FolderCache'ten istiyor
        return FolderCache.get(uri)
    }

    fun putFolderToCache(uri: String, items: List<FolderItem>) {
        // Veriyi ortak hafızaya yazıyor
        FolderCache.put(uri, items)
    }

    fun clearCache() {
        FolderCache.clear()
    }
}