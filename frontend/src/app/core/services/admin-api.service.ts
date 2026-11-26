import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiConnectionTestResponse, ExternalApiConfig } from '../models/vagafolio.models';

@Injectable({
  providedIn: 'root'
})
export class AdminApiService {
  private readonly apiUrl = '/api/admin/external-apis';

  constructor(private readonly http: HttpClient) {}

  listApis(): Observable<ExternalApiConfig[]> {
    return this.http.get<ExternalApiConfig[]>(this.apiUrl);
  }

  createApi(config: ExternalApiConfig): Observable<ExternalApiConfig> {
    return this.http.post<ExternalApiConfig>(this.apiUrl, config);
  }

  updateApi(id: string, config: ExternalApiConfig): Observable<ExternalApiConfig> {
    return this.http.put<ExternalApiConfig>(`${this.apiUrl}/${id}`, config);
  }

  toggleSharedAccess(id: string): Observable<ExternalApiConfig> {
    return this.http.patch<ExternalApiConfig>(`${this.apiUrl}/${id}/toggle-public`, {});
  }

  testConnection(id: string): Observable<ApiConnectionTestResponse> {
    return this.http.post<ApiConnectionTestResponse>(`${this.apiUrl}/${id}/test`, {});
  }

  deleteApi(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
