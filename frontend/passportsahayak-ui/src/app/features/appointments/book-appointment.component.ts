import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AppointmentService } from '../../core/services/appointment.service';
import { AppointmentSlotDto, AppointmentType } from '../../core/models/appointment.model';

@Component({
  selector: 'app-book-appointment',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="feature-container">
      <h2>Book Passport Appointment</h2>
      
      <div class="card setup-card" *ngIf="!selectedSlot">
        <div class="form-group">
          <label>Appointment Type</label>
          <select [(ngModel)]="appointmentType" (change)="loadSlots()" class="form-control">
            <option value="FRESH">Fresh Passport</option>
            <option value="RENEWAL">Passport Renewal</option>
          </select>
        </div>

        <div class="form-group">
          <label>Application Reference Number (ARN)</label>
          <input type="text" [(ngModel)]="arn" class="form-control" placeholder="Enter ARN">
        </div>

        <div *ngIf="loadingSlots" class="loading-text">Loading available slots...</div>
        
        <div *ngIf="slots.length > 0" class="slots-container">
          <h3>Available Slots</h3>
          <div class="slots-grid">
            <div class="slot-card" *ngFor="let slot of slots" 
                 [class.selected]="selectedSlot === slot"
                 [class.full]="slot.availableTokens <= 0"
                 (click)="selectSlot(slot)">
              <div class="slot-date">{{ slot.date | date:'mediumDate' }}</div>
              <div class="slot-time">{{ slot.time }}</div>
              <div class="slot-tokens">{{ slot.availableTokens }} / {{ slot.capacity }} tokens</div>
            </div>
          </div>
        </div>
        <div *ngIf="!loadingSlots && slots.length === 0" class="empty-slots">
          No slots available for the selected type.
        </div>
      </div>

      <div class="card booking-card" *ngIf="selectedSlot && !bookingSuccess">
        <h3>Confirm Booking</h3>
        <p><strong>ARN:</strong> {{ arn }}</p>
        <p><strong>Type:</strong> {{ appointmentType }}</p>
        <p><strong>Date:</strong> {{ selectedSlot.date | date:'mediumDate' }}</p>
        <p><strong>Time:</strong> {{ selectedSlot.time }}</p>
        
        <div *ngIf="error" class="alert alert-error">{{ error }}</div>
        
        <div class="actions">
          <button class="btn btn-secondary" (click)="selectedSlot = null" [disabled]="bookingInProgress">Back</button>
          <button class="btn btn-primary" (click)="bookSlot()" [disabled]="bookingInProgress || !arn">
            {{ bookingInProgress ? 'Booking...' : 'Confirm Booking' }}
          </button>
        </div>
      </div>

      <div class="card success-card" *ngIf="bookingSuccess">
        <div class="success-icon">✅</div>
        <h3>Booking Confirmed!</h3>
        <p>Your appointment has been successfully booked.</p>
        <div class="receipt">
          <p><strong>Tracking ID:</strong> {{ bookingResult?.trackingId }}</p>
          <p><strong>Date & Time:</strong> {{ bookingResult?.date | date:'mediumDate' }} at {{ bookingResult?.time }}</p>
        </div>
        <button class="btn btn-primary mt-4" (click)="resetBooking()">Book Another</button>
      </div>
    </div>
  `,
  styles: [`
    .feature-container { max-width: 800px; margin: 0 auto; }
    h2, h3 { color: #1e293b; margin-bottom: 1.5rem; font-family: 'Inter', sans-serif;}
    .card { background: white; padding: 2rem; border-radius: 0.75rem; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); margin-bottom: 2rem; }
    .form-group { margin-bottom: 1.5rem; }
    .form-group label { display: block; font-weight: 500; color: #475569; margin-bottom: 0.5rem; }
    .form-control { width: 100%; padding: 0.75rem; border: 1px solid #cbd5e1; border-radius: 0.5rem; font-size: 1rem; outline: none; transition: border-color 0.2s;}
    .form-control:focus { outline: none; border-color: #2563eb; }
    .slots-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 1rem; margin-top: 1rem; }
    .slot-card { border: 1px solid #e2e8f0; border-radius: 0.5rem; padding: 1rem; text-align: center; cursor: pointer; transition: all 0.2s; }
    .slot-card:hover:not(.full) { border-color: #2563eb; background: #f0fdf4; }
    .slot-card.selected { border-color: #2563eb; background: #eff6ff; box-shadow: 0 0 0 2px rgba(37,99,235,0.2); }
    .slot-card.full { opacity: 0.5; cursor: not-allowed; background: #f8fafc; }
    .slot-date { font-weight: 600; color: #1e293b; }
    .slot-time { color: #2563eb; font-weight: 500; margin: 0.25rem 0; }
    .slot-tokens { font-size: 0.875rem; color: #64748b; }
    .btn { padding: 0.75rem 1.5rem; border: none; border-radius: 0.5rem; font-weight: 600; cursor: pointer; transition: background 0.2s; }
    .btn-primary { background: #2563eb; color: white; }
    .btn-primary:hover:not(:disabled) { background: #1d4ed8; }
    .btn-secondary { background: #e2e8f0; color: #475569; }
    .btn-secondary:hover:not(:disabled) { background: #cbd5e1; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .actions { display: flex; gap: 1rem; margin-top: 1.5rem; }
    .alert-error { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; padding: 1rem; border-radius: 0.5rem; margin-top: 1rem; }
    .success-card { text-align: center; }
    .success-icon { font-size: 4rem; margin-bottom: 1rem; }
    .receipt { background: #f8fafc; border: 1px dashed #cbd5e1; padding: 1.5rem; border-radius: 0.5rem; margin-top: 1.5rem; text-align: left; }
    .mt-4 { margin-top: 1.5rem; }
  `]
})
export class BookAppointmentComponent implements OnInit {
  appointmentType: AppointmentType = 'FRESH';
  arn = '';
  slots: AppointmentSlotDto[] = [];
  loadingSlots = false;
  selectedSlot: AppointmentSlotDto | null = null;
  bookingInProgress = false;
  bookingSuccess = false;
  bookingResult: any = null;
  error = '';

  private appointmentService = inject(AppointmentService);

  ngOnInit() {
    this.loadSlots();
  }

  loadSlots() {
    this.loadingSlots = true;
    this.selectedSlot = null;
    this.appointmentService.getAvailableSlots(this.appointmentType).subscribe({
      next: (slots) => {
        this.slots = slots;
        this.loadingSlots = false;
      },
      error: (err) => {
        console.error(err);
        this.loadingSlots = false;
      }
    });
  }

  selectSlot(slot: AppointmentSlotDto) {
    if (slot.availableTokens > 0) {
      this.selectedSlot = slot;
      this.error = '';
    }
  }

  bookSlot() {
    if (!this.selectedSlot || !this.arn) return;
    this.bookingInProgress = true;
    this.error = '';

    this.appointmentService.bookAppointment({
      arn: this.arn,
      date: this.selectedSlot.date,
      time: this.selectedSlot.time
    }, this.appointmentType).subscribe({
      next: (res) => {
        this.bookingResult = res;
        this.bookingSuccess = true;
        this.bookingInProgress = false;
      },
      error: (err) => {
        this.error = 'Failed to book appointment. ' + (err.error?.message || '');
        this.bookingInProgress = false;
      }
    });
  }

  resetBooking() {
    this.selectedSlot = null;
    this.bookingSuccess = false;
    this.bookingResult = null;
    this.arn = '';
    this.loadSlots();
  }
}
