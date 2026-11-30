package com.example.mutemessengers

import android.app.NotificationManager
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mutemessengers.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    companion object {
        const val PREFS = "mute_prefs"
        const val KEY_MUTED = "mute_active"
        const val KEY_SELECTED = "selected_packages"
        const val KEY_PREV_FILTER = "prev_filter"
        const val KEY_DND_CHANGED = "dnd_changed"

        val KNOWN_MESSENGERS = setOf(
            "com.whatsapp", "com.whatsapp.w4b",
            "org.telegram.messenger", "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "com.viber.voip",
            "com.discord",
            "org.thoughtcrime.securesms",
            "com.facebook.orca",
            "com.instagram.android",
            "com.snapchat.android",
            "jp.naver.line.android",
            "com.kakao.talk",
            "com.tencent.mm",
            "com.google.android.apps.messaging",
            "com.microsoft.teams",
            "com.Slack",
            "com.skype.raider",
            "com.zing.zalo",
            "com.vkontakte.android",
            "ru.ok.android",
            "com.icq.mobile.client"
        )
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private val selected = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        selected.addAll(prefs.getStringSet(KEY_SELECTED, emptySet()) ?: emptySet())

        val adapter = AppAdapter(loadApps(), selected) {
            prefs.edit().putStringSet(KEY_SELECTED, HashSet(selected)).apply()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        binding.btnNotificationAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        binding.btnDndAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        binding.btnMute.setOnClickListener { onMuteClicked() }
    }

    override fun onResume() {
        super.onResume()
        updateUi()
    }

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val seen = mutableSetOf<String>()
        val list = mutableListOf<AppInfo>()

        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            if (pkg == packageName) continue
            if (!seen.add(pkg)) continue
            list.add(
                AppInfo(
                    label = ri.loadLabel(pm).toString(),
                    packageName = pkg,
                    icon = ri.loadIcon(pm),
                    isMessenger = pkg in KNOWN_MESSENGERS
                )
            )
        }
        return list.sortedWith(
            compareByDescending<AppInfo> { it.isMessenger }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    private fun hasDndAccess(): Boolean =
        getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    private fun updateUi() {
        val notif = hasNotificationAccess()
        val dnd = hasDndAccess()
        binding.btnNotificationAccess.text =
            if (notif) "Notification access ✓" else "Grant notification access"
        binding.btnDndAccess.text =
            if (dnd) "DND access ✓" else "Grant DND access"

        val muted = prefs.getBoolean(KEY_MUTED, false)
        binding.statusText.text = if (muted) "🔇 Muted" else "🔔 Active"
        binding.btnMute.text =
            if (muted) "UNMUTE (messages will come back)" else "MUTE selected messengers"
    }

    private fun onMuteClicked() {
        if (prefs.getBoolean(KEY_MUTED, false)) disableMute() else enableMute()
        updateUi()
    }

    private fun enableMute() {
        if (selected.isEmpty()) {
            toast("Select at least one app first")
            return
        }
        if (!hasNotificationAccess()) {
            toast("Grant notification access first")
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            return
        }

        val nm = getSystemService(NotificationManager::class.java)
        var dndChanged = false

        if (binding.cbDnd.isChecked) {
            if (!nm.isNotificationPolicyAccessGranted) {
                toast("Grant Do Not Disturb access first")
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                return
            }
            prefs.edit().putInt(KEY_PREV_FILTER, nm.currentInterruptionFilter).apply()
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            dndChanged = true
        }

        prefs.edit()
            .putBoolean(KEY_MUTED, true)
            .putBoolean(KEY_DND_CHANGED, dndChanged)
            .apply()

        toast("Muted. Notifications from selected apps will be dismissed.")
    }

    private fun disableMute() {
        val nm = getSystemService(NotificationManager::class.java)
        if (prefs.getBoolean(KEY_DND_CHANGED, false) && nm.isNotificationPolicyAccessGranted) {
            val prev = prefs.getInt(KEY_PREV_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
            nm.setInterruptionFilter(prev)
        }
        prefs.edit()
            .putBoolean(KEY_MUTED, false)
            .putBoolean(KEY_DND_CHANGED, false)
            .apply()
        toast("Unmuted.")
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
