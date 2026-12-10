import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { JobCard, JobDetails, JobFilterParams } from '../models/vagafolio.models';

@Injectable({
  providedIn: 'root'
})
export class JobsService {
  private readonly apiUrl = '/api/jobs';

  constructor(private readonly http: HttpClient) {}

  getJobs(filters: JobFilterParams): Observable<JobCard[]> {
    let params = new HttpParams();

    if (filters.saoPauloCapital !== undefined) {
      params = params.set('saoPauloCapital', String(filters.saoPauloCapital));
    }
    if (filters.remoteOnly !== undefined) {
      params = params.set('remoteOnly', String(filters.remoteOnly));
    }
    if (filters.levels && filters.levels.length > 0) {
      filters.levels.forEach((level) => {
        params = params.append('levels', level);
      });
    }
    if (filters.minScore !== undefined) {
      params = params.set('minScore', String(filters.minScore));
    }
    if (filters.search && filters.search.trim().length > 0) {
      params = params.set('search', filters.search.trim());
    }

    return this.http.get<JobCard[]>(this.apiUrl, { params });
  }

  getJob(id: string): Observable<JobDetails> {
    return this.http.get<JobDetails>(`${this.apiUrl}/${encodeURIComponent(id)}`);
  }
}
