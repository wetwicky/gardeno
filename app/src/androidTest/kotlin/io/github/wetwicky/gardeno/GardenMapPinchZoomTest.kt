package io.github.wetwicky.gardeno

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import java.util.Collections
import java.util.UUID
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pinch-to-zoom on the Garden Map screen with two-finger touches injected through the system. The screen is
 * hosted alone on an in-memory synthetic map, so the test reads and writes none of the app's saved data.
 */
@RunWith(AndroidJUnit4::class)
class GardenMapPinchZoomTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** What reached the activity, so that a failure separates undelivered touches from an ignored pinch. */
    private val received = Collections.synchronizedList(mutableListOf<String>())

    @Test
    fun pinchingTheIllustratedMapZoomsInAndOut() {
        showSyntheticMap()
        val initial = zoomPercent()

        pinch(fromHalfSpan = 0.08f, toHalfSpan = 0.16f)
        compose.waitForIdle()
        val zoomedIn = zoomPercent()
        assertTrue("Spreading two fingers must zoom in: $initial% to $zoomedIn%; received $received", zoomedIn > initial)

        pinch(fromHalfSpan = 0.16f, toHalfSpan = 0.08f)
        compose.waitForIdle()
        val zoomedOut = zoomPercent()
        assertTrue("Closing two fingers must zoom out: $zoomedIn% to $zoomedOut%; received $received", zoomedOut < zoomedIn)
    }

    private fun showSyntheticMap() {
        val map = GardenMap(
            id = UUID.randomUUID(),
            name = "Synthetic pinch map",
            growingArea = GardenPolygon(
                listOf(GardenPoint(0.0, 0.0), GardenPoint(4.0, 0.0), GardenPoint(4.0, 3.0), GardenPoint(0.0, 3.0)),
            ),
        )
        val viewports = mutableStateMapOf<UUID, GardenMapCanvasViewport>()
        compose.setContent {
            MaterialTheme {
                GardenMapsScreen(
                    maps = listOf(map),
                    selectedMapId = map.id,
                    viewportSession = viewports,
                    canUndoMapEdit = false,
                    canRedoMapEdit = false,
                    redoableMapCopies = emptyList(),
                    onCreateMap = {},
                    onDuplicateMap = { _, _ -> false },
                    onRenameMap = { _, _ -> },
                    onSelectMap = {},
                    onApplyMapEdit = { _, _ -> false },
                    onValidateMapEdit = { _, _ -> false },
                    onApplyGroupEdit = { _, _, _ -> false },
                    onGroupMemberEdit = { _, _, _ -> false },
                    onGroupReset = { _, _ -> false },
                    onUndoMapEdit = { null },
                    onRedoMapEdit = { null },
                    onUnitsChanged = {},
                    onGrowingAreaChanged = {},
                    onBedAdded = { _, _ -> },
                    onBedChanged = { _, _ -> },
                    onPlantingAdded = { _, _, _ -> },
                    onPlantingChanged = { _, _ -> },
                    onGuidanceChanged = { _, _ -> },
                    onGroupAdded = {},
                    onGroupChanged = { _, _ -> },
                    onGroupGuidanceChanged = { _, _ -> },
                    onReturn = {},
                )
            }
        }
        compose.runOnUiThread { recordTouches(compose.activity.window) }
        compose.waitUntil("the map window has focus", 10_000) { compose.activity.hasWindowFocus() }
    }

    private fun recordTouches(window: Window) {
        val original = window.callback
        window.callback = object : Window.Callback by original {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                received += "${MotionEvent.actionToString(event.action)}x${event.pointerCount}"
                return original.dispatchTouchEvent(event)
            }
        }
    }

    /** The zoom the map announces to accessibility services, in either app language. */
    private fun zoomPercent(): Int {
        val description = compose.onNodeWithTag("map:geometry-preview").fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()
        return requireNotNull(Regex("""(\d+) (percent|pour cent)""").find(description)).groupValues[1].toInt()
    }

    /** Moves two fingers apart or together around the map center; half spans are fractions of its width. */
    private fun pinch(fromHalfSpan: Float, toHalfSpan: Float) {
        received.clear()
        val canvas = compose.onNodeWithTag("map:geometry-preview").fetchSemanticsNode().boundsInWindow
        val window = IntArray(2)
        compose.runOnUiThread { compose.activity.window.decorView.getLocationOnScreen(window) }
        val center = canvas.center + Offset(window[0].toFloat(), window[1].toFloat())
        fun fingers(halfSpan: Float) = listOf(
            center - Offset(canvas.width * halfSpan, 0f),
            center + Offset(canvas.width * halfSpan, 0f),
        )

        val downTime = SystemClock.uptimeMillis()
        fun inject(action: Int, points: List<Offset>) {
            val properties = Array(points.size) { index ->
                MotionEvent.PointerProperties().apply {
                    id = index
                    toolType = MotionEvent.TOOL_TYPE_FINGER
                }
            }
            val coordinates = Array(points.size) { index ->
                MotionEvent.PointerCoords().apply {
                    x = points[index].x
                    y = points[index].y
                    pressure = 1f
                    size = 1f
                }
            }
            val event = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), action, points.size, properties, coordinates,
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
            )
            try {
                // Unlike UiAutomation, this fails when another window (a system dialog, the launcher) would get the touch.
                InstrumentationRegistry.getInstrumentation().sendPointerSync(event)
            } finally {
                event.recycle()
            }
            SystemClock.sleep(16)
        }

        val start = fingers(fromHalfSpan)
        val end = fingers(toHalfSpan)
        val secondPointer = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        inject(MotionEvent.ACTION_DOWN, start.take(1))
        inject(MotionEvent.ACTION_POINTER_DOWN or secondPointer, start)
        val steps = 10
        for (step in 1..steps) {
            val fraction = step / steps.toFloat()
            inject(MotionEvent.ACTION_MOVE, start.indices.map { start[it] + (end[it] - start[it]) * fraction })
        }
        inject(MotionEvent.ACTION_POINTER_UP or secondPointer, end)
        inject(MotionEvent.ACTION_UP, end.take(1))
        assertTrue(
            "The two-finger move did not reach the map window; received $received",
            "ACTION_MOVEx2" in received,
        )
    }
}
