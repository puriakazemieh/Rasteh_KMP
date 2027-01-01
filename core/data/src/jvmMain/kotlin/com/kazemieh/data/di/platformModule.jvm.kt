package com.kazemieh.data.di

import com.kazemieh.data.local.createSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<Settings> {
        createSettings()
    }
    single<com.kazemieh.domain.marketplace.ListingDraftStore> {
        val storage = java.util.prefs.Preferences.userRoot().node("com.kazemieh.rasteh/listing-drafts")
        com.kazemieh.data.marketplace.repository.ListingDraftStoreImpl(
            com.russhwolf.settings.PreferencesSettings(storage), storage::flush,
        )
    }
}
