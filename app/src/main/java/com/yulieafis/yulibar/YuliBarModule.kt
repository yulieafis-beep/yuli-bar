package com.yulieafis.yulibar

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

class YuliBarModule : XposedModule() {

    companion object {
        private const val TAG = "YuliBar"
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != "com.android.systemui") return

        log(Log.INFO, TAG, "YuliBar loaded in SystemUI | apiVersion=$apiVersion")

        try {
            val clazz = Class.forName(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView",
                false,
                param.classLoader
            )
            log(Log.INFO, TAG, "Found target class: ${clazz.name}")
        } catch (t: Throwable) {
            log(Log.WARN, TAG, "PhoneStatusBarView not found: ${t.message}")
        }
    }
}
