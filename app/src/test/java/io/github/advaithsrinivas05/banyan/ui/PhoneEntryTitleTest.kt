package io.github.advaithsrinivas05.banyan.ui

import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.domain.Direction
import io.github.advaithsrinivas05.banyan.ui.touch.title
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneEntryTitleTest {
    private fun call(direction: Direction, sec: Int) = Interaction(
        personId = "p",
        type = InteractionType.CALL,
        timestamp = 0,
        source = InteractionSource.CALL_LOG,
        direction = direction,
        durationSec = sec
    )

    private fun text(direction: Direction) =
        Interaction(personId = "p", type = InteractionType.SMS, timestamp = 0, source = InteractionSource.SMS_LOG, direction = direction)

    @Test
    fun callsSayWhichWayAndHowLong() {
        assertEquals("Outgoing call, 12 min", call(Direction.OUT, 12 * 60 + 10).title())
        assertEquals("Incoming call, 45 sec", call(Direction.IN, 45).title())
        assertEquals("No answer", call(Direction.OUT, 0).title())
        assertEquals("Missed call", call(Direction.IN, 0).title())
    }

    @Test
    fun textsSayOnlyWhoTexted() {
        assertEquals("You texted", text(Direction.OUT).title())
        assertEquals("They texted", text(Direction.IN).title())
        assertEquals("Texted both ways", text(Direction.BOTH).title())
    }
}
