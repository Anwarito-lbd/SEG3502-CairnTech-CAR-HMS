import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  DifficultyLevel,
  HikeDetailDto,
  HikeSummaryDto,
  InvitationDto,
  MemberProfileDto,
  MembershipStatus,
  MyRegistrationDto,
  ReminderResultDto,
  SignUpResultDto,
  SkillLevel,
  TrailDto,
  TrailUsageReportDto
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private readonly http: HttpClient) {}

  getHealth(): Observable<{ status: string; weatherProviderUrl: string }> {
    return this.http.get<{ status: string; weatherProviderUrl: string }>('/api/health');
  }

  listTrails(): Observable<TrailDto[]> {
    return this.http.get<TrailDto[]>('/api/trails');
  }

  syncTrails(): Observable<{ syncedCount: number }> {
    return this.http.post<{ syncedCount: number }>('/api/admin/trails/sync', {});
  }

  browseHikes(filters: {
    trailName?: string;
    date?: string;
    difficulty?: string;
    matchMySkill?: boolean;
  }): Observable<HikeSummaryDto[]> {
    let params = new HttpParams();
    if (filters.trailName?.trim()) params = params.set('trailName', filters.trailName.trim());
    if (filters.date) params = params.set('date', filters.date);
    if (filters.difficulty) params = params.set('difficulty', filters.difficulty);
    if (filters.matchMySkill) params = params.set('matchMySkill', 'true');
    return this.http.get<HikeSummaryDto[]>('/api/hikes', { params });
  }

  getHikeDetail(id: string): Observable<HikeDetailDto> {
    return this.http.get<HikeDetailDto>(`/api/hikes/${id}`);
  }

  listManageableHikes(): Observable<HikeSummaryDto[]> {
    return this.http.get<HikeSummaryDto[]>('/api/hikes/manage');
  }

  createHike(payload: {
    trailId: string;
    title: string;
    description: string;
    startDateTime: string;
    plannedDurationMinutes: number;
    registrationDeadline: string;
    capacity: number;
    meetingPointLatitude?: number | null;
    meetingPointLongitude?: number | null;
  }): Observable<{ id: string }> {
    return this.http.post<{ id: string }>('/api/hikes', payload);
  }

  signUpForHike(hikeId: string): Observable<SignUpResultDto> {
    return this.http.post<SignUpResultDto>(`/api/hikes/${hikeId}/signup`, {});
  }

  cancelSignUp(hikeId: string): Observable<{ cancelled: boolean }> {
    return this.http.delete<{ cancelled: boolean }>(`/api/hikes/${hikeId}/signup`);
  }

  cancelHike(hikeId: string, reason: string): Observable<{ cancelled: boolean }> {
    return this.http.post<{ cancelled: boolean }>(`/api/hikes/${hikeId}/cancel`, { reason });
  }

  closeHike(hikeId: string): Observable<{ closed: boolean }> {
    return this.http.post<{ closed: boolean }>(`/api/hikes/${hikeId}/close`, {});
  }

  sendSingleReminder(hikeId: string): Observable<ReminderResultDto> {
    return this.http.post<ReminderResultDto>(`/api/hikes/${hikeId}/reminder`, {});
  }

  registerMember(payload: Record<string, unknown>): Observable<{ memberId: string }> {
    return this.http.post<{ memberId: string }>('/api/members/register', payload);
  }

  getMyProfile(): Observable<MemberProfileDto> {
    return this.http.get<MemberProfileDto>('/api/members/me');
  }

  updateMyProfile(payload: {
    firstName: string;
    lastName: string;
    phone: string;
    homeAddress: string;
    emergencyContactName: string;
    emergencyContactPhone: string;
    skillLevel: SkillLevel;
  }): Observable<{ updated: boolean }> {
    return this.http.put<{ updated: boolean }>('/api/members/me', payload);
  }

  listMyRegistrations(): Observable<MyRegistrationDto[]> {
    return this.http.get<MyRegistrationDto[]>('/api/members/me/registrations');
  }

  listAllMembers(): Observable<MemberProfileDto[]> {
    return this.http.get<MemberProfileDto[]>('/api/members');
  }

  updateMemberStatus(memberId: string, status: MembershipStatus): Observable<{ updated: boolean }> {
    return this.http.put<{ updated: boolean }>(`/api/members/${memberId}/status`, { status });
  }

  grantCertification(
    memberId: string,
    payload: {
      certificateNumber: string;
      issueDate: string;
      expirationDate: string;
      maxOrganizerLevel: SkillLevel;
    }
  ): Observable<{ certified: boolean }> {
    return this.http.post<{ certified: boolean }>(`/api/members/${memberId}/certification`, payload);
  }

  generateTrailReport(trailId: string, startDate: string, endDate: string): Observable<TrailUsageReportDto> {
    const params = new HttpParams()
      .set('trailId', trailId)
      .set('startDate', startDate)
      .set('endDate', endDate);
    return this.http.get<TrailUsageReportDto>('/api/reports/trail-usage', { params });
  }

  listInvitations(): Observable<InvitationDto[]> {
    return this.http.get<InvitationDto[]>('/api/invitations');
  }

  createInvitation(code: string, email: string): Observable<InvitationDto> {
    return this.http.post<InvitationDto>('/api/invitations', { code, email });
  }

  triggerCloseDueHikes(): Observable<{ closedHikeIds: string[]; closedCount: number }> {
    return this.http.post<{ closedHikeIds: string[]; closedCount: number }>('/api/admin/scheduler/close-due', {});
  }

  triggerSendReminders(): Observable<{ results: ReminderResultDto[]; processedHikesCount: number }> {
    return this.http.post<{ results: ReminderResultDto[]; processedHikesCount: number }>(
      '/api/admin/scheduler/send-reminders',
      {}
    );
  }
}
