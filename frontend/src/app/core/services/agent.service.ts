import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AgentChatResponse, AgentSummary } from '../models/vagafolio.models';

@Injectable({
  providedIn: 'root'
})
export class AgentService {
  private readonly apiUrl = '/api/agent';

  constructor(private readonly http: HttpClient) {}

  getSummary(): Observable<AgentSummary> {
    return this.http.get<AgentSummary>(`${this.apiUrl}/summary`);
  }

  askAgent(question: string): Observable<AgentChatResponse> {
    return this.http.post<AgentChatResponse>(`${this.apiUrl}/chat`, { message: question });
  }
}
