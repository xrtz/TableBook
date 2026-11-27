package com.example.tablebook.feature.booking.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tablebook.domain.booking.model.AdminReservation
import com.example.tablebook.domain.booking.model.FloorPlan
import com.example.tablebook.feature.booking.R
import java.time.format.DateTimeFormatter

@Composable
fun ScheduleDialog(
    plan: FloorPlan, entry: AdminReservation?, tableFilter: Long?, initial: String, dismiss: () -> Unit,
    submit: (String, Long, Int?, String) -> Unit,
) {
    var table by remember {
        mutableStateOf(entry?.reservation?.tableId ?: tableFilter ?: plan.tables.first().table.id)
    }
    var email by remember {
        mutableStateOf("")
    }
    var guests by remember {
        mutableStateOf("2")
    }
    var time by remember {
        mutableStateOf(initial)
    }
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

