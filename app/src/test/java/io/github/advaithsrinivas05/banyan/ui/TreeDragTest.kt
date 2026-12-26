package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.IntSize
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.tree.DragSession
import io.github.advaithsrinivas05.banyan.ui.tree.Drop
import io.github.advaithsrinivas05.banyan.ui.tree.TreeNode
import io.github.advaithsrinivas05.banyan.ui.tree.TreeScene
import io.github.advaithsrinivas05.banyan.ui.tree.TreeState
import io.github.advaithsrinivas05.banyan.ui.tree.TreeView
import io.github.advaithsrinivas05.banyan.ui.tree.edgePush
import io.github.advaithsrinivas05.banyan.ui.tree.screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreeDragTest {
    private val radius = 26f

    /** People in one row, a pitch of 100 apart; [placed] sit in a small tree at their own spot. */
    private fun scene(vararg ids: String, placed: Map<String, Pair<Float, Float>> = emptyMap()): TreeScene {
        val all = ids.toList() + placed.keys
        val main = ids.withIndex().associate { (i, id) -> id to i.toFloat() }
        val state = TreeState(
            all.associateWith { TreeNode(Person(id = it, firstName = it), it, null) },
            FamilyLayout(main, main.mapValues { 0 }, emptyList(), emptyList(), emptyList()),
            ids.first(),
            ids.first(),
            TreeView(),
            emptyMap(),
            emptySet(),
            placed,
            emptyMap(),
            ids.toSet(),
            emptySet()
        )
        return TreeScene(state, 100f, 150f, Offset.Zero)
    }

    private val camera = Camera().apply { set(1f, 0f, 0f) }

    private fun hold(scene: TreeScene, id: String, small: Boolean = false, placed: Boolean = false, grab: Offset = Offset.Zero) =
        DragSession(id, PointerId(1), mapOf(id to scene.centre(id)), grab, false, placed, small, camera.screen(scene.centre(id) + grab))

    @Test
    fun theHeldBubbleStaysWhereItWasPressedUnderTheFinger() {
        val s = scene("a", "b")
        val d = hold(s, "b", grab = Offset(10f, -8f))
        d.finger = Offset(300f, 40f)
        assertEquals(Offset(290f, 48f), d.centre(camera))
    }

    @Test
    fun linksWhenTheHeldBubbleOverlapsSomeoneNotWhenTheFingerDoes() {
        val s = scene("a", "b", "c")
        // Pressed low on b's bubble: the finger sits 20 below the bubble's centre.
        val d = hold(s, "b", grab = Offset(0f, 20f))
        d.finger = camera.screen(s.centre("c") + Offset(0f, 20f))
        d.aim(s, camera, radius, 28f)
        assertEquals("c", d.target)
        assertEquals(Drop.Link("b", "c"), d.drop(camera))

        // The finger right on a while the bubble sits well above it: not over anyone.
        val e = hold(s, "b", grab = Offset(0f, 60f))
        e.finger = camera.screen(s.centre("a"))
        e.aim(s, camera, radius, 28f)
        assertNull(e.target)
    }

    @Test
    fun theTargetHoldsUntilTheBubblesStopTouching() {
        val s = scene("a", "b", "c")
        val d = hold(s, "b")
        d.finger = camera.screen(s.centre("c"))
        d.aim(s, camera, radius, 28f)
        // Past where it would first pick c (1.5 radii) but still touching (under 2.2).
        d.finger = camera.screen(s.centre("c") + Offset(-50f, 0f))
        assertTrue(!d.aim(s, camera, radius, 28f))
        assertEquals("c", d.target)
        d.finger = camera.screen(s.centre("c") + Offset(-60f, 0f))
        d.aim(s, camera, radius, 28f)
        assertNull(d.target)
    }

    @Test
    fun letGoAnywhereElseDoesWhatTheHintSays() {
        val s = scene("a", placed = mapOf("x" to (3f to 2f)))
        val loose = hold(s, "x", small = true, placed = true)
        loose.finger = Offset(900f, 900f)
        loose.aim(s, camera, radius, 28f)
        assertEquals("Place here", loose.hint { it })
        assertEquals(Drop.Place("x", Offset(900f, 900f)), loose.drop(camera))
        loose.overDrawer = true
        assertEquals("Put back", loose.hint { it })
        assertEquals(Drop.PutBack("x"), loose.drop(camera))

        val mine = hold(s, "a")
        mine.finger = Offset(900f, 900f)
        assertEquals(Drop.Return, mine.drop(camera))
    }

    @Test
    fun theSceneFindsTheNearestPersonWithoutScanningEveryone() {
        val s = scene(*Array(500) { "p$it" })
        assertEquals("p250", s.nearest(Offset(25_010f, 5f), 40f))
        assertNull(s.nearest(Offset(25_050f, 0f), 40f))
        assertEquals("p251", s.nearest(Offset(25_010f, 5f), 200f) { it == "p250" })
    }

    @Test
    fun edgesScrollFasterTheCloserTheFinger() {
        val size = IntSize(1000, 2000)
        assertEquals(Offset.Zero, edgePush(Offset(500f, 1000f), size, 100f, 1f))
        assertEquals(Offset(0.5f, 0f), edgePush(Offset(50f, 1000f), size, 100f, 1f))
        assertEquals(Offset(0f, -1f), edgePush(Offset(500f, 2000f), size, 100f, 1f))
    }
}
