package de.kruemelopment.org.memo_sql.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordMaskerTest {
    @Test
    fun masksCharactersWhilePreservingLineBreaks() {
        assertEquals("•••••\n•••", PasswordMasker.mask("Hallo\n123"))
        assertEquals("", PasswordMasker.mask(""))
    }
}
