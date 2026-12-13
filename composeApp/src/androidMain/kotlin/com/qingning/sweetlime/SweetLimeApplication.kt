package com.qingning.sweetlime

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import com.qingning.sweetlime.core.createKeyValueStore
import com.qingning.sweetlime.data.SweetLimeSettings
import org.lsposed.hiddenapibypass.HiddenApiBypass

object AppContext {
    private var application: Application? = null
    var activity: android.app.Activity? = null

    fun init(app: Application) {
        application = app
    }

    fun get(): Context = requireNotNull(application) {
        "AppContext 尚未初始化，请确认 AndroidManifest 中已声明 SweetLimeApplication"
    }

    fun app(): Application = requireNotNull(application) {
        "AppContext 尚未初始化，请确认 AndroidManifest 中已声明 SweetLimeApplication"
    }
}

class SweetLimeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContext.init(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val enable = SweetLimeSettings(createKeyValueStore()).predictiveBack
            try {
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/content/pm/ApplicationInfo;->setEnableOnBackInvokedCallback",
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Could not add hidden api exemption", e)
            }
            setEnableOnBackInvokedCallback(applicationInfo, enable)
        }
    }

    companion object {
        private const val TAG = "SweetLime"

        fun setEnableOnBackInvokedCallback(appInfo: ApplicationInfo, enable: Boolean) {
            try {
                val method = ApplicationInfo::class.java.getDeclaredMethod(
                    "setEnableOnBackInvokedCallback",
                    Boolean::class.javaPrimitiveType,
                )
                method.isAccessible = true
                method.invoke(appInfo, enable)
            } catch (error: ReflectiveOperationException) {
                Log.w(TAG, "Could not configure predictive back", error)
            }
        }
    }
}