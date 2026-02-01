package com.ghostyapps.heyplayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import com.google.common.collect.ImmutableList

@UnstableApi
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    private val CHANNEL_ID = "heyplayer_notification_channel"
    private val NOTIFICATION_ID = 101

    override fun onCreate() {
        super.onCreate()

        // 1. Kanalı Oluştur
        createNotificationChannel()

        val player = PlayerManager.getExoPlayer(this)

        val openPlayerIntent = Intent(this, PlayerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openPlayerIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 2. Session Kurulumu
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(MediaSessionCallback())
            .build()

        // 3. Media3'ün kendi bildirim sistemi (Yedek olarak dursun)
        setMediaNotificationProvider(CustomNotificationProvider())
    }

    // --- BURASI DEĞİŞTİ: DOĞRUDAN PLAYER BAŞLATIYORUZ ---
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            // Player'dan o anki şarkı bilgilerini hemen çekiyoruz
            val player = PlayerManager.getExoPlayer(this)
            val metadata = player.mediaMetadata

            // Eğer metadata boşsa varsayılan değerler
            val title = metadata.title ?: "HeyPlayer"
            val artist = metadata.artist ?: "Ready to Play"

            // KRİTİK NOKTA: Bildirimi standart değil, MEDIA STYLE (Player) olarak kuruyoruz
            // Bu satır sayesinde "Sessiz bildirim" değil, "Player" görünür.
            val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(artist)
                .setSmallIcon(R.drawable.media3_notification_small_icon)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setStyle(MediaStyleNotificationHelper.MediaStyle(mediaSession!!)) // <-- İŞTE SİHİR BURADA

            // Android 14 uyumluluğu
            val foregroundServiceType = if (Build.VERSION.SDK_INT >= 34) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }

            try {
                // Servisi, İÇİ BOŞ OLMAYAN, GERÇEK BİR PLAYER ile başlatıyoruz
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notificationBuilder.build(),
                    foregroundServiceType
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    // --- Provider (Media3 Güncellemeleri İçin) ---
    inner class CustomNotificationProvider : MediaNotification.Provider {
        override fun createNotification(
            session: MediaSession,
            customLayout: ImmutableList<CommandButton>,
            actionFactory: MediaNotification.ActionFactory,
            onNotificationChangedCallback: MediaNotification.Provider.Callback
        ): MediaNotification {

            val builder = NotificationCompat.Builder(this@PlaybackService, CHANNEL_ID)
            val metadata = session.player.mediaMetadata

            builder.apply {
                setSmallIcon(R.drawable.media3_notification_small_icon)
                setContentTitle(metadata.title ?: "HeyPlayer")
                setContentText(metadata.artist ?: "Now Playing")
                setContentIntent(session.sessionActivity)
                setOngoing(true)

                // Player görünümünü koru
                setStyle(MediaStyleNotificationHelper.MediaStyle(session))
            }

            return MediaNotification(NOTIFICATION_ID, builder.build())
        }

        override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean {
            return false
        }
    }

    private inner class MediaSessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null && (!player.playWhenReady || player.mediaItemCount == 0)) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "HeyPlayer Music",
                    NotificationManager.IMPORTANCE_LOW
                )
                channel.description = "Playback Controls"
                channel.setShowBadge(false)
                channel.lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                manager.createNotificationChannel(channel)
            }
        }
    }
}