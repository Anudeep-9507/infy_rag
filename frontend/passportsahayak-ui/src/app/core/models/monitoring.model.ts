export interface SlaMetrics {
  slaDays: number;
  totalApplications: number;
  withinSla: number;
  breached: number;
}

export interface PskQueue {
  pskCode: string;
  queueCount: number;
}

export interface QueueMetrics {
  totalQueued: number;
  psks: PskQueue[];
}

export interface CapacityMetrics {
  totalCapacity: number;
  booked: number;
  available: number;
  utilizationPercentage: number;
}
