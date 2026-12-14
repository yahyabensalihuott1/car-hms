import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  HikeCreate, HikeDetails, HikeSummary, HikerProfile, HikerRegistration, InvitationCode, Participant,
  ProfileUpdate, Registration, Session, Trail, TrailUsageRow
} from './models';

/** Adaptateur HTTP vers l'API REST du backend (une méthode par commande exposée). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // --- Authentification ---
  session(): Observable<Session | null> { return this.http.get<Session | null>('/api/auth/session'); }
  login(email: string, password: string): Observable<Session> {
    return this.http.post<Session>('/api/auth/login', { email, password });
  }
  logout(): Observable<void> { return this.http.post<void>('/api/auth/logout', {}); }

  // --- Randonnées ---
  hikes(filters: { trailName?: string; date?: string; difficulty?: string } = {}): Observable<HikeSummary[]> {
    let params = new HttpParams();
    Object.entries(filters).forEach(([k, v]) => { if (v) params = params.set(k, v); });
    return this.http.get<HikeSummary[]>('/api/hikes', { params });
  }
  hikesForMyLevel(): Observable<HikeSummary[]> { return this.http.get<HikeSummary[]>('/api/me/hikes-for-my-level'); }
  hike(id: string): Observable<HikeDetails> { return this.http.get<HikeDetails>(`/api/hikes/${id}`); }
  createHike(body: HikeCreate): Observable<{ id: string }> { return this.http.post<{ id: string }>('/api/hikes', body); }
  cancelHike(id: string, reason: string): Observable<void> {
    return this.http.post<void>(`/api/hikes/${id}/cancel`, { reason });
  }
  signUp(id: string): Observable<{ id: string }> { return this.http.post<{ id: string }>(`/api/hikes/${id}/registrations`, {}); }
  participants(id: string): Observable<Participant[]> { return this.http.get<Participant[]>(`/api/hikes/${id}/participants`); }
  myOrganizedHikes(): Observable<HikeSummary[]> { return this.http.get<HikeSummary[]>('/api/organizer/hikes'); }
  trails(): Observable<Trail[]> { return this.http.get<Trail[]>('/api/trails'); }

  // --- Randonneur ---
  register(body: HikerRegistration): Observable<{ id: string }> {
    return this.http.post<{ id: string }>('/api/hikers/register', body);
  }
  myProfile(): Observable<HikerProfile> { return this.http.get<HikerProfile>('/api/me/profile'); }
  updateMyProfile(body: ProfileUpdate): Observable<void> { return this.http.put<void>('/api/me/profile', body); }
  myRegistrations(): Observable<Registration[]> { return this.http.get<Registration[]>('/api/me/registrations'); }
  cancelRegistration(id: string): Observable<void> { return this.http.delete<void>(`/api/me/registrations/${id}`); }

  // --- Administration ---
  hikers(): Observable<HikerProfile[]> { return this.http.get<HikerProfile[]>('/api/admin/hikers'); }
  updateHiker(id: string, body: { membershipStatus?: string; skillLevel?: string }): Observable<void> {
    return this.http.put<void>(`/api/admin/hikers/${id}`, body);
  }
  recordCertification(id: string, body: { certificateNumber: string; issueDate: string; expiryDate: string; organizerLevel: string }): Observable<void> {
    return this.http.post<void>(`/api/admin/hikers/${id}/certification`, body);
  }
  trailUsageReport(from: string, to: string, trailId?: string): Observable<TrailUsageRow[]> {
    let params = new HttpParams().set('from', from).set('to', to);
    if (trailId) params = params.set('trailId', trailId);
    return this.http.get<TrailUsageRow[]>('/api/admin/reports/trail-usage', { params });
  }
  runTask(task: 'close-due-hikes' | 'send-due-reminders' | 'retry-emails' | 'synchronize-trails'): Observable<{ task: string; processed: number }> {
    return this.http.post<{ task: string; processed: number }>(`/api/admin/scheduler/${task}`, {});
  }
  closeHike(id: string): Observable<void> { return this.http.post<void>(`/api/admin/hikes/${id}/close`, {}); }
  sendReminders(id: string): Observable<void> { return this.http.post<void>(`/api/admin/hikes/${id}/send-reminders`, {}); }
  invitationCodes(): Observable<InvitationCode[]> { return this.http.get<InvitationCode[]>('/api/admin/invitation-codes'); }
  issueInvitationCode(code: string | null): Observable<{ code: string }> {
    return this.http.post<{ code: string }>('/api/admin/invitation-codes', { code });
  }
}

/** Message lisible à partir d'une erreur HTTP (raison du refus donnée par le backend). */
export function errorMessage(e: unknown, fallback = 'Une erreur est survenue.'): string {
  if (e instanceof HttpErrorResponse) {
    if (e.error?.message) return e.error.message;
    if (e.status === 0) return 'Serveur injoignable.';
    if (e.status === 401) return 'Veuillez vous connecter.';
    if (e.status === 403) return 'Accès refusé pour votre rôle.';
  }
  return fallback;
}
