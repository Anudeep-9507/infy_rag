import { Injectable, signal } from '@angular/core';

export type UserRole = 'APPLICANT' | 'OFFICIAL' | 'ADMIN';

@Injectable({
  providedIn: 'root'
})
export class RoleService {
  private readonly ROLE_KEY = 'passport_demo_role';
  
  currentRole = signal<UserRole>(this.getStoredRole());

  constructor() {}

  private getStoredRole(): UserRole {
    const role = localStorage.getItem(this.ROLE_KEY) as UserRole;
    return role || 'APPLICANT';
  }

  setRole(role: UserRole) {
    localStorage.setItem(this.ROLE_KEY, role);
    this.currentRole.set(role);
  }
}
