package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.IntSize
import io.github.advaithsrinivas05.banyan.ui.common.Camera

/** What letting go of a held person does. */
sealed interface Drop {
    /** Opens the relation sheet for [from] and [to]. */
    data class Link(val from: String, val to: String) : Drop

    /** Places or moves [id]'s small tree so that [id] sits at [at], a world point. */
    data class Place(val id: String, val at: Offset) : Drop

    /** Puts [id]'s placed small tree back in the drawer. */
    data class PutBack(val id: String) : Drop

    /** Someone in your tree goes back to their place. */
    data object Return : Drop
}

/**
 * One person being held, with [start] holding the world centre of everyone moving with them (their whole small tree
 * when it's placed) as the drag began. [grab] is where the finger pressed, from the held bubble's centre in world
 * units, so the bubble stays under the finger at that spot. [pointer] is the finger, tracked from the screen's root
 * so the drag survives whatever started it leaving the screen (a drawer that closes, a list that recycles).
 *
 * [target] is who letting go would link to, and the ring, the hint and the drop all read it, so they always agree.
 */
@Stable
class DragSession(
    val id: String,
    val pointer: PointerId,
    val start: Map<String, Offset>,
    val grab: Offset,
    val fromDrawer: Boolean,
    private val placed: Boolean,
    private val small: Boolean,
    finger: Offset
) {
    val members get() = start.keys
    var finger by mutableStateOf(finger)
    var target by mutableStateOf<String?>(null)
        private set
    var overDrawer by mutableStateOf(false)

    /** Where the held bubble is in the world now. */
    fun centre(camera: Camera) = camera.world(finger) - grab

    /** How far the held people have moved in the world. */
    fun shift(camera: Camera) = centre(camera) - start.getValue(id)

    /**
     * Picks who the held bubble is over: the nearest person whose bubble it overlaps. On screen that is within 1.5
     * bubble radii, or [minReach] when zoomed far out; whoever is picked stays picked until the bubbles stop
     * touching, so the ring doesn't flicker between neighbours. Returns true when the pick changed.
     */
    fun aim(scene: TreeScene, camera: Camera, radius: Float, minReach: Float): Boolean {
        val at = centre(camera)
        val s = camera.scale
        val enter = maxOf(radius * s * 1.5f, minReach) / s
        val keep = maxOf(radius * s * 2.2f, minReach * 1.5f) / s
        val held = target?.takeIf { it in scene && (scene.centre(it) - at).getDistance() <= keep }
        val next = held ?: scene.nearest(at, enter) { it in start }
        if (next == target) return false
        target = next
        return true
    }

    /** What letting go now does: the same thing the hint above the bubble says. */
    fun drop(camera: Camera): Drop {
        val to = target
        return when {
            to != null -> Drop.Link(id, to)
            placed && overDrawer -> Drop.PutBack(id)
            small -> Drop.Place(id, centre(camera))
            else -> Drop.Return
        }
    }

    /** The hint above the held bubble, from [nameOf] the target's tree label. */
    fun hint(nameOf: (String) -> String?): String {
        val to = target
        return when {
            to != null -> "Link to ${nameOf(to).orEmpty()}"
            placed && overDrawer -> "Put back"
            small -> "Place here"
            else -> "Drop on someone to link"
        }
    }
}

/**
 * How fast to scroll the tree, in pixels per millisecond, while a finger at [at] holds near an edge of a [size]
 * screen: zero outside the [edge] band, rising to [speed] at the very edge. The camera moves the other way, so the
 * tree beyond that edge comes into view.
 */
fun edgePush(at: Offset, size: IntSize, edge: Float, speed: Float): Offset {
    fun push(v: Float, max: Int) = when {
        v < edge -> (edge - v) / edge * speed
        v > max - edge -> -(v - (max - edge)) / edge * speed
        else -> 0f
    }
    return Offset(push(at.x, size.width), push(at.y, size.height))
}
