package com.example.tablebook.feature.booking.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.example.tablebook.domain.booking.model.AdminReservation
import com.example.tablebook.domain.booking.model.ReservationStatus
import com.example.tablebook.feature.booking.R
import com.example.tablebook.feature.booking.ui.glass.StatusPill
import com.example.tablebook.feature.booking.ui.glass.glassSurface
import java.time.format.DateTimeFormatter
import java.time.ZoneId

@Composable
fun JournalEntry(
    entry: AdminReservation,
    zone: ZoneId,
    enabled: Boolean,
    onStatus: (ReservationStatus) -> Unit,
    onMove: () -> Unit,
    onCancel: () -> Unit,
) {
    val start = entry.reservation.startsAt.atZone(zone)
    val end = entry.reservation.endsAt.atZone(zone)
    val endFormat = if (start.toLocalDate() == end.toLocalDate()) displayTime else displayDateTime
    Column(Modifier
        .fillMaxWidth()
        .glassSurface()
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
                    var expanded by remember {
                        mutableStateOf(false)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = .15f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { onStatus(ReservationStatus.SEATED) }, enabled = enabled) {
                            Text(stringResource(R.string.admin_seat))
                        }
                        Box {
                            TextButton(onClick = { expanded = true }, enabled = enabled) { Text(stringResource(R.string.admin_actions)) }
                            DropdownMenu(expanded, { expanded = false }) {
                                DropdownMenuItem({ Text(stringResource(R.string.admin_move)) },
                                    { expanded = false; onMove() })
                                DropdownMenuItem({ Text(stringResource(R.string.booking_cancel)) },
                                    { expanded = false; onCancel() })
                            }
                        }
                    }
                }
                ReservationStatus.SEATED -> TextButton(onClick = {
                    onStatus(ReservationStatus.COMPLETED)
                }, enabled = enabled) { Text(stringResource(R.string.admin_complete)) }
                else -> Unit
            }
        }
}

private val displayDateTime = DateTimeFormatter.ofPattern("dd.MM HH:mm")
private val displayTime = DateTimeFormatter.ofPattern("HH:mm")
