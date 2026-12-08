package seg3102.carhms.application.services

interface PasswordHasher {
    fun encode(rawPassword: String): String
    fun matches(rawPassword: String, encodedHash: String): Boolean
}
