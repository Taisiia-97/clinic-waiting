import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, of, switchMap } from 'rxjs';
import { WaitTime } from './wait-time';

@Injectable({ providedIn: 'root' })
export class WaitTimeApi {
  private readonly http = inject(HttpClient);

  getAll(): Observable<WaitTime[]> {
    return this.http.get<WaitTime[]>('/api/wait-times');
  }

  getOne(type: string): Observable<WaitTime> {
    return this.http.get<WaitTime>(`/api/wait-times/${encodeURIComponent(type)}`);
  }

  update(type: string, waitMinutes: number): Observable<WaitTime> {
    return this.http.put<WaitTime>(`/api/wait-times/${encodeURIComponent(type)}`, { waitMinutes });
  }

  /** Adds a new type of doctor. It has no waiting time yet. */
  addDoctorType(name: string): Observable<WaitTime> {
    return this.http.post<WaitTime>('/api/doctor-types', { name });
  }

  /** Succeeds only when a worker is logged in. */
  checkSession(): Observable<void> {
    return this.http.get<void>('/api/session');
  }

  logIn(username: string, password: string): Observable<void> {
    const form = new HttpParams({ fromObject: { username, password } });
    // The first request makes sure that the browser has the CSRF cookie that the login needs
    return this.checkSession().pipe(
      catchError(() => of(undefined)),
      switchMap(() => this.http.post<void>('/api/login', form)),
    );
  }

  logOut(): Observable<void> {
    return this.http.post<void>('/api/logout', null);
  }
}
