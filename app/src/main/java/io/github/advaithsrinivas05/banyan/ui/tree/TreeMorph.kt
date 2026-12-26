package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.IntSize
import io.github.advaithsrinivas05.banyan.ui.common.Camera

/**
 * People let go: drawn at [at] (world points) until [id] reaches [spot] in the tree's state, then glided from there,
 * so a drop neither flickers nor jumps while the new spot is saved. With no [spot] they glide back to where they
 * were. [nodes] draws people coming out of the drawer, who aren't in the tree until they land.
 */
class Landing(val id: String, val spot: Pair<Float, Float>?, val at: Map<String, Offset>, val nodes: Map<String, TreeNode>)

/**
 * Smooths every change to where people sit: someone hidden or shown, a small tree placed, a link that reflows the
 * tree. One person stays still on screen: [pin] if an action named them, else whoever in the main tree is nearest
 * the middle. The new scene is shifted so they don't move, so the camera never jumps; everyone else glides from
 * where they're drawn right now (so a glide cut short carries on), people leaving shrink into the pinned person and
 * people arriving grow out of them. [t] runs 0 to 1 over each change.
 *
 * Saved with the person nearest the middle and where they were, so a tree that comes back after another page (where
 * someone may have been added, moving everyone in the layout) puts that person back on the same spot.
 */
class Morph(private var origin: Offset = Offset.Zero, private var anchor: Pair<String, Offset>? = null) {
    var pin: String? = null
    var t by mutableFloatStateOf(1f)
    var runs by mutableIntStateOf(0)
    var landing by mutableStateOf<Landing?>(null)
    var still: String? = null
        private set
    var gone: Map<String, TreeNode> = emptyMap()
        private set
    var old: TreeScene? = null
        private set

    // The camera stays where it is for this view change, because an action pinned someone.
    var keepCamera = false
    private var from: Map<String, Offset> = emptyMap()
    private var last: TreeScene? = null
    private var camera: Camera? = null
    private var size = IntSize.Zero

    val animating get() = t < 1f

    private fun pinAt(scene: TreeScene) = still?.takeIf { it in scene }?.let(scene::centre)

    /** Where [id] is drawn now in [scene]: landing, mid-glide or at rest. */
    fun at(scene: TreeScene, id: String): Offset {
        landing?.at?.get(id)?.let { return it }
        val to = if (id in scene) scene.centre(id) else pinAt(scene) ?: from.getValue(id)
        if (t >= 1f) return to
        return lerp(from[id] ?: pinAt(scene) ?: to, to, t)
    }

    /** Arriving people fade and grow in, leaving ones fade and shrink out. */
    fun fade(scene: TreeScene, id: String) = when {
        t >= 1f || id in landing?.at.orEmpty() -> 1f
        id !in from -> t
        id !in scene -> 1f - t
        else -> 1f
    }

    fun follow(state: TreeState, pitch: Float, row: Float, camera: Camera, size: IntSize): TreeScene {
        this.camera = camera
        this.size = size
        last?.let { if (it.state === state && it.pitch == pitch && it.row == row && anchor == null) return it }
        var scene = TreeScene(state, pitch, row, origin)
        anchor?.let { (id, at) ->
            if (id in scene) {
                origin += at - scene.centre(id)
                scene = TreeScene(state, pitch, row, origin)
            }
            anchor = null
        }
        val prev = last
        if (prev != null && prev.state !== state && !camera.ox.isNaN()) {
            val common = prev.state.nodes.keys.filter { it in scene }
            val mid = camera.world(Offset(size.width / 2f, size.height / 2f))
            // Placed small trees sit where they were put, so only the main tree is a steady thing to hold still.
            val main = common.filter { it in state.layout.x && it in prev.state.layout.x }
            val a = pin?.takeIf { it in common } ?: main.ifEmpty { common }.minByOrNull { (prev.centre(it) - mid).getDistance() }
            if (a != null) {
                origin += prev.centre(a) - scene.centre(a)
                scene = TreeScene(state, pitch, row, origin)
            }
            val land = landing?.takeIf { it.spot != null && state.positions[it.id] == it.spot }
            val moved = prev.state.nodes.keys != state.nodes.keys || common.any { prev.centre(it) != scene.centre(it) }
            if (moved || land != null) {
                still = pin?.takeIf { it == a }
                keepCamera = still != null && (prev.state.view.mode != state.view.mode || prev.state.root != state.root)
                from = prev.state.nodes.keys.associateWith { at(prev, it) } + land?.at.orEmpty()
                gone = prev.state.nodes.filterKeys { it !in state.nodes }
                old = prev
                if (land != null) landing = null
                t = 0f
                runs++
            }
            pin = null
        }
        last = scene
        return scene
    }

    /** Glides the landing people from where they were let go when their spot is the one they already had. */
    fun landInPlace(scene: TreeScene) {
        val land = landing ?: return
        from = scene.state.nodes.keys.associateWith { at(scene, it) } + land.at
        gone = emptyMap()
        old = null
        still = null
        landing = null
        t = 0f
        runs++
    }

    /** Whoever is nearest the middle of the screen, and where they are. */
    private fun middle(): Pair<String, Offset>? {
        val g = last ?: return null
        val c = camera?.takeIf { !it.ox.isNaN() } ?: return null
        val mid = c.world(Offset(size.width / 2f, size.height / 2f))
        return g.state.nodes.keys.minByOrNull { (g.centre(it) - mid).getDistance() }?.let { it to g.centre(it) }
    }

    companion object {
        val Saver = listSaver<Morph, Any>(
            save = { m -> listOf(m.origin.x, m.origin.y) + m.middle()?.let { (id, at) -> listOf(id, at.x, at.y) }.orEmpty() },
            restore = { v ->
                val anchor = if (v.size == 5) v[2] as String to Offset(v[3] as Float, v[4] as Float) else null
                Morph(Offset(v[0] as Float, v[1] as Float), anchor)
            }
        )
    }
}
