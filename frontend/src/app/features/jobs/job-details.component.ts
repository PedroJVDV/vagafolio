import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize, timeout } from 'rxjs';
import { JobDetails } from '../../core/models/vagafolio.models';
import { AuthService } from '../../core/services/auth.service';
import { JobsService } from '../../core/services/jobs.service';
import { MatchBadgeComponent } from '../../shared/components/match-badge/match-badge.component';

interface AdminMetadataEntry {
  key: string;
  label: string;
  value: string;
}

@Component({
  selector: 'app-job-details',
  standalone: true,
  imports: [RouterLink, MatchBadgeComponent],
  template: `
    <div class="page-container">
      <a routerLink="/jobs" class="back-link">← Voltar às vagas</a>

      @if (loading()) {
        <div class="card state-box" role="status">Carregando os detalhes da vaga...</div>
      } @else if (errorMessage()) {
        <div class="empty-state" role="alert">
          <h1>Não foi possível abrir esta vaga</h1>
          <p>{{ errorMessage() }}</p>
          <a routerLink="/jobs" class="btn btn-secondary">Voltar às vagas</a>
        </div>
      } @else {
        @if (job(); as opportunity) {
          <article class="job-detail">
          <header class="card detail-header">
            <div class="heading-copy">
              <p class="eyebrow">Oportunidade profissional</p>
              <h1 class="page-title">{{ opportunity.title }}</h1>
              <p class="company">{{ opportunity.company }}</p>
            </div>
            <div class="match-summary" aria-label="Compatibilidade com seu currículo">
              <span class="match-label">Compatibilidade</span>
              <app-match-badge [score]="opportunity.score" />
            </div>
          </header>

          <section class="card detail-section" aria-labelledby="summary-heading">
            <h2 id="summary-heading">Em resumo</h2>
            <dl class="summary-grid">
              <div class="summary-item">
                <dt>Localidade</dt>
                <dd>{{ opportunity.location || 'Não informada' }}</dd>
              </div>
              <div class="summary-item">
                <dt>Modalidade</dt>
                <dd>{{ formatWorkMode(opportunity.workMode) }}</dd>
              </div>
              <div class="summary-item">
                <dt>Nível</dt>
                <dd>{{ formatLevel(opportunity.level) }}</dd>
              </div>
              <div class="summary-item">
                <dt>Fonte</dt>
                <dd>{{ formatSource(opportunity.sourceName, opportunity.sourceType) }}</dd>
              </div>
              <div class="summary-item">
                <dt>Publicação</dt>
                <dd>{{ opportunity.publishedAt ? formatDate(opportunity.publishedAt) : 'Data não informada' }}</dd>
              </div>
              @if (opportunity.spCapital) {
                <div class="summary-item">
                  <dt>Região</dt>
                  <dd>São Paulo (Capital)</dd>
                </div>
              }
            </dl>
            @if (opportunity.matchReason) {
              <div class="match-reason">
                <h3>Por que esta vaga combina com você</h3>
                <p>{{ opportunity.matchReason }}</p>
              </div>
            }
          </section>

          <section class="card detail-section" aria-labelledby="description-heading">
            <h2 id="description-heading">Descrição da vaga</h2>
            @if (opportunity.description?.trim()) {
              <div class="description">{{ opportunity.description }}</div>
            } @else {
              <p class="muted">
                O anúncio não inclui uma descrição. Acesse a fonte original para consultar mais informações.
              </p>
            }
          </section>

          @if (isAdmin() && opportunity.adminMetadata) {
            <section class="card detail-section admin-section" aria-labelledby="admin-heading">
              <div class="admin-heading">
                <div>
                  <p class="eyebrow">Área administrativa</p>
                  <h2 id="admin-heading">Metadados técnicos</h2>
                </div>
                <span class="admin-badge">Somente administradores</span>
              </div>
              <p class="muted admin-description">
                Dados de origem disponíveis para análise. Informações sensíveis são ocultadas nesta tela.
              </p>
              <dl class="attributes-list">
                @if (opportunity.id) {
                  <div class="attribute">
                    <dt>Identificador interno</dt>
                    <dd class="technical-value">{{ opportunity.id }}</dd>
                  </div>
                }
                @for (attribute of adminMetadataEntries(); track attribute.key) {
                  <div class="attribute">
                    <dt>{{ attribute.label }}</dt>
                    <dd class="technical-value">{{ attribute.value }}</dd>
                  </div>
                } @empty {
                  <div class="metadata-empty">Não há metadados seguros para exibir.</div>
                }
              </dl>
            </section>
          }

          <footer class="detail-actions">
            <a routerLink="/jobs" class="btn btn-secondary">Voltar às vagas</a>
            @if (getApplyUrl(opportunity); as applyUrl) {
              <a [href]="applyUrl" target="_blank" rel="noopener noreferrer" class="btn btn-primary">
                Acessar anúncio e candidatar-se
              </a>
            } @else {
              <p class="muted apply-unavailable">Link de candidatura não informado.</p>
            }
          </footer>
          </article>
        }
      }
    </div>
  `,
  styles: [`
    .back-link {
      display: inline-flex;
      margin: 0 0 16px;
      color: var(--text-secondary);
      font-size: 13px;
      text-decoration: none;
    }

    .back-link:hover {
      color: var(--text-primary);
      text-decoration: underline;
    }

    .job-detail {
      display: grid;
      gap: 18px;
      min-width: 0;
    }

    .detail-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 24px;
      padding: 28px;
    }

    .heading-copy {
      min-width: 0;
    }

    .eyebrow {
      margin: 0 0 7px;
      color: var(--text-secondary);
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.07em;
      text-transform: uppercase;
    }

    .page-title {
      margin: 0 0 6px;
      line-height: 1.2;
      overflow-wrap: anywhere;
    }

    .company {
      margin: 0;
      color: var(--text-secondary);
      font-size: 16px;
      font-weight: 500;
      overflow-wrap: anywhere;
    }

    .match-summary {
      display: grid;
      justify-items: end;
      gap: 6px;
      flex: 0 0 auto;
    }

    .match-label {
      color: var(--text-secondary);
      font-size: 12px;
      font-weight: 600;
    }

    .detail-section h2 {
      margin: 0 0 18px;
      font-size: 18px;
      font-weight: 650;
    }

    .summary-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(min(100%, 170px), 1fr));
      gap: 20px 24px;
      margin: 0;
    }

    .summary-item {
      min-width: 0;
    }

    .summary-grid dt,
    .attribute dt {
      margin: 0 0 5px;
      color: var(--text-secondary);
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.04em;
      text-transform: uppercase;
    }

    .summary-grid dd,
    .attribute dd {
      margin: 0;
      color: var(--text-primary);
      font-size: 14px;
      line-height: 1.5;
      overflow-wrap: anywhere;
    }

    .match-reason {
      margin-top: 22px;
      padding-top: 18px;
      border-top: 1px solid var(--border-color);
    }

    .match-reason h3 {
      margin: 0 0 7px;
      font-size: 14px;
    }

    .match-reason p,
    .muted {
      margin: 0;
      color: var(--text-secondary);
      font-size: 14px;
      line-height: 1.65;
      overflow-wrap: anywhere;
    }

    .description {
      color: var(--text-primary);
      font-size: 15px;
      line-height: 1.8;
      overflow-wrap: anywhere;
      word-break: break-word;
      white-space: pre-wrap;
    }

    .admin-section {
      border-inline-start: 3px solid var(--border-color);
    }

    .admin-heading {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
    }

    .admin-heading h2 {
      margin-bottom: 0;
    }

    .admin-badge {
      flex: 0 0 auto;
      padding: 5px 9px;
      border: 1px solid var(--border-color);
      border-radius: 999px;
      color: var(--text-secondary);
      font-size: 11px;
      font-weight: 600;
    }

    .admin-description {
      margin: 12px 0 16px;
    }

    .attributes-list {
      display: grid;
      margin: 0;
    }

    .attribute {
      display: grid;
      grid-template-columns: minmax(160px, 0.32fr) minmax(0, 1fr);
      gap: 18px;
      padding: 13px 0;
      border-top: 1px solid var(--border-color);
    }

    .attribute:first-child {
      padding-top: 0;
      border-top: 0;
    }

    .technical-value {
      white-space: pre-wrap;
      overflow-wrap: anywhere;
      word-break: break-word;
    }

    .metadata-empty {
      padding-top: 12px;
      border-top: 1px solid var(--border-color);
      color: var(--text-secondary);
      font-size: 13px;
    }

    .detail-actions {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }

    .apply-unavailable {
      margin-left: auto;
      font-size: 13px;
    }

    .state-box {
      padding: 36px;
      color: var(--text-secondary);
      text-align: center;
    }

    @media (max-width: 600px) {
      .detail-header {
        align-items: stretch;
        flex-direction: column-reverse;
        gap: 16px;
        padding: 20px;
      }

      .match-summary {
        justify-items: start;
      }

      .summary-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 16px;
      }

      .attribute {
        grid-template-columns: 1fr;
        gap: 5px;
      }

      .admin-heading {
        align-items: flex-start;
        flex-direction: column;
      }

      .detail-actions {
        align-items: stretch;
        flex-direction: column-reverse;
      }

      .detail-actions .btn {
        width: 100%;
      }

      .apply-unavailable {
        margin-left: 0;
      }
    }

    @media (max-width: 360px) {
      .summary-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class JobDetailsComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly jobsService = inject(JobsService);
  private readonly authService = inject(AuthService);

  readonly job = signal<JobDetails | null>(null);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly isAdmin = this.authService.isAdmin;
  readonly adminMetadataEntries = computed(() => {
    const metadata = this.job()?.adminMetadata;
    if (!metadata || typeof metadata !== 'object' || Array.isArray(metadata)) {
      return [];
    }

    return Object.entries(metadata)
      .filter(([key]) => key.trim() && !this.isSensitiveKey(key))
      .map(([key, value]) => ({
        key,
        label: this.formatAttributeName(key),
        value: this.formatMetadataValue(this.sanitizeMetadataValue(value))
      }))
      .filter((entry) => entry.value.length > 0)
      .sort((a, b) => a.label.localeCompare(b.label, 'pt-BR'));
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.errorMessage.set('Identificador da vaga inválido.');
      this.loading.set(false);
      return;
    }

    this.jobsService.getJob(id).pipe(
      timeout({ first: 15000 }),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (job) => this.job.set(job),
      error: () => this.errorMessage.set(
        'A vaga pode ter sido removida ou não está disponível para sua conta. Volte à lista e tente outra.'
      )
    });
  }

  formatWorkMode(mode: string): string {
    const labels: Record<string, string> = {
      REMOTO: 'Remoto',
      HIBRIDO: 'Híbrido',
      PRESENCIAL: 'Presencial'
    };
    return labels[mode] ?? 'Não informada';
  }

  formatLevel(level: string): string {
    const labels: Record<string, string> = {
      ESTAGIO: 'Estágio',
      JUNIOR: 'Júnior',
      PLENO: 'Pleno',
      SENIOR: 'Sênior',
      OUTRO: 'Não especificado'
    };
    return labels[level] ?? 'Não informado';
  }

  formatSource(sourceName: string | undefined, sourceType: string): string {
    const normalizedName = sourceName?.trim();
    if (normalizedName && !/^https?:\/\//i.test(normalizedName)) {
      const sourceLabels: Record<string, string> = {
        EMAIL: 'E-mail',
        EXTERNAL_API: 'Portal de vagas'
      };
      return sourceLabels[normalizedName.toUpperCase()] ?? normalizedName;
    }

    return sourceType === 'EMAIL' ? 'E-mail' : 'Portal de vagas';
  }

  formatDate(date: string): string {
    const parsedDate = new Date(date);
    return Number.isNaN(parsedDate.getTime())
      ? 'Data não informada'
      : parsedDate.toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' });
  }

  formatAttributeName(key: string): string {
    const normalizedKey = key.toLowerCase().replace(/[^a-z0-9]/g, '');
    const knownLabels: Record<string, string> = {
      id: 'Identificador',
      externalid: 'Identificador na fonte',
      jobid: 'Identificador da vaga na fonte',
      sourcetype: 'Tipo de fonte',
      source: 'Fonte de origem',
      sourcename: 'Nome da fonte',
      url: 'Endereço do anúncio',
      applyurl: 'Link de candidatura',
      publishedat: 'Data de publicação',
      createdat: 'Data de criação',
      updatedat: 'Última atualização',
      fetchedat: 'Data de coleta',
      rawresponse: 'Resposta original da fonte',
      attributes: 'Atributos recebidos',
      matchscore: 'Pontuação de compatibilidade',
      score: 'Pontuação de compatibilidade',
      company: 'Empresa',
      title: 'Título da vaga',
      location: 'Localidade',
      workmode: 'Modalidade',
      level: 'Nível'
    };
    const knownLabel = knownLabels[normalizedKey];
    if (knownLabel) {
      return knownLabel;
    }

    return key
      .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
      .replace(/[_-]+/g, ' ')
      .replace(/\s+/g, ' ')
      .trim()
      .replace(/^./, (character) => character.toLocaleUpperCase('pt-BR'));
  }

  getApplyUrl(job: JobDetails): string | null {
    const candidateUrl = job.applyUrl || job.url;
    if (!candidateUrl) {
      return null;
    }

    try {
      const parsedUrl = new URL(candidateUrl);
      return parsedUrl.protocol === 'https:' || parsedUrl.protocol === 'http:'
        ? parsedUrl.toString()
        : null;
    } catch {
      return null;
    }
  }

  private isSensitiveKey(key: string): boolean {
    return /(key|token|password|secret|credential)/i.test(key);
  }

  private sanitizeMetadataValue(value: unknown): unknown {
    if (Array.isArray(value)) {
      return value
        .map((item) => this.sanitizeMetadataValue(item))
        .filter((item) => item !== undefined);
    }
    if (typeof value === 'string') {
      const trimmedValue = value.trim();
      if (trimmedValue.startsWith('{') || trimmedValue.startsWith('[')) {
        try {
          return this.sanitizeMetadataValue(JSON.parse(trimmedValue) as unknown);
        } catch {
          // Keep non-JSON strings as plain text below.
        }
      }
      return /["']?[\w-]*(?:key|token|password|secret|credential)[\w-]*["']?\s*[:=]/i.test(value)
        ? undefined
        : value;
    }
    if (value !== null && typeof value === 'object') {
      return Object.fromEntries(
        Object.entries(value)
          .filter(([key]) => !this.isSensitiveKey(key))
          .map(([key, nestedValue]) => [key, this.sanitizeMetadataValue(nestedValue)])
          .filter(([, nestedValue]) => nestedValue !== undefined)
      );
    }
    return value;
  }

  private formatMetadataValue(value: unknown): string {
    if (value === null || value === undefined || value === '') {
      return '';
    }
    if (typeof value === 'string') {
      return value;
    }
    if (typeof value === 'number' || typeof value === 'boolean') {
      return String(value);
    }
    try {
      return JSON.stringify(value, null, 2) ?? '';
    } catch {
      return '';
    }
  }
}
