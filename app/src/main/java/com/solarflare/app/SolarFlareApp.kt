package com.solarflare.app

import android.app.Application
import com.solarflare.app.notification.NotificationHelper
import com.solarflare.app.work.WorkScheduler

class SolarFlareApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        WorkScheduler.schedulePeriodicKpCheck(this)
    }
}
