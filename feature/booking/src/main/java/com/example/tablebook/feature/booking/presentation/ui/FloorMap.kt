package com.example.tablebook.feature.booking.presentation.ui

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tablebook.domain.booking.model.FloorPlan
import com.example.tablebook.domain.booking.model.FloorTable
import com.example.tablebook.domain.booking.model.TableShape
import com.example.tablebook.feature.booking.R

@Composable
fun FloorMap(plan: FloorPlan, available: Set<Long>, guests: Int, selection: Long?, enabled: Boolean, select: (FloorTable) -> Unit) {
    FloorMapContent(plan, available, guests, selection, enabled, admin = false, select)
}

@Composable
fun AdminFloorMap(plan: FloorPlan, selection: Long?, enabled: Boolean, select: (FloorTable) -> Unit) {
    FloorMapContent(plan, emptySet(), 0, selection, enabled, admin = true, select)
}

@Composable
private fun FloorMapContent(
    plan: FloorPlan, available: Set<Long>, guests: Int, selection: Long?, enabled: Boolean,
    admin: Boolean, select: (FloorTable) -> Unit,
) {
    var scale by remember(plan.tables, plan.width, plan.height) {
        mutableFloatStateOf(1f)
    }
    var translation by remember(plan.tables, plan.width, plan.height) {
        mutableStateOf(Offset.Zero)
    }
    val frame = RoundedCornerShape(24.dp)
    val palette = MaterialTheme.colorScheme
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT && plan.width > plan.height
    val ratio = if (portrait) (plan.height.toFloat() / plan.width).coerceAtLeast(.98f) else plan.width.toFloat() / plan.height
    Box(
        Modifier
            .fillMaxWidth()
            .clip(frame)
            .border(1.dp, Brush.linearGradient(listOf(Color(0xA0FFE4DE), Color(0x32FFFFFF), Color(0x6699BBCA))), frame)
            .pointerInput(plan) {
                detectTransformGestures { center, pan, zoom, _ ->
                    val target = (scale * zoom).coerceIn(1f, 3f)
                    val midpoint = Offset(size.width / 2f, size.height / 2f)
                    val anchor = center - midpoint
                    val proposed = anchor - (anchor - translation) * (target / scale) + pan
                    val maxX = midpoint.x * (target - 1f)
                    val maxY = midpoint.y * (target - 1f)
                    translation = Offset(proposed.x.coerceIn(-maxX, maxX), proposed.y.coerceIn(-maxY, maxY))
                    scale = target
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = translation.x
                    translationY = translation.y
                },
        ) {
            Image(painterResource(R.drawable.evening_floor), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
            Column {
                BoxWithConstraints(Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .clip(frame)) {
                        val columns = if (portrait) plan.height else plan.width
                        val rows = if (portrait) plan.width else plan.height
                        val floorHeight = maxHeight * .84f
                        val horizontalUnit = maxWidth / columns.toFloat()
                        val verticalUnit = floorHeight / rows.toFloat()
                        val sizeUnit = minOf(horizontalUnit, verticalUnit)
                        val top = maxHeight * .13f
                        for (table in plan.tables) {
                            val diameter = (sizeUnit * table.size.toFloat()).coerceAtLeast(54.dp)
                            val x = if (portrait) plan.height - table.y else table.x
                            val y = if (portrait) table.x else table.y
                            TableTile(
                                table, table.table.id in available, table.table.id == selection, guests, enabled, admin,
                                Modifier
                                    .offset(horizontalUnit * x.toFloat() - diameter / 2, top + verticalUnit * y.toFloat() - diameter / 2)
                                    .size(diameter),
                            ) { select(table) }
                        }
                    }
                EntranceArea()
            }
        }
        if (scale > 1f) {
            TextButton(
                onClick = { scale = 1f; translation = Offset.Zero },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(palette.surface, RoundedCornerShape(bottomStart = 16.dp)),
            ) { Text(stringResource(R.string.booking_reset_zoom)) }
        }
    }
}

@Composable
private fun EntranceArea() {
    val palette = MaterialTheme.colorScheme
    val wood = Brush.verticalGradient(listOf(Color(0xFF704534), Color(0xFF41271F)))
    val desk = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    Row(Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.booking_reception_desk),
                Modifier
                    .background(wood, desk)
                    .border(1.dp, Color(0xFFC89561), desk)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = Color.White)
        }
        Text(stringResource(R.string.booking_entrance),
            modifier = Modifier
                .background(palette.surface.copy(alpha = .9f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun TableTile(table: FloorTable, available: Boolean, selected: Boolean, guests: Int, enabled: Boolean,
    admin: Boolean, modifier: Modifier, select: () -> Unit) {
    val canFit = guests <= table.table.capacity
    val state = when {
        selected -> R.string.booking_table_selected
        admin -> R.string.admin_filter_table
        !canFit -> R.string.booking_wrong_capacity
        available -> R.string.booking_table_free
        else -> R.string.booking_table_unavailable
    }
    val chairs = pluralStringResource(R.plurals.booking_guests, table.table.capacity, table.table.capacity)
    val label = stringResource(R.string.booking_table_accessibility, table.label, chairs)
    val description = stringResource(state)
    val usable = admin || (canFit && available)
    val candlelight = Color(0xFFFFC8CD)
    val light by animateFloatAsState(if (selected) 1f else 0f, label = "candle-light")
    val rim = if (usable) Color(0xFFE4BAB3) else Color(0xFFC2AAB4)
    val fill by animateColorAsState(
        when {
            selected -> Color(0xFF975464)
            usable -> Color(0xFF61434C)
            else -> Color(0xFF39353E)
        },
        label = "table-fill",
    )
    val emphasis by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.55f), label = "table-selection")
    val chairProgress by animateFloatAsState(
        if (canFit) guests.coerceAtMost(12).toFloat() else 0f,
        label = "table-chairs",
    )
    val shape = if (table.shape == TableShape.ROUND) CircleShape else RoundedCornerShape(9.dp)
    val interaction = remember(table.table.id) { MutableInteractionSource() }
    Box(
        modifier
            .graphicsLayer { scaleX = emphasis; scaleY = emphasis }
            .semantics {
                contentDescription = label
                stateDescription = description
            }
            .clickable(interactionSource = interaction, indication = null,
                enabled = enabled && usable, role = Role.Button, onClick = select),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val side = size.minDimension
            if (light > 0f) {
                val halo = Brush.radialGradient(listOf(candlelight.copy(alpha = .40f * light), Color.Transparent),
                    center, side * .50f)
                drawCircle(halo, side * .50f)
            }
            val count = table.table.capacity.coerceAtMost(12)
            for (index in 0 until count) {
                val angle = index * 360f / count
                rotate(angle, center) {
                    val weight = (chairProgress - index).coerceIn(0f, 1f)
                    val leather = lerp(Color(0xFF5E3941), Color(0xFFB78581), weight)
                    val cushion = Brush.verticalGradient(listOf(lerp(leather, Color.White, .18f), leather, lerp(leather, Color.Black, .35f)),
                        startY = side * .04f, endY = side * .23f)
                    drawRoundRect(cushion, Offset(center.x - side * .115f, side * .04f),
                        Size(side * .23f, side * .19f), CornerRadius(side * .05f))
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize(.74f)
                .clip(shape)
                .background(Brush.linearGradient(listOf(lerp(fill, Color.White, .33f), fill.copy(alpha = .91f), lerp(fill, Color.Black, .19f))), shape)
                .border(if (selected) 2.dp else 1.dp, if (selected) candlelight else rim, shape)
                .indication(interaction, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val side = size.minDimension
                val lamp = Offset(center.x, side * .22f)
                if (usable) {
                    val radius = side * (.16f + light * .24f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB3C0).copy(alpha = .22f + light * .38f),
                        Color.Transparent), lamp, radius), radius, lamp)
                    drawCircle(Color(0xFFD8A4AD), side * .055f, lamp)
                    drawCircle(Color(0xFFFFE8E9), side * .027f, lamp)
                } else {
                    val lock = Offset(center.x, side * .79f)
                    val r = side * .052f
                    drawArc(color = rim, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                        topLeft = lock - Offset(r, r * 1.7f), size = Size(2 * r, 2 * r), style = Stroke(1.dp.toPx()))
                    drawRoundRect(rim, lock - Offset(r * 1.45f, r * .75f), Size(2.9f * r, 2.2f * r), CornerRadius(r * .35f))
                }
                if (selected) {
                    val start = Offset(side * .42f, side * .80f)
                    val bend = start + Offset(side * .055f, side * .05f)
                    drawLine(Color.White, start, bend, 1.6.dp.toPx(), StrokeCap.Round)
                    drawLine(Color.White, bend, bend + Offset(side * .10f, -side * .10f), 1.6.dp.toPx(), StrokeCap.Round)
                }
            }
            Text(table.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}
