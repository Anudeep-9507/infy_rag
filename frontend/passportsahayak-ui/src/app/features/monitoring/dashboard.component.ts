import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MonitoringService } from '../../core/services/monitoring.service';
import { SlaMetrics, QueueMetrics, CapacityMetrics } from '../../core/models/monitoring.model';
import { forkJoin } from 'rxjs';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="dashboard-container">
      <h2>Passport Operations Dashboard</h2>
      
      <div *ngIf="loading" class="loading-state">
        <div class="spinner"></div>
        <p>Loading metrics...</p>
      </div>

      <div *ngIf="error" class="alert alert-error">
        {{ error }}
      </div>

      <div *ngIf="!loading && !error" class="dashboard-grid">
        
        <!-- SLA Metrics Card -->
        <div class="metric-card">
          <div class="card-header">
            <h3>SLA Performance</h3>
            <span class="icon">⏱️</span>
          </div>
          <div class="card-body">
            <div class="main-metric">
              <span class="value">{{ getSlaPercentage() | number:'1.0-1' }}%</span>
              <span class="label">Within SLA ({{ slaMetrics?.slaDays || 21 }} days)</span>
            </div>
            
            <div class="progress-bar-container">
              <div class="progress-bar" 
                   [style.width.%]="getSlaPercentage()"
                   [ngClass]="getSlaClass(getSlaPercentage())">
              </div>
            </div>
            
            <div class="sub-metrics">
              <div class="sub-metric">
                <span class="sub-label">Total Applications:</span>
                <span class="sub-value">{{ slaMetrics?.totalApplications || 0 }}</span>
              </div>
              <div class="sub-metric">
                <span class="sub-label">Breached SLA:</span>
                <span class="sub-value warning">{{ slaMetrics?.breached || 0 }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Capacity Metrics Card -->
        <div class="metric-card">
          <div class="card-header">
            <h3>Daily Capacity</h3>
            <span class="icon">📅</span>
          </div>
          <div class="card-body">
            <div class="main-metric">
              <span class="value">{{ capacityMetrics?.utilizationPercentage | number:'1.0-1' }}%</span>
              <span class="label">Utilization</span>
            </div>
            
            <div class="progress-bar-container">
              <div class="progress-bar" 
                   [style.width.%]="capacityMetrics?.utilizationPercentage"
                   [ngClass]="getUtilizationClass(capacityMetrics?.utilizationPercentage || 0)">
              </div>
            </div>
            
            <div class="sub-metrics">
              <div class="sub-metric">
                <span class="sub-label">Booked:</span>
                <span class="sub-value">{{ capacityMetrics?.booked || 0 }}</span>
              </div>
              <div class="sub-metric">
                <span class="sub-label">Total Capacity:</span>
                <span class="sub-value">{{ capacityMetrics?.totalCapacity || 0 }}</span>
              </div>
              <div class="sub-metric">
                <span class="sub-label">Available:</span>
                <span class="sub-value">{{ capacityMetrics?.available || 0 }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Queue Metrics Card -->
        <div class="metric-card">
          <div class="card-header">
            <h3>Pending Verifications</h3>
            <span class="icon">📋</span>
          </div>
          <div class="card-body">
            <div class="main-metric">
              <span class="value">{{ queueMetrics?.totalQueued || 0 }}</span>
              <span class="label">Total Pending</span>
            </div>
            
            <div class="regional-stats" *ngIf="queueMetrics?.psks?.length">
              <h4>By PSK</h4>
              <ul>
                <li *ngFor="let psk of queueMetrics!.psks">
                  <span>{{ psk.pskCode }}</span>
                  <span class="badge">{{ psk.queueCount }}</span>
                </li>
              </ul>
            </div>
          </div>
        </div>

      </div>
    </div>
  `,
  styles: [`
    .dashboard-container { max-width: 1200px; margin: 0 auto; }
    h2 { color: #1e293b; margin-bottom: 2rem; font-family: 'Inter', sans-serif;}
    .dashboard-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1.5rem; }
    .metric-card { background: white; border-radius: 1rem; padding: 1.5rem; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); border: 1px solid #e2e8f0; animation: slideUp 0.4s ease-out; }
    .card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem; }
    .card-header h3 { margin: 0; font-size: 1.125rem; color: #475569; font-weight: 600; }
    .icon { font-size: 1.5rem; }
    .main-metric { display: flex; flex-direction: column; margin-bottom: 1.5rem; }
    .value { font-size: 2.5rem; font-weight: 700; color: #1e293b; line-height: 1.2; }
    .label { font-size: 0.875rem; color: #64748b; font-weight: 500; }
    
    .progress-bar-container { height: 8px; background: #e2e8f0; border-radius: 4px; overflow: hidden; margin-bottom: 1.5rem; }
    .progress-bar { height: 100%; border-radius: 4px; transition: width 1s ease-in-out; }
    .bg-green { background: #10b981; }
    .bg-yellow { background: #f59e0b; }
    .bg-red { background: #ef4444; }
    .bg-blue { background: #3b82f6; }
    
    .sub-metrics { display: flex; flex-direction: column; gap: 0.5rem; }
    .sub-metric { display: flex; justify-content: space-between; align-items: center; padding: 0.5rem 0; border-bottom: 1px solid #f1f5f9; }
    .sub-metric:last-child { border-bottom: none; }
    .sub-label { color: #64748b; font-size: 0.875rem; }
    .sub-value { font-weight: 600; color: #334155; }
    .warning { color: #ef4444; }
    
    .regional-stats { margin-top: 1.5rem; }
    .regional-stats h4 { font-size: 0.875rem; color: #475569; margin-bottom: 0.75rem; text-transform: uppercase; letter-spacing: 0.05em; }
    .regional-stats ul { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 0.5rem; }
    .regional-stats li { display: flex; justify-content: space-between; align-items: center; font-size: 0.875rem; color: #64748b; }
    .badge { background: #f1f5f9; padding: 0.25rem 0.5rem; border-radius: 9999px; font-weight: 600; color: #475569; font-size: 0.75rem; }
    
    .loading-state { display: flex; flex-direction: column; align-items: center; justify-content: center; height: 300px; color: #64748b; }
    .spinner { width: 40px; height: 40px; border: 3px solid #e2e8f0; border-top-color: #3b82f6; border-radius: 50%; animation: spin 1s linear infinite; margin-bottom: 1rem; }
    .alert-error { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; padding: 1rem; border-radius: 0.5rem; }
    
    @keyframes spin { to { transform: rotate(360deg); } }
    @keyframes slideUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
  `]
})
export class DashboardComponent implements OnInit {
  slaMetrics: SlaMetrics | null = null;
  queueMetrics: QueueMetrics | null = null;
  capacityMetrics: CapacityMetrics | null = null;
  loading = true;
  error = '';

  private monitoringService = inject(MonitoringService);

  ngOnInit() {
    this.loadData();
  }

  loadData() {
    this.loading = true;
    this.error = '';

    forkJoin({
      sla: this.monitoringService.getSlaMetrics(),
      queue: this.monitoringService.getQueueMetrics(),
      capacity: this.monitoringService.getCapacityMetrics()
    }).subscribe({
      next: (data) => {
        this.slaMetrics = data.sla;
        this.queueMetrics = data.queue;
        this.capacityMetrics = data.capacity;
        this.loading = false;
      },
      error: (err) => {
        console.error(err);
        this.error = 'Failed to load dashboard metrics. You may not have the required permissions.';
        this.loading = false;
      }
    });
  }

  getSlaClass(percentage: number): string {
    if (percentage >= 90) return 'bg-green';
    if (percentage >= 70) return 'bg-yellow';
    return 'bg-red';
  }

  getUtilizationClass(percentage: number): string {
    if (percentage < 70) return 'bg-blue';
    if (percentage < 90) return 'bg-yellow';
    return 'bg-red';
  }

  getSlaPercentage(): number {
    if (!this.slaMetrics || this.slaMetrics.totalApplications === 0) return 0;
    return (this.slaMetrics.withinSla / this.slaMetrics.totalApplications) * 100;
  }
}
