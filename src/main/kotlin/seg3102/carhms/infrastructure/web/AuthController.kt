package seg3102.carhms.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.AccountViewDto
import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import seg3102.carhms.application.dtos.queries.SignedInUserDto
import seg3102.carhms.application.usecases.AccountView
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.domain.common.DomainException

/** UC10 Se connecter, UC11 Se déconnecter et UC06 Inscrire un randonneur (ouverture du compte). */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val signIn: SignIn,
    private val registerHiker: RegisterHiker,
    private val accountView: AccountView,
    private val currentUser: CurrentUser,
    private val securityContextRepository: SecurityContextRepository
) {
    @PostMapping("/login")
    fun login(@RequestBody body: LoginRequest, request: HttpServletRequest, response: HttpServletResponse): AccountViewDto {
        val user = try {
            signIn.authenticate(body.email, body.password)
        } catch (ex: DomainException) {
            throw UnauthorizedException(ex.message ?: "Courriel ou mot de passe incorrect.")
        }
        establishSession(user, request, response)
        return accountView.me(user.memberId)
    }

    @PostMapping("/register")
    fun register(@RequestBody body: RegisterRequest, request: HttpServletRequest, response: HttpServletResponse): AccountViewDto {
        registerHiker.registerHiker(
            RegisterHikerDto(
                invitationCode = body.invitationCode.trim(),
                email = body.email.trim(),
                firstName = body.firstName.trim(),
                lastName = body.lastName.trim(),
                phone = body.phone.trim(),
                homeAddress = body.homeAddress.trim(),
                dateOfBirth = body.dateOfBirth,
                emergencyContactName = body.emergencyContactName.trim(),
                emergencyContactPhone = body.emergencyContactPhone.trim(),
                skillLevel = body.skillLevel,
                liabilityWaiverAccepted = body.liabilityWaiverAccepted,
                legalGuardianName = body.legalGuardianName?.trim()?.takeIf { it.isNotEmpty() },
                password = body.password
            )
        )
        val user = signIn.authenticate(body.email, body.password)
        establishSession(user, request, response)
        return accountView.me(user.memberId)
    }

    @PostMapping("/logout")
    fun logout(request: HttpServletRequest, response: HttpServletResponse): Map<String, String> {
        request.getSession(false)?.invalidate()
        SecurityContextHolder.clearContext()
        securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response)
        return mapOf("message" to "Session terminée")
    }

    @GetMapping("/me")
    fun me(): AccountViewDto = accountView.me(currentUser.id())

    private fun establishSession(user: SignedInUserDto, request: HttpServletRequest, response: HttpServletResponse) {
        // Nouvelle session à chaque connexion (protection contre la fixation de session)
        request.getSession(false)?.invalidate()
        request.getSession(true)
        val authorities = user.roles.map { SimpleGrantedAuthority("ROLE_${it.name}") }
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = UsernamePasswordAuthenticationToken(user.memberId.toString(), null, authorities)
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
    }
}
