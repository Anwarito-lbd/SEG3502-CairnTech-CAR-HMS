package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.HikeDetailDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.MyRegistrationDto
import java.util.UUID

/** Lectures des randonnées au-delà du catalogue public : détail, mes inscriptions, randonnées gérées. */
interface ConsultHikes {
    fun detail(hikeId: UUID, viewerId: UUID?): HikeDetailDto
    fun mine(memberId: UUID): List<MyRegistrationDto>
    fun manageable(callerId: UUID): List<HikeSummaryDto>
}
