import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AppointmentSlotDto, BookAppointmentRequest, AppointmentResponse, UpdateAppointmentStatusRequest, AppointmentType } from '../models/appointment.model';

@Injectable({
  providedIn: 'root'
})
export class AppointmentService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiBaseUrl;

  getAvailableSlots(type: AppointmentType): Observable<AppointmentSlotDto[]> {
    return this.http.get<AppointmentSlotDto[]>(`${this.baseUrl}/appointments/slots?type=${type}`);
  }

  bookAppointment(request: BookAppointmentRequest, type: AppointmentType): Observable<AppointmentResponse> {
    const endpoint = type === 'FRESH' ? 'fresh/book' : 'renewal/book';
    return this.http.post<AppointmentResponse>(`${this.baseUrl}/appointments/${endpoint}`, request);
  }

  getAppointmentStatus(appointmentId: string): Observable<AppointmentResponse> {
    return this.http.get<AppointmentResponse>(`${this.baseUrl}/appointments/${appointmentId}`);
  }

  updateAppointmentStatus(appointmentId: string, request: UpdateAppointmentStatusRequest): Observable<AppointmentResponse> {
    return this.http.put<AppointmentResponse>(`${this.baseUrl}/appointments/${appointmentId}/status`, request);
  }
}
