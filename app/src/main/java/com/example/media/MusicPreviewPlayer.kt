package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.example.model.MusicTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val MUSIC_TAG = "MusicPreviewPlayer"

class MusicPreviewPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null

    private val _playingTrackId = MutableStateFlow<String?>(null)
    val playingTrackId: StateFlow<String?> = _playingTrackId.asStateFlow()

    private val _volume = MutableStateFlow(0.75f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    fun togglePlay(track: MusicTrack) {
        if (_playingTrackId.value == track.id) {
            stop()
            return
        }
        play(track, _volume.value)
    }

    fun play(track: MusicTrack, volumeLevel: Float = _volume.value) {
        stop()
        try {
            val player = MediaPlayer.create(appContext, track.rawResId)
            if (player == null) {
                Log.e(MUSIC_TAG, "Failed to create MediaPlayer for ${track.id}")
                return
            }
            val vol = volumeLevel.coerceIn(0f, 1f)
            player.isLooping = true
            player.setVolume(vol, vol)
            player.start()
            mediaPlayer = player
            _volume.value = vol
            _playingTrackId.value = track.id
        } catch (e: Exception) {
            Log.e(MUSIC_TAG, "Error playing track ${track.id}", e)
            stop()
        }
    }

    fun setVolume(volumeLevel: Float) {
        val vol = volumeLevel.coerceIn(0f, 1f)
        _volume.value = vol
        try {
            mediaPlayer?.setVolume(vol, vol)
        } catch (e: Exception) {
            Log.w(MUSIC_TAG, "Failed updating volume", e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (e: Exception) {
            Log.w(MUSIC_TAG, "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
            _playingTrackId.value = null
        }
    }
}
