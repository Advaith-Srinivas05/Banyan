package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.CoupleLine
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.tree.DragSession
import io.github.advaithsrinivas05.banyan.ui.tree.Morph
import io.github.advaithsrinivas05.banyan.ui.tree.TreeCanvas
import io.github.advaithsrinivas05.banyan.ui.tree.TreeMetrics
import io.github.advaithsrinivas05.banyan.ui.tree.TreeNode
import io.github.advaithsrinivas05.banyan.ui.tree.TreeState
import io.github.advaithsrinivas05.banyan.ui.tree.TreeView
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Draws the tree for real, so a crash in recording or drawing it fails here rather than on a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TreeCanvasTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(): TreeState {
        val x = mapOf("a" to 0f, "b" to 1f)
        return TreeState(
            listOf("a", "b").associateWith { TreeNode(Person(id = it, firstName = it.uppercase()), it.uppercase(), null) },
            FamilyLayout(x, x.mapValues { 0 }, listOf(CoupleLine("a", "b", false)), emptyList(), emptyList()),
            "a",
            "a",
            TreeView(),
            emptyMap(),
            emptySet(),
            emptyMap(),
            emptyMap(),
            setOf("a", "b"),
            emptySet()
        )
    }

    @Test
    fun drawsTheTreeAndSomeoneHeld() {
        val camera = Camera().apply { set(1f, 100f, 300f) }
        val morph = Morph()
        composeRule.setContent {
            BanyanTheme {
                val metrics = TreeMetrics(LocalDensity.current)
                val scene = morph.follow(state(), metrics.pitch, metrics.row, camera, androidx.compose.ui.unit.IntSize(1080, 2000))
                val held =
                    DragSession("b", PointerId(1), mapOf("b" to scene.centre("b")), Offset.Zero, false, false, false, Offset(400f, 400f))
                TreeCanvas(scene, camera, morph, metrics, listOf("b"), held, "a", false, Modifier.fillMaxSize())
            }
        }
        composeRule.onRoot().captureToImage()
        // Zoomed out: the tree is recorded again at another detail level, with names drawn at a fixed size.
        composeRule.runOnIdle { camera.set(0.3f, 50f, 50f) }
        composeRule.onRoot().captureToImage()
    }
}
