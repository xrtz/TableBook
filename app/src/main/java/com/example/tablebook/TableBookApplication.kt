package com.example.tablebook

import android.app.Application
import com.example.tablebook.di.DaggerAppComponent

class TableBookApplication : Application() {
    internal val component by lazy { DaggerAppComponent.factory().create(this) }
    internal val sessions get() = component.sessions()
    internal val booking get() = component.booking()
    internal val reminders get() = component.reminders()
}
