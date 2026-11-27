package com.example.tablebook.feature.booking.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.tablebook.feature.booking.R
import com.example.tablebook.feature.booking.ui.glass.glassSurface
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingFilters(start: LocalDateTime, guests: Int, busy: Boolean, changeTime: (LocalDateTime) -> Unit, changeGuests: (Int) -> Unit) {
    var picker by rememberSaveable {
        mutableStateOf<Picker?>(null)
    }
    var guestMenu by rememberSaveable {
        mutableStateOf(false)
    }
    Box(Modifier
        .fillMaxWidth()
        .glassSurface()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                VisitField(stringResource(R.string.booking_filter_date), shortDateFormat.format(start),
                    Modifier.weight(1.4f), !busy) { picker = Picker.DATE }
                VerticalDivider(Modifier.height(28.dp))
                Box(Modifier.weight(1f)) {
                    VisitField(stringResource(R.string.booking_filter_guests), guests.toString(),
                        Modifier.fillMaxWidth(), !busy) { guestMenu = true }
                    DropdownMenu(expanded = guestMenu, onDismissRequest = { guestMenu = false }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { changeGuests(guests - 1) }, enabled = !busy && guests > 1) {
                                Text(stringResource(R.string.booking_fewer))
                            }
                            AnimatedContent(guests, label = "booking-guests") {
                                Text(pluralStringResource(R.plurals.booking_guests, it, it))
                            }
                            TextButton(onClick = { changeGuests(guests + 1) }, enabled = !busy && guests < 99) {
                                Text(stringResource(R.string.booking_more))
                            }
                        }
                    }
                }
                VerticalDivider(Modifier.height(28.dp))
                VisitField(stringResource(R.string.booking_filter_time), timeFormat.format(start),
                    Modifier.weight(1f), !busy) { picker = Picker.TIME }
            }
        }
    when (picker) {
        Picker.DATE -> {
            val calendar = rememberDatePickerState(
                initialSelectedDateMillis = start.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = { picker = null },
                confirmButton = {
                    TextButton(onClick = {
                        calendar.selectedDateMillis?.let {
                            changeTime(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L)).atTime(start.toLocalTime()))
                        }
                        picker = null
                    }) { Text(stringResource(R.string.booking_apply)) }
                },
            ) { DatePicker(calendar) }
        }
        Picker.TIME -> {
            val clock = rememberTimePickerState(start.hour, start.minute, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picker = null },
                title = { Text(stringResource(R.string.booking_pick_time)) },
                text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(clock) } },
                confirmButton = {
                    TextButton(onClick = {
                        changeTime(start.toLocalDate().atTime(LocalTime.of(clock.hour, clock.minute)))
                        picker = null
                    }) { Text(stringResource(R.string.booking_apply)) }
                },
            )
        }
        null -> Unit
    }
}

@Composable
private fun VisitField(label: String, value: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 56.dp)
        .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        AnimatedContent(value, label = "visit-field") {
            Text(it, style = MaterialTheme.typography.titleMedium,
                color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = .38f))
        }
    }
}

private enum class Picker { DATE, TIME }
