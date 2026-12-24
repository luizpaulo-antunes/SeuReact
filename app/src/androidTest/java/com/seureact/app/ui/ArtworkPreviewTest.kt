package com.seureact.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seureact.app.domain.model.ReactionArtwork
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtworkPreviewTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun titlePinchesWhenSecondFingerStartsBesidePortraitVideo() {
        val artwork = mutableStateOf(listOf(ReactionArtwork(text = "Título da reação")))
        compose.setContent {
            Box(Modifier.size(280.dp, 240.dp).testTag("preview")) {
                ArtworkPreview(artwork.value, DpSize(120.dp, 240.dp), onChange = { artwork.value = it }) {
                    AndroidView(
                        factory = { android.view.View(it).apply { isClickable = true } },
                        modifier = Modifier.size(120.dp, 240.dp),
                    )
                }
            }
        }

        compose.onNodeWithTag("preview").performTouchInput {
            val spread = width * 0.3f
            val increment = spread / 4f
            down(0, center)
            down(1, center + Offset(spread, 0f))
            updatePointerTo(0, center - Offset(increment, 0f))
            updatePointerTo(1, center + Offset(spread + increment, 0f))
            move()
            up(1)
            up(0)
        }
        compose.runOnIdle {
            val title = artwork.value.single()
            assertEquals(1.5f, title.scale, 0.01f)
            assertEquals(0.5f, title.centerX, 0.01f)
        }
    }

    @Test
    fun titleRotatesWhenFingersStartOnOppositeSidesOfTheText() {
        val artwork = mutableStateOf(listOf(ReactionArtwork(text = "Título")))
        compose.setContent {
            Box(Modifier.size(280.dp).testTag("preview")) {
                ArtworkPreview(artwork.value, DpSize(280.dp, 280.dp), onChange = { artwork.value = it })
            }
        }

        compose.onNodeWithTag("preview").performTouchInput {
            val radius = width * 0.2f
            down(0, center - Offset(0f, radius))
            down(1, center + Offset(0f, radius))
            updatePointerTo(0, center - Offset(radius, 0f))
            updatePointerTo(1, center + Offset(radius, 0f))
            move()
            up(1)
            up(0)
        }
        compose.runOnIdle {
            val title = artwork.value.single()
            assertEquals(-90f, title.rotationDegrees, 0.1f)
            assertEquals(1f, title.scale, 0.01f)
        }
    }

    @Test
    fun titlePinchesAndRotatesThenContinuesDraggingWithOneFinger() {
        val title = ReactionArtwork(text = "Título da reação")
        val artwork = mutableStateOf(listOf(title))
        compose.setContent {
            Box(Modifier.size(280.dp).testTag("preview")) {
                ArtworkPreview(artwork.value, DpSize(280.dp, 280.dp), onChange = { artwork.value = it })
            }
        }

        val preview = compose.onNodeWithTag("preview")
        preview.performTouchInput {
            down(0, center - Offset(width * 0.1f, 0f))
            down(1, center + Offset(width * 0.1f, 0f))
            updatePointerTo(0, center - Offset(0f, width * 0.15f))
            updatePointerTo(1, center + Offset(0f, width * 0.15f))
            move()
            up(0)
        }
        compose.runOnIdle { assertEquals(title, artwork.value.single()) }

        preview.performTouchInput {
            moveTo(1, center + Offset(width * 0.1f, width * 0.15f))
            up(1)
        }
        compose.runOnIdle {
            val transformed = artwork.value.single()
            assertEquals(0.6f, transformed.centerX, 0.01f)
            assertEquals(0.5f, transformed.centerY, 0.01f)
            assertEquals(1.5f, transformed.scale, 0.01f)
            assertEquals(90f, transformed.rotationDegrees, 0.1f)
        }

        preview.performTouchInput {
            // Start inside the turned title, beyond the bounds of the original horizontal text.
            val start = center + Offset(width * 0.1f, width * 0.14f)
            down(0, start)
            moveTo(0, start + Offset(0f, width * 0.1f))
            up(0)
        }
        compose.runOnIdle { assertEquals(0.6f, artwork.value.single().centerY, 0.01f) }
    }
}
