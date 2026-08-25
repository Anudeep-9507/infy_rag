import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RoleService, UserRole } from '../core/services/role.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <nav class="navbar">
      <div class="navbar-brand">
        <span class="logo-icon">🛂</span>
        <span class="logo-text">PassportSahayak</span>
      </div>
      <div class="navbar-actions">
        <div class="role-selector">
          <label for="demo-role">Demo Role:</label>
          <select id="demo-role" [ngModel]="roleService.currentRole()" (ngModelChange)="onRoleChange($event)">
            <option value="APPLICANT">Applicant</option>
            <option value="OFFICIAL">Passport Official</option>
            <option value="ADMIN">System Admin</option>
          </select>
        </div>
        <div class="user-profile">
          <div class="avatar">{{ roleService.currentRole().charAt(0) }}</div>
        </div>
      </div>
    </nav>
  `,
  styles: [`
    .navbar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0 2rem;
      height: 64px;
      background: white;
      box-shadow: 0 1px 3px rgba(0,0,0,0.1);
      position: sticky;
      top: 0;
      z-index: 100;
    }
    .navbar-brand {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-size: 1.25rem;
      font-weight: 700;
      color: #1e293b;
    }
    .logo-text { background: linear-gradient(to right, #2563eb, #3b82f6); -webkit-background-clip: text; color: transparent; }
    .navbar-actions { display: flex; align-items: center; gap: 1.5rem; }
    .role-selector { display: flex; align-items: center; gap: 0.5rem; font-size: 0.875rem; color: #475569; }
    .role-selector select { padding: 0.375rem 0.75rem; border: 1px solid #cbd5e1; border-radius: 0.375rem; background: #f8fafc; font-weight: 500; cursor: pointer; outline: none; }
    .role-selector select:focus { border-color: #2563eb; ring: 2px solid #bfdbfe; }
    .avatar { width: 36px; height: 36px; border-radius: 50%; background: #2563eb; color: white; display: flex; align-items: center; justify-content: center; font-weight: 600; }
  `]
})
export class NavbarComponent {
  roleService = inject(RoleService);

  onRoleChange(role: UserRole) {
    this.roleService.setRole(role);
  }
}
