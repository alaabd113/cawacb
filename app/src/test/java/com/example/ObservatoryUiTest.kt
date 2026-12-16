package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CosmosMode
import com.example.ui.CosmosScreen
import com.example.ui.theme.CosmosTheme
import com.example.viewmodel.CosmosViewModel
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class ObservatoryUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun tourAndSavedObservingTime() {
        val vm = CosmosViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.dismissSplash()
        lateinit var root: View
        rule.setContent {
            root = LocalView.current
            CosmosTheme { CosmosScreen(viewModel = vm, enableGlSurface = false) }
        }
        fun tap(tag: String) = rule.onNodeWithTag(tag).performClick()
        tap("open_voyage")
        tap("voyage_play")
        assertFalse(vm.uiState.value.voyage!!.playing)
        tap("voyage_chapter_3")
        tap("voyage_exit")
        assertNull(vm.uiState.value.voyage)
        tap("open_night")
        rule.waitUntil(20_000) { rule.onAllNodesWithTag("night_curve").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("night_curve").assertIsDisplayed()
        rule.runOnIdle {
            // Capture the actual Compose layout. This panel does not need an EGL surface.
            val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(image))
            val png = File("build/reports/observatory/night.png")
            png.parentFile!!.mkdirs()
            png.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            image.recycle()
        }
        rule.onNodeWithTag("night_bookmark").performScrollTo().performClick()
        rule.waitUntil(10_000) { vm.uiState.value.savedNights.isNotEmpty() }
        val saved = vm.uiState.value.savedNights.first()
        rule.onNodeWithTag("night_observe").performScrollTo().performClick()
        val state = vm.uiState.value
        assertEquals(CosmosMode.EARTH_SKY, state.mode)
        assertEquals(saved.epoch, state.simEpochMillis)
        assertNotNull(state.skyAim)
        assertFalse(state.isPlaying)
        assertFalse(state.nightPlannerOpen)
    }
}
