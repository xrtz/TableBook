package com.example.tablebook.domain.booking.repository

import com.example.tablebook.domain.booking.model.FloorPlan
import com.example.tablebook.domain.booking.model.Hall
import com.example.tablebook.domain.booking.model.OwnedReservation
import java.time.Instant

interface GuestBookingRepository : BookingRepository {
    suspend fun halls(): List<Hall>
    suspend fun floorPlan(hallId: Long): FloorPlan
    suspend fun availability(hallId: Long, startsAt: Instant, guestCount: Int): Set<Long>
    suspend fun myReservations(): List<OwnedReservation>
    suspend fun cancelReservation(id: Long)
}
