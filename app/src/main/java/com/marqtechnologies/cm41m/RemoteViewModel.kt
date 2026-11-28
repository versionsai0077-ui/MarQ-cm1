package com.marqtechnologies.cm41m

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

class RemoteViewModel(app: Application) : AndroidViewModel(app) {

    val controller = RemoteController(app.applicationContext)

    var mode by mutableStateOf<RemoteController.Mode?>(null)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    fun select(m: RemoteController.Mode) {
        notice = null
        mode = m
        controller.start(m)
    }

    fun disconnect() {
        controller.stop()
        mode = null
    }

    fun permissionDenied() {
        notice = "Bluetooth permission is needed to talk to ${Protocol.BT_DEVICE_NAME}."
    }

    override fun onCleared() {
        controller.stop()
    }
}
