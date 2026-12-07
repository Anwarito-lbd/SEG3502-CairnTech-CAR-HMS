import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Account,
  CloseBatch,
  HikeDetail,
  HikeSummary,
  HikerAdmin,
  MyRegistration,
  ReminderBatch,
  SignUpResult,
  TrailReport,
  TrailView
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private readonly http: HttpClient) {}

  browse(filters: { trailName?: string; date?: string; difficulty?: string }): Observable<HikeSummary[]> {
    let params = new HttpParams();
    if (filters.trailName) params = params.set('trailName', filters.trailName);
    if (filters.date) params = params.set('date', filters.date);
    if (filters.difficulty) params = params.set('difficulty', filters.difficulty);
    return this.http.get<HikeSummary[]>('/api/hikes', { params });
  }

  detail(id: string): Observable<HikeDetail> {
    return this.http.get<HikeDetail>(`/api/hikes/${id}`);
  }

  createHike(body: Record<string, unknown>): Observable<HikeDetail> {
    return this.http.post<HikeDetail>('/api/hikes', body);
  }

  signUp(id: string): Observable<SignUpResult> {
    return this.http.post<SignUpResult>(`/api/hikes/${id}/sign-up`, {});
  }

  cancelSignUp(id: string): Observable<boolean> {
    return this.http.delete<boolean>(`/api/hikes/${id}/sign-up`);
  }

  cancelHike(id: string, reason: string): Observable<boolean> {
    return this.http.post<boolean>(`/api/hikes/${id}/cancel`, { reason });
  }

  trails(): Observable<TrailView[]> {
    return this.http.get<TrailView[]>('/api/trails');
  }

  me(): Observable<Account> {
    return this.http.get<Account>('/api/me');
  }

  updateProfile(body: Record<string, unknown>): Observable<Account> {
    return this.http.put<Account>('/api/me', body);
  }

  myRegistrations(): Observable<MyRegistration[]> {
    return this.http.get<MyRegistration[]>('/api/me/registrations');
  }

  myHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/me/hikes');
  }

  adminHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/admin/hikes');
  }

  closeHike(id: string): Observable<boolean> {
    return this.http.post<boolean>(`/api/admin/hikes/${id}/close`, {});
  }

  remindHike(id: string): Observable<{ emailsSentCount: number; weatherWarningIncluded: boolean; weatherForecastSummary: string | null }> {
    return this.http.post<{ emailsSentCount: number; weatherWarningIncluded: boolean; weatherForecastSummary: string | null }>(
      `/api/admin/hikes/${id}/reminder`,
      {}
    );
  }

  closeDue(): Observable<CloseBatch> {
    return this.http.post<CloseBatch>('/api/admin/maintenance/close-due', {});
  }

  sendReminders(): Observable<ReminderBatch> {
    return this.http.post<ReminderBatch>('/api/admin/maintenance/send-reminders', {});
  }

  hikers(): Observable<HikerAdmin[]> {
    return this.http.get<HikerAdmin[]>('/api/admin/hikers');
  }

  membership(id: string, status: string): Observable<boolean> {
    return this.http.put<boolean>(`/api/admin/hikers/${id}/membership`, { status });
  }

  certification(id: string, body: Record<string, unknown>): Observable<boolean> {
    return this.http.post<boolean>(`/api/admin/hikers/${id}/certification`, body);
  }

  report(trailId: string, periodStart: string, periodEnd: string): Observable<TrailReport> {
    const params = new HttpParams().set('trailId', trailId).set('periodStart', periodStart).set('periodEnd', periodEnd);
    return this.http.get<TrailReport>('/api/admin/reports/trail-usage', { params });
  }

  weather(): Observable<{ baseUrl: string; defaultBaseUrl: string }> {
    return this.http.get<{ baseUrl: string; defaultBaseUrl: string }>('/api/admin/weather');
  }

  setWeather(baseUrl: string): Observable<{ baseUrl: string }> {
    return this.http.put<{ baseUrl: string }>('/api/admin/weather', { baseUrl });
  }

  resetWeather(): Observable<{ baseUrl: string }> {
    return this.http.post<{ baseUrl: string }>('/api/admin/weather/reset', {});
  }
}
