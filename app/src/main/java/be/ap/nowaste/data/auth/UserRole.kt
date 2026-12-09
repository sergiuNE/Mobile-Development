package be.ap.nowaste.data.auth

data class UserProfile(val name: String, val email: String, val role: UserRole)

// The value is what we store in the "role" field of users/{uid}.
enum class UserRole(val value: String) {
    CUSTOMER("customer"),
    MERCHANT("merchant");

    companion object {
        fun fromValue(value: String?): UserRole? = entries.find { it.value == value }
    }
}
