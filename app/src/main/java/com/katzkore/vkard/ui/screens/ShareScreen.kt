package com.katzkore.vkard.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.katzkore.vkard.R
import com.katzkore.vkard.nfc.NfcAvailability
import com.katzkore.vkard.ui.components.AppCreditFooter
import com.katzkore.vkard.ui.components.BusinessCardView
import com.katzkore.vkard.ui.viewmodel.VKardUiState

/**
 * Primary NFC tap-to-share screen with interactive flip card, QR fallback, and .vcf export.
 */
@Composable
fun ShareScreen(
    state: VKardUiState,
    onShareVcf: () -> Unit,
    onExportVcfBackup: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFlipped by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.vkard_logo),
                    contentDescription = "V-Kard Logo",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "V-Kard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "NFC Digital Business Card",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${state.nfcPayloadByteSize} B NFC",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Interactive Card Preview (Front = Styled Card, Back = QR Fallback)
        BusinessCardView(
            profile = state.profile,
            theme = state.themeConfig,
            qrPayload = state.qrVCardPayload,
            isFlipped = isFlipped,
            onFlipToggle = { isFlipped = !isFlipped }
        )

        // NFC HCE Status Card
        NfcStatusBanner(
            availability = state.nfcAvailability,
            tapCount = state.tapCount,
            hasShareableData = state.profile.hasShareableData(),
            onOpenNfcSettings = {
                context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            }
        )

        // Quick Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { isFlipped = !isFlipped },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isFlipped) "Show Card" else "QR Code")
            }

            FilledTonalButton(
                onClick = onShareVcf,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share .VCF")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExportVcfBackup,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Backup")
            }

            OutlinedButton(
                onClick = onOpenCustomize,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Customize Style")
            }
        }

        // Shared Fields Summary
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Included in Tap & QR",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val p = state.profile
                val vis = p.visibility
                SummaryRow("Name", p.displayFullName())
                if (vis.showTitle && p.title.isNotBlank()) {
                    SummaryRow("Role", p.title)
                }
                if (vis.showCompany && p.company.isNotBlank()) {
                    SummaryRow("Company", p.company)
                }
                if (vis.showPhones) {
                    p.phones.filter { it.enabled && it.number.isNotBlank() }.forEach { phone ->
                        SummaryRow(phone.type.displayLabel, phone.number)
                    }
                }
                if (vis.showEmails) {
                    p.emails.filter { it.enabled && it.address.isNotBlank() }.forEach { email ->
                        SummaryRow("${email.type.displayLabel} Email", email.address)
                    }
                }
                if (vis.showWebsite && p.website.isNotBlank()) {
                    SummaryRow("Website", p.website)
                }
                if (vis.showAddress && p.address.isNotEmpty()) {
                    val addressStr = listOf(p.address.city, p.address.state, p.address.country)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    if (addressStr.isNotBlank()) {
                        SummaryRow("Location", addressStr)
                    }
                }
                if (vis.showBirthday && p.birthday.isNotBlank()) {
                    SummaryRow("Birthday", p.birthday)
                }
                if (vis.showSocials) {
                    p.socials.nonEmptyEntries().forEach { (label, value) ->
                        SummaryRow(label, value)
                    }
                }
                if (vis.showNote && p.note.isNotBlank()) {
                    SummaryRow("Bio", p.note)
                }
            }
        }

        AppCreditFooter()
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun NfcStatusBanner(
    availability: NfcAvailability,
    tapCount: Int,
    hasShareableData: Boolean,
    onOpenNfcSettings: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "nfcPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val containerColor = when (availability) {
        NfcAvailability.READY -> MaterialTheme.colorScheme.primaryContainer
        NfcAvailability.DISABLED -> MaterialTheme.colorScheme.errorContainer
        NfcAvailability.NO_HCE_HARDWARE -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .scale(if (availability == NfcAvailability.READY) pulseScale else 1f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (availability) {
                            NfcAvailability.READY -> Icons.Rounded.Contactless
                            NfcAvailability.DISABLED -> Icons.Rounded.WarningAmber
                            NfcAvailability.NO_HCE_HARDWARE -> Icons.Rounded.Info
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (availability) {
                            NfcAvailability.READY -> "NFC Tap Ready (Host Card Emulation)"
                            NfcAvailability.DISABLED -> "NFC Is Turned Off"
                            NfcAvailability.NO_HCE_HARDWARE -> "QR & .VCF Sharing Active"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (availability) {
                            NfcAvailability.READY ->
                                "Hold the back of your unlocked phone against another phone to beam your vCard instantly."
                            NfcAvailability.DISABLED ->
                                "Enable NFC in system settings to share on tap, or flip the card for QR."
                            NfcAvailability.NO_HCE_HARDWARE ->
                                "This device has no NFC HCE hardware. Tap the card above for instant QR sharing."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (availability == NfcAvailability.DISABLED) {
                OutlinedButton(
                    onClick = onOpenNfcSettings,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open NFC Settings")
                }
            }

            AnimatedVisibility(visible = tapCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Shared $tapCount time(s) this session",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!hasShareableData) {
                Text(
                    text = "Tip: Add your name, phone, or email in Edit Info so recipients save complete contact details.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
