package com.opendash.browser

import android.app.Application
import com.opendash.browser.data.BrowserRepository
import com.opendash.browser.data.PreferencesStore
import com.opendash.browser.data.db.AppDatabase

class OpenDashApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: BrowserRepository by lazy { BrowserRepository(database) }
    val preferences: PreferencesStore by lazy { PreferencesStore(this) }
}
