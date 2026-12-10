import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { JobsService } from '../../core/services/jobs.service';
import { JobCard, JobLevel } from '../../core/models/vagafolio.models';
import { MatchBadgeComponent } from '../../shared/components/match-badge/match-badge.component';

@Component({
  selector: 'app-jobs-dashboard',
  standalone: true,
  imports: [FormsModule, RouterLink, MatchBadgeComponent],
  template: `
    <div class="page-container">
      <div class="page-header">
        <h1 class="page-title">Vagas</h1>
        <p class="page-subtitle">Oportunidades consolidadas e ordenadas por aderência ao seu currículo.</p>
      </div>

      <section class="card filters-card" aria-label="Filtros de vagas">
        <div class="filters-row">
          <div class="quick-filters">
            <span class="filter-caption">Filtros prioritários</span>
            <div class="chip-group">
              <button
                type="button"
                class="filter-chip"
                [class.active]="saoPauloCapital()"
                (click)="toggleSaoPaulo()"
              >
                São Paulo (Capital)
              </button>

              <button
                type="button"
                class="filter-chip"
                [class.active]="remoteOnly()"
                (click)="toggleRemote()"
              >
                100% Remoto
              </button>

              <button
                type="button"
                class="filter-chip"
                [class.active]="isLevelSelected('ESTAGIO')"
                (click)="toggleLevel('ESTAGIO')"
              >
                Estágio
              </button>

              <button
                type="button"
                class="filter-chip"
                [class.active]="isLevelSelected('JUNIOR')"
                (click)="toggleLevel('JUNIOR')"
              >
                Júnior
              </button>
            </div>
          </div>

          <div class="score-filter">
            <label class="filter-caption" for="min-score-select">Match mínimo</label>
            <select
              id="min-score-select"
              class="form-select score-select"
              [ngModel]="minScore()"
              (ngModelChange)="onMinScoreChange($event)"
            >
              <option [ngValue]="0">Todos (0+)</option>
              <option [ngValue]="1">1/5 ou mais</option>
              <option [ngValue]="2">2/5 ou mais</option>
              <option [ngValue]="3">3/5 ou mais</option>
              <option [ngValue]="4">4/5 ou mais</option>
              <option [ngValue]="5">Apenas 5/5</option>
            </select>
          </div>
        </div>

        <div class="search-row">
          <input
            type="text"
            class="form-input"
            placeholder="Buscar por cargo, empresa ou tecnologia..."
            [ngModel]="searchTerm()"
            (ngModelChange)="searchTerm.set($event)"
            (keyup.enter)="loadJobs()"
          />
          <button type="button" class="btn btn-primary" (click)="loadJobs()" [disabled]="loading()">
            Filtrar
          </button>
          <button type="button" class="btn btn-secondary" (click)="resetFilters()" [disabled]="loading()">
            Limpar
          </button>
        </div>
      </section>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      @if (loading()) {
        <div class="card state-box">Carregando vagas...</div>
      } @else if (sortedJobs().length === 0) {
        <div class="empty-state">
          <h3>Nenhuma vaga encontrada</h3>
          <p>Ajuste os filtros acima ou aguarde novas ingestões de e-mail e APIs externas.</p>
        </div>
      } @else {
        <div class="results-meta">
          <span>{{ sortedJobs().length }} vaga(s) exibida(s), ordenadas por maior Match</span>
        </div>

        <div class="jobs-list">
          @for (job of sortedJobs(); track job.id) {
            <article class="card job-card">
              <div class="job-header">
                <div>
                  <h2 class="job-title">
                    <a [routerLink]="['/jobs', job.id]">{{ job.title }}</a>
                  </h2>
                  <div class="job-company">{{ job.company }}</div>
                </div>
                <app-match-badge [score]="job.matchScore" />
              </div>

              <div class="job-meta">
                <span class="meta-item">{{ job.location || 'Localidade não informada' }}</span>
                <span class="meta-dot">·</span>
                <span class="meta-item">{{ formatWorkMode(job.workMode) }}</span>
                <span class="meta-dot">·</span>
                <span class="meta-item">{{ formatLevel(job.level) }}</span>
                <span class="meta-dot">·</span>
                <span class="meta-item">Fonte: {{ job.sourceName || (job.sourceType === 'EMAIL' ? 'E-mail' : 'API Externa') }}</span>
              </div>

              @if (job.matchReason) {
                <p class="job-reason">{{ job.matchReason }}</p>
              } @else if (job.description) {
                <p class="job-description">{{ job.description }}</p>
              }

              <div class="job-actions">
                <a [routerLink]="['/jobs', job.id]" class="btn btn-secondary btn-sm">
                  Ver detalhes
                </a>
                @if (job.applyUrl || job.url) {
                  <a [href]="job.applyUrl || job.url" target="_blank" rel="noopener noreferrer" class="btn btn-primary btn-sm">
                    Candidatar-se
                  </a>
                }
              </div>
            </article>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .filters-card {
      margin-bottom: 20px;
    }

    .filters-row {
      display: flex;
      justify-content: space-between;
      align-items: flex-end;
      gap: 20px;
      flex-wrap: wrap;
      margin-bottom: 16px;
    }

    .quick-filters,
    .score-filter {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .filter-caption {
      font-size: 12px;
      font-weight: 500;
      color: var(--text-secondary);
      text-transform: uppercase;
      letter-spacing: 0.04em;
    }

    .chip-group {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    .filter-chip {
      height: 34px;
      padding: 0 12px;
      border-radius: 999px;
      border: 1px solid var(--border-color);
      background-color: var(--bg-surface);
      color: var(--text-secondary);
      font-size: 13px;
      font-weight: 500;
      cursor: pointer;
      font-family: inherit;
      transition: all 0.15s ease;
    }

    .filter-chip:hover {
      border-color: var(--border-strong);
      color: var(--text-primary);
    }

    .filter-chip.active {
      background-color: var(--accent-primary);
      border-color: var(--accent-primary);
      color: #FFFFFF;
    }

    .score-select {
      min-width: 170px;
      height: 36px;
      padding: 6px 10px;
    }

    .search-row {
      display: flex;
      gap: 10px;
    }

    .results-meta {
      margin-bottom: 12px;
      font-size: 12px;
      color: var(--text-secondary);
    }

    .jobs-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .job-card {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }

    .job-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
    }

    .job-title {
      margin: 0 0 2px;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }

    .job-company {
      font-size: 13px;
      font-weight: 500;
      color: var(--text-secondary);
    }

    .job-meta {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      color: var(--text-secondary);
    }

    .meta-dot {
      color: var(--border-strong);
    }

    .job-reason,
    .job-description {
      margin: 0;
      font-size: 13px;
      color: var(--text-primary);
      line-height: 1.5;
      display: -webkit-box;
      -webkit-line-clamp: 3;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .job-actions {
      display: flex;
      gap: 8px;
      justify-content: flex-end;
    }

    .btn-sm {
      height: 32px;
      padding: 0 12px;
      font-size: 12px;
    }

    .state-box {
      text-align: center;
      color: var(--text-secondary);
      padding: 36px;
    }

    @media (max-width: 640px) {
      .search-row {
        flex-direction: column;
      }
    }
  `]
})
export class JobsDashboardComponent implements OnInit {
  private readonly jobsService = inject(JobsService);

