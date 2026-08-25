import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ChatRequest, RagResponse } from '../models/chat.model';

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiBaseUrl;

  syncChat(request: ChatRequest): Observable<RagResponse> {
    return this.http.post<RagResponse>(`${this.baseUrl}/ai/passport/chat/sync`, request);
  }
}
