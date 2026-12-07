package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.UpdateHikerProfileDto
import seg3102.carhms.application.dtos.queries.UpdateMembershipStatusDto

interface UpdateHiker {
    fun updateHikerProfile(command: UpdateHikerProfileDto): Boolean
    fun updateMembershipStatus(command: UpdateMembershipStatusDto): Boolean
    fun registerLeaderCertification(command: RegisterCertificationDto): Boolean
}
