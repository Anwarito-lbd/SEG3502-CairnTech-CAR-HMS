package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.CreateInvitationDto
import seg3102.carhms.application.dtos.queries.HikeDetailDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.InvitationDto
import seg3102.carhms.application.dtos.queries.MemberProfileDto
import seg3102.carhms.application.dtos.queries.MyRegistrationDto
import seg3102.carhms.application.dtos.queries.SchedulerCloseResultDto
import seg3102.carhms.application.dtos.queries.SchedulerReminderResultDto
import seg3102.carhms.application.dtos.queries.TrailDto
import java.time.LocalDate
import java.util.UUID

interface GetTrails {
    fun listTrails(): List<TrailDto>
}

interface GetHikeDetails {
    fun getHikeDetail(hikeId: UUID, connectedMemberId: UUID?): HikeDetailDto
    fun listAllHikes(): List<HikeSummaryDto>
}

interface GetMyHikes {
    fun listMyRegistrations(memberId: UUID): List<MyRegistrationDto>
    fun listOrganizedHikes(leaderId: UUID): List<HikeSummaryDto>
}

interface GetMemberProfile {
    fun getMyProfile(memberId: UUID): MemberProfileDto
    fun listAllMembers(requestedBy: UUID): List<MemberProfileDto>
}

interface ManageInvitations {
    fun listInvitations(requestedBy: UUID): List<InvitationDto>
    fun createInvitation(command: CreateInvitationDto): InvitationDto
}

interface RunScheduledJobs {
    fun closeDueHikes(actor: String): SchedulerCloseResultDto
    fun sendRemindersForDate(date: LocalDate): SchedulerReminderResultDto
}

interface SyncNccTrails {
    fun syncTrails(): Int
}
