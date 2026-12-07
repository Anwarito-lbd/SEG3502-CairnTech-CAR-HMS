package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import java.util.UUID

data class SignUpResultDto(
    val registrationId: UUID,
    val status: RegistrationStatus,
    val waitlistPosition: Int? = null,
    val message: String
)
