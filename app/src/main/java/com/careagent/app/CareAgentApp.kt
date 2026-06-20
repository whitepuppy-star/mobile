package com.careagent.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CareAgentApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
