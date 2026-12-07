export interface Account {
  id: string;
  email: string;
  roles: string[];
  displayName: string;
  hiker: HikerProfile | null;
}

export interface HikerProfile {
  id: string;
  firstName: string;
  lastName: string;
  phone: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: string;
  membershipStatus: string;
  certificateNumber: string | null;
  certificationExpiresOn: string | null;
  maxOrganizerLevel: string | null;
}

export interface HikeSummary {
  id: string;
  title: string;
  description: string;
  trailName: string;
  organizerName: string;
  startDateTime: string;
  difficulty: string;
  remainingSeats: number;
  status: string;
  trailId: string;
  meetingLatitude: number | null;
  meetingLongitude: number | null;
  registrationDeadline: string | null;
  capacity: number | null;
  reminderSent: boolean;
}

export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export interface Participant {
  hikerId: string;
  name: string;
  status: string;
}

export interface HikeDetail extends HikeSummary {
  organizerId: string;
  plannedDurationMinutes: number;
  route: GeoPoint[];
  viewerRegistration: string | null;
  canCancelHike: boolean;
  participants: Participant[] | null;
}

export interface SignUpResult {
  registrationId: string;
  status: string;
  waitlistPosition: number | null;
  message: string;
}

export interface TrailView {
  id: string;
  name: string;
  difficulty: string;
  season: string;
  surface: string;
  hasParking: boolean;
  startLatitude: number;
  startLongitude: number;
  route: GeoPoint[];
}

export interface MyRegistration {
  hikeId: string;
  title: string;
  trailName: string;
  startDateTime: string;
  status: string;
  hikeStatus: string;
}

export interface HikerAdmin {
  id: string;
  roles: string[];
  email: string;
  firstName: string;
  lastName: string;
  phone: string;
  homeAddress: string;
  skillLevel: string;
  membershipStatus: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  certificateNumber: string | null;
  certificationExpiresOn: string | null;
  maxOrganizerLevel: string | null;
}

export interface TrailReport {
  trailId: string;
  trailName: string;
  periodStart: string;
  periodEnd: string;
  plannedHikes: number;
  totalParticipants: number;
  cancelledHikes: number;
  generatedAt: string;
}

export interface CloseBatch {
  closedHikeIds: string[];
  failures: string[];
}

export interface ReminderBatch {
  results: { hikeId: string; emailsSentCount: number; weatherWarningIncluded: boolean; weatherForecastSummary: string | null }[];
  failures: string[];
}

export const SKILL_LABELS: Record<string, string> = {
  BEGINNER: 'Débutant',
  INTERMEDIATE: 'Intermédiaire',
  ADVANCED: 'Avancé',
  EXPERT: 'Expert'
};

export const STATUS_LABELS: Record<string, string> = {
  OPEN: 'Ouverte',
  FULL: 'Complète',
  CLOSED: 'Fermée',
  CANCELLED: 'Annulée',
  COMPLETED: 'Terminée',
  SUSPENDED_NO_LEADER: 'Suspendue (organisateur non certifié)',
  CONFIRMED: 'Confirmée',
  WAITLISTED: 'Liste d\'attente',
  WAITLIST_EXPIRED: 'Attente expirée',
  ACTIVE: 'Active',
  EXPIRED: 'Expirée',
  SUSPENDED: 'Suspendue'
};

export const SEASON_LABELS: Record<string, string> = {
  ALL_YEAR: 'Toute l\'année',
  SUMMER: 'Été (mai–octobre)',
  WINTER: 'Hiver (décembre–mars)',
  CUSTOM: 'Saisons particulières'
};

export function label(map: Record<string, string>, key: string | null | undefined): string {
  if (!key) return '—';
  return map[key] ?? key;
}

export function errorMessage(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'error' in err) {
    const body = (err as { error?: { message?: string } }).error;
    if (body?.message) return body.message;
  }
  return 'L\'opération a échoué.';
}

export function formatWhen(value: string | null | undefined): string {
  if (!value) return '—';
  const [date, time] = value.split('T');
  return time ? `${date} ${time.slice(0, 5)}` : date;
}
