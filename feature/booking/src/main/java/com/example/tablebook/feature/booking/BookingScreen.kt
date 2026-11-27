package com.example.tablebook.feature.booking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tablebook.domain.booking.BookingError
import com.example.tablebook.domain.booking.CreateReservationResult
import com.example.tablebook.domain.booking.OwnedReservation
import com.example.tablebook.domain.booking.ReservationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun BookingScreen(model: BookingViewModel, logoutBusy: Boolean, logoutError: Boolean, onLogout: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy = state.working || logoutBusy
    BackHandler(enabled = state.showReservations) { model.showReservations(false) }
    GlassScaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)) {
            BrandBar(!busy, onLogout)
            if (state.loading || busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val error = if (logoutError) R.string.booking_connection
                else state.bookingError?.message() ?: state.creationFailure?.message()
            error?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                val past = !state.showReservations && (state.bookingError == BookingError.INVALID_START ||
                    state.creationFailure == CreateReservationResult.Failure.INVALID_START_TIME)
                TextButton(
                    onClick = if (past) model::chooseNextTime else model::refresh,
                    enabled = !busy && !state.loading,
                ) {
                    Text(stringResource(if (past) R.string.booking_next_time else R.string.booking_refresh))
                }
            }
            if (state.showReservations) {
                Box(Modifier.weight(1f)) { Reservations(state, busy, model::cancelReservation, model::refresh) }
            } else {
                FloorContent(model, state, busy)
            }
            GlassTabs(stringResource(R.string.booking_floor), stringResource(R.string.booking_mine),
                state.showReservations, !busy, model::showReservations)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.FloorContent(model: BookingViewModel, state: BookingState, busy: Boolean) {
    val hall = state.hall
    val plan = state.plan
    if (hall == null || plan == null) {
        Box(Modifier.weight(1f)) {
            if (!state.loading && state.bookingError == null) Text(stringResource(R.string.booking_no_halls))
        }
        return
    }
    val start = state.start.atZone(hall.zone).toLocalDateTime()
    val available = plan.tables.filter { it.table.id in state.available }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.booking_floor), style = MaterialTheme.typography.headlineLarge)
                if (state.halls.size == 1) Text(hall.name, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (state.halls.size > 1) item {
            Box {
                var hallsOpen by remember { mutableStateOf(false) }
                TextButton(onClick = { hallsOpen = true }, enabled = !busy) { Text(hall.name) }
                DropdownMenu(expanded = hallsOpen, onDismissRequest = { hallsOpen = false }) {
                    state.halls.forEach { option ->
                        DropdownMenuItem(text = { Text(option.name) }, onClick = {
                            hallsOpen = false
                            model.chooseHall(option)
                        })
                    }
                }
            }
        }
        item {
            BookingFilters(start, state.guests, busy, model::chooseTime, model::chooseGuests)
        }
        state.confirmed?.let { reservation ->
            item {
                Box(Modifier.fillMaxWidth().glassSurface()) {
                    val label = plan.tables.firstOrNull { it.table.id == reservation.tableId }?.label
                        ?: reservation.tableId.toString()
                    Text(
                        stringResource(R.string.booking_success, label,
                            timeFormat.format(reservation.startsAt.atZone(hall.zone)),
                            timeFormat.format(reservation.endsAt.atZone(hall.zone))),
                        Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        item {
            FloorMap(plan, state.available, state.guests, state.selected?.table?.id, !busy && !state.loading, model::select)
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.booking_available_tables), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.booking_free_count, available.size, plan.tables.size),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (available.isEmpty() && !state.loading && state.bookingError == null) {
                Text(stringResource(R.string.booking_no_tables))
            }
        }
        if (available.isNotEmpty()) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(available, key = { it.table.id }) { table ->
                    FilterChip(
                        selected = table.table.id == state.selected?.table?.id,
                        onClick = { model.select(table) },
                        enabled = !busy && !state.loading,
                        label = { Text(stringResource(R.string.booking_table_number, table.label)) },
                        shape = CircleShape,
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = .10f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
    }
    val selected = state.selected
    BackHandler(enabled = selected != null) { model.select(null) }
    AnimatedVisibility(visible = selected != null) {
        if (selected != null) Box(Modifier.fillMaxWidth().glassSurface()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.booking_table_number, selected.label), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.booking_interval, timeFormat.format(start),
                        timeFormat.format(state.start.plusSeconds(7200).atZone(hall.zone))),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassAction(stringResource(R.string.booking_confirm), !busy && !state.loading, model::confirm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingFilters(start: LocalDateTime, guests: Int, busy: Boolean, changeTime: (LocalDateTime) -> Unit, changeGuests: (Int) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var guestMenu by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().glassSurface()) {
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
    Column(modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        AnimatedContent(value, label = "visit-field") {
            Text(it, style = MaterialTheme.typography.titleMedium,
                color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = .38f))
        }
    }
}

@Composable
private fun Reservations(state: BookingState, busy: Boolean, cancel: (Long) -> Unit, refresh: () -> Unit) {
    var pending by remember(state.showReservations) { mutableStateOf<OwnedReservation?>(null) }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.booking_mine), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                TextButton(onClick = refresh, enabled = !busy && !state.loading) { Text(stringResource(R.string.booking_refresh)) }
            }
            if (state.reservations.isEmpty() && !state.loading && state.bookingError == null) {
                Text(stringResource(R.string.booking_no_reservations), Modifier.fillMaxWidth()
                    .padding(top = 12.dp).glassSurface().padding(20.dp))
            }
        }
        items(state.reservations, key = { it.reservation.id }) { owned ->
            val reservation = owned.reservation
            val from = reservation.startsAt.atZone(owned.zone)
            val to = reservation.endsAt.atZone(owned.zone)
            Column(Modifier.fillMaxWidth().glassSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.background(Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(from.dayOfMonth.toString(), style = MaterialTheme.typography.headlineMedium)
                        Text(from.month.getDisplayName(TextStyle.SHORT_STANDALONE, cafeLocale),
                            style = MaterialTheme.typography.labelMedium)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(owned.hallName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.booking_table_number, owned.tableLabel), style = MaterialTheme.typography.titleLarge)
                    }
                    Text(from.year.toString(), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = Color.White.copy(alpha = .15f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.booking_interval, timeFormat.format(from),
                        if (from.toLocalDate() == to.toLocalDate()) timeFormat.format(to) else endDateTime.format(to)),
                        Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(pluralStringResource(R.plurals.booking_guests, reservation.guestCount, reservation.guestCount),
                        style = MaterialTheme.typography.bodyMedium)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    StatusPill(owned.status)
                    if (owned.status == ReservationStatus.CONFIRMED && reservation.startsAt.isAfter(Instant.now())) {
                        TextButton(onClick = { pending = owned }, enabled = !busy) { Text(stringResource(R.string.booking_cancel)) }
                    }
                }
            }
        }
    }
    pending?.let { owned ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.booking_cancel_question)) },
            text = { Text(stringResource(R.string.booking_table_number, owned.tableLabel)) },
            confirmButton = {
                TextButton(onClick = { pending = null; cancel(owned.reservation.id) }) {
                    Text(stringResource(R.string.booking_cancel))
                }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.booking_keep)) } },
        )
    }
}

