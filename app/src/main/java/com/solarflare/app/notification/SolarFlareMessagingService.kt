package com.solarflare.app.notification

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives server-pushed alerts (e.g. from a Cloud Function watching NOAA
 * on a schedule — see ARCHITECTURE.md §6). Client-side devices subscribe to
 * a topic matching their stored latitude band, e.g. "kp_ge_5_band_55".
 *
 * This is a stub: wire it up once you have a Firebase project + backend.
 */
class SolarFlareMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: "Space weather alert"
        val body = message.notification?.body ?: return
        NotificationHelper.showKpAlert(applicationContext, kp = 0.0, plainLanguage = "$title: $body")
    }

    override fun onNewToken(token: String) {
        // TODO: send this token to your backend, or rely purely on topic
        // subscriptions (subscribeToTopic("kp_ge_5")) if you don't need
        // per-device targeting.
    }
}
