package com.ghostyapps.heyplayer

data class FolderItem(
    val name: String,
    val uri: String,
    val isDirectory: Boolean,
    val description: String = "" // "5 Audio Files" veya "2 Albums" gibi
)