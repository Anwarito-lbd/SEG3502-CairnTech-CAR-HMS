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
    private val passwordHasher: PasswordHasher
) : RegisterHiker {
    override fun registerHiker(command: RegisterHikerDto): UUID {
        val address = Address.parse(command.homeAddress)
        val emergencyContact = EmergencyContact(
            name = command.emergencyContactName,
            phone = command.emergencyContactPhone
        )
        val password = command.password
        if (password == null) {
            // Contrats du livrable 2 : aucun mot de passe fourni, la façade garde son empreinte initiale
            return memberFacade.registerHiker(
                invitationCode = command.invitationCode,
                email = command.email,
                firstName = command.firstName,
                lastName = command.lastName,
                phone = command.phone,
                address = address,
                birthDate = command.dateOfBirth,
                emergencyContact = emergencyContact,
                skillLevel = command.skillLevel,
                liabilityWaiverAccepted = command.liabilityWaiverAccepted,
                legalGuardianName = command.legalGuardianName
            )
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw DomainException("Le mot de passe doit contenir au moins $MIN_PASSWORD_LENGTH caractères.")
        }
        return memberFacade.registerHiker(
            invitationCode = command.invitationCode,
            email = command.email,
            firstName = command.firstName,
            lastName = command.lastName,
            phone = command.phone,
            address = address,
            birthDate = command.dateOfBirth,
            emergencyContact = emergencyContact,
            skillLevel = command.skillLevel,
            liabilityWaiverAccepted = command.liabilityWaiverAccepted,
            legalGuardianName = command.legalGuardianName,
            passwordHashRaw = passwordHasher.hash(password)
        )
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}
