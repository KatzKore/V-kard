package com.katzkore.vkard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val QUICK_SWATCHES = listOf(
    0xFF0E132B, 0xFF1F1647, 0xFF0F172A, 0xFF1E293B,
    0xFF064E3B, 0xFF0F2027, 0xFF3B0764, 0xFF451A03,
    0xFF22D3EE, 0xFF38BDF8, 0xFFA78BFA, 0xFF34D399,
    0xFFFBBF24, 0xFFF43F5E, 0xFFF8FAFC, 0xFF0F172A
)

/**
 * Interactive color picker dialog offering curated swatches and RGB fine-tuning.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    initialHex: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var red by remember(initialHex) {
        mutableFloatStateOf(((initialHex shr 16) and 0xFF).toFloat())
    }
    var green by remember(initialHex) {
        mutableFloatStateOf(((initialHex shr 8) and 0xFF).toFloat())
    }
    var blue by remember(initialHex) {
        mutableFloatStateOf((initialHex and 0xFF).toFloat())
    }

    val currentColor = Color(
        red = red.toInt() / 255f,
        green = green.toInt() / 255f,
        blue = blue.toInt() / 255f
    )
    val packedHex = 0xFF000000L or
        (red.toLong() shl 16) or
        (green.toLong() shl 8) or
        blue.toLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(currentColor)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val hexLabel = "#%06X".format(packedHex and 0xFFFFFFL)
                    val labelColor = if ((red * 0.299f + green * 0.587f + blue * 0.114f) > 150f) {
                        Color.Black
                    } else {
                        Color.White
                    }
                    Text(
                        text = hexLabel,
                        color = labelColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_SWATCHES.forEach { swatchHex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatchHex))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    CircleShape
                                )
                                .clickable {
                                    red = ((swatchHex shr 16) and 0xFF).toFloat()
                                    green = ((swatchHex shr 8) and 0xFF).toFloat()
                                    blue = (swatchHex and 0xFF).toFloat()
                                }
                        )
                    }
                }

                ChannelSlider("R", red, Color(0xFFEF4444)) { red = it }
                ChannelSlider("G", green, Color(0xFF10B981)) { green = it }
                ChannelSlider("B", blue, Color(0xFF3B82F6)) { blue = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(packedHex) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ChannelSlider(
    label: String,
    value: Float,
    tint: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 8.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.toInt().toString(),
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
