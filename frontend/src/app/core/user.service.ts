import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, map, Observable } from 'rxjs';

import { PROFIL_API } from './api-config';
import { AuthUser } from './user.model';

const STORAGE_KEY = 'sentinel_user';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly userSubject = new BehaviorSubject<AuthUser | null>(this.readFromStorage());
  readonly user$ = this.userSubject.asObservable();

  constructor(private readonly http: HttpClient) {}

  private readFromStorage(): AuthUser | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as AuthUser;
    } catch {
      return null;
    }
  }

  get currentUser(): AuthUser | null {
    return this.userSubject.value;
  }

  get token(): string | null {
    return this.userSubject.value?.token ?? null;
  }

  login(username: string, password: string): Observable<AuthUser> {
    const params = new URLSearchParams({ username, password }).toString();
    return this.http.post<{ token: string; role: string }>(`${PROFIL_API}/auth/login?${params}`, {}).pipe(
      map((res) => {
        const user: AuthUser = { username, role: res.role, token: res.token };
        localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
        this.userSubject.next(user);
        return user;
      }),
    );
  }

  signup(username: string, password: string, role: 'PLAYER' | 'MODERATOR' = 'PLAYER'): Observable<unknown> {
    return this.http.post(`${PROFIL_API}/api/profils`, { name: username, password, role });
  }

  logout(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.userSubject.next(null);
  }

  hasRole(role: string): boolean {
    return this.userSubject.value?.role === role;
  }
}
