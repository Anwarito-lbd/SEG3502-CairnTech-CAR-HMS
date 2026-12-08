package seg3102.carhms.infrastructure.security

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.PasswordHasher

@Component
class BCryptPasswordHasher : PasswordHasher {
    private val encoder = BCryptPasswordEncoder(10)

    override fun encode(rawPassword: String): String = encoder.encode(rawPassword)

    override fun matches(rawPassword: String, encodedHash: String): Boolean =
        encoder.matches(rawPassword, encodedHash)
}
