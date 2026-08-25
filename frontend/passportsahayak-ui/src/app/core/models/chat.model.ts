export interface ChatRequest {
  query: string;
  sessionId?: string;
}

export interface Citation {
  documentCode: string;
  title: string;
  version: string;
  page?: number;
  section?: string;
  docType: string;
  effectiveDate: string;
  chunkIndex: number;
}

export interface RagResponse {
  answer: string;
  citations: Citation[];
  sessionId: string;
  escalated?: boolean;
}
