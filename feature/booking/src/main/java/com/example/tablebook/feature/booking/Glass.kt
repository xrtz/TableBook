package com.example.tablebook.feature.booking

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.tablebook.domain.booking.ReservationStatus

private class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

private val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun GlassScaffold(content: @Composable (PaddingValues) -> Unit) {
    val layer = rememberGraphicsLayer()
    val backdrop = remember(layer) { Backdrop(layer) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { backdrop.origin = it.positionInRoot() }) {
        Spacer(Modifier.matchParentSize().drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }.drawWithCache {
            val w = size.width
            val h = size.height
            val base = Brush.linearGradient(listOf(Color(0xFF411C2D), Color(0xFF24141F), Color(0xFF121C28)),
                Offset.Zero, Offset(w, h))
            val blush = Brush.radialGradient(listOf(Color(0xFF9F4860), Color.Transparent),
                Offset(w * .93f, h * .09f), w * .89f)
            val cool = Brush.radialGradient(listOf(Color(0xFF476476), Color.Transparent),
                Offset(w * .15f, h * .88f), w * .76f)
            val fold = Path().apply {
                moveTo(w * 1.1f, -h * .14f)
                cubicTo(w * .36f, h * .12f, w * 1.15f, h * .27f, w * .55f, h * .53f)
                cubicTo(w * .19f, h * .69f, -w * .20f, h * .58f, -w * .1f, h * .94f)
                lineTo(-w * .1f, h * 1.1f)
                lineTo(w * 1.2f, h * 1.1f)
                lineTo(w * 1.2f, -h * .14f)
                close()
            }
            val silk = Brush.linearGradient(listOf(Color(0x40583243), Color(0x78662944), Color(0x503E5869)),
                Offset(w, 0f), Offset(0f, h))
            val glint = Brush.verticalGradient(listOf(Color(0xA0FFC7BE), Color(0x20E5AEBA), Color(0x907EBBCD)))
            val reflection = Brush.radialGradient(listOf(Color(0x55FFB6B0), Color.Transparent),
                Offset(w * .86f, h * .17f), w * .48f)
            onDrawBehind {
                drawRect(base)
                drawRect(blush)
                drawRect(cool)
                drawPath(fold, silk)
                drawPath(fold, glint, alpha = .13f, style = Stroke(16.dp.toPx()))
                drawPath(fold, glint, alpha = .22f, style = Stroke(5.dp.toPx()))
                drawPath(fold, glint, style = Stroke(1.dp.toPx()))
                drawRect(reflection)
            }
        })
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface, content = content)
        }
    }
}

@Composable
fun Modifier.glassSurface(shape: Shape = RoundedCornerShape(22.dp)): Modifier {
    val backdrop = LocalBackdrop.current
    var position by remember { mutableStateOf(Offset.Zero) }
    val rim = remember {
        Brush.linearGradient(0f to Color(0x8FFFF4EC), .28f to Color(0x34FFFFFF),
            .68f to Color(0x0FFFFFFF), 1f to Color(0x54C8DAE7))
    }
    return this.clip(shape).onGloballyPositioned { position = it.positionInRoot() }
        .drawWithCache {
            val frost = Brush.linearGradient(0f to Color(0x54FFE6E3), .42f to Color(0x1CE7D7DE),
                1f to Color(0x14BAC8D4), end = Offset(size.width, size.height))
            val reflection = Brush.radialGradient(listOf(Color(0x22FFF6F0), Color.Transparent),
                Offset(size.width * .15f, -size.height * .35f), size.width * .54f)
            onDrawBehind {
                if (backdrop != null) {
                    // Sample the shared backdrop slightly magnified, like a shallow convex lens.
                    val offset = backdrop.origin - position
                    scale(1.09f, pivot = center) {
                        translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                    }
                }
                drawRect(frost)
                drawRect(reflection)
            }
        }.border(1.dp, rim, shape)
}

@Composable
fun BrandBar(enabled: Boolean, onLogout: () -> Unit, admin: Boolean = false) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(27.dp)) {
            val ring = Brush.linearGradient(listOf(Color.White, Color(0x88FFC0BE), Color(0xFFDEA4A4)))
            val diameter = size.width * .72f
            drawOval(ring, Offset(0f, size.height * .16f), Size(diameter, diameter), style = Stroke(1.6.dp.toPx()))
            drawOval(ring, Offset(size.width - diameter, size.height * .16f), Size(diameter, diameter), style = Stroke(1.6.dp.toPx()))
        }
        Text(stringResource(R.string.booking_title), style = MaterialTheme.typography.titleLarge)
        if (admin) Text(stringResource(R.string.admin_role), Modifier.background(Color.White.copy(alpha = .09f), CircleShape)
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
        modifier = Modifier.clip(CircleShape)
            .then(if (enabled) Modifier.background(pearl).border(1.dp, pearlRim, CircleShape) else Modifier),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onPrimary),
    ) { Text(text) }
}

@Composable
fun GlassTabs(first: String, second: String, secondSelected: Boolean, enabled: Boolean, select: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).glassSurface(CircleShape)
        .selectableGroup().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(first, second).forEachIndexed { index, label ->
            val selected = secondSelected == (index == 1)
            val light by animateFloatAsState(if (selected) 1f else 0f, label = "tab-light")
            Box(Modifier.weight(1f).clip(CircleShape).background(pearl, alpha = light)
                .selectable(selected, enabled = enabled, role = Role.Tab) { if (!selected) select(index == 1) }
                .heightIn(min = 44.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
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
    Row(Modifier.background(Color(0x600E1018), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(Modifier.size(6.dp).background(color, CircleShape))
        Text(stringResource(status.message()), style = MaterialTheme.typography.labelMedium, color = color)
    }
}
