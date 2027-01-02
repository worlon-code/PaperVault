package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.PasswordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormsTest {
    private val bank = PasswordEntry(1, "Bank statement", favorite = true, tags = listOf("Banking"))
    private val payslip = PasswordEntry(2, "Payslip", tags = listOf("Work", "tax"))
    private val all = listOf(bank, payslip)

    @Test fun `tags are split, trimmed and not repeated`() {
        assertEquals(listOf("Banking", "Tax"), tagsFrom(" Banking, ,Tax ,Banking,"))
        assertEquals(emptyList<String>(), tagsFrom("  "))
    }

    @Test fun `the add form needs a name and the same password twice`() {
        assertEquals(AddProblem.NoName, addProblem(" ", "made-up", "made-up"))
        assertEquals(AddProblem.NoPassword, addProblem("Bank", "", ""))
        assertEquals(AddProblem.Mismatch, addProblem("Bank", "made-up", "made-up "))
        assertNull(addProblem("Bank", " made-up ", " made-up "))
    }

    @Test fun `search looks at names and tags, and chips narrow the list`() {
        assertEquals(all, filtered(all, "", Filter.All))
        assertEquals(listOf(bank), filtered(all, "STATE", Filter.All))
        assertEquals(listOf(payslip), filtered(all, "tax", Filter.All))
        assertEquals(listOf(bank), filtered(all, "", Filter.Favorites))
        assertEquals(listOf(payslip), filtered(all, "", Filter.Tag("Work")))
        assertEquals(emptyList<PasswordEntry>(), filtered(all, "bank", Filter.Tag("Work")))
        assertEquals(listOf("Banking", "tax", "Work"), allTags(all))
    }
}
