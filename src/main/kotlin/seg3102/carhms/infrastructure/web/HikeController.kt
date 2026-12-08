package seg3102.carhms.infrastructure.web

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.BrowseHikesQueryDto
import seg3102.carhms.application.dtos.queries.CancelHikeDto
import seg3102.carhms.application.dtos.queries.CancelSignUpDto
import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.dtos.queries.CreateHikeDto
import seg3102.carhms.application.dtos.queries.HikeDetailDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.dtos.queries.SignUpResultDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.GetHikeDetails
import seg3102.carhms.application.usecases.GetMyHikes
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.infrastructure.security.AuthenticatedUser
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class CreateHikeRequest(
    val trailId: String,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val plannedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val meetingPointLatitude: Double? = null,
    val meetingPointLongitude: Double? = null
)

data class CancelHikeRequest(
    val reason: String
)

@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikesUseCase: BrowseHikes,
    private val getHikeDetailsUseCase: GetHikeDetails,
    private val getMyHikesUseCase: GetMyHikes,
    private val createHikeUseCase: CreateHike,
    private val signUpForHikeUseCase: SignUpForHike,
    private val cancelSignUpUseCase: CancelSignUp,
    private val cancelHikeUseCase: CancelHike,
    private val closeHikeUseCase: CloseHike,
    private val sendHikeReminderUseCase: SendHikeReminder
) {

    @GetMapping
    fun browseHikes(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: DifficultyLevel?,
        @RequestParam(defaultValue = "false") matchMySkill: Boolean,
        @AuthenticationPrincipal user: AuthenticatedUser?
    ): ResponseEntity<List<HikeSummaryDto>> {
        val connectedId = if (matchMySkill && user != null) user.memberId else null
        val list = browseHikesUseCase.browseHikes(
            BrowseHikesQueryDto(
                trailName = trailName,
                date = date,
                difficulty = difficulty,
                connectedHikerId = connectedId
            )
        )
        return ResponseEntity.ok(list)
    }

    @GetMapping("/manage")
    fun listManageableHikes(@AuthenticationPrincipal user: AuthenticatedUser): ResponseEntity<List<HikeSummaryDto>> {
        val result = if (user.roles.contains(Role.ADMIN)) {
            getHikeDetailsUseCase.listAllHikes()
        } else {
            getMyHikesUseCase.listOrganizedHikes(user.memberId)
        }
        return ResponseEntity.ok(result)
    }

    @GetMapping("/{id}")
    fun getHikeDetail(
        @PathVariable id: UUID,
        @AuthenticationPrincipal user: AuthenticatedUser?
    ): ResponseEntity<HikeDetailDto> =
        ResponseEntity.ok(getHikeDetailsUseCase.getHikeDetail(id, user?.memberId))

    @PostMapping
    fun createHike(
        @RequestBody req: CreateHikeRequest,
        @AuthenticationPrincipal user: AuthenticatedUser
    ): ResponseEntity<Map<String, Any>> {
        val hikeId = createHikeUseCase.createHike(
            CreateHikeDto(
                organizerId = user.memberId,
                trailId = req.trailId,
                title = req.title,
                description = req.description,
                startDateTime = req.startDateTime,
                plannedDurationMinutes = req.plannedDurationMinutes,
                registrationDeadline = req.registrationDeadline,
                capacity = req.capacity,
                meetingPointLatitude = req.meetingPointLatitude,
                meetingPointLongitude = req.meetingPointLongitude
            )
        )
        return ResponseEntity.status(HttpStatus.CREATED).body(mapOf("id" to hikeId))
    }

    @PostMapping("/{id}/signup")
    fun signUp(
        @PathVariable id: UUID,
        @AuthenticationPrincipal user: AuthenticatedUser
    ): ResponseEntity<SignUpResultDto> {
        val result = signUpForHikeUseCase.signUpForHike(
            SignUpForHikeDto(hikerId = user.memberId, hikeId = id)
        )
        return ResponseEntity.ok(result)
    }

    @DeleteMapping("/{id}/signup")
    fun cancelSignUp(
        @PathVariable id: UUID,
        @AuthenticationPrincipal user: AuthenticatedUser
    ): ResponseEntity<Map<String, Boolean>> {
        val ok = cancelSignUpUseCase.cancelSignUp(
            CancelSignUpDto(hikerId = user.memberId, hikeId = id)
        )
        return ResponseEntity.ok(mapOf("cancelled" to ok))
    }

    @PostMapping("/{id}/cancel")
    fun cancelHike(
        @PathVariable id: UUID,
        @RequestBody req: CancelHikeRequest,
        @AuthenticationPrincipal user: AuthenticatedUser
    ): ResponseEntity<Map<String, Boolean>> {
        val ok = cancelHikeUseCase.cancelHike(
            CancelHikeDto(hikeId = id, cancelledBy = user.memberId, reason = req.reason)
        )
        return ResponseEntity.ok(mapOf("cancelled" to ok))
    }

    @PostMapping("/{id}/close")
    fun closeHike(
        @PathVariable id: UUID,
        @AuthenticationPrincipal user: AuthenticatedUser
    ): ResponseEntity<Map<String, Boolean>> {
        val ok = closeHikeUseCase.closeHike(
            CloseHikeDto(hikeId = id, closedBy = "ADMIN:${user.email}")
        )
        return ResponseEntity.ok(mapOf("closed" to ok))
    }

    @PostMapping("/{id}/reminder")
    fun sendReminder(@PathVariable id: UUID): ResponseEntity<ReminderResultDto> {
        val result = sendHikeReminderUseCase.sendHikeReminder(SendHikeReminderDto(hikeId = id))
        return ResponseEntity.ok(result)
    }
}
