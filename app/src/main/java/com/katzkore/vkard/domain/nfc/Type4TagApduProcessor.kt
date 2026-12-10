package com.katzkore.vkard.domain.nfc

/**
 * Pure Kotlin ISO 7816-4 / NFC Forum Type 4 Tag APDU state machine.
 * Handles AID selection, CC/NDEF file selection, and multi-chunk READ BINARY transfers.
 */
class Type4TagApduProcessor(
    private var ndefFileProvider: () -> ByteArray,
    private val onTransferComplete: () -> Unit = {}
) {
    private enum class SelectedFile {
        NONE,
        CAPABILITY_CONTAINER,
        NDEF_FILE
    }

    private var appSelected = false
    private var selectedFile = SelectedFile.NONE
    private var transferNotifiedThisSession = false
    private var cachedNdefFile: ByteArray = ndefFileProvider()

    /**
     * Resets protocol session state when NFC field is deactivated.
     */
    fun resetSession() {
        appSelected = false
        selectedFile = SelectedFile.NONE
        transferNotifiedThisSession = false
    }

    /**
     * Updates the NDEF file provider and refreshes the cached bytes.
     */
    fun refreshPayload() {
        cachedNdefFile = ndefFileProvider()
    }

    /**
     * Processes one incoming C-APDU and returns the corresponding R-APDU bytes + 2-byte SW1/SW2.
     */
    fun processCommandApdu(commandApdu: ByteArray): ByteArray {
        if (commandApdu.size < 4) {
            return SW_WRONG_LENGTH
        }

        val cla = commandApdu[0].toInt() and 0xFF
        val ins = commandApdu[1].toInt() and 0xFF
        val p1 = commandApdu[2].toInt() and 0xFF
        val p2 = commandApdu[3].toInt() and 0xFF

        if (cla != 0x00) {
            return SW_CLA_NOT_SUPPORTED
        }

        return when (ins) {
            INS_SELECT -> handleSelect(commandApdu, p1, p2)
            INS_READ_BINARY -> handleReadBinary(commandApdu, p1, p2)
            else -> SW_INS_NOT_SUPPORTED
        }
    }

    private fun handleSelect(apdu: ByteArray, p1: Int, p2: Int): ByteArray {
        if (apdu.size < 5) {
            return SW_WRONG_LENGTH
        }
        val lc = apdu[4].toInt() and 0xFF
        if (apdu.size < 5 + lc) {
            return SW_WRONG_LENGTH
        }
        val data = apdu.copyOfRange(5, 5 + lc)

        // SELECT by DF Name (AID = D2 76 00 00 85 01 01)
        if (p1 == 0x04 && (p2 == 0x00 || p2 == 0x0C)) {
            return if (data.contentEquals(NDEF_AID)) {
                cachedNdefFile = ndefFileProvider()
                appSelected = true
                selectedFile = SelectedFile.NONE
                transferNotifiedThisSession = false
                SW_OK
            } else {
                SW_FILE_NOT_FOUND
            }
        }

        // SELECT Elementary File by File ID (E103 = CC, E104 = NDEF)
        if (p1 == 0x00 && (p2 == 0x0C || p2 == 0x00)) {
            if (!appSelected) {
                return SW_CONDITIONS_NOT_SATISFIED
            }
            if (data.contentEquals(CC_FILE_ID)) {
                selectedFile = SelectedFile.CAPABILITY_CONTAINER
                return SW_OK
            }
            if (data.contentEquals(NDEF_FILE_ID)) {
                selectedFile = SelectedFile.NDEF_FILE
                return SW_OK
            }
            return SW_FILE_NOT_FOUND
        }

        return SW_INCORRECT_P1_P2
    }

    private fun handleReadBinary(apdu: ByteArray, p1: Int, p2: Int): ByteArray {
        if (!appSelected || selectedFile == SelectedFile.NONE) {
            return SW_CONDITIONS_NOT_SATISFIED
        }

        val targetBytes = when (selectedFile) {
            SelectedFile.CAPABILITY_CONTAINER -> NdefType4Formatter.CAPABILITY_CONTAINER
            SelectedFile.NDEF_FILE -> cachedNdefFile
            SelectedFile.NONE -> return SW_CONDITIONS_NOT_SATISFIED
        }

        val offset = (p1 shl 8) or p2
        if (offset < 0 || offset >= targetBytes.size) {
            return SW_OFFSET_OUT_OF_BOUNDS
        }

        val requestedLe = if (apdu.size >= 5) {
            val rawLe = apdu[4].toInt() and 0xFF
            if (rawLe == 0) {
                256
            } else {
                rawLe
            }
        } else {
            256
        }

        val available = targetBytes.size - offset
        val readLength = minOf(requestedLe, available)
        val response = ByteArray(readLength + 2)
        System.arraycopy(targetBytes, offset, response, 0, readLength)
        response[readLength] = 0x90.toByte()
        response[readLength + 1] = 0x00.toByte()

        if (selectedFile == SelectedFile.NDEF_FILE &&
            !transferNotifiedThisSession &&
            offset + readLength >= targetBytes.size &&
            targetBytes.size > 2
        ) {
            transferNotifiedThisSession = true
            onTransferComplete()
        }

        return response
    }

    companion object {
        private const val INS_SELECT = 0xA4
        private const val INS_READ_BINARY = 0xB0

        val NDEF_AID = byteArrayOf(
            0xD2.toByte(), 0x76.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x85.toByte(), 0x01.toByte(), 0x01.toByte()
        )
        val CC_FILE_ID = byteArrayOf(0xE1.toByte(), 0x03.toByte())
        val NDEF_FILE_ID = byteArrayOf(0xE1.toByte(), 0x04.toByte())

        val SW_OK = byteArrayOf(0x90.toByte(), 0x00.toByte())
        val SW_WRONG_LENGTH = byteArrayOf(0x67.toByte(), 0x00.toByte())
        val SW_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x85.toByte())
        val SW_FILE_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_INCORRECT_P1_P2 = byteArrayOf(0x6A.toByte(), 0x86.toByte())
        val SW_OFFSET_OUT_OF_BOUNDS = byteArrayOf(0x6B.toByte(), 0x00.toByte())
        val SW_INS_NOT_SUPPORTED = byteArrayOf(0x6D.toByte(), 0x00.toByte())
        val SW_CLA_NOT_SUPPORTED = byteArrayOf(0x6E.toByte(), 0x00.toByte())
    }
}
