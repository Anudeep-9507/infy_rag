import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { RoleService } from '../core/services/role.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <aside class="sidebar">
      <ul class="nav-list">
        <li class="nav-item">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{exact: true}">Home</a>
        </li>
        <li class="nav-item">
          <a routerLink="/chat" routerLinkActive="active">AI Chat Assistant</a>
        </li>
        <li class="nav-item">
          <a routerLink="/application/status" routerLinkActive="active">Check Status</a>
        </li>
        <li class="nav-item" *ngIf="roleService.currentRole() === 'APPLICANT'">
          <a routerLink="/appointments" routerLinkActive="active">Book Appointment</a>
        </li>
        <li class="nav-item" *ngIf="roleService.currentRole() !== 'APPLICANT'">
          <a routerLink="/appointments/manage" routerLinkActive="active">Manage Appointments</a>
        </li>
        <li class="nav-item" *ngIf="roleService.currentRole() !== 'APPLICANT'">
          <a routerLink="/monitoring" routerLinkActive="active">Dashboard</a>
        </li>
      </ul>
    </aside>
  `,
  styles: [`
    .sidebar {
      width: 250px;
      background: #f8fafc;
      border-right: 1px solid #e2e8f0;
      padding: 1.5rem 1rem;
      height: calc(100vh - 64px);
      position: sticky;
      top: 64px;
    }
    .nav-list { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 0.5rem; }
    .nav-item a {
      display: block;
      padding: 0.75rem 1rem;
      color: #475569;
      text-decoration: none;
      border-radius: 0.5rem;
      font-weight: 500;
      transition: all 0.2s;
    }
    .nav-item a:hover { background: #e2e8f0; color: #1e293b; }
    .nav-item a.active { background: #eff6ff; color: #2563eb; }
  `]
})
export class SidebarComponent {
  roleService = inject(RoleService);
}
