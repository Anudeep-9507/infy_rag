import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApplicationStatusResponse } from '../models/application.model';

@Injectable({
  providedIn: 'root'
})
export class ApplicationService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiBaseUrl;

  getApplicationStatus(arn: string): Observable<ApplicationStatusResponse> {
    return this.http.get<ApplicationStatusResponse>(`${this.baseUrl}/applications/${arn}/status`);
  }
}
