import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ResumeInfo } from '../models/vagafolio.models';

@Injectable({
  providedIn: 'root'
})
export class ResumeService {
  private readonly apiUrl = '/api/resumes';

  constructor(private readonly http: HttpClient) {}

  getResume(): Observable<ResumeInfo> {
    return this.http.get<ResumeInfo>(this.apiUrl);
  }

  uploadResume(file: File): Observable<ResumeInfo> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ResumeInfo>(this.apiUrl, formData);
  }
}
