import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

const INGESTION_API = 'http://localhost:8082';

export interface GameLog {
  source: string;
  playerId: string;
  action: string;
  metadata: string;
}

@Injectable({ providedIn: 'root' })
export class IngestionApi {
  constructor(private readonly http: HttpClient) {}

  sendLog(log: GameLog): Observable<{ status: string }> {
    return this.http.post<{ status: string }>(`${INGESTION_API}/api/ingest`, log);
  }
}
