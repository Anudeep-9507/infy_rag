import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApplicationService } from '../../core/services/application.service';
import { ApplicationStatusResponse } from '../../core/models/application.model';

@Component({
  selector: 'app-application-status',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="feature-container">
      <h2>Check Application Status</h2>
      <div class="card">
        <div class="search-box">
          <input type="text" [(ngModel)]="arn" placeholder="Enter your Application Reference Number (ARN)" class="arn-input" />
          <button (click)="checkStatus()" [disabled]="!arn || loading" class="btn btn-primary">
            {{ loading ? 'Checking...' : 'Check Status' }}
          </button>
        </div>
        
        <div *ngIf="error" class="alert alert-error">
          {{ error }}
        </div>

        <div *ngIf="statusData" class="status-result">
          <h3>Status for ARN: {{ statusData.arn }}</h3>
          <div class="status-badge" [ngClass]="statusData.status.toLowerCase()">
            {{ formatStatus(statusData.status) }}
          </div>
          <p class="remarks"><strong>Remarks:</strong> {{ statusData.remarks }}</p>
          <p class="timestamp"><strong>Last Updated:</strong> {{ statusData.updatedAt | date:'medium' }}</p>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .feature-container { max-width: 800px; margin: 0 auto; }
    h2 { color: #1e293b; margin-bottom: 1.5rem; font-family: 'Inter', sans-serif; }
    .card { background: white; padding: 2rem; border-radius: 0.75rem; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); }
    .search-box { display: flex; gap: 1rem; margin-bottom: 1.5rem; }
    .arn-input { flex: 1; padding: 0.75rem 1rem; border: 1px solid #cbd5e1; border-radius: 0.5rem; font-size: 1rem; outline: none; transition: border-color 0.2s; }
    .arn-input:focus { border-color: #2563eb; }
    .btn { padding: 0.75rem 1.5rem; border: none; border-radius: 0.5rem; font-weight: 600; cursor: pointer; transition: background 0.2s; white-space: nowrap; }
    .btn-primary { background: #2563eb; color: white; }
    .btn-primary:hover:not(:disabled) { background: #1d4ed8; }
    .btn-primary:disabled { opacity: 0.5; cursor: not-allowed; }
    .alert { padding: 1rem; border-radius: 0.5rem; margin-bottom: 1rem; }
    .alert-error { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; }
    .status-result { padding-top: 1.5rem; border-top: 1px solid #e2e8f0; animation: fadeIn 0.3s ease-in; }
    .status-result h3 { margin-bottom: 1rem; color: #334155; }
    .status-badge { display: inline-block; padding: 0.5rem 1rem; border-radius: 9999px; font-weight: 600; margin-bottom: 1rem; font-size: 0.875rem; text-transform: capitalize; }
    .status-badge.submitted { background: #e0f2fe; color: #0369a1; }
    .status-badge.under_review { background: #fef3c7; color: #b45309; }
    .status-badge.approved { background: #dcfce3; color: #15803d; }
    .status-badge.rejected { background: #fee2e2; color: #b91c1c; }
    .status-badge.police_verification_pending { background: #fce7f3; color: #be185d; }
    .status-badge.police_verification_completed { background: #dcfce3; color: #15803d; }
    .status-badge.dispatched { background: #ede9fe; color: #6d28d9; }
    .status-badge.delivered { background: #ccfbf1; color: #0f766e; }
    .remarks { color: #475569; margin-bottom: 0.5rem; line-height: 1.5; }
    .timestamp { color: #64748b; font-size: 0.875rem; }
    @keyframes fadeIn { from { opacity: 0; transform: translateY(5px); } to { opacity: 1; transform: translateY(0); } }
  `]
})
export class ApplicationStatusComponent {
  arn = '';
  loading = false;
  statusData: ApplicationStatusResponse | null = null;
  error: string | null = null;

  private applicationService = inject(ApplicationService);

  checkStatus() {
    this.loading = true;
    this.error = null;
    this.statusData = null;

    this.applicationService.getApplicationStatus(this.arn).subscribe({
      next: (data) => {
        this.statusData = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = 'Application not found or an error occurred.';
        this.loading = false;
        console.error(err);
      }
    });
  }

  formatStatus(status: string): string {
    return status.replace(/_/g, ' ').toLowerCase();
  }
}
