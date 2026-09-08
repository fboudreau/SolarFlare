package com.solarflare.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.solarflare.app.notification.NotificationHelper
import com.solarflare.app.work.WorkScheduler

class SolarFlareApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        val requestConfiguration = com.google.android.gms.ads.RequestConfiguration.Builder()
            .setTestDeviceIds(listOf("DB8E344F72CC56F2F8BD10CEB10C320D"))
            .build()
        MobileAds.setRequestConfiguration(requestConfiguration)
        MobileAds.initialize(this) {}
        
        NotificationHelper.ensureChannel(this)
        WorkScheduler.schedulePeriodicKpCheck(this)

        // Silent login for anonymous auth
        val auth = Firebase.auth
        if (auth.currentUser == null) {
            auth.signInAnonymously()
        }
    }
}
