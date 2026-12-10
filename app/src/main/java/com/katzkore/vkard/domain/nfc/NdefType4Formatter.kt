package com.katzkore.vkard.domain.nfc

import java.nio.charset.StandardCharsets

/**
 * Encodes a vCard payload into an NFC Forum Type 4 Tag NDEF message and file structure.
 * Pure Kotlin implementation so protocol framing can be thoroughly unit-tested on the JVM.
 */
object NdefType4Formatter {

    private val VCARD_MIME_BYTES = "text/vcard".toByteArray(StandardCharsets.US_ASCII)

    /**
     * Standard 15-byte NFC Forum Type 4 Tag v2.0 Capability Container (CC, file ID E103).
     * Declares MLe=255, MLc=255, NDEF File ID=E104, Max NDEF Size=32767 bytes, Read=open, Write=denied.
     */
    val CAPABILITY_CONTAINER: ByteArray = byteArrayOf(
        0x00.toByte(), 0x0F.toByte(), // CCLEN = 15 bytes
        0x20.toByte(),                // Mapping Version 2.0
        0x00.toByte(), 0xFF.toByte(), // MLe = 255 bytes max R-APDU
        0x00.toByte(), 0xFF.toByte(), // MLc = 255 bytes max C-APDU
        0x04.toByte(),                // NDEF File Control TLV Tag
        0x06.toByte(),                // Length = 6 bytes
        0xE1.toByte(), 0x04.toByte(), // NDEF File ID = E104
        0x7F.toByte(), 0xFF.toByte(), // Max NDEF File Size = 32767 bytes
        0x00.toByte(),                // Read access granted without security
        0xFF.toByte()                 // Write access denied (read-only virtual card)
    )

    /**
     * Wraps [vcardText] as a single-record NDEF MIME (`text/vcard`) message.
     */
    fun buildNdefMessage(vcardText: String): ByteArray {
        val payload = vcardText.toByteArray(StandardCharsets.UTF_8)
        val isShortRecord = payload.size <= 255

        // MB=1 (0x80) | ME=1 (0x40) | CF=0 | SR=(0x10 if short) | IL=0 | TNF=0x02 (Media-type)
        val headerFlags = if (isShortRecord) {
            0xD2.toByte()
        } else {
            0xC2.toByte()
        }

        val typeLength = VCARD_MIME_BYTES.size.toByte()
        val lengthFieldSize = if (isShortRecord) 1 else 4
        val totalSize = 1 + 1 + lengthFieldSize + VCARD_MIME_BYTES.size + payload.size
        val out = ByteArray(totalSize)

        var idx = 0
        out[idx++] = headerFlags
        out[idx++] = typeLength

        if (isShortRecord) {
            out[idx++] = (payload.size and 0xFF).toByte()
        } else {
            val len = payload.size
            out[idx++] = ((len ushr 24) and 0xFF).toByte()
            out[idx++] = ((len ushr 16) and 0xFF).toByte()
            out[idx++] = ((len ushr 8) and 0xFF).toByte()
            out[idx++] = (len and 0xFF).toByte()
        }

        System.arraycopy(VCARD_MIME_BYTES, 0, out, idx, VCARD_MIME_BYTES.size)
        idx += VCARD_MIME_BYTES.size

        System.arraycopy(payload, 0, out, idx, payload.size)
        return out
    }

    /**
     * Wraps an NDEF message with the 2-byte big-endian NLEN prefix required for Type 4 Tag file E104.
     */
    fun buildType4NdefFile(vcardText: String): ByteArray {
        val ndefMessage = buildNdefMessage(vcardText)
        val nlen = ndefMessage.size
        require(nlen <= 0x7FFD) {
            "vCard NDEF payload ($nlen bytes) exceeds Type 4 Tag limit"
        }

        val ndefFile = ByteArray(2 + nlen)
        ndefFile[0] = ((nlen ushr 8) and 0xFF).toByte()
        ndefFile[1] = (nlen and 0xFF).toByte()
        System.arraycopy(ndefMessage, 0, ndefFile, 2, nlen)
        return ndefFile
    }
}
