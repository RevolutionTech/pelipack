package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.revolutiontech.pelipack.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import org.junit.Rule
import org.junit.runner.RunWith

/**
 * Base for end-to-end tests: the real app (MainActivity, Hilt graph, Room database on disk), started
 * fresh for every test. Subclasses must be annotated with `@HiltAndroidTest`.
 *
 * These tests run on the JVM with Robolectric (`./gradlew :app:testDebugUnitTest`) and on a device
 * (`./gradlew :app:connectedDebugAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
abstract class EndToEndTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val freshDatabase = FreshDatabaseRule()

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    protected val robot by lazy { PelipackRobot(composeRule) }
}
