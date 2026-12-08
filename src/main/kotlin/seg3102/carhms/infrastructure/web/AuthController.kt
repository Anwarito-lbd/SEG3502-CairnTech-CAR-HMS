package seg3102.carhms.infrastructure.web

import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.AuthSessionDto
import seg3102.carhms.application.dtos.queries.SignInDto
import seg3102.carhms.application.dtos.queries.SignOutDto
import seg3102.carhms.application.usecases.SignIn
import seg3102.carhms.application.usecases.SignOut
import seg3102.carhms.infrastructure.security.AuthenticatedUser

data class SignInRequest(
    val email: String,
    val password: String
)

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val signInUseCase: SignIn,
    private val signOutUseCase: SignOut
) {

    @PostMapping("/signin")
    fun signIn(@RequestBody req: SignInRequest): ResponseEntity<AuthSessionDto> {
        val session = signInUseCase.signIn(SignInDto(email = req.email, password = req.password))
        return ResponseEntity.ok(session)
    }

    @PostMapping("/signout")
    fun signOut(@AuthenticationPrincipal user: AuthenticatedUser): ResponseEntity<Map<String, Boolean>> {
        val revoked = signOutUseCase.signOut(SignOutDto(token = user.token))
        return ResponseEntity.ok(mapOf("signedOut" to revoked))
    }

    @GetMapping("/me")
    fun currentSession(@AuthenticationPrincipal user: AuthenticatedUser): ResponseEntity<AuthSessionDto> {
        val session = signInUseCase.getSession(user.memberId, user.token)
        return ResponseEntity.ok(session)
    }
}
