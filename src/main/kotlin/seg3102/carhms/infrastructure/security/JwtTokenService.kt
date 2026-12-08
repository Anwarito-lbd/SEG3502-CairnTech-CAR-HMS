package seg3102.carhms.infrastructure.security

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.TokenClaims
import seg3102.carhms.application.services.TokenService
import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.valueobjects.Role
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Component
class JwtTokenService(
    private val objectMapper: ObjectMapper,
    @Value("\${carhms.jwt.secret:CairnTech-SEG3502-CAR-HMS-Super-Secret-Key-2026-Ottawa}")
    private val secret: String,
    @Value("\${carhms.jwt.expiration-seconds:43200}")
    private val expirationSeconds: Long
) : TokenService {

    private val revokedTokens = ConcurrentHashMap.newKeySet<String>()
    private val urlEncoder = Base64.getUrlEncoder().withoutPadding()
    private val urlDecoder = Base64.getUrlDecoder()

    override fun issueToken(account: Account): String {
        val now = Instant.now().epochSecond
        val header = mapOf("alg" to "HS256", "typ" to "JWT")
        val payload = mapOf(
            "sub" to account.memberId.toString(),
            "aid" to account.id.toString(),
            "email" to account.email,
            "roles" to account.roles.map { it.name },
            "iat" to now,
            "exp" to (now + expirationSeconds),
            "jti" to UUID.randomUUID().toString()
        )
        val headerPart = urlEncoder.encodeToString(objectMapper.writeValueAsBytes(header))
        val payloadPart = urlEncoder.encodeToString(objectMapper.writeValueAsBytes(payload))
        val signingInput = "$headerPart.$payloadPart"
        val signature = sign(signingInput)
        return "$signingInput.$signature"
    }

    override fun parseToken(token: String): TokenClaims? {
        if (token.isBlank() || isRevoked(token)) return null
        val parts = token.split(".")
        if (parts.size != 3) return null
        val signingInput = "${parts[0]}.${parts[1]}"
        val expectedSig = sign(signingInput)
        if (!MessageDigest.isEqual(
                expectedSig.toByteArray(StandardCharsets.UTF_8),
                parts[2].toByteArray(StandardCharsets.UTF_8)
            )
        ) {
            return null
        }
        return runCatching {
            val payloadBytes = urlDecoder.decode(parts[1])
            @Suppress("UNCHECKED_CAST")
            val claims = objectMapper.readValue(payloadBytes, Map::class.java) as Map<String, Any?>
            val exp = (claims["exp"] as? Number)?.toLong() ?: return null
            if (Instant.now().epochSecond >= exp) return null
            val memberId = UUID.fromString(claims["sub"] as String)
            val accountId = UUID.fromString(claims["aid"] as String)
            val email = claims["email"] as String
            @Suppress("UNCHECKED_CAST")
            val roles = (claims["roles"] as List<String>).map { Role.valueOf(it) }.toSet()
            TokenClaims(
                accountId = accountId,
                memberId = memberId,
                email = email,
                roles = roles
            )
        }.getOrNull()
    }

    override fun revokeToken(token: String) {
        if (token.isNotBlank()) {
            revokedTokens.add(token.trim())
        }
    }

    override fun isRevoked(token: String): Boolean =
        revokedTokens.contains(token.trim())

    private fun sign(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return urlEncoder.encodeToString(mac.doFinal(data.toByteArray(StandardCharsets.UTF_8)))
    }
}
