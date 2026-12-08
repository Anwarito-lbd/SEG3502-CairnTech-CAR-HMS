package seg3102.carhms.infrastructure.web

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.TrailDto
import seg3102.carhms.application.usecases.GetTrails
import seg3102.carhms.application.usecases.SyncNccTrails

@RestController
@RequestMapping("/api")
class TrailController(
    private val getTrailsUseCase: GetTrails,
    private val syncNccTrailsUseCase: SyncNccTrails
) {

    @GetMapping("/trails")
    fun listTrails(): ResponseEntity<List<TrailDto>> =
        ResponseEntity.ok(getTrailsUseCase.listTrails())

    @PostMapping("/admin/trails/sync")
    fun syncTrails(): ResponseEntity<Map<String, Int>> {
        val count = syncNccTrailsUseCase.syncTrails()
        return ResponseEntity.ok(mapOf("syncedCount" to count))
    }
}
