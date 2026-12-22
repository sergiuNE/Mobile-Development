package be.ap.nowaste.data.auth

import be.ap.nowaste.data.isNoInternet
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.Firebase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

// Firebase keeps retrying on a bad connection, so give up after this and show "no internet"
private const val NETWORK_TIMEOUT_MS = 15_000L

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val firestore: FirebaseFirestore = Firebase.firestore,
) {
    private val users = firestore.collection("users")

    /** Role of the logged-in user, or null when nobody is logged in. */
    suspend fun currentUserRole(): UserRole? {
        val uid = auth.currentUser?.uid ?: return null
        return mapErrors { fetchRole(uid) }
    }

    suspend fun login(email: String, password: String): UserRole = mapErrors {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        fetchRole(result.user!!.uid)
    }

    suspend fun register(name: String, email: String, password: String, role: UserRole): UserRole =
        mapErrors {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val profile = mapOf("name" to name, "email" to email, "role" to role.value)
            try {
                users.document(result.user!!.uid).set(profile).await()
            } catch (e: Exception) {
                // Also runs on a timeout from mapErrors
                // Without a profile the account has no role, so remove it and let the user retry
                result.user?.delete()
                throw e
            }
            role
        }

    suspend fun sendPasswordReset(email: String) = mapErrors {
        auth.sendPasswordResetEmail(email).await()
        Unit
    }

    /** Name, email and role from users/{uid} (profile screen). */
    suspend fun currentProfile(): UserProfile = mapErrors {
        val user = auth.currentUser ?: throw AuthException(AuthError.PROFILE_MISSING)
        val snapshot = users.document(user.uid).get().await()
        val role = UserRole.fromValue(snapshot.getString("role")) ?: throw AuthException(AuthError.PROFILE_MISSING)
        UserProfile(
            name = snapshot.getString("name").orEmpty(),
            email = snapshot.getString("email") ?: user.email.orEmpty(),
            role = role,
        )
    }

    /** Only the name changes: the security rules refuse a new role. */
    suspend fun updateName(name: String) = mapErrors {
        val uid = auth.currentUser?.uid ?: throw AuthException(AuthError.PROFILE_MISSING)
        users.document(uid).update("name", name).await()
        Unit
    }

    fun logout() = auth.signOut()

    private suspend fun fetchRole(uid: String): UserRole {
        val snapshot = users.document(uid).get().await()
        // Registration stopped halfway: remove the account without a profile, so the email can be used to sign up again.
        // Only when the server says so: a missing profile in the local cache proves nothing.
        if (!snapshot.exists() && !snapshot.metadata.isFromCache) {
            try {
                auth.currentUser?.delete()?.await()
            } catch (e: FirebaseException) {
                // Firebase only allows this shortly after a login: then the next login removes it
            }
        }
        return UserRole.fromValue(snapshot.getString("role")) ?: run {
            // Sign out, otherwise the app would get stuck on this account at every launch
            auth.signOut()
            throw AuthException(AuthError.PROFILE_MISSING)
        }
    }

    private suspend fun <T> mapErrors(block: suspend () -> T): T = try {
        withTimeoutOrNull(NETWORK_TIMEOUT_MS) { block() } ?: throw AuthException(AuthError.NO_INTERNET)
    } catch (e: AuthException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw AuthException(e.toAuthError(), e)
    }

    private fun Exception.toAuthError(): AuthError = when (this) {
        // WeakPassword extends InvalidCredentials, so it has to come first
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthInvalidCredentialsException ->
            if (errorCode == "ERROR_INVALID_EMAIL") AuthError.INVALID_EMAIL else AuthError.INVALID_CREDENTIALS
        is FirebaseAuthInvalidUserException -> AuthError.INVALID_CREDENTIALS
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
        is FirebaseAuthUserCollisionException -> AuthError.EMAIL_IN_USE
        is FirebaseNetworkException -> AuthError.NO_INTERNET
        else -> if (isNoInternet()) AuthError.NO_INTERNET else AuthError.UNKNOWN
    }
}
