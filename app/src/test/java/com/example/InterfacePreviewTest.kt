package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CelestialBodyId
import com.example.ui.CosmosScreen
import com.example.ui.theme.CosmosTheme
import com.example.viewmodel.CosmosViewModel
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class InterfacePreviewTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var root: View

    private fun launch(): CosmosViewModel {
        val vm = CosmosViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.dismissSplash()
        vm.togglePlay()
        rule.setContent {
            root = LocalView.current
            CosmosTheme {
                Box(Modifier.fillMaxSize()) {
                    // Static contrast fixture for the UI only. The GL renderer runs on device.
                    Image(painterResource(R.drawable.img_cosmos_cover), null,
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    CosmosScreen(viewModel = vm, enableGlSurface = false)
                }
            }
        }
        rule.waitForIdle()
        return vm
    }

    private fun capture(name: String) {
        rule.runOnIdle {
            val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(image))
            val png = File("build/reports/observatory/$name.png")
            png.parentFile!!.mkdirs()
            png.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            image.recycle()
        }
    }

    @Test fun exploreAndAdjust() {
        val vm = launch()
        rule.onNodeWithTag("mode_space").assertIsSelected()
        rule.onNodeWithTag("body_earth").assertIsSelected()
        capture("portrait")
        rule.onNodeWithTag("body_saturn").performScrollTo().performClick()
        rule.onNodeWithTag("body_saturn").assertIsSelected()
        rule.onNodeWithTag("speed_selector").performClick()
        rule.onNodeWithTag("speed_1h").performClick()
        rule.waitForIdle()
        assertEquals(1, vm.uiState.value.speedIndex)
        rule.onNodeWithTag("open_studio_button").assertIsDisplayed().performClick()
        rule.onNodeWithTag("close_drawer_button").assertIsDisplayed()
        capture("studio")
    }

    @Test @Config(qualifiers = "w915dp-h412dp-land-xhdpi")
    fun compactControlsKeepPlanetSelection() {
        val vm = launch()
        rule.onNodeWithTag("body_menu").assertIsDisplayed()
        capture("landscape")
        rule.onNodeWithTag("body_menu").performClick()
        rule.onNodeWithTag("body_mercury").performClick()
        rule.waitForIdle()
        assertEquals(CelestialBodyId.MERCURY, vm.uiState.value.selectedBody)
        rule.onNodeWithTag("mode_helical").performScrollTo().performClick()
        rule.onNodeWithTag("helix_tunnel").assertIsDisplayed()
        capture("helix")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi")
    fun compactLabKeepsActionsAboveDock() {
        launch()
        rule.onNodeWithTag("mode_black_hole").performScrollTo().performClick()
        val dive = rule.onNodeWithTag("bh_dive_button").performScrollTo().assertIsDisplayed()
        val controls = rule.onNodeWithTag("open_night").assertIsDisplayed()
        check(dive.fetchSemanticsNode().boundsInRoot.bottom <= controls.fetchSemanticsNode().boundsInRoot.top)
        capture("compact")
    }
}
