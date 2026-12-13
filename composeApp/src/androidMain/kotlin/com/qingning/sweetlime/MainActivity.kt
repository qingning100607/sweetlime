package com.qingning.sweetlime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qingning.sweetlime.ui.SweetLimeApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContext.activity = this
        setContent {
            SweetLimeApp()
        }
    }
}
