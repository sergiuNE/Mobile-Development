package be.ap.nowaste.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RetryOnceTest {

    private var tries = 0

    /** Fails the first [failures] times. */
    private fun reserve(failures: Int, shouldRetry: Boolean = true): String = runBlocking {
        retryOnce({ shouldRetry }) {
            tries++
            if (tries <= failures) throw IllegalStateException("refused")
            "code"
        }
    }

    @Test
    fun succeedsOnTheSecondTry() {
        assertEquals("code", reserve(failures = 1))
        assertEquals(2, tries)
    }

    @Test
    fun givesUpAfterTheSecondTry() {
        assertThrows(IllegalStateException::class.java) { reserve(failures = 2) }
        assertEquals(2, tries)
    }

    @Test
    fun otherErrorsAreNotRetried() {
        assertThrows(IllegalStateException::class.java) { reserve(failures = 1, shouldRetry = false) }
        assertEquals(1, tries)
    }
}
