package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.TrailViewDto

/** Catalogue des sentiers CCN avec leur tracé (fourni par TrailRouteCatalog). */
interface ListTrails {
    fun listTrails(): List<TrailViewDto>
}
