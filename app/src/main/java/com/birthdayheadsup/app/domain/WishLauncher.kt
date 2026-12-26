package com.birthdayheadsup.app.domain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object WishLauncher {
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    /**
     * Launches WhatsApp (or WhatsApp Business) directly with the pre-filled wish message.
     * Falls back smoothly to the standard Android share sheet if WhatsApp isn't installed.
     */
    fun sendViaWhatsApp(context: Context, message: String, newTask: Boolean = false) {
        val pm = context.packageManager
        val targetPackage = when {
            isPackageInstalled(pm, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(pm, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }

        if (targetPackage != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(targetPackage)
                putExtra(Intent.EXTRA_TEXT, message)
                if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall through to generic share sheet
            }
        } else {
            Toast.makeText(
                context,
                "WhatsApp not found — opening share menu instead.",
                Toast.LENGTH_SHORT
            ).show()
        }
        shareText(context, message, newTask = newTask)
    }

    fun sendViaSms(context: Context, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:")
            putExtra("sms_body", message)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No SMS app available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, message: String, newTask: Boolean = false) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Send wish via").apply {
            if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app available to share this wish.", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildWhatsAppIntent(context: Context, message: String): Intent {
        val pm = context.packageManager
        val targetPackage = when {
            isPackageInstalled(pm, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(pm, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (targetPackage != null) setPackage(targetPackage)
            putExtra(Intent.EXTRA_TEXT, message)
        }
    }

    private fun isPackageInstalled(pm: android.content.pm.PackageManager, packageName: String): Boolean {
        return try {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            false
        }
    }
}
