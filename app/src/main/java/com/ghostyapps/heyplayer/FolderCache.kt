package com.ghostyapps.heyplayer

object FolderCache {
    // RAM üzerinde yaşayan tek ve ortak hafıza
    private val cache = mutableMapOf<String, List<FolderItem>>()

    fun get(uri: String): List<FolderItem>? {
        return cache[uri]
    }

    fun put(uri: String, items: List<FolderItem>) {
        cache[uri] = items
    }

    fun clear() {
        cache.clear()
    }
}