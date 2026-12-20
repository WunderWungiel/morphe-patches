package io.github.wunderwungiel.patches.eduvulcan

import com.google.gson.JsonArray
import com.google.gson.JsonParser
import io.github.wunderwungiel.patches.eduvulcan.runtime.ContactsMapper
import kotlin.test.*

class ContactsMapperTest {
    private fun rows(text: String) = JsonParser.parseString(text).asJsonArray

    private fun employees(rows: JsonArray) = ContactsMapper.map(rows, JsonArray(), JsonArray())

    @Test
    fun `keep disambiguated mailboxes even when names coincide`() {
        val contacts = employees(rows("""[
            {"skrzynkaGlobalKey":"a","nazwa":"Żaneta Test","oddzial":null,"pseudonim":"A","hasInternetAccess":true},
            {"skrzynkaGlobalKey":"b","nazwa":"Żaneta Test","oddzial":"2A","pseudonim":null,"hasInternetAccess":false}
        ]"""))
        assertEquals(listOf("a", "b"), contacts.map { it.asJsonObject["GlobalKey"].asString })
        assertEquals(listOf("Żaneta Test (A)", "Żaneta Test"), contacts.map { it.asJsonObject["Name"].asString })
        assertTrue(contacts.all { it.asJsonObject["Group"].asString == "P" })
        assertEquals("2A", contacts[1].asJsonObject["Extras"].asJsonObject["DisplayedClass"].asString)
    }

    @Test
    fun `reject missing and conflicting mailbox identities`() {
        assertFails { employees(rows("""[{"nazwa":"A"}]""")) }
        assertFails { employees(rows("""[{"nazwa":"A","skrzynkaGlobalKey":""}]""")) }
        assertFails { employees(rows("""[{"nazwa":"A","skrzynkaGlobalKey":"a"},{"nazwa":"B","skrzynkaGlobalKey":"a"}]""")) }
        assertEquals(1, employees(rows("""[{"nazwa":"A","skrzynkaGlobalKey":"a"},{"nazwa":"A","skrzynkaGlobalKey":"a"}]""")).size())
    }
}
