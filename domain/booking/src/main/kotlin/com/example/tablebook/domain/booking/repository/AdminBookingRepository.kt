package com.example.tablebook.domain.booking.repository

import com.example.tablebook.domain.booking.model.AdminReservation
import com.example.tablebook.domain.booking.model.BookingDraft
import com.example.tablebook.domain.booking.model.FloorPlan
import com.example.tablebook.domain.booking.model.Hall
import com.example.tablebook.domain.booking.model.ReservationStatus
import java.time.Instant
import java.time.LocalDate

interface AdminBookingRepository {
    suspend fun accountIsAdmin(): Boolean
    suspend fun halls(): List<Hall>
    suspend fun floorPlan(hallId: Long): FloorPlan
    suspend fun journal(hallId: Long, day: LocalDate, status: ReservationStatus?): List<AdminReservation>
    suspend fun createForGuest(email: String, draft: BookingDraft, key: String)
    suspend fun move(id: Long, version: Long, tableId: Long, start: Instant)
    suspend fun changeStatus(id: Long, version: Long, status: ReservationStatus)
}
