package com.katzkore.vkard.domain.model

import kotlinx.serialization.Serializable

/**
 * Available card visual layout templates.
 */
@Serializable
enum class CardLayoutStyle(val displayName: String) {
    CLASSIC("Classic"),
    MINIMAL("Minimal"),
    SPLIT_BANNER("Split Banner"),
    EXECUTIVE("Executive"),
    GLASS_CARD("Glass Card")
}

/**
 * Decorative subtle pattern rendered across the business card surface.
 */
@Serializable
enum class CardPattern(val displayName: String) {
    NONE("None"),
    DOTS("Dots"),
    GRID("Grid"),
    WAVES("Waves"),
    CIRCUIT("NFC Arcs")
}

/**
 * Font family pairing options for card typography.
 */
@Serializable
enum class CardFontStyle(val displayName: String) {
    SANS("Modern Sans"),
    SERIF("Editorial Serif"),
    MONO("Tech Mono"),
    ROUNDED("Soft Rounded")
}

/**
 * Avatar container shape on the card.
 */
@Serializable
enum class AvatarShape(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Square")
}

/**
 * Overall application theme preference.
 */
@Serializable
enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

/**
 * Module geometry used when rendering the vCard QR code.
 */
@Serializable
enum class QrModuleStyle(val displayName: String) {
    SQUARE("Classic"),
    ROUNDED("Rounded"),
    DOTS("Dots")
}

/**
 * Center emblem mode displayed inside the vCard QR code.
 */
@Serializable
enum class QrLogoMode(val displayName: String) {
    AUTO("Auto Logo"),
    VKARD("V-Kard Icon")
}

/**
 * Curated built-in card theme presets.
 */
@Serializable
enum class CardPreset(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val textHex: Long,
    val pattern: CardPattern,
    val layout: CardLayoutStyle
) {
    OBSIDIAN(
        displayName = "Obsidian Pro",
        primaryHex = 0xFF0E132B,
        secondaryHex = 0xFF1F1647,
        accentHex = 0xFF22D3EE,
        textHex = 0xFFF8FAFC,
        pattern = CardPattern.CIRCUIT,
        layout = CardLayoutStyle.CLASSIC
    ),
    AURORA(
        displayName = "Aurora Cyan",
        primaryHex = 0xFF0F2027,
        secondaryHex = 0xFF2C5364,
        accentHex = 0xFF5EEAD4,
        textHex = 0xFFF0FDFA,
        pattern = CardPattern.WAVES,
        layout = CardLayoutStyle.GLASS_CARD
    ),
    INDIGO(
        displayName = "Midnight Indigo",
        primaryHex = 0xFF1E1B4B,
        secondaryHex = 0xFF4C1D95,
        accentHex = 0xFFA78BFA,
        textHex = 0xFFF5F3FF,
        pattern = CardPattern.DOTS,
        layout = CardLayoutStyle.EXECUTIVE
    ),
    EMERALD(
        displayName = "Emerald Slate",
        primaryHex = 0xFF064E3B,
        secondaryHex = 0xFF0F172A,
        accentHex = 0xFF34D399,
        textHex = 0xFFECFDF5,
        pattern = CardPattern.GRID,
        layout = CardLayoutStyle.SPLIT_BANNER
    ),
    SUNSET(
        displayName = "Sunset Amber",
        primaryHex = 0xFF451A03,
        secondaryHex = 0xFF9A3412,
        accentHex = 0xFFFBBF24,
        textHex = 0xFFFFFBEB,
        pattern = CardPattern.WAVES,
        layout = CardLayoutStyle.CLASSIC
    ),
    PAPER(
        displayName = "Paper Light",
        primaryHex = 0xFFF8FAFC,
        secondaryHex = 0xFFE2E8F0,
        accentHex = 0xFF2563EB,
        textHex = 0xFF0F172A,
        pattern = CardPattern.DOTS,
        layout = CardLayoutStyle.MINIMAL
    ),
    CYBER(
        displayName = "Cyber Pulse",
        primaryHex = 0xFF180A2B,
        secondaryHex = 0xFF0B2239,
        accentHex = 0xFFF43F5E,
        textHex = 0xFFFDF2F8,
        pattern = CardPattern.CIRCUIT,
        layout = CardLayoutStyle.GLASS_CARD
    )
}

/**
 * Full visual customization configuration for the user's card and app chrome.
 */
@Serializable
data class CardThemeConfig(
    val preset: CardPreset = CardPreset.OBSIDIAN,
    val layoutStyle: CardLayoutStyle = CardLayoutStyle.CLASSIC,
    val primaryColorHex: Long = CardPreset.OBSIDIAN.primaryHex,
    val secondaryColorHex: Long = CardPreset.OBSIDIAN.secondaryHex,
    val accentColorHex: Long = CardPreset.OBSIDIAN.accentHex,
    val textColorHex: Long = CardPreset.OBSIDIAN.textHex,
    val gradientAngleDeg: Float = 135f,
    val pattern: CardPattern = CardPattern.CIRCUIT,
    val patternIntensity: Float = 0.22f,
    val fontStyle: CardFontStyle = CardFontStyle.SANS,
    val cornerRadiusDp: Float = 26f,
    val showBorderGlow: Boolean = true,
    val avatarShape: AvatarShape = AvatarShape.CIRCLE,
    val showCompanyBadge: Boolean = true,
    val showNfcWaveBadge: Boolean = true,
    val tagline: String = "TAP TO CONNECT",
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,
    val dynamicSystemColors: Boolean = false,
    val qrModuleStyle: QrModuleStyle = QrModuleStyle.ROUNDED,
    val qrGradientEnabled: Boolean = true,
    val qrLogoMode: QrLogoMode = QrLogoMode.VKARD
) {
    /**
     * Returns a copy updated with all visual defaults of the chosen [CardPreset].
     */
    fun applyPreset(target: CardPreset): CardThemeConfig {
        return copy(
            preset = target,
            layoutStyle = target.layout,
            primaryColorHex = target.primaryHex,
            secondaryColorHex = target.secondaryHex,
            accentColorHex = target.accentHex,
            textColorHex = target.textHex,
            pattern = target.pattern
        )
    }
}
