package com.katzkore.vkard.ui.screens

import android.os.Build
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.katzkore.vkard.domain.model.AppThemeMode
import com.katzkore.vkard.domain.model.AvatarShape
import com.katzkore.vkard.domain.model.CardFontStyle
import com.katzkore.vkard.domain.model.CardLayoutStyle
import com.katzkore.vkard.domain.model.CardPattern
import com.katzkore.vkard.domain.model.CardPreset
import com.katzkore.vkard.domain.model.QrLogoMode
import com.katzkore.vkard.domain.model.QrModuleStyle
import com.katzkore.vkard.ui.components.AppCreditFooter
import com.katzkore.vkard.ui.components.BusinessCardView
import com.katzkore.vkard.ui.components.ColorPickerDialog
import com.katzkore.vkard.ui.viewmodel.VKardUiState
import com.katzkore.vkard.ui.viewmodel.VKardViewModel

private enum class ColorTarget(val label: String) {
    PRIMARY("Primary Background"),
    SECONDARY("Secondary Gradient"),
    ACCENT("Accent & Icons"),
    TEXT("Card Text")
}

/**
 * Rich live-preview visual customization studio for card themes, layouts, colors, and typography.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    state: VKardUiState,
    viewModel: VKardViewModel,
    modifier: Modifier = Modifier
) {
    val theme = state.themeConfig
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isPreviewFlipped by rememberSaveable { mutableStateOf(false) }
    var activeColorTarget by remember { mutableStateOf<ColorTarget?>(null) }

    val tabs = listOf("Presets", "Layout", "Colors", "Style")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Card Studio",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = viewModel::resetThemeToDefault) {
                Text("Reset")
            }
        }

        // Pinned live card preview
        BusinessCardView(
            profile = state.profile,
            theme = theme,
            qrPayload = state.qrVCardPayload,
            isFlipped = isPreviewFlipped,
            onFlipToggle = { isPreviewFlipped = !isPreviewFlipped }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.clip(RoundedCornerShape(14.dp))
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> PresetsTab(
                    activePreset = theme.preset,
                    onSelectPreset = viewModel::applyPreset
                )
                1 -> LayoutTab(state = state, viewModel = viewModel)
                2 -> ColorsTab(
                    state = state,
                    viewModel = viewModel,
                    onPickColor = { target -> activeColorTarget = target }
                )
                3 -> StyleTab(state = state, viewModel = viewModel)
            }
            AppCreditFooter()
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    val editingTarget = activeColorTarget
    if (editingTarget != null) {
        val currentHex = when (editingTarget) {
            ColorTarget.PRIMARY -> theme.primaryColorHex
            ColorTarget.SECONDARY -> theme.secondaryColorHex
            ColorTarget.ACCENT -> theme.accentColorHex
            ColorTarget.TEXT -> theme.textColorHex
        }
        ColorPickerDialog(
            title = editingTarget.label,
            initialHex = currentHex,
            onDismiss = { activeColorTarget = null },
            onConfirm = { chosenHex ->
                viewModel.updateTheme { current ->
                    when (editingTarget) {
                        ColorTarget.PRIMARY -> current.copy(primaryColorHex = chosenHex)
                        ColorTarget.SECONDARY -> current.copy(secondaryColorHex = chosenHex)
                        ColorTarget.ACCENT -> current.copy(accentColorHex = chosenHex)
                        ColorTarget.TEXT -> current.copy(textColorHex = chosenHex)
                    }
                }
                activeColorTarget = null
            }
        )
    }
}

@Composable
private fun PresetsTab(
    activePreset: CardPreset,
    onSelectPreset: (CardPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Curated Card Themes",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        CardPreset.entries.forEach { preset ->
            val selected = preset == activePreset
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (selected) 0.9f else 0.45f
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 1.6.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectPreset(preset) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.primaryHex), Color(preset.secondaryHex))
                                    )
                                )
                                .border(
                                    1.5.dp,
                                    Color(preset.accentHex),
                                    RoundedCornerShape(10.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${preset.layout.displayName} · ${preset.pattern.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(preset.accentHex))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutTab(
    state: VKardUiState,
    viewModel: VKardViewModel
) {
    val theme = state.themeConfig
    StudioPanel {
        Text("Card Layout Template", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardLayoutStyle.entries.forEach { layout ->
                FilterChip(
                    selected = theme.layoutStyle == layout,
                    onClick = { viewModel.setLayout(layout) },
                    label = { Text(layout.displayName) }
                )
            }
        }

        Text("Avatar Shape", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AvatarShape.entries.forEach { shape ->
                FilterChip(
                    selected = theme.avatarShape == shape,
                    onClick = { viewModel.setAvatarShape(shape) },
                    label = { Text(shape.displayName) }
                )
            }
        }

        Text("Corner Radius (${theme.cornerRadiusDp.toInt()} dp)", fontWeight = FontWeight.Bold)
        Slider(
            value = theme.cornerRadiusDp,
            onValueChange = { r -> viewModel.updateTheme { it.copy(cornerRadiusDp = r) } },
            valueRange = 8f..36f
        )

        OutlinedTextField(
            value = theme.tagline,
            onValueChange = { tag -> viewModel.updateTheme { it.copy(tagline = tag) } },
            label = { Text("Card Tagline") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        StudioSwitch("Glowing Accent Border", theme.showBorderGlow) { checked ->
            viewModel.updateTheme { it.copy(showBorderGlow = checked) }
        }
        StudioSwitch("Show NFC Wave Icon", theme.showNfcWaveBadge) { checked ->
            viewModel.updateTheme { it.copy(showNfcWaveBadge = checked) }
        }
        StudioSwitch("Show Brand Logo Badge", theme.showCompanyBadge) { checked ->
            viewModel.updateTheme { it.copy(showCompanyBadge = checked) }
        }
    }
}

@Composable
private fun ColorsTab(
    state: VKardUiState,
    viewModel: VKardViewModel,
    onPickColor: (ColorTarget) -> Unit
) {
    val theme = state.themeConfig
    StudioPanel {
        Text("Card Color Palette", fontWeight = FontWeight.Bold)
        ColorSwatchRow("Primary Background", theme.primaryColorHex) {
            onPickColor(ColorTarget.PRIMARY)
        }
        ColorSwatchRow("Secondary Gradient", theme.secondaryColorHex) {
            onPickColor(ColorTarget.SECONDARY)
        }
        ColorSwatchRow("Accent & Icons", theme.accentColorHex) {
            onPickColor(ColorTarget.ACCENT)
        }
        ColorSwatchRow("Text Color", theme.textColorHex) {
            onPickColor(ColorTarget.TEXT)
        }

        Text(
            text = "Gradient Angle (${theme.gradientAngleDeg.toInt()}°)",
            fontWeight = FontWeight.Bold
        )
        Slider(
            value = theme.gradientAngleDeg,
            onValueChange = { deg -> viewModel.updateTheme { it.copy(gradientAngleDeg = deg) } },
            valueRange = 0f..360f
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleTab(
    state: VKardUiState,
    viewModel: VKardViewModel
) {
    val theme = state.themeConfig
    StudioPanel {
        Text("Surface Pattern", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardPattern.entries.forEach { pattern ->
                FilterChip(
                    selected = theme.pattern == pattern,
                    onClick = { viewModel.setPattern(pattern) },
                    label = { Text(pattern.displayName) }
                )
            }
        }

        if (theme.pattern != CardPattern.NONE) {
            Text(
                text = "Pattern Intensity (${(theme.patternIntensity * 100).toInt()}%)",
                fontWeight = FontWeight.Bold
            )
            Slider(
                value = theme.patternIntensity,
                onValueChange = { intensity ->
                    viewModel.updateTheme { it.copy(patternIntensity = intensity) }
                },
                valueRange = 0.05f..0.5f
            )
        }

        Text("Card Typography", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardFontStyle.entries.forEach { font ->
                FilterChip(
                    selected = theme.fontStyle == font,
                    onClick = { viewModel.setFontStyle(font) },
                    label = { Text(font.displayName) }
                )
            }
        }

        Text("App Appearance", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = theme.appThemeMode == mode,
                    onClick = { viewModel.setAppThemeMode(mode) },
                    label = { Text(mode.displayName) }
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            StudioSwitch("Material You Dynamic App Colors", theme.dynamicSystemColors) { checked ->
                viewModel.updateTheme { it.copy(dynamicSystemColors = checked) }
            }
        }
    }

    StudioPanel {
        Text("QR Code Style", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QrModuleStyle.entries.forEach { style ->
                FilterChip(
                    selected = theme.qrModuleStyle == style,
                    onClick = { viewModel.updateTheme { it.copy(qrModuleStyle = style) } },
                    label = { Text(style.displayName) }
                )
            }
        }

        Text("QR Center Logo", fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QrLogoMode.entries.forEach { mode ->
                FilterChip(
                    selected = theme.qrLogoMode == mode,
                    onClick = { viewModel.updateTheme { it.copy(qrLogoMode = mode) } },
                    label = { Text(mode.displayName) }
                )
            }
        }

        StudioSwitch("Gradient QR Colors", theme.qrGradientEnabled) { checked ->
            viewModel.updateTheme { it.copy(qrGradientEnabled = checked) }
        }
    }
}

@Composable
private fun StudioPanel(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    colorHex: Long,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "#%06X".format(colorHex and 0xFFFFFFL),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(colorHex))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun StudioSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
