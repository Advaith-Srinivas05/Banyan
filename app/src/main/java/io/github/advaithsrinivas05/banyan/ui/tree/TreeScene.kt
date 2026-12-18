package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import io.github.advaithsrinivas05.banyan.ui.common.Camera
import kotlin.math.floor

fun Camera.world(screen: Offset) = Offset((screen.x - ox) / scale, (screen.y - oy) / scale)

fun Camera.screen(world: Offset) = Offset(world.x * scale + ox, world.y * scale + oy)

/**
 * Everyone shown in the tree at their world position in pixels: layout units times [pitch] and [row], placed small
 * trees at their own spots, shifted by [origin]. Built once per tree state. A grid of [pitch]-sized cells answers
 * "who is near this point" without scanning everyone, for taps, pickups and aiming a drag on every frame.
 */
class TreeScene(val state: TreeState, val pitch: Float, val row: Float, val origin: Offset) {
    private val index = HashMap<String, Int>(state.nodes.size * 2)
    private val ids = arrayOfNulls<String>(state.nodes.size)
    private val xs = FloatArray(state.nodes.size)
    private val ys = FloatArray(state.nodes.size)
    private val grid = HashMap<Long, MutableList<Int>>()

    init {
        var i = 0
        for (id in state.nodes.keys) {
            val (lx, ly) = state.positions[id]
                ?: (state.layout.x.getValue(id) to state.layout.generation.getValue(id).toFloat())
            ids[i] = id
            xs[i] = origin.x + lx * pitch
            ys[i] = origin.y + ly * row
            index[id] = i
            grid.getOrPut(cellOf(xs[i], ys[i])) { ArrayList(2) } += i
            i++
        }
    }

    private fun cellOf(x: Float, y: Float) = cellKey(floor(x / pitch).toInt(), floor(y / pitch).toInt())

    private fun cellKey(cx: Int, cy: Int) = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)

    operator fun contains(id: String) = id in index

    fun centre(id: String): Offset = index.getValue(id).let { Offset(xs[it], ys[it]) }

    /** Everyone shown, with a person's width around them. */
    val bounds: Rect by lazy {
        if (xs.isEmpty()) return@lazy Rect.Zero
        Rect(xs.min(), ys.min(), xs.max(), ys.max()).inflate(pitch)
    }

    /** The person whose centre is nearest [p] and no further than [within], leaving out anyone [skip] says to. */
    fun nearest(p: Offset, within: Float, skip: (String) -> Boolean = { false }): String? {
        val reach = (within / pitch).toInt() + 1
        val cx = floor(p.x / pitch).toInt()
        val cy = floor(p.y / pitch).toInt()
        var best: String? = null
        var bestD = within * within
        for (gx in cx - reach..cx + reach) {
            for (gy in cy - reach..cy + reach) {
                val cell = grid[cellKey(gx, gy)] ?: continue
                for (i in cell) {
                    val dx = xs[i] - p.x
                    val dy = ys[i] - p.y
                    val d = dx * dx + dy * dy
                    val id = ids[i]!!
                    if (d <= bestD && !skip(id)) {
                        bestD = d
                        best = id
                    }
                }
            }
        }
        return best
    }
}
