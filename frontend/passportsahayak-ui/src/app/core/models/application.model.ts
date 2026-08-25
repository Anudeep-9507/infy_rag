export type ApplicationStatus = 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'POLICE_VERIFICATION_PENDING' | 'POLICE_VERIFICATION_COMPLETED' | 'DISPATCHED' | 'DELIVERED';

export interface ApplicationStatusResponse {
  arn: string;
  status: ApplicationStatus;
  remarks: string;
  updatedAt: string;
}
