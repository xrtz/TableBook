package com.example.tablebook

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tablebook.domain.booking.model.BookingDraft
import com.example.tablebook.domain.booking.model.BookingTable
import com.example.tablebook.domain.booking.model.ConfirmedReservation
import com.example.tablebook.domain.booking.model.CreateReservationResult
import com.example.tablebook.domain.booking.model.FloorPlan
import com.example.tablebook.domain.booking.model.FloorTable
import com.example.tablebook.domain.booking.model.Hall
import com.example.tablebook.domain.booking.model.OwnedReservation
import com.example.tablebook.domain.booking.model.ReservationStatus
import com.example.tablebook.domain.booking.model.TableShape
import com.example.tablebook.domain.booking.repository.GuestBookingRepository
import com.example.tablebook.domain.booking.usecase.CreateReservationUseCase
import com.example.tablebook.domain.booking.usecase.LoadBookingPlanUseCase
import com.example.tablebook.feature.booking.R as BookingResources
import com.example.tablebook.feature.booking.presentation.ui.BookingScreen
import com.example.tablebook.feature.booking.presentation.viewmodel.BookingViewModel
import com.example.tablebook.ui.theme.TableBookTheme
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingFlowTest {
    @get:Rule
    val compose = createComposeRule()
    private val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test
    fun competingGuestCanSelectAnotherTableAfterConflict() {
        val repository = BookingFixture()
        val model = BookingViewModel(repository, LoadBookingPlanUseCase(repository), CreateReservationUseCase(repository))
        compose.setContent {
            TableBookTheme {
                LaunchedEffect(model) { model.activate() }
                BookingScreen(model, logoutBusy = false, logoutError = false, onLogout = {})
            }
        }
        val free = resources.getString(BookingResources.string.booking_table_free)
        val unavailable = resources.getString(BookingResources.string.booking_table_unavailable)
        val confirm = resources.getString(BookingResources.string.booking_confirm)
        val conflict = resources.getString(BookingResources.string.booking_conflict)
        val myBookings = resources.getString(BookingResources.string.booking_mine)
        val confirmed = resources.getString(BookingResources.string.booking_status_confirmed)
        val table = compose.onNodeWithContentDescription(tableDescription("01", 4))
        table.assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, free))
            .performTouchInput { click() }
        compose.onNodeWithText(confirm).assertIsEnabled().performClick()
        waitForText(conflict)
        table.assertIsNotEnabled().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, unavailable))
        compose.onNodeWithContentDescription(tableDescription("02", 4)).assertIsEnabled().performTouchInput { click() }
        compose.onNodeWithText(confirm).assertIsEnabled().performClick()
        compose.onNodeWithText(myBookings).performClick()
        waitForText(confirmed)
        compose.onNodeWithText(resources.getString(BookingResources.string.booking_table_number, "02")).assertExists()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tableDescription(label: String, capacity: Int): String {
        val seats = resources.getQuantityString(BookingResources.plurals.booking_guests, capacity, capacity)
        return resources.getString(BookingResources.string.booking_table_accessibility, label, seats)
    }
}

private class BookingFixture : GuestBookingRepository {
    private val now = Instant.parse("2030-01-01T12:00:00Z")
    private val hall = Hall(1, "Test hall", ZoneOffset.UTC)
    private val tables = listOf(
        FloorTable(BookingTable(1, 4), "01", TableShape.ROUND, x = 110, y = 125, size = 110),
        FloorTable(BookingTable(2, 4), "02", TableShape.SQUARE, x = 300, y = 125, size = 110),
    )
    private var occupied = false
    private var mine: OwnedReservation? = null

    override suspend fun halls() = listOf(hall)

    override suspend fun floorPlan(hallId: Long) = FloorPlan(420, 260, tables, now)

    override suspend fun availability(hallId: Long, startsAt: Instant, guestCount: Int): Set<Long> =
        if (mine != null) emptySet() else if (occupied) setOf(2L) else setOf(1L, 2L)

    override suspend fun createReservation(draft: BookingDraft, idempotencyKey: String): CreateReservationResult {
        if (draft.table.id == 1L) {
            occupied = true
            return CreateReservationResult.Failure.TABLE_UNAVAILABLE
        }
        val reservation = ConfirmedReservation(
            1, draft.table.id, draft.guestCount, draft.startsAt, draft.startsAt.plusSeconds(7200), 1,
        )
        mine = OwnedReservation(reservation, "02", hall.name, hall.zone, ReservationStatus.CONFIRMED)
        return CreateReservationResult.Confirmed(reservation)
    }

    override suspend fun myReservations() = listOfNotNull(mine)

    override suspend fun cancelReservation(id: Long) {
        mine = null
    }
}
