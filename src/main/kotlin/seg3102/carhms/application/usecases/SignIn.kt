package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.SignedInUserDto
import seg3102.carhms.domain.identity.valueobjects.Role
import java.util.UUID

/**
 * UC10 Se connecter. La session HTTP est établie par l'adaptateur de sécurité ;
 * UC11 Se déconnecter est l'invalidation de cette session par le même adaptateur.
 */
interface SignIn {
    fun authenticate(email: String, password: String): SignedInUserDto

    /** Rôles actuels d'un compte actif (null si le compte n'existe plus ou est désactivé). */
    fun currentRoles(memberId: UUID): Set<Role>?
}
