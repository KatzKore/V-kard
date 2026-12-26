package com.katzkore.vkard.domain.vcard

import com.katzkore.vkard.domain.model.VCardProfile

/**
 * Target medium controlling payload density and optional binary photo inclusion.
 */
enum class VCardTarget {
    NFC_HCE,
    QR_CODE,
    VCF_EXPORT
}

/**
 * Serializes a [VCardProfile] into RFC 2426 compliant vCard 3.0 text.
 */
object VCardSerializer {

    /**
     * Produces a vCard 3.0 string tailored to [target].
     *
     * - [VCardTarget.NFC_HCE]: Honors field visibility and embeds compact JPEG photo when enabled.
     * - [VCardTarget.QR_CODE]: Honors field visibility and omits binary photo so QR codes remain easy to scan.
     * - [VCardTarget.VCF_EXPORT]: Exports all non-empty contact details (and photo if available).
     */
    fun serialize(profile: VCardProfile, target: VCardTarget): String {
        val lines = mutableListOf<String>()
        val respectVisibility = target != VCardTarget.VCF_EXPORT
        val vis = profile.visibility

        lines.add("BEGIN:VCARD")
        lines.add("VERSION:3.0")

        val fullName = profile.displayFullName()
        lines.add("FN:${escapeValue(fullName)}")

        val structuredName = listOf(
            escapeValue(profile.name.lastName.trim()),
            escapeValue(profile.name.firstName.trim()),
            escapeValue(profile.name.middleName.trim()),
            escapeValue(profile.name.prefix.trim()),
            escapeValue(profile.name.suffix.trim())
        ).joinToString(";")
        lines.add("N:$structuredName")

        if (profile.name.nickname.isNotBlank()) {
            lines.add("NICKNAME:${escapeValue(profile.name.nickname.trim())}")
        }

        val includeCompany = !respectVisibility || vis.showCompany
        val includeDepartment = !respectVisibility || vis.showDepartment
        if (includeCompany && profile.company.isNotBlank()) {
            val orgValue = if (includeDepartment && profile.department.isNotBlank()) {
                "${escapeValue(profile.company.trim())};${escapeValue(profile.department.trim())}"
            } else {
                escapeValue(profile.company.trim())
            }
            lines.add("ORG:$orgValue")
        }

        if ((!respectVisibility || vis.showTitle) && profile.title.isNotBlank()) {
            lines.add("TITLE:${escapeValue(profile.title.trim())}")
        }

        if (!respectVisibility || vis.showPhones) {
            for (phone in profile.phones) {
                if (phone.enabled && phone.number.isNotBlank()) {
                    lines.add("TEL;TYPE=${phone.type.vcardType}:${phone.number.trim()}")
                }
            }
        }

        if (!respectVisibility || vis.showEmails) {
            for (email in profile.emails) {
                if (email.enabled && email.address.isNotBlank()) {
                    lines.add("EMAIL;TYPE=${email.type.vcardType}:${email.address.trim()}")
                }
            }
        }

        if ((!respectVisibility || vis.showWebsite) && profile.website.isNotBlank()) {
            lines.add("URL:${normalizeUrl(profile.website.trim())}")
        }

        if ((!respectVisibility || vis.showAddress) && profile.address.isNotEmpty()) {
            val adr = profile.address
            val adrLine = listOf(
                "",
                "",
                escapeValue(adr.street.trim()),
                escapeValue(adr.city.trim()),
                escapeValue(adr.state.trim()),
                escapeValue(adr.postalCode.trim()),
                escapeValue(adr.country.trim())
            ).joinToString(";")
            lines.add("ADR;TYPE=WORK:$adrLine")
        }

        if ((!respectVisibility || vis.showBirthday) && profile.birthday.isNotBlank()) {
            val bdayStr = profile.birthday.trim()
            val formattedBday = try {
                val sdfIn = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
                val sdfOut = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val date = sdfIn.parse(bdayStr)
                if (date != null) sdfOut.format(date) else bdayStr
            } catch (_: Exception) {
                bdayStr
            }
            lines.add("BDAY:${escapeValue(formattedBday)}")
        }

        if (!respectVisibility || vis.showSocials) {
            for ((label, handle) in profile.socials.nonEmptyEntries()) {
                val resolved = resolveSocialUrl(label, handle)
                lines.add("X-SOCIALPROFILE;TYPE=${label.lowercase()}:$resolved")
                lines.add("URL;TYPE=$label:$resolved")
            }
        }

        if ((!respectVisibility || vis.showNote) && profile.note.isNotBlank()) {
            lines.add("NOTE:${escapeValue(profile.note.trim())}")
        }

        val includePhoto = when (target) {
            VCardTarget.NFC_HCE -> vis.includePhotoOverNfc && !profile.avatarNfcBase64.isNullOrBlank()
            VCardTarget.VCF_EXPORT -> !profile.avatarNfcBase64.isNullOrBlank()
            VCardTarget.QR_CODE -> false
        }
        if (includePhoto) {
            val cleaned = profile.avatarNfcBase64.orEmpty().replace("\r", "").replace("\n", "")
            lines.add("PHOTO;ENCODING=b;TYPE=JPEG:$cleaned")
        }

        lines.add("REV:2026-12-10T00:00:00Z")
        lines.add("END:VCARD")

        return lines.joinToString(separator = "\r\n", postfix = "\r\n")
    }

    /**
     * Escapes vCard 3.0 special characters per RFC 2426.
     */
    fun escapeValue(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return "https://$trimmed"
    }

    private fun resolveSocialUrl(label: String, handle: String): String {
        val trimmed = handle.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val cleanHandle = trimmed.removePrefix("@")
        return when (label.lowercase()) {
            "linkedin" -> "https://linkedin.com/in/$cleanHandle"
            "github" -> "https://github.com/$cleanHandle"
            "x" -> "https://x.com/$cleanHandle"
            "instagram" -> "https://instagram.com/$cleanHandle"
            "whatsapp" -> {
                val digits = cleanHandle.filter { it.isDigit() }
                if (digits.isNotEmpty()) {
                    "https://wa.me/$digits"
                } else {
                    trimmed
                }
            }
            else -> normalizeUrl(trimmed)
        }
    }
}
