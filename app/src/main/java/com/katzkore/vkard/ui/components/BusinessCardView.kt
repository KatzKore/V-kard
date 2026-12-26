package com.katzkore.vkard.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.katzkore.vkard.R
import com.katzkore.vkard.domain.model.AvatarShape
import com.katzkore.vkard.domain.model.CardFontStyle
import com.katzkore.vkard.domain.model.CardLayoutStyle
import com.katzkore.vkard.domain.model.CardPattern
import com.katzkore.vkard.domain.model.CardThemeConfig
import com.katzkore.vkard.domain.model.QrLogoMode
import com.katzkore.vkard.domain.model.VCardProfile
import com.katzkore.vkard.ui.QrCodeBitmapGenerator
import com.katzkore.vkard.ui.theme.toFontFamily
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive, customizable digital business card supporting 5 layout styles,
 * procedural background patterns, custom fonts, and smooth 3D flip to QR fallback.
 */
@Composable
fun BusinessCardView(
    profile: VCardProfile,
    theme: CardThemeConfig,
    qrPayload: String,
    isFlipped: Boolean,
    onFlipToggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "cardFlip"
    )

    val cardAspectRatio by animateFloatAsState(
        targetValue = if (isFlipped) 0.64f else 1.56f,
        animationSpec = tween(durationMillis = 480),
        label = "aspectRatio"
    )

    val cornerShape = RoundedCornerShape(theme.cornerRadiusDp.dp)
    val primaryColor = Color(theme.primaryColorHex)
    val secondaryColor = Color(theme.secondaryColorHex)
    val accentColor = Color(theme.accentColorHex)
    val textColor = Color(theme.textColorHex)
    val fontFamily = theme.fontStyle.toFontFamily()
    val letterSpacing = if (theme.fontStyle == CardFontStyle.ROUNDED) 0.4.sp else 0.sp

    val avatarBitmap = rememberLocalImage(profile.avatarPath)
    val companyLogoBitmap = rememberLocalImage(profile.companyLogoPath)

    val borderModifier = if (theme.showBorderGlow) {
        Modifier.border(
            width = 1.4.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.75f),
                    textColor.copy(alpha = 0.22f),
                    accentColor.copy(alpha = 0.45f)
                )
            ),
            shape = cornerShape
        )
    } else {
        Modifier.border(
            width = 1.dp,
            color = textColor.copy(alpha = 0.14f),
            shape = cornerShape
        )
    }

    val clickableModifier = if (onFlipToggle != null) {
        Modifier.clickable(onClick = onFlipToggle)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(cardAspectRatio)
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = 14f * density
            }
            .shadow(
                elevation = 18.dp,
                shape = cornerShape,
                ambientColor = accentColor.copy(alpha = 0.35f),
                spotColor = primaryColor.copy(alpha = 0.55f)
            )
            .clip(cornerShape)
            .then(borderModifier)
            .then(clickableModifier)
    ) {
        if (rotationY <= 90f) {
            CardFrontFace(
                profile = profile,
                theme = theme,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                avatarBitmap = avatarBitmap,
                companyLogoBitmap = companyLogoBitmap
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.rotationY = 180f }
            ) {
                CardBackQrFace(
                    profile = profile,
                    theme = theme,
                    qrPayload = qrPayload,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    accentColor = accentColor,
                    textColor = textColor,
                    fontFamily = fontFamily,
                    angleDeg = theme.gradientAngleDeg
                )
            }
        }
    }
}

