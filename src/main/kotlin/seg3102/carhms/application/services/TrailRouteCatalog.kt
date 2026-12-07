package seg3102.carhms.application.services

import seg3102.carhms.domain.trail.valueobjects.GeoCoordinates

/**
 * Tracé d'un sentier (suite de points WGS84) fourni par les données publiées par la CCN.
 * L'infrastructure l'implémente à partir de la réplique GeoJSON locale.
 */
interface TrailRouteCatalog {
    fun routeOf(nccId: String): List<GeoCoordinates>
}
