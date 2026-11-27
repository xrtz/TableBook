package com.example.tablebook.feature.booking.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.tablebook.domain.booking.model.ReservationStatus
import com.example.tablebook.feature.booking.presentation.ui.message
import com.example.tablebook.feature.booking.R

@Composable
fun BrandBar(enabled: Boolean, onLogout: () -> Unit, admin: Boolean = false) {
    Row(Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(27.dp)) {
            val ring = Brush.linearGradient(listOf(Color.White, Color(0x88FFC0BE), Color(0xFFDEA4A4)))
            val diameter = size.width * .72f
            drawOval(ring, Offset(0f, size.height * .16f), Size(diameter, diameter), style = Stroke(1.6.dp.toPx()))
            drawOval(ring, Offset(size.width - diameter, size.height * .16f), Size(diameter, diameter), style = Stroke(1.6.dp.toPx()))
        }
        Text(stringResource(R.string.booking_title), style = MaterialTheme.typography.titleLarge)
        if (admin) Text(stringResource(R.string.admin_role), Modifier
            .background(Color.White.copy(alpha = .09f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onLogout, enabled = enabled) { Text(stringResource(R.string.booking_logout)) }
    }
}

private val pearl = Brush.linearGradient(listOf(Color(0xFFFFEEEB), Color(0xFFF3BFCA), Color(0xFFD9BFD6)))
private val pearlRim = Brush.verticalGradient(listOf(Color.White.copy(alpha = .88f), Color.White.copy(alpha = .18f)))

@Composable
fun GlassAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier
            .clip(CircleShape)
            .then(if (enabled) Modifier
                .background(pearl)
                .border(1.dp, pearlRim, CircleShape) else Modifier),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onPrimary),
    ) { Text(text) }
}

@Composable
fun GlassTabs(first: String, second: String, secondSelected: Boolean, enabled: Boolean, select: (Boolean) -> Unit) {
    Row(Modifier
        .fillMaxWidth()
        .padding(vertical = 6.dp)
        .glassSurface(CircleShape)
        .selectableGroup()
        .padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(first, second).forEachIndexed { index, label ->
                val selected = secondSelected == (index == 1)
                val light by animateFloatAsState(if (selected) 1f else 0f, label = "tab-light")
                Box(Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(pearl, alpha = light)
                    .selectable(selected, enabled = enabled, role = Role.Tab) { if (!selected) select(index == 1) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
            }
        }
}

@Composable
fun StatusPill(status: ReservationStatus) {
    val color = when (status) {
        ReservationStatus.CONFIRMED -> Color(0xFFB7ECD8)
        ReservationStatus.SEATED -> Color(0xFFCDDFFF)
        ReservationStatus.COMPLETED -> Color(0xFFE1D5E5)
        ReservationStatus.CANCELLED -> Color(0xFFFFBABE)
    }
    Row(Modifier
        .background(Color(0x600E1018), CircleShape)
        .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(Modifier
            .size(6.dp)
            .background(color, CircleShape))
        Text(stringResource(status.message()), style = MaterialTheme.typography.labelMedium, color = color)
    }
}
