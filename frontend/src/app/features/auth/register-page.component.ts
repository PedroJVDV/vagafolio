import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, TimeoutError, timeout } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { GoogleSignInComponent } from './google-sign-in.component';

@Component({
  selector: 'app-register-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, GoogleSignInComponent],
  template: `
    <div class="auth-wrapper">
      <div class="auth-card card">
        <div class="auth-header">
          <div class="auth-logo">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <rect x="3" y="4" width="18" height="16" rx="3" />
              <path d="M8 9h8M8 13h5" />
            </svg>
            <span>VagaFolio</span>
          </div>
          <h1>Criar conta</h1>
          <p>Configure seu perfil para acompanhar vagas compatíveis.</p>
        </div>

        @if (errorMessage()) {
          <div class="alert alert-error">{{ errorMessage() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="form-group">
            <label class="form-label" for="register-name">Nome completo</label>
            <input
              id="register-name"
              type="text"
              class="form-input"
              formControlName="name"
              placeholder="Seu nome"
              autocomplete="name"
            />
          </div>

          <div class="form-group">
            <label class="form-label" for="register-email">E-mail</label>
            <input
              id="register-email"
              type="email"
              class="form-input"
              formControlName="email"
              placeholder="nome@exemplo.com"
              autocomplete="email"
            />
          </div>

          <div class="form-group">
            <label class="form-label" for="register-password">Senha</label>
            <input
              id="register-password"
              type="password"
              class="form-input"
              formControlName="password"
              placeholder="Mínimo de 6 caracteres"
              autocomplete="new-password"
            />
          </div>

          <button type="submit" class="btn btn-primary full-width" [disabled]="loading() || form.invalid">
            {{ loading() ? 'Criando conta...' : 'Criar conta' }}
          </button>
        </form>

        <app-google-sign-in (signedIn)="onGoogleSignIn()" />

        <p class="auth-footer">
          Já possui conta? <a routerLink="/login">Entrar</a>
        </p>
      </div>
    </div>
  `,
  styles: [`
    .auth-wrapper {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
    }

    .auth-card {
      width: 100%;
      max-width: 400px;
      padding: 32px;
    }

    .auth-header {
      margin-bottom: 24px;
    }

    .auth-logo {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      font-weight: 600;
      font-size: 15px;
      color: var(--text-primary);
      margin-bottom: 20px;
    }

    .auth-header h1 {
      margin: 0 0 4px;
      font-size: 20px;
      font-weight: 600;
      letter-spacing: -0.02em;
    }

    .auth-header p {
      margin: 0;
      font-size: 13px;
      color: var(--text-secondary);
    }

    .full-width {
      width: 100%;
      margin-top: 8px;
    }

    .auth-footer {
      margin: 20px 0 0;
      text-align: center;
      font-size: 13px;
      color: var(--text-secondary);
    }
  `]
})
export class RegisterPageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  submit(): void {
    if (this.form.invalid) {
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.register(this.form.getRawValue()).pipe(
      timeout({ first: 15000 }),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: () => {
        void this.router.navigate(['/jobs']);
      },
      error: (error: unknown) => {
        this.errorMessage.set(
          error instanceof TimeoutError
            ? 'O cadastro demorou demais. Verifique sua conexão e tente novamente.'
            : error instanceof HttpErrorResponse && error.status === 0
              ? 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.'
              : 'Não foi possível criar a conta. Verifique os dados e tente novamente.'
        );
      }
    });
  }

  onGoogleSignIn(): void {
    void this.router.navigate(['/jobs']);
  }
}
