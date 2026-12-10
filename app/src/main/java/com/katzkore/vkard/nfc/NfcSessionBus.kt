package com.katzkore.vkard.nfc

import com.katzkore.vkard.domain.model.VCardProfile
import com.katzkore.vkard.domain.nfc.NdefType4Formatter
import com.katzkore.vkard.domain.vcard.VCardSerializer
import com.katzkore.vkard.domain.vcard.VCardTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-process NFC payload & tap telemetry bus between UI, repository, and [VCardHostApduService].
 */
class NfcSessionBus {

    private val _ndefFileBytes = MutableStateFlow(
        NdefType4Formatter.buildType4NdefFile(
            VCardSerializer.serialize(VCardProfile(), VCardTarget.NFC_HCE)
        )
    )
    val ndefFileBytes: StateFlow<ByteArray> = _ndefFileBytes.asStateFlow()

    private val _tapCount = MutableStateFlow(0)
    val tapCount: StateFlow<Int> = _tapCount.asStateFlow()

    private val _lastTapTimestampMs = MutableStateFlow<Long?>(null)
    val lastTapTimestampMs: StateFlow<Long?> = _lastTapTimestampMs.asStateFlow()

    private val _nfcPayloadByteSize = MutableStateFlow(_ndefFileBytes.value.size)
    val nfcPayloadByteSize: StateFlow<Int> = _nfcPayloadByteSize.asStateFlow()

    /**
     * Rebuilds the active Type 4 Tag NDEF file whenever the user updates their profile or field visibility.
     */
    fun updateProfile(profile: VCardProfile) {
        val vcard = VCardSerializer.serialize(profile, VCardTarget.NFC_HCE)
        val fileBytes = try {
            NdefType4Formatter.buildType4NdefFile(vcard)
        } catch (_: IllegalArgumentException) {
            // Fallback without embedded photo if payload ever exceeds 32 KB Type 4 limit.
            val fallbackProfile = profile.copy(
                visibility = profile.visibility.copy(includePhotoOverNfc = false)
            )
            val fallbackVcard = VCardSerializer.serialize(fallbackProfile, VCardTarget.NFC_HCE)
            NdefType4Formatter.buildType4NdefFile(fallbackVcard)
        }
        _ndefFileBytes.value = fileBytes
        _nfcPayloadByteSize.value = fileBytes.size
    }

    /**
     * Records a completed NFC vCard transfer event from [VCardHostApduService].
     */
    fun notifyTapCompleted() {
        _tapCount.value = _tapCount.value + 1
        _lastTapTimestampMs.value = System.currentTimeMillis()
    }
}
