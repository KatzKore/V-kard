package com.katzkore.vkard.domain.vcard

import com.katzkore.vkard.domain.model.AddressEntry
import com.katzkore.vkard.domain.model.EmailEntry
import com.katzkore.vkard.domain.model.EmailType
import com.katzkore.vkard.domain.model.FieldVisibility
import com.katzkore.vkard.domain.model.NameParts
import com.katzkore.vkard.domain.model.PhoneEntry
import com.katzkore.vkard.domain.model.PhoneType
import com.katzkore.vkard.domain.model.SocialLinks
import com.katzkore.vkard.domain.model.VCardProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VCardSerializerTest {

    private fun sampleProfile(): VCardProfile {
        return VCardProfile(
            name = NameParts(
                prefix = "Dr.",
                firstName = "Jane",
                middleName = "M.",
                lastName = "Doe",
                suffix = "PhD",
                nickname = "Janie"
            ),
            title = "Lead Architect, Systems; Core",
            company = "KatzKore Labs",
            department = "R&D",
            phones = listOf(
                PhoneEntry("p1", PhoneType.MOBILE, "+1 555 0100", enabled = true),
                PhoneEntry("p2", PhoneType.HOME, "+1 555 0199", enabled = false)
            ),
            emails = listOf(
                EmailEntry("e1", EmailType.WORK, "jane@katzkore.dev", enabled = true)
            ),
            website = "katzkore.dev",
            address = AddressEntry(
                street = "123 Main St, Suite 4",
                city = "Austin",
                state = "TX",
                postalCode = "78701",
                country = "USA"
            ),
            birthday = "12/05/1994",
            note = "Line 1\nLine 2; test",
            socials = SocialLinks(
                linkedin = "janedoe",
                github = "@janedoe-dev"
            ),
            avatarNfcBase64 = "QUJDREVGRw==",
            visibility = FieldVisibility(
                showBirthday = false,
                includePhotoOverNfc = true
            )
        )
    }

    @Test
    fun serialize_respectsVisibilityAndEscapesSpecialChars() {
        val vcard = VCardSerializer.serialize(sampleProfile(), VCardTarget.NFC_HCE)

        assertTrue(vcard.contains("BEGIN:VCARD\r\n"))
        assertTrue(vcard.contains("VERSION:3.0\r\n"))
        assertTrue(vcard.contains("FN:Dr. Jane M. Doe PhD\r\n"))
        assertTrue(vcard.contains("TITLE:Lead Architect\\, Systems\\; Core\r\n"))
        assertTrue(vcard.contains("ORG:KatzKore Labs;R&D\r\n"))
        assertTrue(vcard.contains("TEL;TYPE=CELL:+1 555 0100\r\n"))
        assertFalse(vcard.contains("+1 555 0199"))
        assertTrue(vcard.contains("URL:https://katzkore.dev\r\n"))
        assertTrue(vcard.contains("NOTE:Line 1\\nLine 2\\; test\r\n"))
        assertTrue(vcard.contains("PHOTO;ENCODING=b;TYPE=JPEG:QUJDREVGRw==\r\n"))
        assertFalse(vcard.contains("BDAY:"))
        assertTrue(vcard.endsWith("END:VCARD\r\n"))
    }

    @Test
    fun serialize_qrTargetOmitsPhotoAndResolvesSocialUrls() {
        val vcard = VCardSerializer.serialize(sampleProfile(), VCardTarget.QR_CODE)

        assertFalse(vcard.contains("PHOTO;"))
        assertTrue(vcard.contains("https://linkedin.com/in/janedoe"))
        assertTrue(vcard.contains("https://github.com/janedoe-dev"))
    }

    @Test
    fun parser_roundTripsCoreFieldsFromExportedVcf() {
        val profile = sampleProfile().copy(
            visibility = FieldVisibility(showBirthday = true)
        )
        val exported = VCardSerializer.serialize(profile, VCardTarget.VCF_EXPORT)
        val parsed = VCardParser.parse(exported)

        assertEquals("Jane", parsed.name.firstName)
        assertEquals("Doe", parsed.name.lastName)
        assertEquals("Dr.", parsed.name.prefix)
        assertEquals("PhD", parsed.name.suffix)
        assertEquals("Lead Architect, Systems; Core", parsed.title)
        assertEquals("KatzKore Labs", parsed.company)
        assertEquals("R&D", parsed.department)
        assertEquals("Austin", parsed.address.city)
        assertEquals("Line 1\nLine 2; test", parsed.note)
        assertEquals("12/05/1994", parsed.birthday)
    }

    @Test
    fun defaultProfile_serializesItzmeKIndiaTamilNaduVCard() {
        val vcard = VCardSerializer.serialize(VCardProfile(), VCardTarget.NFC_HCE)

        assertTrue(vcard.contains("FN:ItzmeK\r\n"))
        assertTrue(vcard.contains("TEL;TYPE=CELL:+91 98765 43210\r\n"))
        assertTrue(vcard.contains("ADR;TYPE=WORK:;;;;Tamil Nadu;;India\r\n"))
    }
}
