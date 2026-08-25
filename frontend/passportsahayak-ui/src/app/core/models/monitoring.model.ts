export interface SlaMetrics {
  averagePvProcessingTimeDays: number;
  percentageCompletedWithinSla: number;
  statusDistribution: { [key: string]: number };
}

export interface QueueMetrics {
  totalPendingVerifications: number;
  highPriorityPending: number;
  pendingByRegion: { [key: string]: number };
}

export interface CapacityMetrics {
  currentDailyCapacity: number;
  bookedAppointments: number;
  utilizationPercentage: number;
}
