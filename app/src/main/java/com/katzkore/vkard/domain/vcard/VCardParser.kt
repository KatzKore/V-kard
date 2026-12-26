package com.katzkore.vkard.domain.vcard

import com.katzkore.vkard.domain.model.AddressEntry
import com.katzkore.vkard.domain.model.EmailEntry
import com.katzkore.vkard.domain.model.EmailType
import com.katzkore.vkard.domain.model.NameParts
import com.katzkore.vkard.domain.model.PhoneEntry
import com.katzkore.vkard.domain.model.PhoneType
import com.katzkore.vkard.domain.model.SocialLinks
import com.katzkore.vkard.domain.model.VCardProfile

/**
 * Parses standard `.vcf` (vCard 2.1/3.0/4.0) text into a [VCardProfile].
 */
object VCardParser {

    /**
     * Parses the first vCard block found in [rawText].
     */
    fun parse(rawText: String, baseProfile: VCardProfile = VCardProfile()): VCardProfile {
        val unfolded = unfoldLines(rawText)
        var name = NameParts()
        var fullNameFallback = ""
        var title = ""
        var company = ""
        var department = ""
        val phones = mutableListOf<PhoneEntry>()
        val emails = mutableListOf<EmailEntry>()
        var website = ""
        var address = AddressEntry()
        var birthday = ""
        var note = ""
        var socials = SocialLinks()

        var insideCard = false
        for (line in unfolded) {
            val trimmed = line.trim()
            if (trimmed.equals("BEGIN:VCARD", ignoreCase = true)) {
                insideCard = true
                continue
            }
            if (trimmed.equals("END:VCARD", ignoreCase = true)) {
                if (insideCard) {
                    break
                }
            }
            if (!insideCard && !trimmed.contains(":")) {
                continue
            }

            val colonIdx = trimmed.indexOf(':')
            if (colonIdx <= 0) {
                continue
            }
            val rawProp = trimmed.substring(0, colonIdx)
            val rawVal = trimmed.substring(colonIdx + 1)
            val propSegments = rawProp.split(';')
            val propName = propSegments.first().uppercase()
            val paramsUpper = propSegments.drop(1).map { it.uppercase() }

            when (propName) {
                "FN" -> fullNameFallback = unescapeValue(rawVal)
                "N" -> {
                    val parts = splitEscapedSemicolon(rawVal)
                    name = name.copy(
                        lastName = parts.getOrNull(0)?.let(::unescapeValue).orEmpty(),
                        firstName = parts.getOrNull(1)?.let(::unescapeValue).orEmpty(),
                        middleName = parts.getOrNull(2)?.let(::unescapeValue).orEmpty(),
                        prefix = parts.getOrNull(3)?.let(::unescapeValue).orEmpty(),
                        suffix = parts.getOrNull(4)?.let(::unescapeValue).orEmpty()
                    )
                }
                "NICKNAME" -> name = name.copy(nickname = unescapeValue(rawVal))
                "TITLE" -> title = unescapeValue(rawVal)
                "ORG" -> {
                    val orgParts = splitEscapedSemicolon(rawVal)
                    company = orgParts.getOrNull(0)?.let(::unescapeValue).orEmpty()
                    department = orgParts.getOrNull(1)?.let(::unescapeValue).orEmpty()
                }
                "TEL" -> {
                    val number = unescapeValue(rawVal).trim()
                    if (number.isNotEmpty()) {
                        val type = detectPhoneType(paramsUpper)
                        phones.add(
                            PhoneEntry(
                                id = "p${phones.size + 1}",
                                type = type,
                                number = number
                            )
                        )
                    }
                }
                "EMAIL" -> {
                    val email = unescapeValue(rawVal).trim()
                    if (email.isNotEmpty()) {
                        val type = detectEmailType(paramsUpper)
                        emails.add(
                            EmailEntry(
                                id = "e${emails.size + 1}",
                                type = type,
                                address = email
                            )
                        )
                    }
                }
                "URL" -> {
                    val url = rawVal.trim()
                    val typeParam = paramsUpper.firstOrNull { it.startsWith("TYPE=") }
                        ?.removePrefix("TYPE=")
                        ?.lowercase()
                    if (typeParam != null && typeParam != "work" && typeParam != "home") {
                        socials = applySocialField(socials, typeParam, url)
                    } else if (website.isBlank()) {
                        website = url
                    }
                }
                "X-SOCIALPROFILE" -> {
                    val typeParam = paramsUpper.firstOrNull { it.startsWith("TYPE=") }
                        ?.removePrefix("TYPE=")
                        ?.lowercase()
                        .orEmpty()
                    socials = applySocialField(socials, typeParam, rawVal.trim())
                }
                "ADR" -> {
                    val adrParts = splitEscapedSemicolon(rawVal)
                    address = AddressEntry(
                        street = adrParts.getOrNull(2)?.let(::unescapeValue).orEmpty(),
                        city = adrParts.getOrNull(3)?.let(::unescapeValue).orEmpty(),
                        state = adrParts.getOrNull(4)?.let(::unescapeValue).orEmpty(),
                        postalCode = adrParts.getOrNull(5)?.let(::unescapeValue).orEmpty(),
                        country = adrParts.getOrNull(6)?.let(::unescapeValue).orEmpty()
                    )
                }
                "BDAY" -> {
                    val rawBday = unescapeValue(rawVal)
                    birthday = try {
                        val sdfIn = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                        val sdfOut = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
                        val date = sdfIn.parse(rawBday)
                        if (date != null) sdfOut.format(date) else rawBday
                    } catch (_: Exception) {
                        rawBday
                    }
                }
                "NOTE" -> note = unescapeValue(rawVal)
            }
        }

        if (name.firstName.isBlank() && name.lastName.isBlank() && fullNameFallback.isNotBlank()) {
            val tokens = fullNameFallback.trim().split(Regex("\\s+"))
            if (tokens.size == 1) {
                name = name.copy(firstName = tokens[0])
            } else if (tokens.size >= 2) {
                name = name.copy(
                    firstName = tokens.first(),
                    lastName = tokens.drop(1).joinToString(" ")
                )
            }
        }

        return baseProfile.copy(
            name = name,
            title = title,
            company = company,
            department = department,
            phones = if (phones.isNotEmpty()) {
                phones
            } else {
                listOf(PhoneEntry(id = "p1", type = PhoneType.MOBILE, number = ""))
            },
            emails = if (emails.isNotEmpty()) {
                emails
            } else {
                listOf(EmailEntry(id = "e1", type = EmailType.WORK, address = ""))
            },
            website = website,
            address = address,
            birthday = birthday,
            note = note,
            socials = socials
        )
    }

