package com.paylog.app.sound

import android.content.Context
import android.media.MediaPlayer
import androidx.annotation.RawRes

object SuccessSound {
    /** Plays a short bundled clip once and frees the player afterwards. Failures are ignored. */
    fun play(context: Context, @RawRes resId: Int) {
        try {
            val player = MediaPlayer.create(context.applicationContext, resId) ?: return
            player.setOnCompletionListener { it.release() }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                true
            }
            player.start()
        } catch (e: Exception) {
            // No sound is better than a crash.
        }
    }
}