  readonly saoPauloCapital = signal(false);
  readonly remoteOnly = signal(false);
  readonly selectedLevels = signal<JobLevel[]>([]);
  readonly minScore = signal(0);
  readonly searchTerm = signal('');

  readonly jobs = signal<JobCard[]>([]);
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly sortedJobs = computed(() =>
    [...this.jobs()].sort((a, b) => (b.matchScore ?? 0) - (a.matchScore ?? 0))
  );

  ngOnInit(): void {
    this.loadJobs();
  }

  toggleSaoPaulo(): void {
    this.saoPauloCapital.update((val) => !val);
    this.loadJobs();
  }

  toggleRemote(): void {
    this.remoteOnly.update((val) => !val);
    this.loadJobs();
  }

  isLevelSelected(level: JobLevel): boolean {
    return this.selectedLevels().includes(level);
  }

  toggleLevel(level: JobLevel): void {
    this.selectedLevels.update((current) =>
      current.includes(level) ? current.filter((l) => l !== level) : [...current, level]
    );
    this.loadJobs();
  }

  onMinScoreChange(value: number): void {
    this.minScore.set(Number(value));
    this.loadJobs();
  }

  resetFilters(): void {
    this.saoPauloCapital.set(false);
    this.remoteOnly.set(false);
    this.selectedLevels.set([]);
    this.minScore.set(0);
    this.searchTerm.set('');
    this.loadJobs();
  }

  loadJobs(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.jobsService
      .getJobs({
        saoPauloCapital: this.saoPauloCapital(),
        remoteOnly: this.remoteOnly(),
        levels: this.selectedLevels(),
        minScore: this.minScore(),
        search: this.searchTerm()
      })
      .subscribe({
        next: (data) => {
          this.jobs.set(data ?? []);
          this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.errorMessage.set('Não foi possível carregar as vagas no momento.');
        }
      });
  }

  formatWorkMode(mode: string): string {
    const map: Record<string, string> = {
      REMOTO: '100% Remoto',
      HIBRIDO: 'Híbrido',
      PRESENCIAL: 'Presencial'
    };
    return map[mode] ?? mode;
  }

  formatLevel(level: string): string {
    const map: Record<string, string> = {
      ESTAGIO: 'Estágio',
      JUNIOR: 'Júnior',
      PLENO: 'Pleno',
      SENIOR: 'Sênior',
      OUTRO: 'Outro'
    };
    return map[level] ?? level;
  }
}
