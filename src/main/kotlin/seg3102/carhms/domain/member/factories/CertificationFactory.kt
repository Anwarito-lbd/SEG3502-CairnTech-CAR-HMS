package seg3102.carhms.domain.member.factories

import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

interface CertificationFactory {
    fun create(
        certificationNumber: String,
        issuedAt: LocalDate,
        expiresAt: LocalDate,
        maximumLevel: SkillLevel,
        approvedBy: UUID
    ): LeaderCertification
}
