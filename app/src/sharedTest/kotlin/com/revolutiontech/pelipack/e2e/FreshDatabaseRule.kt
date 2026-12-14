package com.revolutiontech.pelipack.e2e

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.revolutiontech.pelipack.core.database.PelipackDatabase
import org.junit.rules.ExternalResource

/**
 * Deletes the app database before the activity starts, so every test begins like a first
 * launch: no lists, and the seeded example templates (T-9). Robolectric already starts each test
 * with empty app storage; on a device the file would otherwise survive from the previous test.
 */
class FreshDatabaseRule : ExternalResource() {
    override fun before() {
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(PelipackDatabase.NAME)
    }
}
