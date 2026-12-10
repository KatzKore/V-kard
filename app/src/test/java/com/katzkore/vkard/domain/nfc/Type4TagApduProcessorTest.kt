package com.katzkore.vkard.domain.nfc

import com.katzkore.vkard.domain.model.VCardProfile
import com.katzkore.vkard.domain.vcard.VCardSerializer
import com.katzkore.vkard.domain.vcard.VCardTarget
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Type4TagApduProcessorTest {

    private fun buildSelectAidApdu(): ByteArray {
        return byteArrayOf(
            0x00, 0xA4.toByte(), 0x04, 0x00, 0x07,
            0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01,
            0x00
        )
    }

    private fun buildSelectFileApdu(fileHigh: Int, fileLow: Int): ByteArray {
        return byteArrayOf(
            0x00, 0xA4.toByte(), 0x00, 0x0C, 0x02,
            fileHigh.toByte(), fileLow.toByte()
        )
    }

    private fun buildReadBinaryApdu(offset: Int, le: Int): ByteArray {
        return byteArrayOf(
            0x00, 0xB0.toByte(),
            ((offset ushr 8) and 0xFF).toByte(),
            (offset and 0xFF).toByte(),
            (le and 0xFF).toByte()
        )
    }

    @Test
    fun fullType4TagSession_transfersMultiChunkVCardAndFiresCallbackOnce() {
        val vcard = VCardSerializer.serialize(
            VCardProfile(note = "A".repeat(400)),
            VCardTarget.NFC_HCE
        )
        val expectedNdefFile = NdefType4Formatter.buildType4NdefFile(vcard)
        var completedCount = 0

        val processor = Type4TagApduProcessor(
            ndefFileProvider = { expectedNdefFile },
            onTransferComplete = { completedCount += 1 }
        )

        // 1. Select NDEF AID
        assertArrayEquals(
            Type4TagApduProcessor.SW_OK,
            processor.processCommandApdu(buildSelectAidApdu())
        )

        // 2. Select CC (E103) and read 15 bytes
        assertArrayEquals(
            Type4TagApduProcessor.SW_OK,
            processor.processCommandApdu(buildSelectFileApdu(0xE1, 0x03))
        )
        val ccResp = processor.processCommandApdu(buildReadBinaryApdu(0, 15))
        assertEquals(17, ccResp.size)
        assertArrayEquals(
            NdefType4Formatter.CAPABILITY_CONTAINER,
            ccResp.copyOfRange(0, 15)
        )
        assertArrayEquals(Type4TagApduProcessor.SW_OK, ccResp.copyOfRange(15, 17))

        // 3. Select NDEF (E104) and read in 64-byte chunks
        assertArrayEquals(
            Type4TagApduProcessor.SW_OK,
            processor.processCommandApdu(buildSelectFileApdu(0xE1, 0x04))
        )

        val collected = mutableListOf<Byte>()
        var offset = 0
        while (offset < expectedNdefFile.size) {
            val chunkResp = processor.processCommandApdu(buildReadBinaryApdu(offset, 64))
            assertTrue(chunkResp.size >= 2)
            val sw = chunkResp.copyOfRange(chunkResp.size - 2, chunkResp.size)
            assertArrayEquals(Type4TagApduProcessor.SW_OK, sw)
            val data = chunkResp.copyOfRange(0, chunkResp.size - 2)
            collected.addAll(data.toList())
            offset += data.size
        }

        val actualBytes = collected.toByteArray()
        assertArrayEquals(expectedNdefFile, actualBytes)
        assertEquals(1, completedCount)

        // Ensure payload contains valid UTF-8 vCard text
        val decodedString = String(actualBytes, StandardCharsets.UTF_8)
        assertTrue(decodedString.contains("text/vcard"))
        assertTrue(decodedString.contains("BEGIN:VCARD"))
        assertTrue(decodedString.contains("END:VCARD"))
    }

    @Test
    fun invalidCommandsAndOffsets_returnExpectedIsoStatusWords() {
        val ndefFile = NdefType4Formatter.buildType4NdefFile("BEGIN:VCARD\r\nEND:VCARD\r\n")
        val processor = Type4TagApduProcessor({ ndefFile })

        // Reading before SELECT AID -> 6985
        assertArrayEquals(
            Type4TagApduProcessor.SW_CONDITIONS_NOT_SATISFIED,
            processor.processCommandApdu(buildReadBinaryApdu(0, 2))
        )

        // Wrong CLA -> 6E00
        assertArrayEquals(
            Type4TagApduProcessor.SW_CLA_NOT_SUPPORTED,
            processor.processCommandApdu(byteArrayOf(0x80.toByte(), 0xA4.toByte(), 0x04, 0x00, 0x00))
        )

        // Select unknown AID -> 6A82
        assertArrayEquals(
            Type4TagApduProcessor.SW_FILE_NOT_FOUND,
            processor.processCommandApdu(
                byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, 0x02, 0x12, 0x34)
            )
        )

        // Select valid AID & NDEF then read past EOF -> 6B00
        processor.processCommandApdu(buildSelectAidApdu())
        processor.processCommandApdu(buildSelectFileApdu(0xE1, 0x04))
        assertArrayEquals(
            Type4TagApduProcessor.SW_OFFSET_OUT_OF_BOUNDS,
            processor.processCommandApdu(buildReadBinaryApdu(ndefFile.size + 10, 4))
        )
    }
}
