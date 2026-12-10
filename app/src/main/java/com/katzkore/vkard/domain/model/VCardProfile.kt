package com.katzkore.vkard.domain.model

import kotlinx.serialization.Serializable

/**
 * Supported phone number classifications for vCard export.
 */
@Serializable
enum class PhoneType(val vcardType: String, val displayLabel: String) {
    MOBILE("CELL", "Mobile"),
    WORK("WORK", "Work"),
    HOME("HOME", "Home"),
    OTHER("VOICE", "Other")
}

/**
 * Supported email classifications for vCard export.
 */
@Serializable
enum class EmailType(val vcardType: String, val displayLabel: String) {
    WORK("WORK", "Work"),
    PERSONAL("HOME", "Personal"),
    OTHER("INTERNET", "Other")
}

/**
 * Structured name components matching vCard 3.0 `N` and `FN` properties.
 */
@Serializable
data class NameParts(
    val prefix: String = "",
    val firstName: String = "",
    val middleName: String = "",
    val lastName: String = "",
    val suffix: String = "",
    val nickname: String = ""
)

/**
 * Single phone entry on the user's vCard.
 */
@Serializable
data class PhoneEntry(
    val id: String,
    val type: PhoneType = PhoneType.MOBILE,
    val number: String = "",
    val enabled: Boolean = true
)

/**
 * Single email entry on the user's vCard.
 */
@Serializable
data class EmailEntry(
    val id: String,
    val type: EmailType = EmailType.WORK,
    val address: String = "",
    val enabled: Boolean = true
)

/**
 * Structured postal address matching vCard 3.0 `ADR`.
 */
@Serializable
data class AddressEntry(
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = ""
) {
    fun isNotEmpty(): Boolean {
        return street.isNotBlank() ||
            city.isNotBlank() ||
            state.isNotBlank() ||
            postalCode.isNotBlank() ||
            country.isNotBlank()
    }
}

/**
 * Social and messaging handles attached to the digital card.
 */
@Serializable
data class SocialLinks(
    val linkedin: String = "",
    val github: String = "",
    val xTwitter: String = "",
    val instagram: String = "",
    val whatsapp: String = "",
    val customLabel: String = "",
    val customUrl: String = ""
) {
    fun nonEmptyEntries(): List<Pair<String, String>> {
        val items = mutableListOf<Pair<String, String>>()
        if (linkedin.isNotBlank()) {
            items.add("LinkedIn" to linkedin.trim())
        }
        if (github.isNotBlank()) {
            items.add("GitHub" to github.trim())
        }
        if (xTwitter.isNotBlank()) {
            items.add("X" to xTwitter.trim())
        }
        if (instagram.isNotBlank()) {
            items.add("Instagram" to instagram.trim())
        }
        if (whatsapp.isNotBlank()) {
            items.add("WhatsApp" to whatsapp.trim())
        }
        if (customUrl.isNotBlank()) {
            val label = if (customLabel.isNotBlank()) {
                customLabel.trim()
            } else {
                "Link"
            }
            items.add(label to customUrl.trim())
        }
        return items
    }
}

/**
 * Per-field visibility switches controlling what is included in NFC taps and QR codes.
 */
@Serializable
data class FieldVisibility(
    val showTitle: Boolean = true,
    val showCompany: Boolean = true,
    val showDepartment: Boolean = true,
    val showPhones: Boolean = true,
    val showEmails: Boolean = true,
    val showWebsite: Boolean = true,
    val showAddress: Boolean = true,
    val showBirthday: Boolean = false,
    val showNote: Boolean = true,
    val showSocials: Boolean = true,
    val includePhotoOverNfc: Boolean = true
)

/**
 * Complete single-user digital business card profile.
 */
@Serializable
data class VCardProfile(
    val name: NameParts = NameParts(
        firstName = "ItzmeK"
    ),
    val title: String = "Product Designer",
    val company: String = "KatzKore Studio",
    val department: String = "Design Systems",
    val phones: List<PhoneEntry> = listOf(
        PhoneEntry(id = "p1", type = PhoneType.MOBILE, number = "+91 98765 43210")
    ),
    val emails: List<EmailEntry> = listOf(
        EmailEntry(id = "e1", type = EmailType.WORK, address = "itzmek@katzkore.dev")
    ),
    val website: String = "https://katzkore.dev",
    val address: AddressEntry = AddressEntry(
        state = "Tamil Nadu",
        country = "India"
    ),
    val birthday: String = "",
    val note: String = "Tap phones to connect instantly — zero paper, instant contact share.",
    val socials: SocialLinks = SocialLinks(
        linkedin = "https://linkedin.com/in/itzmek",
        github = "https://github.com/katzkore"
    ),
    val avatarPath: String? = null,
    val avatarNfcBase64: String? = null,
    val companyLogoPath: String? = null,
    val visibility: FieldVisibility = FieldVisibility()
) {
    /**
     * Returns formatted full name for card display and vCard `FN`.
     */
    fun displayFullName(): String {
        val parts = listOf(
            name.prefix.trim(),
            name.firstName.trim(),
            name.middleName.trim(),
            name.lastName.trim(),
            name.suffix.trim()
        ).filter { it.isNotEmpty() }

        if (parts.isNotEmpty()) {
            return parts.joinToString(" ")
        }
        if (name.nickname.isNotBlank()) {
            return name.nickname.trim()
        }
        if (company.isNotBlank()) {
            return company.trim()
        }
        return "Unnamed Card"
    }

    /**
     * Returns up to two uppercase initials for avatar placeholders.
     */
    fun initials(): String {
        val first = name.firstName.trim().firstOrNull()
        val last = name.lastName.trim().firstOrNull()
        val raw = buildString {
            if (first != null) {
                append(first.uppercaseChar())
            }
            if (last != null) {
                append(last.uppercaseChar())
            }
        }
        if (raw.isNotEmpty()) {
            return raw
        }
        val fallback = displayFullName().firstOrNull()?.uppercaseChar()
        return fallback?.toString() ?: "V"
    }

    /**
     * Verifies whether enough contact information exists to share a meaningful vCard.
     */
    fun hasShareableData(): Boolean {
        val hasName = name.firstName.isNotBlank() ||
            name.lastName.isNotBlank() ||
            name.nickname.isNotBlank()
        val hasPhone = phones.any { it.enabled && it.number.isNotBlank() }
        val hasEmail = emails.any { it.enabled && it.address.isNotBlank() }
        return hasName || hasPhone || hasEmail || company.isNotBlank()
    }
}
