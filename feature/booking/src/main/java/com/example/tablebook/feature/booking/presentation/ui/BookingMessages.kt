package com.example.tablebook.feature.booking.presentation.ui

import com.example.tablebook.domain.booking.model.BookingError
import com.example.tablebook.domain.booking.model.CreateReservationResult
import com.example.tablebook.domain.booking.model.ReservationStatus
import com.example.tablebook.feature.booking.R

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

fun CreateReservationResult.Failure.message(): Int = when (this) {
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
