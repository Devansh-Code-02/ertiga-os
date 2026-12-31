package com.ertigaos.headunit.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ertigaos.headunit.MainActivity
import com.ertigaos.headunit.data.PrefsManager

/**
 * Optional boot receiver for TS7 aftermarket head units.
 * Only launches ERtiga OS if the user explicitly enabled Auto-Start in Settings.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val prefs = PrefsManager(context)
            if (prefs.autoStartOnBoot) {
                try {
                    val launch = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    context.startActivity(launch)
                } catch (_: Throwable) {
                    // Android 10 background activity restrictions may block on some OEM builds.
                    // Setting ERtiga OS as the system HOME launcher is the most reliable alternative.
                }
            }
        }
    }
}
