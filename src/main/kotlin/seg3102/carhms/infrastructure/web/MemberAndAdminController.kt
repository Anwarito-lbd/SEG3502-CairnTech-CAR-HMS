package seg3102.carhms.infrastructure.web

import org.springframework.beans.factory.annotation.Value
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import seg3102.carhms.application.dtos.queries.*
import seg3102.carhms.application.usecases.*
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.infrastructure.security.AuthenticatedUser
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

data class ProfileEditPayload(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)

data class StatusEditPayload(val status: MembershipStatus)

data class CertEditPayload(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expirationDate: LocalDate,
    val maxOrganizerLevel: SkillLevel
)

data class InviteCreatePayload(val code: String, val email: String)

@RestController
@RequestMapping("/api")
class MemberAndAdminController(
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val memberProfiles: GetMemberProfile,
    private val myHikes: GetMyHikes,
    private val trailReports: GenerateTrailUsageReport,
    private val invitations: ManageInvitations,
    private val scheduledJobs: RunScheduledJobs,
    private val clock: Clock,
    @Value("\${carhms.weather.base-url:https://api.open-meteo.com/v1/forecast}")
    private val weatherUrl: String
) {

    @GetMapping("/health")
    fun healthCheck(): Map<String, Any> = mapOf(
        "status" to "UP",
        "service" to "CAR-HMS",
        "weatherProviderUrl" to weatherUrl
    )

    @PostMapping("/members/register")
    fun registerNewMember(@RequestBody dto: RegisterHikerDto): ResponseEntity<Map<String, UUID>> {
        val createdId = registerHiker.registerHiker(dto)
        return ResponseEntity.status(HttpStatus.CREATED).body(mapOf("memberId" to createdId))
    }

    @GetMapping("/members/me")
    fun myProfile(@AuthenticationPrincipal principal: AuthenticatedUser): MemberProfileDto =
        memberProfiles.getMyProfile(principal.memberId)

    @PutMapping("/members/me")
    fun saveMyProfile(
        @RequestBody body: ProfileEditPayload,
        @AuthenticationPrincipal principal: AuthenticatedUser
    ): Map<String, Boolean> {
        val updated = updateHiker.updateHikerProfile(
            UpdateHikerProfileDto(
                hikerId = principal.memberId,
                firstName = body.firstName,
                lastName = body.lastName,
                phone = body.phone,
                homeAddress = body.homeAddress,
                emergencyContactName = body.emergencyContactName,
                emergencyContactPhone = body.emergencyContactPhone,
                skillLevel = body.skillLevel
            )
        )
        return mapOf("updated" to updated)
    }

    @GetMapping("/members/me/registrations")
    fun myRegistrations(@AuthenticationPrincipal principal: AuthenticatedUser): List<MyRegistrationDto> =
        myHikes.listMyRegistrations(principal.memberId)

    @GetMapping("/members")
    fun allMembers(@AuthenticationPrincipal principal: AuthenticatedUser): List<MemberProfileDto> =
        memberProfiles.listAllMembers(principal.memberId)

    @PutMapping("/members/{id}/status")
    fun changeMemberStatus(
        @PathVariable id: UUID,
        @RequestBody body: StatusEditPayload,
        @AuthenticationPrincipal principal: AuthenticatedUser
    ): Map<String, Boolean> = mapOf(
        "updated" to updateHiker.updateMembershipStatus(
            UpdateMembershipStatusDto(hikerId = id, status = body.status, updatedBy = principal.memberId)
        )
    )

    @PostMapping("/members/{id}/certification")
    fun grantLeaderCert(
        @PathVariable id: UUID,
        @RequestBody body: CertEditPayload,
        @AuthenticationPrincipal principal: AuthenticatedUser
    ): Map<String, Boolean> = mapOf(
        "certified" to updateHiker.registerLeaderCertification(
            RegisterCertificationDto(
                hikerId = id,
                certificateNumber = body.certificateNumber,
                issueDate = body.issueDate,
                expirationDate = body.expirationDate,
                maxOrganizerLevel = body.maxOrganizerLevel,
                approvedBy = principal.memberId
            )
        )
    )

    @GetMapping("/reports/trail-usage")
    fun trailUsageReport(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate,
        @AuthenticationPrincipal principal: AuthenticatedUser
    ): TrailUsageReportDto = trailReports.generateReport(
        TrailUsageReportQueryDto(
            trailId = trailId,
            startDate = startDate,
            endDate = endDate,
            requestedBy = principal.memberId
        )
    )

    @GetMapping("/invitations")
    fun listInvites(@AuthenticationPrincipal principal: AuthenticatedUser): List<InvitationDto> =
        invitations.listInvitations(principal.memberId)

    @PostMapping("/invitations")
    fun issueInvite(
        @RequestBody body: InviteCreatePayload,
        @AuthenticationPrincipal principal: AuthenticatedUser
    ): ResponseEntity<InvitationDto> = ResponseEntity.status(HttpStatus.CREATED).body(
        invitations.createInvitation(
            CreateInvitationDto(code = body.code, email = body.email, issuedBy = principal.memberId)
        )
    )

    @PostMapping("/admin/scheduler/close-due")
    fun triggerDueClosures(@AuthenticationPrincipal principal: AuthenticatedUser): SchedulerCloseResultDto =
        scheduledJobs.closeDueHikes("MANUAL_ADMIN:${principal.email}")

    @PostMapping("/admin/scheduler/send-reminders")
    fun triggerDailyReminders(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?
    ): SchedulerReminderResultDto =
        scheduledJobs.sendRemindersForDate(date ?: LocalDate.now(clock))
}
