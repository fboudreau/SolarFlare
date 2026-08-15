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
