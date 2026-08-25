import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AppointmentService } from '../../core/services/appointment.service';
import { AppointmentResponse, AppointmentStatus } from '../../core/models/appointment.model';
import { RoleService } from '../../core/services/role.service';

@Component({
  selector: 'app-manage-appointment',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="feature-container">
      <h2>Manage Appointment</h2>
      
      <div class="card setup-card">
        <div class="form-group">
          <label>Appointment ID</label>
          <div class="search-box">
            <input type="text" [(ngModel)]="appointmentId" class="form-control" placeholder="Enter Appointment ID">
            <button class="btn btn-primary" (click)="searchAppointment()" [disabled]="!appointmentId || loading">Search</button>
          </div>
        </div>

        <div *ngIf="error" class="alert alert-error">{{ error }}</div>

        <div *ngIf="appointment" class="appointment-details">
          <h3>Appointment Details</h3>
          <div class="details-grid">
            <div class="detail-item">
              <span class="label">ARN:</span>
              <span class="value">{{ appointment.arn }}</span>
            </div>
            <div class="detail-item">
              <span class="label">Date:</span>
              <span class="value">{{ appointment.date | date:'mediumDate' }}</span>
            </div>
            <div class="detail-item">
              <span class="label">Time:</span>
              <span class="value">{{ appointment.time }}</span>
            </div>
            <div class="detail-item">
              <span class="label">Type:</span>
              <span class="value">{{ appointment.type }}</span>
            </div>
            <div class="detail-item">
              <span class="label">Tracking ID:</span>
              <span class="value">{{ appointment.trackingId }}</span>
            </div>
            <div class="detail-item">
              <span class="label">Status:</span>
              <span class="value status-badge" [ngClass]="appointment.status.toLowerCase()">{{ appointment.status }}</span>
            </div>
          </div>
          
          <div class="actions" *ngIf="roleService.currentRole() !== 'APPLICANT' && (appointment.status === 'SCHEDULED' || appointment.status === 'NO_SHOW')">
            <div class="form-group update-status">
              <label>Update Status (Official/Admin)</label>
              <select [(ngModel)]="newStatus" class="form-control">
                <option value="SCHEDULED">Scheduled</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
                <option value="NO_SHOW">No Show</option>
              </select>
              <button class="btn btn-secondary mt-2" (click)="updateStatus()" [disabled]="updating || newStatus === appointment.status">Update</button>
            </div>
          </div>

          <div class="actions" *ngIf="roleService.currentRole() === 'APPLICANT' && appointment.status === 'SCHEDULED'">
             <button class="btn btn-danger" (click)="cancelAppointment()" [disabled]="updating">Cancel Appointment</button>
             <p class="note">To reschedule, please cancel this appointment and book a new one.</p>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .feature-container { max-width: 800px; margin: 0 auto; }
    h2, h3 { color: #1e293b; margin-bottom: 1.5rem; font-family: 'Inter', sans-serif;}
    .card { background: white; padding: 2rem; border-radius: 0.75rem; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); margin-bottom: 2rem; }
    .form-group { margin-bottom: 1.5rem; }
    .form-group label { display: block; font-weight: 500; color: #475569; margin-bottom: 0.5rem; }
    .search-box { display: flex; gap: 1rem; }
    .form-control { flex: 1; padding: 0.75rem; border: 1px solid #cbd5e1; border-radius: 0.5rem; font-size: 1rem; outline: none; transition: border-color 0.2s;}
    .form-control:focus { outline: none; border-color: #2563eb; }
    .btn { padding: 0.75rem 1.5rem; border: none; border-radius: 0.5rem; font-weight: 600; cursor: pointer; transition: background 0.2s; white-space: nowrap; }
    .btn-primary { background: #2563eb; color: white; }
    .btn-primary:hover:not(:disabled) { background: #1d4ed8; }
    .btn-secondary { background: #e2e8f0; color: #475569; }
    .btn-secondary:hover:not(:disabled) { background: #cbd5e1; }
    .btn-danger { background: #ef4444; color: white; }
    .btn-danger:hover:not(:disabled) { background: #dc2626; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .alert-error { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; padding: 1rem; border-radius: 0.5rem; margin-top: 1rem; }
    .appointment-details { margin-top: 2rem; padding-top: 1.5rem; border-top: 1px solid #e2e8f0; animation: fadeIn 0.3s ease-in;}
    .details-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 2rem; }
    .detail-item { display: flex; flex-direction: column; gap: 0.25rem; }
    .label { font-size: 0.875rem; color: #64748b; }
    .value { font-weight: 500; color: #1e293b; }
    .status-badge { display: inline-block; padding: 0.25rem 0.75rem; border-radius: 9999px; font-size: 0.875rem; text-transform: capitalize; width: fit-content; }
    .status-badge.scheduled { background: #e0f2fe; color: #0369a1; }
    .status-badge.completed { background: #dcfce3; color: #15803d; }
    .status-badge.cancelled { background: #fce7f3; color: #be185d; }
    .status-badge.no_show { background: #fef3c7; color: #b45309; }
    .actions { margin-top: 1.5rem; padding-top: 1.5rem; border-top: 1px dashed #cbd5e1; }
    .update-status { max-width: 300px; }
    .mt-2 { margin-top: 0.75rem; }
    .note { font-size: 0.875rem; color: #64748b; margin-top: 0.75rem; }
    @keyframes fadeIn { from { opacity: 0; transform: translateY(5px); } to { opacity: 1; transform: translateY(0); } }
  `]
})
export class ManageAppointmentComponent {
  appointmentId = '';
  appointment: AppointmentResponse | null = null;
  loading = false;
  updating = false;
  error = '';
  newStatus: AppointmentStatus = 'SCHEDULED';

  private appointmentService = inject(AppointmentService);
  roleService = inject(RoleService);

  searchAppointment() {
    if (!this.appointmentId) return;
    this.loading = true;
    this.error = '';
    this.appointment = null;

    this.appointmentService.getAppointmentStatus(this.appointmentId).subscribe({
      next: (res) => {
        this.appointment = res;
        this.newStatus = res.status;
        this.loading = false;
      },
      error: (err) => {
        this.error = 'Appointment not found.';
        this.loading = false;
      }
    });
  }

  updateStatus() {
    if (!this.appointment || this.newStatus === this.appointment.status) return;
    this.updating = true;
    this.error = '';

    this.appointmentService.updateAppointmentStatus(this.appointment.appointmentId, { status: this.newStatus }).subscribe({
      next: (res) => {
        this.appointment = res;
        this.updating = false;
      },
      error: (err) => {
        this.error = 'Failed to update status.';
        this.updating = false;
      }
    });
  }

  cancelAppointment() {
    if (!this.appointment) return;
    this.updating = true;
    this.error = '';

    this.appointmentService.updateAppointmentStatus(this.appointment.appointmentId, { status: 'CANCELLED' }).subscribe({
      next: (res) => {
        this.appointment = res;
        this.updating = false;
      },
      error: (err) => {
        this.error = 'Failed to cancel appointment.';
        this.updating = false;
      }
    });
  }
}
