package com.example.mutemessengers

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MessengerNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        if (!prefs.getBoolean(MainActivity.KEY_MUTED, false)) return

        val selected = prefs.getStringSet(MainActivity.KEY_SELECTED, emptySet()) ?: emptySet()
        if (sbn.packageName in selected) {
            try {
                cancelNotification(sbn.key)
            } catch (_: Exception) {
                // Listener not connected yet — ignore
            }
        }
    }
}
