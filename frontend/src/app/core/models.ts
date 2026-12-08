export type DifficultyLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type SkillLevel = DifficultyLevel;
export type MembershipStatus = 'ACTIVE' | 'EXPIRED' | 'SUSPENDED';
export type HikeStatus = 'OPEN' | 'FULL' | 'CLOSED' | 'CANCELLED' | 'COMPLETED' | 'SUSPENDED_NO_LEADER';
export type RegistrationStatus = 'CONFIRMED' | 'WAITLISTED' | 'CANCELLED' | 'WAITLIST_EXPIRED';
export type Role = 'HIKER' | 'HIKE_LEADER' | 'ADMIN';

export interface GeoPointDto {
  latitude: number;
  longitude: number;
}

export interface AuthSessionDto {
  token: string;
  accountId: string;
  memberId: string;
  email: string;
  fullName: string;
  roles: Role[];
  skillLevel: SkillLevel;
  membershipStatus: MembershipStatus;
  certifiedLeader: boolean;
  maxOrganizerLevel?: SkillLevel | null;
}

export interface TrailDto {
  id: string;
  nccId: string;
  name: string;
  difficulty: DifficultyLevel;
  surface: string;
  hikingAllowed: boolean;
  openingSeasons: string[];
  latitude: number;
  longitude: number;
  routePoints: GeoPointDto[];
  parkingDescription?: string | null;
  sector: string;
  trailType: string;
}

export interface HikeSummaryDto {
  id: string;
  title: string;
  description: string;
  trailName: string;
  organizerName: string;
  startDateTime: string;
  difficulty: DifficultyLevel;
  remainingSeats: number;
  status: HikeStatus;
  trailId: string;
  organizerId: string;
  registrationDeadline: string;
  plannedDurationMinutes: number;
  capacity: number;
  meetingPointLatitude: number;
  meetingPointLongitude: number;
  trailRoute: GeoPointDto[];
  trailSector: string;
  trailSurface: string;
  parkingInfo?: string | null;
  closedBy?: string | null;
  cancellationReason?: string | null;
  reminderSentAt?: string | null;
}

export interface HikeDetailDto {
  summary: HikeSummaryDto;
  confirmedCount: number;
  waitlistCount: number;
  myRegistrationStatus?: RegistrationStatus | null;
  myWaitlistPosition?: number | null;
  canSignUp: boolean;
  canCancelSignUp: boolean;
}

export interface SignUpResultDto {
  registrationId: string;
  status: RegistrationStatus;
  waitlistPosition?: number | null;
  message: string;
}

export interface LeaderCertificationDto {
  certificationNumber: string;
  issuedAt: string;
  expiresAt: string;
  maximumLevel: SkillLevel;
}

export interface MemberProfileDto {
  id: string;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  phone: string;
  homeAddress: string;
  birthDate: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  legalGuardianName?: string | null;
  membershipStatus: MembershipStatus;
  skillLevel: SkillLevel;
  roles: Role[];
  certification?: LeaderCertificationDto | null;
}

export interface MyRegistrationDto {
  registrationId: string;
  hikeId: string;
  hikeTitle: string;
  trailName: string;
  organizerName: string;
  startDateTime: string;
  registrationDeadline: string;
  difficulty: DifficultyLevel;
  hikeStatus: HikeStatus;
  registrationStatus: RegistrationStatus;
  waitlistPosition?: number | null;
  meetingPointLatitude: number;
  meetingPointLongitude: number;
  registeredAt: string;
}

export interface InvitationDto {
  id: string;
  code: string;
  email: string;
  issuedAt: string;
  used: boolean;
}

export interface TrailUsageReportDto {
  trailId: string;
  trailNccId: string;
  trailName: string;
  startDate: string;
  endDate: string;
  totalHikesCount: number;
  totalParticipantsCount: number;
  cancelledHikesCount: number;
  activeOrClosedHikesCount: number;
  completedHikesCount: number;
  suspendedHikesCount: number;
  generatedAt: string;
}

export interface ReminderResultDto {
  hikeId: string;
  emailsSentCount: number;
  weatherWarningIncluded: boolean;
  weatherForecastSummary?: string | null;
}

export const DIFFICULTY_LABELS: Record<DifficultyLevel, string> = {
  BEGINNER: 'Débutant (1)',
  INTERMEDIATE: 'Intermédiaire (2)',
  ADVANCED: 'Avancé (3)',
  EXPERT: 'Expert (4)'
};

export const STATUS_LABELS: Record<HikeStatus, string> = {
  OPEN: 'Ouverte',
  FULL: 'Complète (liste d\'attente)',
  CLOSED: 'Fermée',
  CANCELLED: 'Annulée',
  COMPLETED: 'Terminée',
  SUSPENDED_NO_LEADER: 'Suspendue (chef sans certif.)'
};
