package seg3102.carhms.infrastructure.security

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.PasswordHasher

/** Implémente PasswordHasher avec BCrypt (Spring Security) : seule l'empreinte salée est stockée. */
@Component
class BCryptPasswordHasher(private val encoder: PasswordEncoder) : PasswordHasher {
    override fun hash(rawPassword: String): String = encoder.encode(rawPassword)
    override fun matches(rawPassword: String, hash: String): Boolean =
        runCatching { encoder.matches(rawPassword, hash) }.getOrDefault(false)
}
