import { HttpClient } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';
import { Observable, catchError, of, tap } from 'rxjs';
import { Account } from './models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly me = signal<Account | null>(null);

  constructor(private readonly http: HttpClient) {}

  load(): Observable<Account | null> {
    return this.http.get<Account>('/api/auth/me').pipe(
      tap((account) => this.me.set(account)),
      catchError(() => {
        this.me.set(null);
        return of(null);
      })
    );
  }

  login(email: string, password: string): Observable<Account> {
    return this.http.post<Account>('/api/auth/login', { email, password }).pipe(
      tap((account) => this.me.set(account))
    );
  }

  register(body: Record<string, unknown>): Observable<Account> {
    return this.http.post<Account>('/api/auth/register', body).pipe(
      tap((account) => this.me.set(account))
    );
  }

  logout(): Observable<unknown> {
    return this.http.post('/api/auth/logout', {}).pipe(
      tap(() => this.me.set(null))
    );
  }

  hasRole(role: string): boolean {
    return this.me()?.roles.includes(role) ?? false;
  }
}
