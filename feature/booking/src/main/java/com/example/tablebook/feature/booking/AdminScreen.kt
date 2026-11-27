package com.example.tablebook.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tablebook.domain.booking.AdminReservation
import com.example.tablebook.domain.booking.FloorPlan
import com.example.tablebook.domain.booking.ReservationStatus
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private sealed interface Edit {
    data object Create : Edit
    data class Move(val entry: AdminReservation) : Edit
}

@Composable
fun AdminScreen(model: AdminViewModel, logoutBusy: Boolean, logoutError: Boolean, onLogout: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val enabled = !state.loading && !state.saving && !logoutBusy
    var edit by remember { mutableStateOf<Edit?>(null) }
    var cancellation by remember { mutableStateOf<AdminReservation?>(null) }
    var showJournal by rememberSaveable { mutableStateOf(true) }
    val journalScroll = rememberLazyListState()
    val mapScroll = rememberLazyListState()
    val plan = state.plan
    val day = state.day
    val hall = state.hall
    val entries = state.journal.filter { state.tableId == null || it.reservation.tableId == state.tableId }
    BackHandler(enabled = !showJournal) { showJournal = true }
    GlassScaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            BrandBar(enabled, onLogout, admin = true)
            if (!enabled) LinearProgressIndicator(Modifier.fillMaxWidth())
            val error = if (logoutError) R.string.booking_connection else state.error?.message()
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            LazyColumn(Modifier.weight(1f), state = if (showJournal) journalScroll else mapScroll,
                contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (showJournal) R.string.admin_title else R.string.booking_floor),
                            Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                        TextButton(onClick = model::refresh, enabled = enabled) { Text(stringResource(R.string.booking_refresh)) }
                    }
                }
                if (state.halls.size > 1) item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.halls, key = { it.id }) { option ->
                            FilterChip(hall == option, { model.chooseHall(option) }, { Text(option.name) }, enabled = enabled)
                        }
                    }
                }
                if (day != null) item {
                    Row(Modifier.fillMaxWidth().glassSurface().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        JournalDate(day, enabled, model::chooseDay)
                        JournalCount(entries.size, R.string.admin_bookings_count)
                        JournalCount(entries.sumOf { it.reservation.guestCount }, R.string.admin_people_count)
                    }
                }
                if (!showJournal && plan != null) item {
                    AdminFloorMap(plan, state.tableId, enabled) {
                        model.chooseTable(it.table.id)
                        showJournal = true
                    }
                    Text(stringResource(R.string.admin_map_legend), Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (plan != null) item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        if (state.tableId != null) {
                            val selected = plan.tables.firstOrNull { it.table.id == state.tableId }
                            Column {
                                selected?.let { Text(stringResource(R.string.booking_table_number, it.label),
                                    style = MaterialTheme.typography.labelLarge) }
                                TextButton(onClick = { model.chooseTable(null) }, enabled = enabled) {
                                    Text(stringResource(R.string.admin_all_tables))
                                }
                            }
                        } else {
                            Text(hall?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        }
                        GlassAction(stringResource(R.string.admin_new), enabled && plan.tables.isNotEmpty()) { edit = Edit.Create }
                    }
                }
                if (showJournal) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(null) + ReservationStatus.entries) { status ->
                                FilterChip(state.status == status, { model.chooseStatus(status) },
                                    { Text(stringResource(status?.message() ?: R.string.admin_all_statuses)) },
                                    enabled = enabled, shape = CircleShape, border = null,
                                    colors = FilterChipDefaults.filterChipColors(containerColor = Color.White.copy(alpha = .10f),
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                            }
                        }
                    }
                    if (entries.isEmpty() && enabled) item {
                        Text(stringResource(R.string.admin_empty), Modifier.fillMaxWidth().glassSurface().padding(20.dp))
                    }
                    items(entries, key = { it.reservation.id }) { entry ->
                        val zone = requireNotNull(hall).zone
                        val start = entry.reservation.startsAt.atZone(zone)
                        val end = entry.reservation.endsAt.atZone(zone)
                        val endFormat = if (start.toLocalDate() == end.toLocalDate()) displayTime else displayDateTime
                        Column(Modifier.fillMaxWidth().glassSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.booking_table_number, entry.tableLabel), Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleLarge)
                                StatusPill(entry.status)
                            }
                            Text(stringResource(R.string.booking_interval, start.format(displayDateTime), end.format(endFormat)),
                                style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(entry.guestEmail, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(pluralStringResource(R.plurals.booking_guests, entry.reservation.guestCount, entry.reservation.guestCount),
                                    style = MaterialTheme.typography.labelLarge)
                            }
                            when (entry.status) {
                                ReservationStatus.CONFIRMED -> {
                                    var expanded by remember { mutableStateOf(false) }
                                    HorizontalDivider(color = Color.White.copy(alpha = .15f))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        TextButton(onClick = { model.status(entry, ReservationStatus.SEATED) }, enabled = enabled) {
                                            Text(stringResource(R.string.admin_seat))
                                        }
                                        Box {
                                            TextButton(onClick = { expanded = true }, enabled = enabled) { Text(stringResource(R.string.admin_actions)) }
                                            DropdownMenu(expanded, { expanded = false }) {
                                                DropdownMenuItem({ Text(stringResource(R.string.admin_move)) },
                                                    { expanded = false; edit = Edit.Move(entry) })
                                                DropdownMenuItem({ Text(stringResource(R.string.booking_cancel)) },
                                                    { expanded = false; cancellation = entry })
                                            }
                                        }
                                    }
                                }
                                ReservationStatus.SEATED -> TextButton(onClick = {
                                    model.status(entry, ReservationStatus.COMPLETED)
                                }, enabled = enabled) { Text(stringResource(R.string.admin_complete)) }
                                else -> Unit
                            }
                        }
                    }
                }
            }
            GlassTabs(stringResource(R.string.booking_floor), stringResource(R.string.admin_title),
                showJournal, enabled) { showJournal = it }
            if (plan != null && hall != null && day != null) edit?.let { current ->
                val entry = (current as? Edit.Move)?.entry
                val now = plan.serverTime.atZone(hall.zone)
                val default = if (day == now.toLocalDate()) now.truncatedTo(ChronoUnit.HOURS).plusHours(1).toLocalDateTime()
                    else day.atTime(12, 0)
                val start = entry?.reservation?.startsAt?.atZone(hall.zone)?.toLocalDateTime() ?: default
                ScheduleDialog(plan, entry, state.tableId, start.format(inputDateTime), { edit = null }) { email, table, guests, time ->
                    edit = null
                    model.schedule(entry, email, table, guests, time)
                }
            }
            cancellation?.let { entry ->
                AlertDialog(
                    onDismissRequest = { cancellation = null },
                    title = { Text(stringResource(R.string.booking_cancel_question)) },
                    confirmButton = {
                        TextButton(onClick = {
                            cancellation = null
                            model.status(entry, ReservationStatus.CANCELLED)
                        }) { Text(stringResource(R.string.booking_cancel)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { cancellation = null }) { Text(stringResource(R.string.booking_keep)) }
                    },
                )
            }
        }
    }
}

