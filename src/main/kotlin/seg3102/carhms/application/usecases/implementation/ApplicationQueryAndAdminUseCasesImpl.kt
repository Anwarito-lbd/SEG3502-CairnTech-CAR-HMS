package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CreateInvitationDto
import seg3102.carhms.application.dtos.queries.GeoPointDto
import seg3102.carhms.application.dtos.queries.HikeDetailDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.InvitationDto
import seg3102.carhms.application.dtos.queries.LeaderCertificationDto
import seg3102.carhms.application.dtos.queries.MemberProfileDto
import seg3102.carhms.application.dtos.queries.MyRegistrationDto
import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SchedulerCloseResultDto
import seg3102.carhms.application.dtos.queries.SchedulerReminderResultDto
import seg3102.carhms.application.dtos.queries.TrailDto
import seg3102.carhms.application.services.NccTrailPort
import seg3102.carhms.application.usecases.GetHikeDetails
import seg3102.carhms.application.usecases.GetMemberProfile
import seg3102.carhms.application.usecases.GetMyHikes
import seg3102.carhms.application.usecases.GetTrails
import seg3102.carhms.application.usecases.ManageInvitations
import seg3102.carhms.application.usecases.RunScheduledJobs
import seg3102.carhms.application.usecases.SyncNccTrails
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.valueobjects.ParkingInformation
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class GetTrailsImpl(
    private val trailFacade: TrailFacade
) : GetTrails {
    override fun listTrails(): List<TrailDto> =
        trailFacade.findAllTrails().map { trail ->
            TrailDto(
                id = trail.id,
                nccId = trail.nccId,
                name = trail.name,
                difficulty = trail.difficulty,
                surface = trail.surface,
                hikingAllowed = trail.hikingAllowed,
                openingSeasons = trail.openingSeasons.map { "${it.start}..${it.end}" },
                latitude = trail.coordinates.latitude,
                longitude = trail.coordinates.longitude,
                routePoints = trail.routePoints.ifEmpty { listOf(trail.coordinates) }
                    .map { GeoPointDto(it.latitude, it.longitude) },
                parkingDescription = trail.parkingInformation?.description,
                sector = trail.sector,
                trailType = trail.trailType
            )
        }
}

class GetHikeDetailsImpl(
    private val hikeFacade: HikeFacade,
    private val trailFacade: TrailFacade,
    private val memberFacade: MemberFacade,
    private val clock: Clock
) : GetHikeDetails {

    override fun getHikeDetail(hikeId: UUID, connectedMemberId: UUID?): HikeDetailDto {
        val hike = hikeFacade.getHike(hikeId)
        val summary = toSummary(hike)
        val activeReg = connectedMemberId?.let { hike.activeRegistrationOf(it) }
        val waitlistPos = connectedMemberId?.let { hike.getWaitlistPosition(it) }
        val now = LocalDateTime.now(clock)
        val openForChanges = (hike.status == HikeStatus.OPEN || hike.status == HikeStatus.FULL) &&
            !hike.schedule.isDeadlinePassed(now)

        val canSignUp = if (connectedMemberId != null && activeReg == null && openForChanges) {
            val eligibility = memberFacade.getEligibility(connectedMemberId)
            eligibility.active && eligibility.skillLevel.canAttempt(hike.difficulty)
        } else {
            false
        }
        val canCancelSignUp = connectedMemberId != null && activeReg != null && openForChanges

        return HikeDetailDto(
            summary = summary,
            confirmedCount = hike.confirmedRegistrations().size,
            waitlistCount = hike.waitlistedRegistrations().size,
            myRegistrationStatus = activeReg?.status,
            myWaitlistPosition = waitlistPos,
            canSignUp = canSignUp,
            canCancelSignUp = canCancelSignUp
        )
    }

    override fun listAllHikes(): List<HikeSummaryDto> =
        hikeFacade.findAllHikes().map { toSummary(it) }

    private fun toSummary(hike: Hike): HikeSummaryDto {
        val trail = trailFacade.findTrail(hike.trailId)
        val organizer = memberFacade.findMember(hike.hikeLeaderId)
        return HikeSummaryDto(
            id = hike.id,
            title = hike.title,
            description = hike.description,
            trailName = trail.name,
            organizerName = organizer.fullName(),
            startDateTime = hike.schedule.startDateTime,
            difficulty = hike.difficulty,
            remainingSeats = hike.getAvailablePlaces(),
            status = hike.status,
            trailId = hike.trailId,
            organizerId = hike.hikeLeaderId,
            registrationDeadline = hike.schedule.registrationDeadline,
            plannedDurationMinutes = hike.schedule.duration.toMinutes().toInt(),
            capacity = hike.capacity.maximumParticipants,
            meetingPointLatitude = hike.meetingPoint.latitude,
            meetingPointLongitude = hike.meetingPoint.longitude,
            trailRoute = trail.routePoints.ifEmpty { listOf(trail.coordinates) }
                .map { GeoPointDto(it.latitude, it.longitude) },
            trailSector = trail.sector,
            trailSurface = trail.surface,
            parkingInfo = trail.parkingInformation?.description,
            closedBy = hike.closedBy,
            cancellationReason = hike.cancellationReason?.description,
            reminderSentAt = hike.reminderSentAt
        )
    }
}

