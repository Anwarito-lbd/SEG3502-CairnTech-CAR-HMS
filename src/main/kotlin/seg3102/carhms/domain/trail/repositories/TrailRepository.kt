package seg3102.carhms.domain.trail.repositories

import seg3102.carhms.domain.trail.entities.Trail
import java.util.UUID

interface TrailRepository {
    fun findById(id: UUID): Trail?
    fun findByNccId(nccId: String): Trail?
    fun findByNameContaining(name: String): List<Trail>
    fun findAll(): List<Trail>
    fun save(trail: Trail): Trail
}
