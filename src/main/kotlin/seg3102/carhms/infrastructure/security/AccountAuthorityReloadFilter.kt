package seg3102.carhms.infrastructure.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter
import seg3102.carhms.application.usecases.SignIn
import java.util.UUID

/**
 * Recharge les rôles du compte à chaque requête (via la commande applicative SignIn) : une certification
 * d'organisateur prend effet sans nouvelle connexion, et un compte désactivé perd sa session.
 */
class AccountAuthorityReloadFilter(private val signIn: SignIn) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication != null && authentication.isAuthenticated && authentication !is AnonymousAuthenticationToken) {
            val memberId = runCatching { UUID.fromString(authentication.name) }.getOrNull()
            val roles = memberId?.let { signIn.currentRoles(it) }
            if (roles == null) {
                request.getSession(false)?.invalidate()
                SecurityContextHolder.clearContext()
            } else {
                SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                    memberId.toString(), null, roles.map { SimpleGrantedAuthority("ROLE_${it.name}") }
                )
            }
        }
        filterChain.doFilter(request, response)
    }
}
