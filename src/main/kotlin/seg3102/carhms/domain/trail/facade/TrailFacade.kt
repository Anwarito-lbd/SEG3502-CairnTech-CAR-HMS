package seg3102.carhms.domain.trail.facade

import seg3102.carhms.domain.trail.entities.Trail
import java.util.UUID

interface TrailFacade {
    fun getTrail(trailId: UUID): Trail
    fun getTrailByIdentifier(identifier: String): Trail
    fun findTrail(trailId: UUID): Trail
    fun findTrailIdsByName(name: String): Set<UUID>
    fun findAllTrails(): List<Trail>
    fun saveTrail(trail: Trail): Trail
}
