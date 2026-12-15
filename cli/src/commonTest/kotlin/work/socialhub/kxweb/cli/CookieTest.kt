package work.socialhub.kxweb.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CookieTest {

    @Test
    fun parseCookieStringExtractsValues() {
        val cookie = "lang=ja; auth_token=abc123; ct0=csrf456; guest_id=v1%3Axyz"
        val parsed = parseCookieString(cookie)
        assertEquals("abc123", parsed["auth_token"])
        assertEquals("csrf456", parsed["ct0"])
        assertEquals("v1%3Axyz", parsed["guest_id"])
    }

    @Test
    fun normalizeCookieStringRemovesHeaderPrefix() {
        assertEquals("auth_token=abc; ct0=def", normalizeCookieString(" Cookie: auth_token=abc; ct0=def "))
        assertEquals("auth_token=abc; ct0=def", normalizeCookieString("cookie:auth_token=abc; ct0=def"))
    }

    @Test
    fun credentialsFromCookieExtractsTokens() {
        val credentials = credentialsFromCookie("Cookie: foo=bar; auth_token=abc; ct0=def")
        assertEquals("abc", credentials.authToken)
        assertEquals("def", credentials.csrfToken)
        assertEquals("foo=bar; auth_token=abc; ct0=def", credentials.cookieString)
        assertTrue(credentials.hasUserCredentials())
    }

    @Test
    fun credentialsFromCookieFallsBackToOverrides() {
        val credentials = credentialsFromCookie(
            cookieInput = "foo=bar; ct0=def",
            authTokenOverride = "abc",
        )
        assertEquals("abc", credentials.authToken)
        assertEquals("def", credentials.csrfToken)
        assertEquals("foo=bar; ct0=def; auth_token=abc", credentials.cookieString)
    }

    @Test
    fun credentialsFromCookieFailsWithoutTokens() {
        assertFailsWith<IllegalArgumentException> {
            credentialsFromCookie("foo=bar")
        }
        assertFailsWith<IllegalArgumentException> {
            credentialsFromCookie("auth_token=abc")
        }
    }

    @Test
    fun extractCookieValueReturnsNullWhenMissing() {
        assertNull(extractCookieValue("auth_token=abc", "ct0"))
    }

    @Test
    fun isTruthyParsesCommonValues() {
        assertTrue(isTruthy("1"))
        assertTrue(isTruthy("true"))
        assertTrue(isTruthy("YES"))
        assertFalse(isTruthy("0"))
        assertFalse(isTruthy(null))
    }

    @Test
    fun validateCredentialsRejectsIncompleteCookie() {
        val credentials = Credentials(authToken = "abc")
        assertFailsWith<IllegalArgumentException> {
            validateCredentials(credentials, "test")
        }
    }

    @Test
    fun validateCredentialsAcceptsCookieStringWithTokens() {
        val credentials = Credentials(
            authToken = "abc",
            csrfToken = "def",
            cookieString = "auth_token=abc; ct0=def",
        )
        validateCredentials(credentials, "test")
    }
}
