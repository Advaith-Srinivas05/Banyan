package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.AutoBackup
import io.github.advaithsrinivas05.banyan.data.BackupOften
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupsTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun onlyOlderAutomaticBackupsAreDeleted() {
        val names = listOf(
            "Banyan auto 2026-12-20 0900.banyan",
            "Banyan auto 2026-12-22 0900.banyan",
            "Banyan 2026-12-01.banyan",
            "Banyan auto 2026-12-21 0900.banyan",
            "notes.txt"
        )
        assertEquals(listOf("Banyan auto 2026-12-20 0900.banyan"), stale(names, 2))
        assertEquals(emptyList<String>(), stale(names, 5))
    }

    @Test
    fun aBackupIsDueOnceItsTimeHasCome() {
        val weekly = AutoBackup(on = true, often = BackupOften.WEEKLY, folder = "content://tree", last = 0)
        assertFalse(weekly.due(6 * day))
        assertTrue(weekly.due(7 * day))
        assertTrue(weekly.copy(last = null).due(0))
        assertFalse(weekly.copy(folder = null).due(30 * day))
        assertFalse(weekly.copy(on = false).due(30 * day))
    }
}
