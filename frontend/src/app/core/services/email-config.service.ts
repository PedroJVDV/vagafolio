import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { EmailConfig } from '../models/vagafolio.models';

@Injectable({
  providedIn: 'root'
})
export class EmailConfigService {
  private readonly apiUrl = '/api/integrations/email';

  constructor(private readonly http: HttpClient) {}

  getConfig(): Observable<EmailConfig> {
    return this.http.get<EmailConfig>(this.apiUrl);
  }

  saveConfig(config: EmailConfig): Observable<EmailConfig> {
    return this.http.put<EmailConfig>(this.apiUrl, config);
  }

  triggerSync(): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.apiUrl}/sync`, {});
  }
}
