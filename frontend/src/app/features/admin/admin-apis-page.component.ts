import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AdminApiService } from '../../core/services/admin-api.service';
import { ApiConnectionTestResponse, ExternalApiConfig } from '../../core/models/vagafolio.models';

@Component({
  selector: 'app-admin-apis-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-container">
      <div class="page-header">
        <h1 class="page-title">Admin APIs Externas</h1>
        <p class="page-subtitle">Cadastre fontes externas de vagas e controle a visibilidade global para os usuários.</p>
      </div>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      @if (successMessage()) {
        <div class="alert alert-success">{{ successMessage() }}</div>
      }

      <div class="admin-layout">
        <section class="card form-card">
          <h2 class="section-title">{{ editingApiId() ? 'Editar API externa' : 'Adicionar API externa' }}</h2>

          <form [formGroup]="form" (ngSubmit)="createApi()">
            <div class="form-group">
              <label class="form-label" for="api-name">Nome da integração</label>
              <input
                id="api-name"
                type="text"
                class="form-input"
                formControlName="name"
                placeholder=""
                autocomplete="off"
              />
            </div>

            <div class="form-group">
              <label class="form-label" for="api-base-url">URL base</label>
              <input
                id="api-base-url"
                type="url"
                class="form-input"
                formControlName="baseUrl"
                placeholder=""
                autocomplete="off"
              />
            </div>

            <div class="form-group">
              <label class="form-label" for="api-auth-mode">Modo de autenticação</label>
              <select id="api-auth-mode" class="form-select" formControlName="authMode">
                <option value="NONE">Sem autenticação</option>
                <option value="HEADER">API Key em header</option>
                <option value="PATH">API Key no caminho da URL</option>
                <option value="QUERY">API Key na query string</option>
              </select>
            </div>

            @if (form.controls.authMode.value === 'HEADER') {
              <div class="form-group">
                <label class="form-label" for="api-header">Nome do header de autenticação</label>
                <input
                  id="api-header"
                  type="text"
                  class="form-input"
                  formControlName="authHeaderName"
                  placeholder="Ex.: X-API-Key"
                  autocomplete="off"
                />
              </div>
            }

            @if (form.controls.authMode.value === 'QUERY') {
              <div class="form-group">
                <label class="form-label" for="api-auth-parameter">Nome do parâmetro de autenticação</label>
                <input
                  id="api-auth-parameter"
                  type="text"
                  class="form-input"
                  formControlName="authParameterName"
                  placeholder="Ex.: app_key"
                  autocomplete="off"
                />
              </div>
            }

            <div class="form-group">
              <label class="form-label" for="api-key">API Key</label>
              <input
                id="api-key"
                type="password"
                class="form-input"
                formControlName="apiKey"
                [placeholder]="editingApiId() ? 'Vazio mantém a chave atual' : ''"
                autocomplete="new-password"
              />
            </div>

            <div class="form-group">
              <label class="form-label" for="api-additional-header-name">Header adicional (opcional)</label>
              <input
                id="api-additional-header-name"
                type="text"
                class="form-input"
                formControlName="additionalHeaderName"
                placeholder="Ex.: x-rapidapi-host"
                autocomplete="off"
              />
            </div>

            @if (form.controls.additionalHeaderName.value) {
              <div class="form-group">
                <label class="form-label" for="api-additional-header-value">Valor do header adicional</label>
                <input
                  id="api-additional-header-value"
                  type="password"
                  class="form-input"
                  formControlName="additionalHeaderValue"
                  [placeholder]="editingApiId() && additionalHeaderValueConfigured() ? 'Vazio mantém o valor atual' : 'Ex.: jsearch.p.rapidapi.com'"
                  autocomplete="new-password"
                />
                <span class="field-hint">O valor é armazenado criptografado e nunca é exibido após salvar.</span>
              </div>
            }

            <div class="form-group">
              <label class="form-label" for="api-method">Método HTTP</label>
              <select id="api-method" class="form-select" formControlName="requestMethod">
                <option value="GET">GET</option>
                <option value="POST">POST</option>
              </select>
            </div>

            @if (form.controls.requestMethod.value === 'POST') {
              <div class="form-group">
                <label class="form-label" for="api-request-body">Body JSON da busca</label>
                <textarea
                  id="api-request-body"
                  class="form-textarea"
                  formControlName="requestBody"
                  rows="5"
                  placeholder='{"keywords":"java","location":"São Paulo"}'
                ></textarea>
              </div>
            }

            <label class="toggle-row" for="api-share-toggle">
              <input
                id="api-share-toggle"
                type="checkbox"
                formControlName="enabledForAllUsers"
                class="toggle-checkbox"
              />
              <span class="toggle-text">Liberar acesso para todos os usuários</span>
            </label>

            <button type="submit" class="btn btn-primary full-width" [disabled]="saving() || form.invalid">
              {{ saving() ? 'Salvando...' : editingApiId() ? 'Salvar alterações' : 'Adicionar API' }}
            </button>
            @if (editingApiId()) {
              <button type="button" class="btn btn-secondary full-width cancel-edit" (click)="cancelEdit()" [disabled]="saving()">
                Cancelar edição
              </button>
            }
          </form>
        </section>

        <section class="card list-card">
          <h2 class="section-title">APIs cadastradas</h2>

          @if (loading()) {
            <p class="muted-text">Carregando APIs cadastradas...</p>
          } @else if (apis().length === 0) {
            <div class="empty-state compact-empty">
              <h3>Nenhuma API cadastrada</h3>
              <p>As caixas iniciam vazias. Utilize o formulário ao lado para adicionar uma nova API externa.</p>
            </div>
          } @else {
            <div class="api-list">
              @for (api of apis(); track api.id) {
                <article class="api-item">
                  <div class="api-item-header">
                    <div>
                      <h3 class="api-name">{{ api.name }}</h3>
                      <div class="api-url">{{ api.baseUrl }}</div>
                      <div class="api-url">{{ api.requestMethod || 'GET' }} · Autenticação: {{ formatAuthMode(api.authMode) }}</div>
                    </div>
                    <button
                      type="button"
                      class="btn btn-secondary btn-test"
                      (click)="editApi(api)"
                    >
                      Editar
                    </button>
                    <button
                      type="button"
                      class="btn btn-ghost btn-remove"
                      (click)="removeApi(api)"
                    >
                      Remover
                    </button>
                  </div>

                  <div class="api-meta">
                    <span>Header: {{ api.authHeaderName || 'Nenhum' }}</span>
                    <span>·</span>
                    <span>
                      Header adicional:
                      {{ api.additionalHeaderName
                        ? api.additionalHeaderName + (api.additionalHeaderValueConfigured ? ' (configurado)' : ' (sem valor)')
                        : 'Nenhum' }}
                    </span>
                    <span>·</span>
                    <span>Chave: {{ api.apiKeyConfigured ? 'Configurada' : 'Não informada' }}</span>
                  </div>

                  <div class="api-actions">
                    <button
                      type="button"
                      class="btn btn-secondary btn-test"
                      [disabled]="testingApiId() === api.id"
                      (click)="testApi(api)"
                    >
                      {{ testingApiId() === api.id ? 'Testando...' : 'Testar API' }}
                    </button>
                    @if (api.id && testResults()[api.id]; as result) {
                      <span
                        class="test-result"
                        [class.test-success]="result.reachable && result.statusCode !== null && result.statusCode >= 200 && result.statusCode < 300"
                        [class.test-failure]="!result.reachable || (result.statusCode !== null && result.statusCode >= 300)"
                      >
                        {{ result.message }}
                      </span>
                    }
                  </div>

                  <label class="toggle-row item-toggle">
                    <input
                      type="checkbox"
                      class="toggle-checkbox"
                      [checked]="api.enabledForAllUsers"
                      (change)="toggleShare(api)"
                    />
                    <span class="toggle-text">Liberar acesso para todos os usuários</span>
                  </label>
                </article>
              }
            </div>
          }
        </section>
      </div>
    </div>
  `,
  styles: [`
    .admin-layout {
      display: grid;
      grid-template-columns: 380px 1fr;
      gap: 20px;
      align-items: start;
    }

    .section-title {
      margin: 0 0 16px;
      font-size: 16px;
      font-weight: 600;
    }

    .toggle-row {
      display: flex;
      align-items: center;
      gap: 10px;
      margin: 14px 0 18px;
      cursor: pointer;
      user-select: none;
    }

    .item-toggle {
      margin: 12px 0 0;
      padding-top: 12px;
      border-top: 1px solid var(--border-color);
    }

    .toggle-checkbox {
      width: 16px;
      height: 16px;
      accent-color: var(--accent-primary);
      cursor: pointer;
    }

    .toggle-text {
      font-size: 13px;
      font-weight: 500;
      color: var(--text-primary);
    }

    .full-width {
      width: 100%;
    }

    .cancel-edit {
      margin-top: 8px;
    }

    .compact-empty {
      padding: 36px 20px;
    }

    .api-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .api-item {
      padding: 14px 16px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      background-color: var(--bg-page);
    }

    .api-item-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 12px;
    }

    .api-name {
      margin: 0 0 2px;
      font-size: 14px;
      font-weight: 600;
    }

    .api-url {
      font-size: 12px;
      color: var(--text-secondary);
      word-break: break-all;
    }

    .api-meta {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      margin-top: 8px;
      font-size: 12px;
      color: var(--text-secondary);
    }

    .api-actions {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 10px;
      margin-top: 12px;
    }

    .btn-test {
      height: 32px;
      padding: 0 12px;
      font-size: 12px;
    }

    .test-result {
      font-size: 12px;
    }

    .test-success {
      color: var(--success-text);
    }

    .test-failure {
      color: var(--danger-text);
    }

    .btn-remove {
      height: 30px;
      padding: 0 10px;
      font-size: 12px;
      color: var(--danger-text);
    }

    .muted-text {
      font-size: 13px;
      color: var(--text-secondary);
    }

    .field-hint {
      color: var(--text-secondary);
      font-size: 11px;
    }

    @media (max-width: 900px) {
      .admin-layout {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class AdminApisPageComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly adminApiService = inject(AdminApiService);

  readonly apis = signal<ExternalApiConfig[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);
  readonly testingApiId = signal<string | null>(null);
  readonly testResults = signal<Record<string, ApiConnectionTestResponse>>({});
  readonly editingApiId = signal<string | null>(null);
  readonly additionalHeaderValueConfigured = signal(false);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required]],
    baseUrl: ['', [Validators.required]],
    authHeaderName: [''],
    additionalHeaderName: [''],
    additionalHeaderValue: [''],
    authMode: ['NONE' as 'NONE' | 'HEADER' | 'PATH' | 'QUERY'],
    authParameterName: [''],
    apiKey: [''],
    enabledForAllUsers: [false],
    requestMethod: ['GET' as 'GET' | 'POST'],
    requestBody: ['']
  });

  ngOnInit(): void {
    this.loadApis();
  }

  createApi(): void {
    if (this.form.invalid) {
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const payload = this.form.getRawValue();
    const editing = this.editingApiId() !== null;
    const request = editing
      ? this.adminApiService.updateApi(this.editingApiId()!, payload)
      : this.adminApiService.createApi(payload);
    request.subscribe({
      next: (created) => {
        this.apis.update((list) => this.editingApiId()
          ? list.map((item) => item.id === created.id ? created : item)
          : [created, ...list]);
        this.cancelEdit();
        this.saving.set(false);
        this.successMessage.set(editing
          ? 'API externa atualizada com sucesso.'
          : 'API externa cadastrada com sucesso.');
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(err?.error?.message || 'Erro ao salvar API externa.');
      }
    });
  }

  editApi(api: ExternalApiConfig): void {
    if (!api.id) {
      return;
    }
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.editingApiId.set(api.id);
    this.form.reset({
      name: api.name,
      baseUrl: api.baseUrl,
      authHeaderName: api.authHeaderName || '',
      additionalHeaderName: api.additionalHeaderName || '',
      additionalHeaderValue: '',
      authMode: api.authMode || 'NONE',
      authParameterName: api.authParameterName || '',
      apiKey: '',
      enabledForAllUsers: api.enabledForAllUsers,
      requestMethod: api.requestMethod || 'GET',
      requestBody: api.requestBody || ''
    });
    this.additionalHeaderValueConfigured.set(api.additionalHeaderValueConfigured ?? false);
  }

  cancelEdit(): void {
    this.editingApiId.set(null);
    this.additionalHeaderValueConfigured.set(false);
    this.form.reset({
      name: '',
      baseUrl: '',
      authHeaderName: '',
      additionalHeaderName: '',
      additionalHeaderValue: '',
      authMode: 'NONE',
      authParameterName: '',
      apiKey: '',
      enabledForAllUsers: false,
      requestMethod: 'GET',
      requestBody: ''
    });
  }

  formatAuthMode(mode: ExternalApiConfig['authMode'] | undefined): string {
    switch (mode || 'NONE') {
      case 'HEADER': return 'Header';
      case 'PATH': return 'Path';
      case 'QUERY': return 'Query string';
      default: return 'Nenhuma';
    }
  }

  toggleShare(api: ExternalApiConfig): void {
    if (!api.id) {
      return;
    }
    this.errorMessage.set(null);

    this.adminApiService.toggleSharedAccess(api.id).subscribe({
      next: (updated) => {
        this.apis.update((list) =>
          list.map((item) => (item.id === updated.id ? updated : item))
        );
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Erro ao atualizar permissão da API.');
        this.loadApis();
      }
    });
  }

  testApi(api: ExternalApiConfig): void {
    if (!api.id || this.testingApiId()) {
      return;
    }

    this.testingApiId.set(api.id);
    this.testResults.update((results) => {
      const { [api.id!]: _previousResult, ...remaining } = results;
      return remaining;
    });

    this.adminApiService.testConnection(api.id).subscribe({
      next: (result) => {
        this.testResults.update((results) => ({ ...results, [api.id!]: result }));
        this.testingApiId.set(null);
      },
      error: (err) => {
        const result: ApiConnectionTestResponse = {
          reachable: false,
          statusCode: err?.status || null,
          message: err?.error?.message || 'Não foi possível testar a API.',
          testedAt: new Date().toISOString()
        };
        this.testResults.update((results) => ({ ...results, [api.id!]: result }));
        this.testingApiId.set(null);
      }
    });
  }

  removeApi(api: ExternalApiConfig): void {
    if (!api.id) {
      return;
    }
    this.errorMessage.set(null);
    this.adminApiService.deleteApi(api.id).subscribe({
      next: () => {
        this.apis.update((list) => list.filter((item) => item.id !== api.id));
        this.successMessage.set('API removida.');
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Erro ao remover API.');
      }
    });
  }

  private loadApis(): void {
    this.loading.set(true);
    this.adminApiService.listApis().subscribe({
      next: (list) => {
        this.apis.set(list ?? []);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.errorMessage.set('Não foi possível carregar as APIs externas.');
      }
    });
  }
}
