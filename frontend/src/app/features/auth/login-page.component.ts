import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, TimeoutError, timeout } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { GoogleSignInComponent } from './google-sign-in.component';

@Component({
  selector: 'app-login-page',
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
          <h1>Entrar</h1>
          <p>Acesse seu painel de vagas e recomendações.</p>
        </div>

        @if (errorMessage()) {
          <div class="alert alert-error">{{ errorMessage() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="form-group">
            <label class="form-label" for="login-email">E-mail</label>
            <input
              id="login-email"
              type="email"
              class="form-input"
              formControlName="email"
              placeholder="nome@exemplo.com"
              autocomplete="email"
            />
          </div>

          <div class="form-group">
            <label class="form-label" for="login-password">Senha</label>
            <input
              id="login-password"
              type="password"
              class="form-input"
              formControlName="password"
              placeholder="Sua senha"
              autocomplete="current-password"
            />
          </div>

          <button type="submit" class="btn btn-primary full-width" [disabled]="loading()">
            {{ loading() ? 'Entrando...' : 'Entrar' }}
          </button>
        </form>

        <app-google-sign-in (signedIn)="onGoogleSignIn()" />

        <p class="auth-footer">
          Ainda não possui conta? <a routerLink="/register">Criar conta</a>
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
export class LoginPageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  submit(): void {
    this.errorMessage.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Informe um e-mail válido e uma senha para entrar.');
      return;
    }

    this.loading.set(true);

    this.authService.login(this.form.getRawValue()).pipe(
      timeout({ first: 15000 }),
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: () => {
        void this.router.navigate(['/jobs']);
      },
      error: (error: unknown) => {
        this.errorMessage.set(
          error instanceof TimeoutError
            ? 'A tentativa de login demorou demais. Verifique sua conexão e tente novamente.'
            : error instanceof HttpErrorResponse && error.status === 0
              ? 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.'
              : 'Credenciais inválidas. Verifique seu e-mail e senha.'
        );
      }
    });
  }

  onGoogleSignIn(): void {
    void this.router.navigate(['/jobs']);
  }
}
