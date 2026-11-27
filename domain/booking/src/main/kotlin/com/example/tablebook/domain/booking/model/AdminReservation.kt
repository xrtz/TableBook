package com.example.tablebook.domain.booking.model


data class AdminReservation(
    val reservation: ConfirmedReservation,
    val tableLabel: String,
    val guestEmail: String,
    val status: ReservationStatus,
)
