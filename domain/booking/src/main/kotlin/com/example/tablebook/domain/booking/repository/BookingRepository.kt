package com.example.tablebook.domain.booking.repository

import com.example.tablebook.domain.booking.model.BookingDraft
import com.example.tablebook.domain.booking.model.CreateReservationResult

interface BookingRepository {
    suspend fun createReservation(
        draft: BookingDraft,
        idempotencyKey: String,
    ): CreateReservationResult
}
