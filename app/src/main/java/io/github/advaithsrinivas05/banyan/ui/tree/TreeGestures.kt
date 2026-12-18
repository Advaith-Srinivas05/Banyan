package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlinx.coroutines.withTimeoutOrNull

// Holding a person in the drawer picks them up after this long; there a plain move scrolls the list.
private const val DRAWER_HOLD_MS = 250L

/**
 * All of the tree's own touch handling, so pickups, taps, pans and pinches never compete. Press on someone and move
 * to pick them up at once; press on empty space and move to pan; two fingers zoom; a press let go without moving is
 * a tap. [person] says who is under a screen point; [onPickUp] gets them, the finger and where it first pressed.
 */
internal fun Modifier.treeGestures(
    person: (Offset) -> String?,
    onTap: (Offset) -> Unit,
    onPickUp: (id: String, pointer: PointerId, pressed: Offset, now: Offset) -> Unit,
    onMove: (centroid: Offset, pan: Offset, zoom: Float) -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val who = person(down.position)
        var moved = Offset.Zero
        var transform = false
        while (!transform) {
            val e = awaitPointerEvent()
            // A drag the screen is following has taken this finger.
            if (e.changes.any { it.isConsumed }) return@awaitEachGesture
            if (e.changes.count { it.pressed } > 1) {
                transform = true
                continue
            }
            val c = e.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (!c.pressed) {
                onTap(c.position)
                return@awaitEachGesture
            }
            moved += c.positionChange()
            if (moved.getDistance() > viewConfiguration.touchSlop) {
                if (who != null) {
                    c.consume()
                    onPickUp(who, down.id, down.position, c.position)
                    return@awaitEachGesture
                }
                transform = true
            }
        }
        do {
            val e = awaitPointerEvent()
            if (e.changes.any { it.isConsumed }) break
            val zoom = e.calculateZoom()
            val pan = e.calculatePan()
            if (zoom != 1f || pan != Offset.Zero) onMove(e.calculateCentroid(useCurrent = false), pan, zoom)
            e.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (e.changes.any { it.pressed })
    }
}

/**
 * Follows the finger of the drag [session] gives, from the screen's root, before anything under it sees the
 * events: every move goes to [onMove] in this node's coordinates, and lifting the finger to [onUp]. Whatever started
 * the drag may leave the screen meanwhile without ending it.
 */
internal fun Modifier.followDrag(session: () -> DragSession?, onMove: (Offset) -> Unit, onUp: () -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            val s = session() ?: continue
            val c = e.changes.firstOrNull { it.id == s.pointer } ?: continue
            e.changes.forEach { it.consume() }
            if (c.pressed) onMove(c.position) else onUp()
        }
    }
}

/** Picks a drawer person up once they've been held [DRAWER_HOLD_MS] without the list scrolling or the finger lifting. */
internal fun Modifier.holdToPickUp(onPickUp: (pointer: PointerId, at: Offset) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // Null only when the hold ran out; a lift or a scroll returns something.
        val ended = withTimeoutOrNull(DRAWER_HOLD_MS) { waitForUpOrCancellation() ?: down }
        if (ended == null) onPickUp(down.id, down.position)
    }
}