private enum class Picker { DATE, TIME }
private val cafeLocale = java.util.Locale.forLanguageTag("ru")
private val shortDateFormat = DateTimeFormatter.ofPattern("d MMMM", cafeLocale)
private val endDateTime = DateTimeFormatter.ofPattern("dd.MM HH:mm")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

fun BookingError.message(): Int = when (this) {
    BookingError.INVALID_START -> R.string.booking_invalid_start
    BookingError.CANNOT_CANCEL -> R.string.booking_cannot_cancel
    BookingError.NOT_FOUND -> R.string.booking_not_found
    BookingError.SESSION_EXPIRED -> R.string.booking_session_expired
    BookingError.CONNECTION -> R.string.booking_connection
    BookingError.FORBIDDEN -> R.string.admin_forbidden
    BookingError.CONFLICT -> R.string.booking_conflict
    BookingError.STALE_RESERVATION -> R.string.admin_stale
    BookingError.GUEST_NOT_FOUND -> R.string.admin_guest_missing
    BookingError.INVALID_REQUEST -> R.string.booking_invalid_request
}

private fun CreateReservationResult.Failure.message(): Int = when (this) {
    CreateReservationResult.Failure.TABLE_UNAVAILABLE -> R.string.booking_conflict
    CreateReservationResult.Failure.INVALID_START_TIME -> R.string.booking_invalid_start
    CreateReservationResult.Failure.UNAUTHENTICATED -> R.string.booking_session_expired
    CreateReservationResult.Failure.INVALID_GUEST_COUNT -> R.string.booking_wrong_capacity
    CreateReservationResult.Failure.TEMPORARILY_UNAVAILABLE -> R.string.booking_connection
    else -> R.string.booking_invalid_request
}

fun ReservationStatus.message(): Int = when (this) {
    ReservationStatus.CONFIRMED -> R.string.booking_status_confirmed
    ReservationStatus.SEATED -> R.string.booking_status_seated
    ReservationStatus.COMPLETED -> R.string.booking_status_completed
    ReservationStatus.CANCELLED -> R.string.booking_status_cancelled
}
