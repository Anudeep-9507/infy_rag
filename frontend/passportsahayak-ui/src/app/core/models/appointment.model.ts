export type AppointmentType = 'FRESH' | 'RENEWAL';
export type AppointmentStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED' | 'NO_SHOW';

export interface AppointmentSlotDto {
  date: string; // ISO date string
  time: string; // Time string like "10:00:00"
  capacity: number;
  availableTokens: number;
  type: AppointmentType;
}

export interface BookAppointmentRequest {
  arn: string;
  date: string;
  time: string;
}

export interface AppointmentResponse {
  appointmentId: string;
  arn: string;
  date: string;
  time: string;
  status: AppointmentStatus;
  type: AppointmentType;
  trackingId: string;
}

export interface UpdateAppointmentStatusRequest {
  status: AppointmentStatus;
}
