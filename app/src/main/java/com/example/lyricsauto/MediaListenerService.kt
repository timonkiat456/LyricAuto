package com.example.lyricsauto

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

/**
 * Requires the user to manually grant "Notification access" in system settings
 * (Settings > Apps > Special app access > Notification access). This is an
 * Android-enforced manual step for any app using MediaSessionManager /
 * NotificationListenerService — it cannot be auto-granted.
 */
class MediaListenerService : NotificationListenerService() {

    private lateinit var mediaSessionManager: MediaSessionManager
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
            metadata ?: return
            PlaybackStateHolder.updateMetadata(
                NowPlaying(
                    title = metadata.getString(android.media.MediaMetadata.METADATA_KEY_TITLE),
                    artist = metadata.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST),
                    album = metadata.getString(android.media.MediaMetadata.METADATA_KEY_ALBUM),
                    durationMs = metadata.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION)
                )
            )
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            state ?: return
            PlaybackStateHolder.updatePlaybackState(state)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(MediaSessionManager::class.java)
        val component = ComponentName(this, MediaListenerService::class.java)

        mediaSessionManager.addOnActiveSessionsChangedListener(
            { controllers -> attachTo(controllers?.firstOrNull()) },
            component
        )

        attachTo(mediaSessionManager.getActiveSessions(component).firstOrNull())
    }

    private fun attachTo(controller: MediaController?) {
        if (controller?.sessionToken == activeController?.sessionToken) return

        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        controller?.registerCallback(controllerCallback)

        // Seed current state immediately rather than waiting for the next change event.
        controller?.metadata?.let { controllerCallback.onMetadataChanged(it) }
        controller?.playbackState?.let { controllerCallback.onPlaybackStateChanged(it) }
    }

    override fun onDestroy() {
        activeController?.unregisterCallback(controllerCallback)
        super.onDestroy()
    }
}
