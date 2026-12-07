package com.sildeag.sound2text.pdfandroid.capabilities

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import com.sildeag.sound2text.core.capabilities.DeviceCapabilities
import com.sildeag.sound2text.core.capabilities.DeviceCapabilityProvider

class AndroidDeviceCapabilityProvider(
    private val context: Context
) : DeviceCapabilityProvider {
    @RequiresApi(Build.VERSION_CODES.ECLAIR)
    override fun detect(): DeviceCapabilities {
        return DeviceCapabilities(
            hasMicrophone =
                context.packageManager.hasSystemFeature(
                    PackageManager.FEATURE_MICROPHONE
                ),
            isOfflineCapable = true,
            hasPulseLogic = true
        )
    }
}