class GetMyHikesImpl(
    private val hikeFacade: HikeFacade,
    private val trailFacade: TrailFacade,
    private val memberFacade: MemberFacade
) : GetMyHikes {

    override fun listMyRegistrations(memberId: UUID): List<MyRegistrationDto> {
        val result = mutableListOf<MyRegistrationDto>()
        for (hike in hikeFacade.findAllHikes()) {
            val reg = hike.registrations
                .filter { it.memberId == memberId }
                .maxByOrNull { it.registrationOrder } ?: continue
            val trail = trailFacade.findTrail(hike.trailId)
            val organizer = memberFacade.findMember(hike.hikeLeaderId)
            result.add(
                MyRegistrationDto(
                    registrationId = reg.id,
                    hikeId = hike.id,
                    hikeTitle = hike.title,
                    trailName = trail.name,
                    organizerName = organizer.fullName(),
                    startDateTime = hike.schedule.startDateTime,
                    registrationDeadline = hike.schedule.registrationDeadline,
                    difficulty = hike.difficulty,
                    hikeStatus = hike.status,
                    registrationStatus = reg.status,
                    waitlistPosition = hike.getWaitlistPosition(memberId),
                    meetingPointLatitude = hike.meetingPoint.latitude,
                    meetingPointLongitude = hike.meetingPoint.longitude,
                    registeredAt = reg.registeredAt
                )
            )
        }
        return result.sortedBy { it.startDateTime }
    }

    override fun listOrganizedHikes(leaderId: UUID): List<HikeSummaryDto> =
        hikeFacade.findAllHikes()
            .filter { it.hikeLeaderId == leaderId }
            .map { hike ->
                val trail = trailFacade.findTrail(hike.trailId)
                val organizer = memberFacade.findMember(hike.hikeLeaderId)
                HikeSummaryDto(
                    id = hike.id,
                    title = hike.title,
                    description = hike.description,
                    trailName = trail.name,
                    organizerName = organizer.fullName(),
                    startDateTime = hike.schedule.startDateTime,
                    difficulty = hike.difficulty,
                    remainingSeats = hike.getAvailablePlaces(),
                    status = hike.status,
                    trailId = hike.trailId,
                    organizerId = hike.hikeLeaderId,
                    registrationDeadline = hike.schedule.registrationDeadline,
                    plannedDurationMinutes = hike.schedule.duration.toMinutes().toInt(),
                    capacity = hike.capacity.maximumParticipants,
                    meetingPointLatitude = hike.meetingPoint.latitude,
                    meetingPointLongitude = hike.meetingPoint.longitude,
                    trailRoute = trail.routePoints.ifEmpty { listOf(trail.coordinates) }
                        .map { GeoPointDto(it.latitude, it.longitude) },
                    trailSector = trail.sector,
                    trailSurface = trail.surface,
                    parkingInfo = trail.parkingInformation?.description,
                    closedBy = hike.closedBy,
                    cancellationReason = hike.cancellationReason?.description,
                    reminderSentAt = hike.reminderSentAt
                )
            }
}

