package io.github.feeeedebu.cambiopalla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    @Test
    fun `si ripristinano solo backup di versioni uguali o precedenti`() {
        assertTrue(versioneCompatibile(1, 1))
        assertTrue(versioneCompatibile(1, 3))
        assertFalse(versioneCompatibile(2, 1))
        assertFalse(versioneCompatibile(0, 1))
    }

    @Test
    fun `nome del file con la data`() {
        assertEquals("cambiopalla-backup-2026-12-02.db", nomeFileBackup(LocalDate.of(2026, 12, 2)))
    }
}
