import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';
import { ChatComponent } from './features/chat/chat.component';
import { ApplicationStatusComponent } from './features/application/application-status.component';
import { BookAppointmentComponent } from './features/appointments/book-appointment.component';
import { ManageAppointmentComponent } from './features/appointments/manage-appointment.component';
import { DashboardComponent } from './features/monitoring/dashboard.component';

export const routes: Routes = [
  {
    path: '',
    component: LayoutComponent,
    children: [
      { path: '', redirectTo: 'chat', pathMatch: 'full' },
      { path: 'chat', component: ChatComponent },
      { path: 'application/status', component: ApplicationStatusComponent },
      { path: 'appointments', component: BookAppointmentComponent },
      { path: 'appointments/manage', component: ManageAppointmentComponent },
      { path: 'monitoring', component: DashboardComponent }
    ]
  }
];
