package com.aistudio.feslibrary

import android.app.Application
import com.aistudio.feslibrary.data.local.FesDatabase
import com.aistudio.feslibrary.data.local.PreferencesStore
import com.aistudio.feslibrary.data.repository.FesRepository

class FesLibraryApplication : Application() {
    val database: FesDatabase by lazy { FesDatabase.getInstance(this) }
    val preferencesStore: PreferencesStore by lazy { PreferencesStore(this) }
    val repository: FesRepository by lazy {
        FesRepository(this, database.fesDao(), preferencesStore)
    }
}
