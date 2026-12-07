/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.app.AppOpsManager
import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

/**
 * MH v7 privacy dots (Expressive Cutout-inspired, MH's own implementation).
 *
 * Watches whether ANY app is using the camera or the microphone, using only routes a
 * normal app may use:
 *  - Camera: [CameraManager.AvailabilityCallback] — a camera that becomes unavailable
 *    is in use by some app. No permission needed, works on every supported Android.
 *  - Microphone: [AppOpsManager.startWatchingActive] for OP_RECORD_AUDIO (API 30+)
 *    where the platform allows it, plus a light poll of
 *    [AudioManager.getActiveRecordingConfigurations] as the fallback signal.
 *  - AppOps watching of other apps' ops can be refused by the platform (it is a
 *    system-guarded API). When it is refused, [State.appOpsWatching] stays false and
 *    the camera callback + recording-configuration poll still run; granting Shizuku
 *    does not change Android's AppOps rules for this app, so nothing here pretends
 *    otherwise — the state reports exactly which routes are live.
 */
object PrivacyDotMonitor {

    data class State(
        val cameraInUse: Boolean = false,
        val micInUse: Boolean = false,
        val appOpsWatching: Boolean = false,
        val cameraWatching: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var started = false
    private var appContext: Context? = null
    private val unavailableCameras = mutableSetOf<String>()
    @Volatile private var micFromPoll: Boolean = false
    private val activeOps = mutableSetOf<String>()
    private var cameraCallback: CameraManager.AvailabilityCallback? = null
    private var opListener: AppOpsManager.OnOpActiveChangedListener? = null
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val micPoll = object : Runnable {
        override fun run() {
            if (!started) return
            refreshMicFromRecordingConfigurations()
            handler.postDelayed(this, MIC_POLL_MS)
        }
    }

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        appContext = app
        unavailableCameras.clear()
        activeOps.clear()

        // Camera route (no permission).
        var cameraWatching = false
        runCatching {
            val cm = app.getSystemService(CameraManager::class.java)
            val cb = object : CameraManager.AvailabilityCallback() {
                override fun onCameraUnavailable(cameraId: String) {
                    synchronized(PrivacyDotMonitor) { unavailableCameras.add(cameraId) }
                    publish()
                }

                override fun onCameraAvailable(cameraId: String) {
                    synchronized(PrivacyDotMonitor) { unavailableCameras.remove(cameraId) }
                    publish()
                }
            }
            // The Executor overload needs API 28; the Handler overload works on minSdk 26.
            cm?.registerAvailabilityCallback(cb, handler)
            cameraCallback = cb
            cameraWatching = cm != null
        }

        // AppOps active-op route (API 30+); the platform may refuse — recorded honestly in state.
        var opsWatching = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val aom = app.getSystemService(AppOpsManager::class.java)
                val listener = AppOpsManager.OnOpActiveChangedListener { op, _, _, active ->
                    synchronized(PrivacyDotMonitor) {
                        if (active) activeOps.add(op) else activeOps.remove(op)
                    }
                    publish()
                }
                aom?.startWatchingActive(
                    arrayOf(AppOpsManager.OPSTR_CAMERA, AppOpsManager.OPSTR_RECORD_AUDIO),
                    executor,
                    listener
                )
                opListener = listener
                opsWatching = aom != null
            }.onFailure { opsWatching = false }
        }

        _state.value = State(
            cameraInUse = unavailableCameras.isNotEmpty(),
            micInUse = false,
            appOpsWatching = opsWatching,
            cameraWatching = cameraWatching
        )
        handler.removeCallbacks(micPoll)
        handler.post(micPoll)
        android.util.Log.i(
            "PrivacyDotMonitor",
            "started cameraWatching=$cameraWatching appOpsWatching=$opsWatching shizukuGranted=${ShizukuManager.hasPermission()}"
        )
    }

    @Synchronized
    fun stop(context: Context) {
        if (!started) return
        started = false
        handler.removeCallbacks(micPoll)
        runCatching {
            val cm = context.applicationContext.getSystemService(CameraManager::class.java)
            cameraCallback?.let { cm?.unregisterAvailabilityCallback(it) }
        }
        cameraCallback = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val aom = context.applicationContext.getSystemService(AppOpsManager::class.java)
                opListener?.let { aom?.stopWatchingActive(it) }
            }
        }
        opListener = null
        unavailableCameras.clear()
        activeOps.clear()
        micFromPoll = false
        appContext = null
        _state.value = State()
    }

    private fun refreshMicFromRecordingConfigurations() {
        val app = appContext ?: return
        micFromPoll = runCatching {
            val am = app.getSystemService(AudioManager::class.java)
            (am?.activeRecordingConfigurations?.size ?: 0) > 0
        }.getOrDefault(false)
        publish()
    }

    private fun publish() {
        val camera: Boolean
        val mic: Boolean
        synchronized(this) {
            camera = unavailableCameras.isNotEmpty() || AppOpsManager.OPSTR_CAMERA in activeOps
            mic = AppOpsManager.OPSTR_RECORD_AUDIO in activeOps || micFromPoll
        }
        _state.value = _state.value.copy(cameraInUse = camera, micInUse = mic)
    }

    private const val MIC_POLL_MS = 2000L
}
