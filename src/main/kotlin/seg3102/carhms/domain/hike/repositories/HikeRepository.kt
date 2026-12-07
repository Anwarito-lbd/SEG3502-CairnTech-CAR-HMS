package seg3102.carhms.domain.hike.repositories

import seg3102.carhms.domain.hike.entities.Hike
import java.time.LocalDate
import java.util.UUID

interface HikeRepository {
    fun save(hike: Hike): Hike
    fun findById(hikeId: UUID): Hike?
    fun findOpenHikes(): List<Hike>
    fun findDueForReminder(date: LocalDate): List<Hike>
    fun findAll(): List<Hike>
}
