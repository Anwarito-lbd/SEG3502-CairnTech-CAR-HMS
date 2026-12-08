package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import java.util.UUID

class RegisterHikerImpl(
    private val memberFacade: MemberFacade,
    private val passwordHasher: PasswordHasher? = null
) : RegisterHiker {
    override fun registerHiker(command: RegisterHikerDto): UUID {
        if (command.password.length < 6) {
            throw DomainException("Le mot de passe doit contenir au moins 6 caractères.")
        }
        val hashed = passwordHasher?.encode(command.password) ?: "bcrypt-initial-hash"
        return memberFacade.registerHiker(
            invitationCode = command.invitationCode,
            email = command.email,
            firstName = command.firstName,
            lastName = command.lastName,
            phone = command.phone,
            address = Address.parse(command.homeAddress),
            birthDate = command.dateOfBirth,
            emergencyContact = EmergencyContact(
                name = command.emergencyContactName,
                phone = command.emergencyContactPhone
            ),
            skillLevel = command.skillLevel,
            liabilityWaiverAccepted = command.liabilityWaiverAccepted,
            legalGuardianName = command.legalGuardianName,
            passwordHashRaw = hashed
        )
    }
}
