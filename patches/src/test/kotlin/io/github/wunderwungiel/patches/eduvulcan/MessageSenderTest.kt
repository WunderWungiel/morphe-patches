package io.github.wunderwungiel.patches.eduvulcan

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.wunderwungiel.patches.eduvulcan.runtime.*
import java.io.IOException
import kotlin.test.*

class MessageSenderTest {
    private val portal = FakePortal()
    private val journal = FakePortal.Journal()
    private val binding = assertNotNull(MailboxBinding.parse("account",
        """{"state":0,"message_box":"{\"GlobalKey\":\"box-1\"}"}""", 1, "city", "HebeCE", "https://m.vulcan.net.pl/city/api"))
    private val original = "11111111-1111-4111-8111-111111111111"
    private val thread = "22222222-2222-4222-8222-222222222222"
    private val submitted = "33333333-3333-4333-8333-333333333333"
    private val retry = "44444444-4444-4444-8444-444444444444"
    private var sentKey: String? = null
    private var sentSubject = "Test"
    private var sentBody = ""
    private var loseAnswer = false
    private var commit = true
    private var time = 1000L

    private fun sender(): MessageSender {
        val session = WebSession(PortalSite("city"), "box-1", portal, FakePortal.Login(), CookieJar(), "TestAgent") { }
        return MessageSender(SendReconciliation(journal) { time }, session, binding) { true }
    }

    private fun message(global: String = submitted, reply: Boolean = false): JsonObject = JsonParser.parseString("""{
        "Id":"55555555-5555-4555-8555-555555555555", "GlobalKey":"$global", "ThreadKey":"${if (reply) original else global}",
        "Owner":"box-1", "Subject":"${if (reply) "RE: " else ""}Test", "Content":"Hello & <world>\nAgain", "Folder":2,
        "Sender":{"Id":"box-1","GlobalKey":"box-1","Name":"Owner"},
        "Receiver":[{"Id":"recipient","GlobalKey":"recipient","Name":"Recipient"}],"Attachments":[]
    }""").asJsonObject

    private fun row(key: String, subject: String) = """{"apiGlobalKey":"$key","id":42,"temat":"$subject","przeczytana":true,"wazna":false,"wycofana":false}"""

    init {
        portal.api = { path ->
            val key = sentKey
            when {
                path.startsWith("Pracownicy?") -> FakePortal.json("""[{"skrzynkaGlobalKey":"recipient","nazwa":"Recipient"}]""")
                path.startsWith("Uczniowie?") -> FakePortal.json("""[{"skrzynkaGlobalKey":"pupil","nazwa":"Pupil","oddzial":"2A"}]""")
                path.startsWith("Opiekunowie?") -> FakePortal.json("""[{"skrzynkaGlobalKey":"guardian","nazwa":"Guardian","oddzial":"2A"}]""")
                path.startsWith("OdebraneSkrzynka?") -> FakePortal.json("[${row(original, "Test") }]")
                path.startsWith("WyslaneSkrzynka?") -> FakePortal.json(if (key == null) "[]" else "[${row("sent-row", sentSubject)}]")
                path.endsWith(original) -> FakePortal.json("""{"id":42,"apiGlobalKey":"$thread","uzytkownikSkrzynkaGlobalKey":"box-1","nadawcaSkrzynkaGlobalKey":"recipient","temat":"Test","tresc":"<p>Original</p>"}""")
                path.startsWith("WiadomoscOdpowiedzPrzekaz?") -> FakePortal.json("""{"id":42,"apiGlobalKey":"$key","uzytkownikSkrzynkaGlobalKey":"box-1","nadawcaSkrzynkaGlobalKey":"box-1"}""")
                path.startsWith("WiadomoscSzczegoly?") -> FakePortal.json("""{"apiGlobalKey":"${path.substringAfter('=')}","data":"2026-12-20T08:00:00+01:00","temat":"$sentSubject","nadawca":"Owner","tresc":"$sentBody","zalaczniki":[]}""")
                path.startsWith("WiadomoscOdbiorcy?") -> FakePortal.json("""[{"nazwa":"Recipient","dataPrzeczytania":null}]""")
                else -> error("unexpected synthetic endpoint $path")
            }
        }
        portal.write = { request ->
            val body = JsonParser.parseString(request.substringAfter(' ').substringAfter(' ')).asJsonObject
            if (commit) {
                sentKey = body["globalKey"].asString
                sentSubject = body["tytul"].asString
                sentBody = body["tresc"].asString
            }
            if (loseAnswer) throw IOException("response lost")
            FakePortal.json("null")
        }
    }

    @Test fun `new mail uses mailbox keys and a fresh thread and reconciles the portal key`() {
        val result = sender().send(message())
        assertEquals("sent-row", result["Id"].asString)
        val request = portal.writes.single()
        assertTrue(request.startsWith("POST WiadomoscNowa "))
        val body = JsonParser.parseString(request.substringAfter("WiadomoscNowa ")).asJsonObject
        assertEquals(submitted, body["globalKey"].asString)
        assertEquals(submitted, body["watekGlobalKey"].asString)
        assertEquals("box-1", body["nadawcaSkrzynkaGlobalKey"].asString)
        assertEquals("recipient", body["adresaciSkrzynkiGlobalKeys"].asJsonArray[0].asString)
        assertEquals("Hello &amp; &lt;world&gt;<br>Again", body["tresc"].asString)
        assertEquals(0, body["zalaczniki"].asJsonArray.size())
    }

