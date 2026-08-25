import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SlaMetrics, QueueMetrics, CapacityMetrics } from '../models/monitoring.model';

@Injectable({
  providedIn: 'root'
})
export class MonitoringService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiBaseUrl;

  getSlaMetrics(): Observable<SlaMetrics> {
    return this.http.get<SlaMetrics>(`${this.baseUrl}/monitoring/metrics/sla`);
  }

  getQueueMetrics(): Observable<QueueMetrics> {
    return this.http.get<QueueMetrics>(`${this.baseUrl}/monitoring/metrics/queue`);
  }

  getCapacityMetrics(): Observable<CapacityMetrics> {
    return this.http.get<CapacityMetrics>(`${this.baseUrl}/monitoring/metrics/capacity`);
  }
}
