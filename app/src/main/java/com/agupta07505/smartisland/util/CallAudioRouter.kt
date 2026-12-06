/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * Aether v1.1: speakerphone routing for call cards whose app gives no speaker button of
 * its own. Uses the system audio manager's communication-device routing (API 31+) or the
 * classic speakerphone flag below that. Every read reports the route the system ACTUALLY
 * holds — if a ROM or the calling app refuses the change, [setSpeaker] returns the real
 * state back, so the island's toggle never claims a route that is not live.
 */
object CallAudioRouter {

    fun isSpeakerOn(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                audioManager.communicationDevice?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }.getOrDefault(false)
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.isSpeakerphoneOn }.getOrDefault(false)
        }
    }

    /** Asks for the speaker (or back to the default route) and returns the state actually in effect afterwards. */
    fun setSpeaker(context: Context, on: Boolean): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (on) {
                    val speaker = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speaker != null) audioManager.setCommunicationDevice(speaker)
                } else {
                    audioManager.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                runCatching {
                    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                    audioManager.isSpeakerphoneOn = on
                }
            }
        }
        return isSpeakerOn(context)
    }
}