    /**
     * Reverses RFC 2426 escaping sequences.
     */
    fun unescapeValue(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                val next = raw[i + 1]
                when (next) {
                    'n', 'N' -> sb.append('\n')
                    '\\' -> sb.append('\\')
                    ';' -> sb.append(';')
                    ',' -> sb.append(',')
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    private fun unfoldLines(raw: String): List<String> {
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val rawLines = normalized.split('\n')
        val result = mutableListOf<String>()
        for (line in rawLines) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && result.isNotEmpty()) {
                val lastIdx = result.lastIndex
                result[lastIdx] = result[lastIdx] + line.substring(1)
            } else {
                result.add(line)
            }
        }
        return result
    }

    private fun splitEscapedSemicolon(raw: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (ch in raw) {
            if (escaped) {
                current.append('\\').append(ch)
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == ';') {
                parts.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
        }
        parts.add(current.toString())
        return parts
    }

    private fun detectPhoneType(params: List<String>): PhoneType {
        val joined = params.joinToString(",")
        return when {
            joined.contains("CELL") || joined.contains("MOBILE") -> PhoneType.MOBILE
            joined.contains("WORK") -> PhoneType.WORK
            joined.contains("HOME") -> PhoneType.HOME
            else -> PhoneType.OTHER
        }
    }

    private fun detectEmailType(params: List<String>): EmailType {
        val joined = params.joinToString(",")
        return when {
            joined.contains("WORK") -> EmailType.WORK
            joined.contains("HOME") -> EmailType.PERSONAL
            else -> EmailType.OTHER
        }
    }

    private fun applySocialField(current: SocialLinks, key: String, value: String): SocialLinks {
        return when (key) {
            "linkedin" -> current.copy(linkedin = value)
            "github" -> current.copy(github = value)
            "x", "twitter" -> current.copy(xTwitter = value)
            "instagram" -> current.copy(instagram = value)
            "whatsapp" -> current.copy(whatsapp = value)
            else -> if (current.customUrl.isBlank()) {
                current.copy(customLabel = key.replaceFirstChar { it.uppercase() }, customUrl = value)
            } else {
                current
            }
        }
    }
}