@Composable
private fun JournalCount(value: Int, label: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalDate(day: LocalDate, enabled: Boolean, select: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, enabled = enabled) {
        Column {
            Text(stringResource(R.string.booking_filter_date), style = MaterialTheme.typography.labelMedium)
            Text(day.format(journalDay), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (open) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = day.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(onDismissRequest = { open = false }, confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { select(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }
                open = false
            }) { Text(stringResource(R.string.booking_apply)) }
        }) { DatePicker(picker) }
    }
}

@Composable
private fun ScheduleDialog(
    plan: FloorPlan, entry: AdminReservation?, tableFilter: Long?, initial: String, dismiss: () -> Unit,
    submit: (String, Long, Int?, String) -> Unit,
) {
    var table by remember { mutableStateOf(entry?.reservation?.tableId ?: tableFilter ?: plan.tables.first().table.id) }
    var email by remember { mutableStateOf("") }
    var guests by remember { mutableStateOf("2") }
    var time by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(if (entry == null) R.string.admin_new else R.string.admin_move)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (entry == null) {
                    OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.admin_guest_email)) }, singleLine = true)
                    OutlinedTextField(guests, { guests = it }, label = { Text(stringResource(R.string.admin_guests)) }, singleLine = true)
                }
                OutlinedTextField(time, { time = it }, label = { Text(stringResource(R.string.admin_datetime)) }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(plan.tables, key = { it.table.id }) { tile ->
                        FilterChip(table == tile.table.id, { table = tile.table.id },
                            { Text(stringResource(R.string.booking_table_number, tile.label)) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { submit(email, table, guests.toIntOrNull(), time) }) {
                Text(stringResource(R.string.booking_apply))
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.admin_close)) } },
    )
}

private val journalDay = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("ru"))
private val inputDateTime = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm")
private val displayDateTime = DateTimeFormatter.ofPattern("dd.MM HH:mm")
private val displayTime = DateTimeFormatter.ofPattern("HH:mm")
