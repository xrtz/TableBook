package com.example.tablebook.feature.booking.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tablebook.domain.booking.model.BookingError
import com.example.tablebook.domain.booking.model.CreateReservationResult
import com.example.tablebook.feature.booking.R
import com.example.tablebook.feature.booking.presentation.viewmodel.BookingState
import com.example.tablebook.feature.booking.presentation.viewmodel.BookingViewModel
import com.example.tablebook.feature.booking.ui.glass.BrandBar
import com.example.tablebook.feature.booking.ui.glass.GlassAction
import com.example.tablebook.feature.booking.ui.glass.GlassScaffold
import com.example.tablebook.feature.booking.ui.glass.GlassTabs
import com.example.tablebook.feature.booking.ui.glass.glassSurface

@Composable
fun BookingScreen(model: BookingViewModel, logoutBusy: Boolean, logoutError: Boolean, onLogout: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy = state.working || logoutBusy
    BackHandler(enabled = state.showReservations) { model.showReservations(false) }
    GlassScaffold { insets ->
        Column(Modifier
            .fillMaxSize()
            .padding(insets)
            .padding(horizontal = 16.dp)) {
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
                var hallsOpen by remember {
                    mutableStateOf(false)
                }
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
                Box(Modifier
                    .fillMaxWidth()
                    .glassSurface()) {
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
        if (selected != null) Box(Modifier
            .fillMaxWidth()
            .glassSurface()) {
                Row(Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
