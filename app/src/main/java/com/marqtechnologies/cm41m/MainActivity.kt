package com.marqtechnologies.cm41m

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val vm: RemoteViewModel by viewModels()

    private val bluetoothPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) vm.select(RemoteController.Mode.BLUETOOTH) else vm.permissionDenied()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Cm41mTheme {
                AppRoot(vm = vm, onPickBluetooth = ::pickBluetooth)
            }
        }
    }

    private fun pickBluetooth() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
        else vm.select(RemoteController.Mode.BLUETOOTH)
    }

    /** Safety: never leave the actuators running if the app goes to the background. */
    override fun onPause() {
        super.onPause()
        vm.controller.releaseAll()
    }
}