    @Test fun `reply uses original inbox key and actual reply context thread`() {
        assertEquals("RE: Test", sender().send(message(reply = true))["Subject"].asString)
        val request = portal.writes.single()
        assertTrue(request.startsWith("POST WiadomoscOdpowiedzPrzekaz "))
        val body = JsonParser.parseString(request.substringAfter("WiadomoscOdpowiedzPrzekaz ")).asJsonObject
        assertEquals(original, body["odpowiedziana"].asString)
        assertEquals(thread, body["watekGlobalKey"].asString)
    }

    @Test fun `lost answer reconciles and retries with a new mobile ID never post again`() {
        loseAnswer = true
        assertEquals("sent-row", sender().send(message())["Id"].asString)
        assertEquals("sent-row", sender().send(message(retry))["Id"].asString)
        assertEquals(1, portal.writes.size)
    }

    @Test fun `uncertain send remains pending after restart even when sent is empty`() {
        loseAnswer = true
        commit = false
        assertFails { sender().send(message()) }
        assertFails { sender().send(message(retry)) }
        assertEquals(1, portal.writes.size)
    }

    @Test fun `offline preflight can be retried after reconnect`() {
        portal.offline = true
        assertFails { sender().send(message()) }
        assertTrue(journal.entries.isEmpty())
        portal.offline = false
        sender().send(message(retry))
        assertEquals(1, portal.writes.size)
    }

    @Test fun `delayed commit can be reconciled after process restart`() {
        loseAnswer = true
        commit = false
        assertFails { sender().send(message()) }
        sentKey = submitted
        sentBody = "Hello &amp; &lt;world&gt;<br>Again"
        time += 60 * 60 * 1000
        assertEquals("sent-row", sender().send(message(retry))["Id"].asString)
        assertEquals(1, portal.writes.size)
    }

    @Test fun `reconcile a pending reply after its original message is moved`() {
        loseAnswer = true
        commit = false
        assertFails { sender().send(message(reply = true)) }
        sentKey = submitted
        sentSubject = "RE: Test"
        sentBody = "Hello &amp; &lt;world&gt;<br>Again"
        val api = portal.api
        portal.api = { path -> if (path.startsWith("OdebraneSkrzynka?")) FakePortal.json("[]") else api(path) }
        assertEquals("sent-row", sender().send(message(retry, reply = true))["Id"].asString)
        assertEquals(1, portal.writes.size)
    }

    @Test fun `handle the actual app envelope through the Messages client`() {
        val client = MessagesClient(object : MessagesClient.Host {
            override fun accounts() = listOf(binding)
            override fun open(binding: MailboxBinding) = WebSession(PortalSite("city"), binding.box,
                portal, FakePortal.Login(), CookieJar(), "TestAgent") { }
            override fun stored(binding: MailboxBinding) = emptyMap<String, FolderSync.Stored>()
            override fun loginNeeded(account: String) { }
        }, SendReconciliation(journal) { time })
        val envelope = JsonObject().apply { add("Envelope", message()) }
        val call = MessagesBackend.Call(MessagesProtocol.Operation.SEND, emptyMap(), envelope)
        assertEquals("sent-row", client.handle(call).asJsonObject["Id"].asString)
        assertEquals(1, portal.writes.size)
    }

    @Test fun `concurrent taps with fresh UUIDs submit once`() {
        val sender = sender()
        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        try {
            val first = pool.submit<JsonObject> { sender.send(message()) }
            val second = pool.submit<JsonObject> { sender.send(message(retry)) }
            assertEquals(first.get(), second.get())
            assertEquals(1, portal.writes.size)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test fun `a changed recipient count fails reconciliation without repeating the write`() {
        val api = portal.api
        portal.api = { path ->
            if (path.startsWith("WiadomoscOdbiorcy?")) FakePortal.json("""[{"nazwa":"Recipient","dataPrzeczytania":null},{"nazwa":"Extra","dataPrzeczytania":null}]""") else api(path)
        }
        assertFails { sender().send(message()) }
        assertFails { sender().send(message(retry)) }
        assertEquals(1, portal.writes.size)
    }

    @Test fun `send to an authorized pupil with the native stored contact ID`() {
        val recipient = message().getAsJsonArray("Receiver")[0].asJsonObject.apply {
            addProperty("Id", "box-1-pupil")
            addProperty("GlobalKey", "pupil")
            addProperty("Name", "Pupil")
            addProperty("Owner", "box-1")
            addProperty("Group", "U")
        }
        val request = message().apply { add("Receiver", com.google.gson.JsonArray().apply { add(recipient) }) }
        assertEquals("sent-row", sender().send(request)["Id"].asString)
        val body = JsonParser.parseString(portal.writes.single().substringAfter("WiadomoscNowa ")).asJsonObject
        assertEquals("pupil", body["adresaciSkrzynkiGlobalKeys"].asJsonArray[0].asString)
    }

    @Test fun `reject a contact stored under another mailbox even when its global key is authorized`() {
        val request = message().apply {
            getAsJsonArray("Receiver")[0].asJsonObject.addProperty("Id", "box-other-recipient")
        }
        assertFails { sender().send(request) }
        assertTrue(portal.writes.isEmpty())
    }

    @Test fun `reject wrong sender foreign recipients and attachment uploads`() {
        val wrongSender = message().apply { addProperty("Owner", "other") }
        val wrongRecipient = message().apply { getAsJsonArray("Receiver")[0].asJsonObject.addProperty("GlobalKey", "other") }
        val attachment = message().apply { getAsJsonArray("Attachments").add(JsonObject()) }
        for (invalid in listOf(wrongSender, wrongRecipient, attachment)) assertFails { sender().send(invalid) }
        assertTrue(portal.writes.isEmpty())
    }
}
