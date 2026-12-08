package seg3102.carhms.infrastructure.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import seg3102.carhms.application.services.TokenService
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

data class AuthenticatedUser(
    val accountId: UUID,
    val memberId: UUID,
    val email: String,
    val roles: Set<Role>,
    val token: String
)

@Component
class JwtAuthenticationFilter(
    private val tokenService: TokenService
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val authHeader = request.getHeader("Authorization")
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            val token = authHeader.removePrefix("Bearer ").trim()
            val claims = tokenService.parseToken(token)
            if (claims != null) {
                val principal = AuthenticatedUser(
                    accountId = claims.accountId,
                    memberId = claims.memberId,
                    email = claims.email,
                    roles = claims.roles,
                    token = token
                )
                val authorities = claims.roles.map { SimpleGrantedAuthority("ROLE_${it.name}") }
                val auth = UsernamePasswordAuthenticationToken(principal, null, authorities)
                SecurityContextHolder.getContext().authentication = auth
            }
        }
        filterChain.doFilter(request, response)
    }
}
