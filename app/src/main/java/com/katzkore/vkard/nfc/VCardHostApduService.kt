package com.katzkore.vkard.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import com.katzkore.vkard.VKardApplication
import com.katzkore.vkard.domain.nfc.Type4TagApduProcessor

/**
 * Android Host Card Emulation service exposing the user's vCard as a virtual NFC Forum Type 4 Tag.
 */
class VCardHostApduService : HostApduService() {

    private val processor by lazy {
        val app = application as VKardApplication
        Type4TagApduProcessor(
            ndefFileProvider = { app.container.nfcSessionBus.ndefFileBytes.value },
            onTransferComplete = { app.container.nfcSessionBus.notifyTapCompleted() }
        )
    }

    override fun onCreate() {
        super.onCreate()
        processor.refreshPayload()
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null) {
            return Type4TagApduProcessor.SW_WRONG_LENGTH
        }
        return processor.processCommandApdu(commandApdu)
    }

    override fun onDeactivated(reason: Int) {
        processor.resetSession()
    }
}
