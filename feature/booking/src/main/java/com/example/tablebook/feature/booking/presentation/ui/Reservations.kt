package com.example.tablebook.feature.booking.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tablebook.domain.booking.model.OwnedReservation
import com.example.tablebook.domain.booking.model.ReservationStatus
import com.example.tablebook.feature.booking.R
import com.example.tablebook.feature.booking.presentation.viewmodel.BookingState
import com.example.tablebook.feature.booking.ui.glass.StatusPill
import com.example.tablebook.feature.booking.ui.glass.glassSurface
import java.time.Instant
import java.time.format.TextStyle

@Composable
fun Reservations(state: BookingState, busy: Boolean, cancel: (Long) -> Unit, refresh: () -> Unit) {
    var pending by remember(state.showReservations) {
        mutableStateOf<OwnedReservation?>(null)
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.booking_mine), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                TextButton(onClick = refresh, enabled = !busy && !state.loading) { Text(stringResource(R.string.booking_refresh)) }
            }
            if (state.reservations.isEmpty() && !state.loading && state.bookingError == null) {
                Text(stringResource(R.string.booking_no_reservations), Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .glassSurface()
                    .padding(20.dp))
            }
        }
        items(state.reservations, key = { it.reservation.id }) { owned ->
            val reservation = owned.reservation
            val from = reservation.startsAt.atZone(owned.zone)
            val to = reservation.endsAt.atZone(owned.zone)
            Column(Modifier
                .fillMaxWidth()
                .glassSurface()
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier
                            .background(Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp))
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
