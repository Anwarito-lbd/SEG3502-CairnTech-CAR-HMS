package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.BrowseHikesQueryDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.domain.hike.facade.HikeFacade

class BrowseHikesImpl(
    private val hikeFacade: HikeFacade
) : BrowseHikes {
    override fun browseHikes(query: BrowseHikesQueryDto): List<HikeSummaryDto> {
        throw UnsupportedOperationException("Cas d'utilisation BrowseHikes non encore implémenté (TDD).")
    }
}
