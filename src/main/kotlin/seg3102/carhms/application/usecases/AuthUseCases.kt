package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.AuthSessionDto
import seg3102.carhms.application.dtos.queries.SignInDto
import seg3102.carhms.application.dtos.queries.SignOutDto
import java.util.UUID

interface SignIn {
    fun signIn(command: SignInDto): AuthSessionDto
    fun getSession(memberId: UUID, currentToken: String): AuthSessionDto
}

interface SignOut {
    fun signOut(command: SignOutDto): Boolean
}