@Composable
private fun CardFrontFace(
    profile: VCardProfile,
    theme: CardThemeConfig,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    letterSpacing: androidx.compose.ui.unit.TextUnit,
    avatarBitmap: ImageBitmap?,
    companyLogoBitmap: ImageBitmap?
) {
    val gradientBrush = angledGradientBrush(
        colors = listOf(primaryColor, secondaryColor),
        angleDeg = theme.gradientAngleDeg
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
    ) {
        // Decorative pattern canvas
        if (theme.pattern != CardPattern.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCardPattern(
                    pattern = theme.pattern,
                    color = accentColor.copy(alpha = theme.patternIntensity.coerceIn(0.04f, 0.55f))
                )
            }
        }

        // Glass sheen overlay when GLASS_CARD is active
        if (theme.layoutStyle == CardLayoutStyle.GLASS_CARD) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.03f),
                                Color.Black.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
        }

        when (theme.layoutStyle) {
            CardLayoutStyle.SPLIT_BANNER -> SplitBannerLayout(
                profile = profile,
                theme = theme,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                avatarBitmap = avatarBitmap,
                companyLogoBitmap = companyLogoBitmap
            )
            CardLayoutStyle.MINIMAL -> MinimalLayout(
                profile = profile,
                theme = theme,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                avatarBitmap = avatarBitmap
            )
            CardLayoutStyle.EXECUTIVE -> ExecutiveLayout(
                profile = profile,
                theme = theme,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                avatarBitmap = avatarBitmap,
                companyLogoBitmap = companyLogoBitmap
            )
            CardLayoutStyle.CLASSIC,
            CardLayoutStyle.GLASS_CARD -> ClassicOrGlassLayout(
                profile = profile,
                theme = theme,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily,
                letterSpacing = letterSpacing,
                avatarBitmap = avatarBitmap,
                companyLogoBitmap = companyLogoBitmap
            )
        }
    }
}

