package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.BrowseHikesQueryDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto

interface BrowseHikes {
    fun browseHikes(query: BrowseHikesQueryDto): List<HikeSummaryDto>
}
