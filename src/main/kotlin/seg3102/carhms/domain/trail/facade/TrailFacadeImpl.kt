package seg3102.carhms.domain.trail.facade

import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.util.UUID

class TrailFacadeImpl(
    private val trailRepository: TrailRepository
) : TrailFacade {

    override fun getTrail(trailId: UUID): Trail =
        trailRepository.findById(trailId)
            ?: throw EntityNotFoundException("Sentier introuvable : $trailId")

    override fun getTrailByIdentifier(identifier: String): Trail {
        val byUuid = runCatching { UUID.fromString(identifier) }.getOrNull()?.let { trailRepository.findById(it) }
        if (byUuid != null) return byUuid
        return trailRepository.findByNccId(identifier)
            ?: trailRepository.findByNameContaining(identifier)
                .firstOrNull { it.name.equals(identifier, ignoreCase = true) }
            ?: throw EntityNotFoundException("Sentier CCN introuvable : $identifier")
    }

    override fun findTrail(trailId: UUID): Trail = getTrail(trailId)

    override fun findTrailIdsByName(name: String): Set<UUID> =
        trailRepository.findByNameContaining(name).map { it.id }.toSet()

    override fun findAllTrails(): List<Trail> =
        trailRepository.findAll().sortedBy { it.name }

    override fun saveTrail(trail: Trail): Trail =
        trailRepository.save(trail)
}
