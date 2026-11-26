import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { EmailConfigService } from '../../core/services/email-config.service';
import { EmailAuthType } from '../../core/models/vagafolio.models';

@Component({
  selector: 'app-email-config-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-container">
      <div class="page-header">
        <h1 class="page-title">Integração de E-mail</h1>
        <p class="page-subtitle">Configure a caixa de entrada IMAP para leitura automática de alertas de vagas.</p>
      </div>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      @if (successMessage()) {
        <div class="alert alert-success">{{ successMessage() }}</div>
      }

      <div class="card form-card">
        <form [formGroup]="form" (ngSubmit)="save()">
          <div class="grid-two">
            <div class="form-group">
              <label class="form-label" for="imap-host">IMAP Host</label>
              <input
                id="imap-host"
                type="text"
                class="form-input"
                formControlName="imapHost"
                placeholder="imap.gmail.com"
              />
            </div>

            <div class="form-group">
              <label class="form-label" for="imap-port">Porta</label>
              <input
                id="imap-port"
                type="number"
                class="form-input"
                formControlName="imapPort"
                placeholder="993"
              />
            </div>
          </div>

          <div class="grid-two">
            <div class="form-group">
              <label class="form-label" for="email-address">E-mail</label>
              <input
                id="email-address"
                type="email"
                class="form-input"
                formControlName="email"
                placeholder="voce@exemplo.com"
              />
            </div>

            <div class="form-group">
              <label class="form-label" for="auth-type">Tipo de autenticação</label>
              <select id="auth-type" class="form-select" formControlName="authType">
                <option value="APP_PASSWORD">APP_PASSWORD (Senha de aplicativo)</option>
                <option value="OAUTH2">OAUTH2 (Token OAuth2)</option>
              </select>
            </div>
          </div>

          <div class="form-group">
            <label class="form-label" for="email-credential">Credencial</label>
            <input
              id="email-credential"
              type="password"
              class="form-input"
              formControlName="credential"
              placeholder="Informe a senha de app ou token OAuth2"
              autocomplete="off"
            />
            <span class="field-hint">Armazenada de forma criptografada no servidor. Deixe em branco apenas se já configurada e não desejar alterar.</span>
          </div>

          <div class="actions-row">
            <button type="submit" class="btn btn-primary" [disabled]="saving() || form.invalid">
              {{ saving() ? 'Salvando...' : 'Salvar configuração' }}
            </button>

            <button type="button" class="btn btn-secondary" [disabled]="syncing()" (click)="syncNow()">
              {{ syncing() ? 'Sincronizando...' : 'Sincronizar agora' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  `,
  styles: [`
    .form-card {
      max-width: 720px;
    }

    .grid-two {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 16px;
    }

    .field-hint {
      font-size: 12px;
      color: var(--text-secondary);
    }

    .actions-row {
      display: flex;
      gap: 10px;
      margin-top: 8px;
      flex-wrap: wrap;
    }

    @media (max-width: 640px) {
      .grid-two {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class EmailConfigPageComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly emailConfigService = inject(EmailConfigService);

  readonly saving = signal(false);
  readonly syncing = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    imapHost: ['', [Validators.required]],
    imapPort: [993, [Validators.required, Validators.min(1), Validators.max(65535)]],
    email: ['', [Validators.required, Validators.email]],
    authType: ['APP_PASSWORD' as EmailAuthType, [Validators.required]],
    credential: ['']
  });

  ngOnInit(): void {
    this.emailConfigService.getConfig().subscribe({
      next: (config) => {
        if (config) {
          this.form.patchValue({
            imapHost: config.imapHost,
            imapPort: config.imapPort,
            email: config.email,
            authType: config.authType,
            credential: ''
          });
        }
      },
      error: (err) => {
        if (err?.status !== 404) {
          this.errorMessage.set('Não foi possível carregar a configuração de e-mail.');
        }
      }
    });
  }

  save(): void {
    if (this.form.invalid) {
      return;
    }

    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    const raw = this.form.getRawValue();
    this.emailConfigService
      .saveConfig({
        imapHost: raw.imapHost,
        imapPort: Number(raw.imapPort),
        email: raw.email,
        authType: raw.authType,
        credential: raw.credential || undefined
      })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.form.patchValue({ credential: '' });
          this.successMessage.set('Configuração de e-mail salva com sucesso.');
        },
        error: (err) => {
          this.saving.set(false);
          this.errorMessage.set(err?.error?.message || 'Erro ao salvar configuração de e-mail.');
        }
      });
  }

  syncNow(): void {
    this.syncing.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.emailConfigService.triggerSync().subscribe({
      next: (res) => {
        this.syncing.set(false);
        this.successMessage.set(res?.message || 'Sincronização de e-mails solicitada.');
      },
      error: (err) => {
        this.syncing.set(false);
        this.errorMessage.set(err?.error?.message || 'Não foi possível iniciar a sincronização.');
      }
    });
  }
}