@Composable
private fun ClassicOrGlassLayout(
    profile: VCardProfile,
    theme: CardThemeConfig,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    letterSpacing: androidx.compose.ui.unit.TextUnit,
    avatarBitmap: ImageBitmap?,
    companyLogoBitmap: ImageBitmap?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AvatarBadge(
                    initials = profile.initials(),
                    bitmap = avatarBitmap,
                    shape = theme.avatarShape.toComposeShape(),
                    accentColor = accentColor,
                    textColor = textColor,
                    size = 54.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayFullName(),
                        color = textColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        letterSpacing = letterSpacing,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.visibility.showTitle && profile.title.isNotBlank()) {
                        Text(
                            text = profile.title,
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (profile.visibility.showCompany && profile.company.isNotBlank()) {
                        Text(
                            text = profile.company,
                            color = textColor.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            TopRightBadges(
                theme = theme,
                companyLogoBitmap = companyLogoBitmap,
                accentColor = accentColor,
                textColor = textColor
            )
        }

        ContactPreviewFooter(
            profile = profile,
            theme = theme,
            accentColor = accentColor,
            textColor = textColor,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun SplitBannerLayout(
    profile: VCardProfile,
    theme: CardThemeConfig,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    letterSpacing: androidx.compose.ui.unit.TextUnit,
    avatarBitmap: ImageBitmap?,
    companyLogoBitmap: ImageBitmap?
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left vertical accent rail
        Column(
            modifier = Modifier
                .width(104.dp)
                .fillMaxSize()
                .background(accentColor.copy(alpha = 0.16f))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AvatarBadge(
                initials = profile.initials(),
                bitmap = avatarBitmap,
                shape = theme.avatarShape.toComposeShape(),
                accentColor = accentColor,
                textColor = textColor,
                size = 58.dp
            )

            if (theme.showNfcWaveBadge) {
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = "NFC Ready",
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayFullName(),
                        color = textColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        letterSpacing = letterSpacing,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.visibility.showTitle && profile.title.isNotBlank()) {
                        Text(
                            text = profile.title,
                            color = accentColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (profile.visibility.showCompany && profile.company.isNotBlank()) {
                        Text(
                            text = profile.company,
                            color = textColor.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (theme.showCompanyBadge && companyLogoBitmap != null) {
                    Image(
                        bitmap = companyLogoBitmap,
                        contentDescription = "Brand Logo",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            ContactPreviewFooter(
                profile = profile,
                theme = theme,
                accentColor = accentColor,
                textColor = textColor,
                fontFamily = fontFamily
            )
        }
    }
}

@Composable
private fun MinimalLayout(
    profile: VCardProfile,
    theme: CardThemeConfig,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    letterSpacing: androidx.compose.ui.unit.TextUnit,
    avatarBitmap: ImageBitmap?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (theme.tagline.isNotBlank()) {
                Text(
                    text = theme.tagline.uppercase(),
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    fontFamily = fontFamily
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }
            if (theme.showNfcWaveBadge) {
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = "NFC Ready",
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (avatarBitmap != null) {
                AvatarBadge(
                    initials = profile.initials(),
                    bitmap = avatarBitmap,
                    shape = theme.avatarShape.toComposeShape(),
                    accentColor = accentColor,
                    textColor = textColor,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = profile.displayFullName(),
                    color = textColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    letterSpacing = letterSpacing,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(
                    profile.title.takeIf { profile.visibility.showTitle && it.isNotBlank() },
                    profile.company.takeIf { profile.visibility.showCompany && it.isNotBlank() }
                ).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = textColor.copy(alpha = 0.78f),
                        fontSize = 12.5.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ContactPreviewFooter(
            profile = profile,
            theme = theme,
            accentColor = accentColor,
            textColor = textColor,
            fontFamily = fontFamily,
            compact = true
        )
    }
}

@Composable
private fun ExecutiveLayout(
    profile: VCardProfile,
    theme: CardThemeConfig,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    letterSpacing: androidx.compose.ui.unit.TextUnit,
    avatarBitmap: ImageBitmap?,
    companyLogoBitmap: ImageBitmap?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (theme.showCompanyBadge && companyLogoBitmap != null) {
                    Image(
                        bitmap = companyLogoBitmap,
                        contentDescription = "Company Logo",
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (profile.visibility.showCompany && profile.company.isNotBlank()) {
                    Text(
                        text = profile.company.uppercase(),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (theme.showNfcWaveBadge) {
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = "NFC Ready",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayFullName(),
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    letterSpacing = letterSpacing,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile.visibility.showTitle && profile.title.isNotBlank()) {
                    Text(
                        text = profile.title,
                        color = textColor.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            AvatarBadge(
                initials = profile.initials(),
                bitmap = avatarBitmap,
                shape = theme.avatarShape.toComposeShape(),
                accentColor = accentColor,
                textColor = textColor,
                size = 52.dp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(accentColor.copy(alpha = 0.35f))
        )

        ContactPreviewFooter(
            profile = profile,
            theme = theme,
            accentColor = accentColor,
            textColor = textColor,
            fontFamily = fontFamily,
            compact = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactPreviewFooter(
    profile: VCardProfile,
    theme: CardThemeConfig,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    compact: Boolean = false
) {
    val firstPhone = if (profile.visibility.showPhones) {
        profile.phones.firstOrNull { it.enabled && it.number.isNotBlank() }?.number
    } else {
        null
    }
    val firstEmail = if (profile.visibility.showEmails) {
        profile.emails.firstOrNull { it.enabled && it.address.isNotBlank() }?.address
    } else {
        null
    }
    val website = if (profile.visibility.showWebsite && profile.website.isNotBlank()) {
        profile.website.removePrefix("https://").removePrefix("http://")
    } else {
        null
    }
    val locationLabel = if (profile.visibility.showAddress && profile.address.isNotEmpty()) {
        listOf(profile.address.city, profile.address.state, profile.address.country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .takeIf { it.isNotBlank() }
    } else {
        null
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (firstPhone != null) {
                CardMetaChip(Icons.Rounded.Phone, firstPhone, accentColor, textColor, fontFamily)
            }
            if (firstEmail != null) {
                CardMetaChip(Icons.Rounded.Email, firstEmail, accentColor, textColor, fontFamily)
            }
            if (website != null) {
                CardMetaChip(Icons.Rounded.Language, website, accentColor, textColor, fontFamily)
            }
            if (!compact && locationLabel != null) {
                CardMetaChip(Icons.Rounded.LocationOn, locationLabel, accentColor, textColor, fontFamily)
            }
        }

        if (!compact && theme.tagline.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = theme.tagline.uppercase(),
                    color = accentColor.copy(alpha = 0.9f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = "Flip for QR",
                    tint = textColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CardMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = textColor.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontFamily = fontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TopRightBadges(
    theme: CardThemeConfig,
    companyLogoBitmap: ImageBitmap?,
    accentColor: Color,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (theme.showCompanyBadge && companyLogoBitmap != null) {
            Image(
                bitmap = companyLogoBitmap,
                contentDescription = "Company Logo",
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, textColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        }
        if (theme.showNfcWaveBadge) {
            Icon(
                imageVector = Icons.Rounded.Contactless,
                contentDescription = "NFC Ready",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun AvatarBadge(
    initials: String,
    bitmap: ImageBitmap?,
    shape: Shape,
    accentColor: Color,
    textColor: Color,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.2f))
            .border(1.5.dp, accentColor.copy(alpha = 0.8f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Profile Photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = initials,
                color = textColor,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CardBackQrFace(
    profile: VCardProfile,
    theme: CardThemeConfig,
    qrPayload: String,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    textColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    angleDeg: Float
) {
    val centerLogoBitmap = rememberQrCenterLogo(
        mode = theme.qrLogoMode,
        companyLogoPath = profile.companyLogoPath,
        avatarPath = profile.avatarPath
    )

    val qrBitmap = remember(
        qrPayload,
        theme.qrModuleStyle,
        theme.qrGradientEnabled,
        primaryColor,
        accentColor,
        centerLogoBitmap
    ) {
        QrCodeBitmapGenerator.generate(
            content = qrPayload,
            sizePx = 640,
            moduleStyle = theme.qrModuleStyle,
            gradientEnabled = theme.qrGradientEnabled,
            gradientStartColor = primaryColor.toArgb(),
            gradientEndColor = accentColor.toArgb(),
            centerLogo = centerLogoBitmap
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(angledGradientBrush(listOf(secondaryColor, primaryColor), angleDeg))
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCAN TO CONNECT",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        fontFamily = fontFamily
                    )
                }

                Text(
                    text = profile.displayFullName(),
                    color = textColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "vCard QR Code",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Scan with any camera to instantly save this contact.",
                    color = textColor.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = fontFamily,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Tap anywhere to flip",
                        color = textColor.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private fun AvatarShape.toComposeShape(): Shape {
    return when (this) {
        AvatarShape.CIRCLE -> CircleShape
        AvatarShape.SQUIRCLE -> RoundedCornerShape(30)
        AvatarShape.ROUNDED_SQUARE -> RoundedCornerShape(14)
    }
}

private fun angledGradientBrush(colors: List<Color>, angleDeg: Float): Brush {
    val rad = angleDeg * (PI / 180.0)
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    return Brush.linearGradient(
        colors = colors,
        start = Offset(if (dx >= 0) 0f else 1200f, if (dy >= 0) 0f else 800f),
        end = Offset(if (dx >= 0) 1200f * dx + 200f else 0f, if (dy >= 0) 800f * dy + 200f else 0f)
    )
}

private fun DrawScope.drawCardPattern(pattern: CardPattern, color: Color) {
    when (pattern) {
        CardPattern.NONE -> Unit
        CardPattern.DOTS -> {
            val step = 28.dp.toPx()
            val radius = 1.6.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(color = color, radius = radius, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        CardPattern.GRID -> {
            val step = 32.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        CardPattern.WAVES -> {
            val stroke = Stroke(width = 1.6.dp.toPx())
            for (band in 0..4) {
                val baseY = size.height * (0.25f + band * 0.16f)
                val path = Path().apply {
                    moveTo(0f, baseY)
                    cubicTo(
                        size.width * 0.3f,
                        baseY - 36f,
                        size.width * 0.7f,
                        baseY + 36f,
                        size.width,
                        baseY - 12f
                    )
                }
                drawPath(path = path, color = color, style = stroke)
            }
        }
        CardPattern.CIRCUIT -> {
            val center = Offset(size.width * 0.92f, size.height * 0.14f)
            val stroke = Stroke(width = 2.dp.toPx())
            for (i in 1..5) {
                drawCircle(
                    color = color,
                    radius = (34f * i).dp.toPx(),
                    center = center,
                    style = stroke
                )
            }
        }
    }
}

@Composable
private fun rememberQrCenterLogo(
    mode: QrLogoMode,
    companyLogoPath: String?,
    avatarPath: String?
): Bitmap? {
    val context = LocalContext.current
    return remember(mode, companyLogoPath, avatarPath) {
        when (mode) {
            QrLogoMode.VKARD -> {
                runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.vkard_logo)
                }.getOrNull()
            }
            QrLogoMode.AUTO -> {
                val chosenPath = listOf(companyLogoPath, avatarPath)
                    .firstOrNull { !it.isNullOrBlank() && File(it).exists() }
                if (chosenPath != null) {
                    runCatching { BitmapFactory.decodeFile(chosenPath) }.getOrNull()
                } else {
                    runCatching {
                        BitmapFactory.decodeResource(context.resources, R.drawable.vkard_logo)
                    }.getOrNull()
                }
            }
        }
    }
}

@Composable
private fun rememberLocalImage(path: String?): ImageBitmap? {
    return remember(path) {
        if (path.isNullOrBlank()) {
            null
        } else {
            val file = File(path)
            if (file.exists()) {
                runCatching {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        }
    }
}
