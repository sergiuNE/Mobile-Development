package be.ap.nowaste.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.firestore.FirebaseFirestoreException

/** Firestore reports this code when it cannot reach the server. */
fun Throwable.isNoInternet(): Boolean =
    this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.UNAVAILABLE

/** The security rules refused the request. A transaction may hand the exception back wrapped. */
fun Throwable.isPermissionDenied(): Boolean =
    listOf(this, cause).any { it is FirebaseFirestoreException && it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED }

/** Runs [block], and one more time when it fails with an error for which [shouldRetry] is true. */
suspend fun <T> retryOnce(shouldRetry: (Exception) -> Boolean, block: suspend () -> T): T =
    try {
        block()
    } catch (e: Exception) {
        if (!shouldRetry(e)) throw e
        block()
    }

// Firestore queues writes while offline and only finishes them later, so check first to show "no internet" right away.
fun Context.isOnline(): Boolean {
    val manager = getSystemService(ConnectivityManager::class.java) ?: return false
    val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
    // VALIDATED: the network really reaches the internet (not a captive portal or dead Wi-Fi)
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
