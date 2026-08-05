import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { PILOTAGE_API } from './api-config';

export interface EnrichedAlert {
  level: string;
  message: string;
  date: string;
  playerId: number | null;
  playerName: string;
}

// Matche BanRequestDto côté PilotageService (id/name retirés — champs morts)
export interface BanRequest {
  playerId: number;
  reason: string;
  adminUsername: string;
}

@Injectable({ providedIn: 'root' })
export class PilotageApi {
  constructor(private readonly http: HttpClient) {}

  getAlerts(): Observable<EnrichedAlert[]> {
    return this.http.get<EnrichedAlert[]>(`${PILOTAGE_API}/api/pilotage/alerts`);
  }

  banPlayer(request: BanRequest): Observable<{ status: string }> {
    return this.http.post<{ status: string }>(`${PILOTAGE_API}/api/pilotage/ban`, request);
  }
}
