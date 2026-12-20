package io.github.wunderwungiel.patches.eduvulcan

import io.github.wunderwungiel.patches.eduvulcan.runtime.CookieJar
import io.github.wunderwungiel.patches.eduvulcan.runtime.PortalLogin.Outcome
import io.github.wunderwungiel.patches.eduvulcan.runtime.PortalSite
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException.Reason
import io.github.wunderwungiel.patches.eduvulcan.runtime.WebSession
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import kotlin.test.*

class WebSessionTest {
    private val portal = FakePortal()
    private val login = FakePortal.Login()
    private val waits = mutableListOf<Long>()

    private fun session(jar: CookieJar = CookieJar()) =
        WebSession(PortalSite("city"), "box-1", portal, login, jar, "TestAgent") { waits += it }

    private fun reason(block: () -> Unit) = assertFailsWith<SessionException> { block() }.reason

    @Test
    fun `log in once and reuse the session`() {
        portal.api = { FakePortal.json("""["$it"]""") }
        val session = session()
        assertEquals("""["Test?a=1"]""", session.get("api/Test?a=1").toString())
        session.get("api/Test")
        assertEquals(1, portal.logins.get())
        assertEquals(listOf(Outcome.SUCCESS), login.outcomes)
        val headers = portal.headers.getValue("GET /city/api/Test")
        assertEquals("XMLHttpRequest", headers["X-Requested-With"])
        assertEquals("https://wiadomosci.eduvulcan.pl/city/App", headers["Referer"])
        assertFalse("portal=" in headers.getValue("Cookie"))
    }

    @Test
    fun `saved cookies avoid a login after a restart`() {
        session().get("api/Test")
        session(CookieJar.parse(assertNotNull(login.cookies))).get("api/Test")
        assertEquals(1, portal.logins.get())
    }

    @Test
    fun `concurrent requests share one renewal`() {
        val session = session()
        session.get("api/Test")
        portal.expire()
        val pool = Executors.newFixedThreadPool(8)
        val ready = CountDownLatch(8)
        try {
            (1..8).map { pool.submit(Callable { ready.countDown(); ready.await(); session.get("api/Test") }) }.forEach { it.get() }
        } finally { pool.shutdownNow() }
        assertEquals(2, portal.logins.get())
        // The mailbox check runs once per opened session.
        assertEquals(2, portal.sent.count { it.endsWith("api/Skrzynki") })
    }

    @Test
    fun `stop after one recovery when the session is refused again`() {
        portal.api = { FakePortal.page(FakePortal.LOGIN) }
        assertEquals(Reason.UNAVAILABLE, reason { session().get("api/Test") })
        assertTrue(portal.logins.get() <= 2)
    }

    @Test
    fun `refuse a session without the expected mailbox and forget its cookies`() {
        portal.mailboxes = """[{"globalKey":"box-other"}]"""
        val session = session()
        assertEquals(Reason.IDENTITY, reason { session.get("api/Test") })
        assertFalse(portal.sent.any { it.endsWith("api/Test") })
        assertFalse("messages=" in login.cookies.orEmpty())
    }

    @Test
    fun `keep a missing login apart from a network failure`() {
        login.user = null
        assertEquals(Reason.LOGIN_NEEDED, reason { session().get("api/Test") })
        assertEquals(0, login.attempts)
        portal.offline = true
        login.user = "user"
        assertEquals(Reason.UNAVAILABLE, reason { session().get("api/Test") })
        assertEquals(0, login.attempts)
    }

    @Test
    fun `contact nobody without cookies and a usable login`() {
        login.user = null
        assertEquals(Reason.LOGIN_NEEDED, reason { session().get("api/Test") })
        assertTrue(portal.sent.isEmpty())
    }

    @Test
    fun `contact the portal once when the saved cookies are dead and no login is usable`() {
        session().get("api/Test")
        portal.expire()
        login.user = null
        val session = session(CookieJar.parse(assertNotNull(login.cookies)))
        assertEquals(Reason.LOGIN_NEEDED, reason { session.get("api/Test") })
        val before = portal.sent.size
        assertEquals(Reason.LOGIN_NEEDED, reason { session.get("api/Test") })
        // A restart must not try the dead cookies again either.
        assertEquals(Reason.LOGIN_NEEDED, reason { session(CookieJar.parse(assertNotNull(login.cookies))).get("api/Test") })
        assertEquals(before, portal.sent.size)
    }

    @Test
    fun `living cookies work without a usable login`() {
        session().get("api/Test")
        login.user = null
        session(CookieJar.parse(assertNotNull(login.cookies))).get("api/Test")
        assertEquals(1, portal.logins.get())
    }

    @Test
    fun `stop when the portal needs the owner`() {
        for ((answer, outcome) in listOf(
            FakePortal.page(FakePortal.LOGIN) to Outcome.REJECTED,
            FakePortal.redirect("/konto/weryfikacja") to Outcome.VERIFICATION_REQUIRED,
            FakePortal.redirect("/konto/zgody") to Outcome.CONSENT_REQUIRED,
            FakePortal.redirect("/konto/zmianaHasla") to Outcome.PASSWORD_CHANGE_REQUIRED,
        )) {
            login.user = "user"
            portal.loginAnswer = { answer }
            val session = session()
            assertEquals(Reason.LOGIN_NEEDED, reason { session.get("api/Test") })
            val before = portal.sent.size
            assertEquals(Reason.LOGIN_NEEDED, reason { session.get("api/Test") })
            assertEquals(before, portal.sent.size)
            assertEquals(outcome, login.outcomes.last())
        }
    }

    @Test
    fun `wait two seconds once for a busy mailbox`() {
        var calls = 0
        portal.api = { if (++calls == 1) WebSession.Response(409, null, null, emptyList(), "") else FakePortal.json("[1]") }
        assertEquals("[1]", session().get("api/Test").toString())
        assertEquals(listOf(2000L), waits)
        portal.api = { WebSession.Response(409, null, null, emptyList(), "") }
        assertEquals(Reason.UNAVAILABLE, reason { session().get("api/Test") })
    }

    @Test
    fun `server errors and broken JSON are failures and cause no login`() {
        val session = session()
        for (answer in listOf(WebSession.Response(500, null, null, emptyList(), ""), FakePortal.json("{broken"), FakePortal.json(""))) {
            portal.api = { answer }
            assertEquals(Reason.UNAVAILABLE, reason { session.get("api/Test") })
        }
        assertEquals(1, portal.logins.get())
    }

    @Test
    fun `a closed session rejects a late answer and saves nothing more`() {
        val session = session()
        session.get("api/Test")
        login.cookies = null
        portal.api = { session.close(); FakePortal.json("[]") }
        assertEquals(Reason.CLOSED, reason { session.get("api/Test") })
        assertEquals(Reason.CLOSED, reason { session.get("api/Test") })
        assertNull(login.cookies)
    }
}
