package seg3102.carhms.application.services

import seg3102.carhms.domain.identity.entities.Account
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

data class TokenClaims(
    val accountId: UUID,
    val memberId: UUID,
    val email: String,
    val roles: Set<Role>
)

interface TokenService {
    fun issueToken(account: Account): String
    fun parseToken(token: String): TokenClaims?
    fun revokeToken(token: String)
    fun isRevoked(token: String): Boolean
}
