package com.example.tablebook.di

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tablebook.BuildConfig
import com.example.tablebook.auth.presentation.viewmodel.AuthViewModel
import com.example.tablebook.booking.BookingReminderScheduler
import com.example.tablebook.data.auth.HttpAuthApi
import com.example.tablebook.data.auth.KeystoreSessionStorage
import com.example.tablebook.data.auth.SessionRepository
import com.example.tablebook.data.booking.HttpBookingRepository
import com.example.tablebook.domain.booking.repository.AdminBookingRepository
import com.example.tablebook.domain.booking.repository.GuestBookingRepository
import com.example.tablebook.domain.booking.usecase.*
import com.example.tablebook.feature.booking.presentation.viewmodel.AdminViewModel
import com.example.tablebook.feature.booking.presentation.viewmodel.BookingViewModel
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.Provides
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
@Component(modules = [AppModule::class])
internal interface AppComponent {
    fun sessions(): SessionRepository
    fun booking(): HttpBookingRepository
    fun reminders(): BookingReminderScheduler
    fun viewModels(): ViewModelProvider.Factory

    @Component.Factory
    interface Factory {
        fun create(@BindsInstance application: Application): AppComponent
    }
}

@Module
internal object AppModule {
    @Provides @Singleton
    fun reminders(app: Application) = BookingReminderScheduler(app)

    @Provides @Singleton
    fun sessions(app: Application, reminders: BookingReminderScheduler) =
        SessionRepository(HttpAuthApi(BuildConfig.API_URL), KeystoreSessionStorage(app), reminders::stop)

    @Provides @Singleton
    fun booking(sessions: SessionRepository, reminders: BookingReminderScheduler) =
        HttpBookingRepository(BuildConfig.API_URL, sessions, reminders::sync)

    @Provides fun guest(repository: HttpBookingRepository): GuestBookingRepository = repository
    @Provides fun admin(repository: HttpBookingRepository): AdminBookingRepository = repository

    @Provides fun loadPlan(guest: GuestBookingRepository) = LoadBookingPlanUseCase(guest)
    @Provides fun createReservation(guest: GuestBookingRepository) = CreateReservationUseCase(guest)
    @Provides fun createForGuest(admin: AdminBookingRepository) = CreateReservationForGuestUseCase(admin)
    @Provides fun moveReservation(admin: AdminBookingRepository) = MoveReservationUseCase(admin)
    @Provides fun changeStatus(admin: AdminBookingRepository) = ChangeReservationStatusUseCase(admin)

    @Provides
    fun guestModel(guest: GuestBookingRepository, load: LoadBookingPlanUseCase, create: CreateReservationUseCase) =
        BookingViewModel(guest, load, create)

    @Provides
    fun adminModel(
        admin: AdminBookingRepository,
        create: CreateReservationForGuestUseCase,
        move: MoveReservationUseCase,
        status: ChangeReservationStatusUseCase,
    ) = AdminViewModel(admin, create, move, status)

    @Provides fun authModel(sessions: SessionRepository) = AuthViewModel(sessions)

    @Provides
    fun viewModels(
        guest: Provider<BookingViewModel>,
        admin: Provider<AdminViewModel>,
        auth: Provider<AuthViewModel>,
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer { auth.get() }
        initializer { guest.get() }
        initializer { admin.get() }
    }
}
