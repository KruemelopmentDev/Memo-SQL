package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {

    @Test
    fun roundTripBackupPreservesMultilineFavoriteAndPassword() {
        val original = listOf(
            Memo(1, "Titel 1", "Kat A", "Zeile 1\nZeile 2", "14.12.2026,18:30:00", isFavorite = true, password = "myPassnull"),
            Memo(2, "Titel 2", "Kat B", "Einfach", "14.12.2026,19:00:00", isFavorite = false, password = null)
        )
        val encoded = BackupCodec.encodeBackup(original)
        val parsed = BackupCodec.parseBackup(encoded)

        assertEquals(2, parsed.size)
        assertEquals("Zeile 1\nZeile 2", parsed[0].content)
        assertEquals(true, parsed[0].isFavorite)
        assertEquals("myPassnull", parsed[0].password)
        assertEquals(false, parsed[1].isFavorite)
        assertNull(parsed[1].password)
    }

    @Test
    fun parsesLegacy4And5ColumnBackupsAndIgnoresBlankOrCorruptLines() {
        val legacyRaw = """
            
            Arbeit§%21/Alt 4§%21/Hallo%20leerzeichenWelt§%21/01.01.2024,08:00:00
            Privat§%21/Alt 5§%21/Geheim§%21/02.01.2024,09:00:00§%21/secret123
            ungueltige zeile ohne trenner
        """.trimIndent()

        val parsed = BackupCodec.parseBackup(legacyRaw)
        assertEquals(2, parsed.size)
        assertEquals("Hallo\nWelt", parsed[0].content)
        assertNull(parsed[0].password)
        assertEquals("secret123", parsed[1].password)
    }
}
