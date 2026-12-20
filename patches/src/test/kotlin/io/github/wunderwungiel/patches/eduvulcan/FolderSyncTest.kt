package io.github.wunderwungiel.patches.eduvulcan

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.wunderwungiel.patches.eduvulcan.runtime.FolderSync
import io.github.wunderwungiel.patches.eduvulcan.runtime.FolderSync.Stored
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException.Reason
import java.io.IOException
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class FolderSyncTest {
    /** The web folder, newest first. Like the real one, a page starts with the row of its cursor. */
    private inner class Web(var rows: List<JsonObject>) : FolderSync.Source {
        val cursors = mutableListOf<Long>()
        val fetched: MutableList<String> = Collections.synchronizedList(mutableListOf())
        var beforePage: (Int) -> Unit = { }
        var beforeMessage: (String) -> Unit = { }

        override fun page(cursor: Long, size: Int): JsonArray {
            cursors += cursor
            beforePage(cursors.size)
            return JsonArray().apply { rows.filter { cursor == 0L || it["id"].asLong <= cursor }.take(size).forEach(::add) }
        }

        override fun message(row: JsonObject): JsonObject {
            val key = row["apiGlobalKey"].asString
            beforeMessage(key)
            fetched += key
            return JsonObject().apply { addProperty("Id", key) }
        }
    }

    private var now = 0L

    private fun row(id: Int, read: Boolean = true, important: Boolean = false, withdrawn: Boolean = false, readers: String? = null) =
        JsonParser.parseString("""{"apiGlobalKey":"m-$id","id":$id,"przeczytana":$read,"wazna":$important,"wycofana":$withdrawn,
            "nieprzeczytanePrzeczytanePrzez":${readers?.let { "\"$it\"" }}}""").asJsonObject

    private fun stored(folder: Int = 1, read: Boolean = true, important: Boolean = false, withdrawn: Boolean = false, readers: Int = 0, receivers: Int = 1) =
        Stored(folder, read, important, withdrawn, readers, receivers, true)

    private fun sync(web: Web, known: Map<String, Stored> = emptyMap(), folder: Int = 1, deadline: Long = 100) =
        FolderSync.run(web, folder, known, { now }, deadline)

    private fun ids(result: FolderSync.Result) = result.messages.map { it.asJsonObject["Id"].asString }

    @Test
    fun `read every page once although the cursor row repeats`() {
        for (count in listOf(0, 1, 49, 50, 51, 99, 100, 101, 148)) {
            val web = Web((count downTo 1).map { row(it) })
            val result = sync(web)
            assertEquals((count downTo 1).map { "m-$it" }, ids(result), "count $count")
            assertTrue(result.complete)
            assertEquals(count, web.fetched.size)
        }
    }

    @Test
    fun `return only messages that the app lacks or that changed`() {
        val known = mapOf(
            "m-8" to stored(),
            "m-7" to stored(read = false),
            "m-6" to stored(),
            "m-5" to stored(),
            "m-4" to stored(folder = 3),
            "m-3" to stored(read = false),
        )
        val web = Web(listOf(row(9), row(8), row(7), row(6, important = true), row(5, withdrawn = true), row(4), row(3, read = false)))
        assertEquals(listOf("m-9", "m-7", "m-6", "m-5", "m-4"), ids(sync(web, known)))
        assertEquals(5, web.fetched.size)
    }

    @Test
    fun `notice new readers of a sent message`() {
        val known = (1..5).associate { "m-$it" to stored(folder = 2, readers = 1, receivers = 3) }
        // The web counts unread recipients before read ones.
        val web = Web(listOf(row(5, readers = "2/1"), row(4, readers = "1/2"), row(3, readers = "3/1"), row(2), row(1, readers = "x")))
        assertEquals(listOf("m-4", "m-3", "m-2", "m-1"), ids(sync(web, known, folder = 2)))
    }

    @Test
    fun `survive arrivals and removals between two pages`() {
        val web = Web((120 downTo 1).map { row(it) })
        web.beforePage = { if (it == 2) web.rows = listOf(row(121)) + web.rows.filter { row -> row["id"].asInt != 71 } }
        val result = sync(web)
        // The removed row was already read. The new one belongs to the next sync.
        assertEquals((120 downTo 1).map { "m-$it" }, ids(result))
        assertTrue(result.complete)
    }

    @Test
    fun `refuse pages that do not move on`() {
        val rows = (60 downTo 1).map { row(it) }
        val stuck = object : FolderSync.Source {
            override fun page(cursor: Long, size: Int) = JsonArray().apply { rows.take(size).forEach(::add) }
            override fun message(row: JsonObject) = row
        }
        assertEquals(Reason.UNAVAILABLE, assertFailsWith<SessionException> { FolderSync.run(stuck, 1, emptyMap(), { 0 }, 100) }.reason)
        assertEquals(Reason.UNAVAILABLE, assertFailsWith<SessionException> { sync(Web(listOf(row(1), row(2)))) }.reason)
    }

    @Test
    fun `fail as a whole when a later page or body fails`() {
        val web = Web((80 downTo 1).map { row(it) })
        web.beforePage = { if (it == 2) throw IOException("offline") }
        assertFailsWith<IOException> { sync(web) }
        web.beforePage = { }
        web.beforeMessage = { if (it == "m-3") throw IOException("offline") }
        assertFailsWith<IOException> { sync(web) }
    }

    @Test
    fun `stop in time and continue with the next sync`() {
        val web = Web((120 downTo 1).map { row(it) })
        web.beforePage = { if (it == 2) now = 100 }
        val first = sync(web)
        assertFalse(first.complete)
        assertEquals((120 downTo 71).map { "m-$it" }, ids(first))

        now = 0
        web.beforePage = { }
        val second = sync(web, ids(first).associateWith { stored() })
        assertTrue(second.complete)
        assertEquals((70 downTo 1).map { "m-$it" }, ids(second))
    }

    @Test
    fun `fail when the time was not enough for a single message`() {
        val web = Web(listOf(row(1)))
        web.beforePage = { now = 100 }
        assertEquals(Reason.UNAVAILABLE, assertFailsWith<SessionException> { sync(web) }.reason)
        // Nothing to fetch is a success, however late.
        assertEquals(0, sync(web, mapOf("m-1" to stored())).messages.size())
    }

    @Test
    fun `fetch bodies with bounded concurrency`() {
        val running = AtomicInteger()
        val most = AtomicInteger()
        val web = Web((50 downTo 1).map { row(it) })
        web.beforeMessage = {
            most.accumulateAndGet(running.incrementAndGet(), ::maxOf)
            Thread.sleep(2)
            running.decrementAndGet()
        }
        sync(web)
        assertTrue(most.get() in 2..4, "${most.get()}")
    }
}
