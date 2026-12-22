package be.ap.nowaste.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val CLOCK_TICK_MS = 60_000L

/** The time now, and again every minute: pickup windows also pass when nothing changes in Firestore. */
fun minuteClock(): Flow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(CLOCK_TICK_MS)
    }
}
