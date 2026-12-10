package com.katzkore.vkard.nfc

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation

/**
 * Current hardware and runtime NFC HCE availability status.
 */
enum class NfcAvailability {
    READY,
    DISABLED,
    NO_HCE_HARDWARE
}

/**
 * Monitors NFC hardware / HCE availability and claims foreground preferred service priority.
 */
class NfcStateMonitor(private val context: Context) {

    private val adapter: NfcAdapter?
        get() = NfcAdapter.getDefaultAdapter(context)

    /**
     * Checks whether this device supports HCE and whether NFC is currently enabled.
     */
    fun currentStatus(): NfcAvailability {
        val hasHce = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_NFC_HOST_CARD_EMULATION
        )
        val nfcAdapter = adapter
        if (!hasHce || nfcAdapter == null) {
            return NfcAvailability.NO_HCE_HARDWARE
        }
        if (!nfcAdapter.isEnabled) {
            return NfcAvailability.DISABLED
        }
        return NfcAvailability.READY
    }

    /**
     * Requests OS foreground routing priority for [VCardHostApduService] while [activity] is visible.
     */
    fun setForegroundPreferred(activity: Activity, enabled: Boolean) {
        val nfcAdapter = adapter ?: return
        if (!nfcAdapter.isEnabled) {
            return
        }
        val emulation = CardEmulation.getInstance(nfcAdapter) ?: return
        val component = ComponentName(activity, VCardHostApduService::class.java)
        try {
            if (enabled) {
                emulation.setPreferredService(activity, component)
            } else {
                emulation.unsetPreferredService(activity)
            }
        } catch (_: SecurityException) {
            // Safe no-op if NFC permission or hardware is restricted.
        } catch (_: IllegalStateException) {
            // Safe no-op if activity is not in resumed state.
        }
    }
}
