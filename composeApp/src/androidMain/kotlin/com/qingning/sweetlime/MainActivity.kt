package com.qingning.sweetlime

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qingning.sweetlime.core.createKeyValueStore
import com.qingning.sweetlime.data.SweetLimeSettings
import com.qingning.sweetlime.ui.SweetLimeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val enable = SweetLimeSettings(createKeyValueStore()).predictiveBack
            SweetLimeApplication.setEnableOnBackInvokedCallback(applicationInfo, enable)
        }
        super.onCreate(savedInstanceState)
        AppContext.activity = this
        setContent {
            SweetLimeApp()
        }
    }
}