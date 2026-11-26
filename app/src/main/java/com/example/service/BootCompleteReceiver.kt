package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.security.EncryptedVaultManager

class BootCompleteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val vault = EncryptedVaultManager(context)
            val autoStart = vault.getBoolean(EncryptedVaultManager.KEY_AUTO_START_BOOT, false)
            if (autoStart) {
                HostingForegroundService.startService(
                    context,
                    "Auto-started on device boot • Monitoring hosted projects"
                )
            }
        }
    }
}
