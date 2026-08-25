export interface ChatRequest {
  message: string;
  sessionId?: string;
}

export interface Citation {
  id: string;
  content: string;
  fileName: string;
  sourceLink?: string;
  pageNumber?: number;
}

export interface RagResponse {
  answer: string;
  citations: Citation[];
  sessionId: string;
}