class GetMemberProfileImpl(
    private val memberFacade: MemberFacade,
    private val identityFacade: IdentityFacade
) : GetMemberProfile {

    override fun getMyProfile(memberId: UUID): MemberProfileDto =
        toDto(memberFacade.findMember(memberId))

    override fun listAllMembers(requestedBy: UUID): List<MemberProfileDto> {
        if (!identityFacade.isAdmin(requestedBy)) {
            throw DomainException("Seul un administrateur peut consulter la liste complète des membres.")
        }
        return memberFacade.findAllMembers().map { toDto(it) }
    }

    private fun toDto(member: Member): MemberProfileDto {
        val account = identityFacade.findAccountByMemberId(member.id)
        val cert = member.leaderCertification
        return MemberProfileDto(
            id = member.id,
            firstName = member.firstName,
            lastName = member.lastName,
            fullName = member.fullName(),
            email = member.email,
            phone = member.phone,
            homeAddress = member.address.formatted(),
            birthDate = member.birthDate,
            emergencyContactName = member.emergencyContact.name,
            emergencyContactPhone = member.emergencyContact.phone,
            legalGuardianName = member.legalGuardian?.name,
            membershipStatus = member.status,
            skillLevel = member.skillLevel,
            roles = account?.roles ?: emptySet(),
            certification = cert?.let {
                LeaderCertificationDto(
                    certificationNumber = it.certificationNumber,
                    issuedAt = it.issuedAt,
                    expiresAt = it.expiresAt,
                    maximumLevel = it.maximumLevel
                )
            }
        )
    }
}

class ManageInvitationsImpl(
    private val identityFacade: IdentityFacade
) : ManageInvitations {
    override fun listInvitations(requestedBy: UUID): List<InvitationDto> {
        if (!identityFacade.isAdmin(requestedBy)) {
            throw DomainException("Seul un administrateur peut consulter les codes d'invitation.")
        }
        return identityFacade.findAllInvitations().map {
            InvitationDto(
                id = it.id,
                code = it.code,
                email = it.email,
                issuedAt = it.issuedAt,
                used = it.used
            )
        }
    }

    override fun createInvitation(command: CreateInvitationDto): InvitationDto {
        val created = identityFacade.issueInvitation(command.code, command.email, command.issuedBy)
        return InvitationDto(
            id = created.id,
            code = created.code,
            email = created.email,
            issuedAt = created.issuedAt,
            used = created.used
        )
    }
}

class RunScheduledJobsImpl(
    private val hikeFacade: HikeFacade
) : RunScheduledJobs {
    override fun closeDueHikes(actor: String): SchedulerCloseResultDto {
        val closed = hikeFacade.closeDueHikes(actor)
        return SchedulerCloseResultDto(
            closedHikeIds = closed,
            closedCount = closed.size
        )
    }

    override fun sendRemindersForDate(date: LocalDate): SchedulerReminderResultDto {
        val summaries = hikeFacade.sendHikeRemindersForDate(date)
        return SchedulerReminderResultDto(
            results = summaries.map {
                ReminderResultDto(
                    hikeId = it.hikeId,
                    emailsSentCount = it.emailsSentCount,
                    weatherWarningIncluded = it.weatherWarningIncluded,
                    weatherForecastSummary = it.weatherForecastSummary
                )
            },
            processedHikesCount = summaries.size
        )
    }
}

class SyncNccTrailsImpl(
    private val nccTrailPort: NccTrailPort,
    private val trailFacade: TrailFacade,
    private val trailFactory: TrailFactory
) : SyncNccTrails {
    override fun syncTrails(): Int {
        val records = nccTrailPort.fetchTrails()
        val existingByNccId = trailFacade.findAllTrails().associateBy { it.nccId.uppercase() }
        var count = 0
        for (rec in records) {
            val existing = existingByNccId[rec.nccId.uppercase()]
            val trail = if (existing != null) {
                seg3102.carhms.domain.trail.entities.Trail(
                    id = existing.id,
                    nccId = rec.nccId,
                    name = rec.name,
                    difficulty = rec.difficulty,
                    surface = rec.surface,
                    hikingAllowed = rec.hikingAllowed,
                    openingSeasons = rec.openingSeasons,
                    coordinates = rec.coordinates,
                    parkingInformation = rec.parkingDescription?.takeIf { it.isNotBlank() }?.let { ParkingInformation(it) },
                    routePoints = rec.routePoints,
                    sector = rec.sector,
                    trailType = rec.trailType
                )
            } else {
                trailFactory.create(
                    nccId = rec.nccId,
                    name = rec.name,
                    difficulty = rec.difficulty,
                    surface = rec.surface,
                    hikingAllowed = rec.hikingAllowed,
                    openingSeasons = rec.openingSeasons,
                    coordinates = rec.coordinates,
                    parkingInformation = rec.parkingDescription?.takeIf { it.isNotBlank() }?.let { ParkingInformation(it) },
                    routePoints = rec.routePoints,
                    sector = rec.sector,
                    trailType = rec.trailType
                )
            }
            trailFacade.saveTrail(trail)
            count++
        }
        return count
    }
}
