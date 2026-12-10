import { Component, ElementRef, EventEmitter, OnInit, Output, ViewChild, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize, TimeoutError, timeout } from 'rxjs';
import { AuthResponse } from '../../core/models/vagafolio.models';
import { AuthService } from '../../core/services/auth.service';

interface GoogleCredentialResponse {
  credential: string;
}

interface GoogleButtonOptions {
  theme: 'outline';
  size: 'large';
  text: 'continue_with';
  shape: 'rectangular';
  width: number;
}

interface GoogleIdentityApi {
  initialize(options: {
    client_id: string;
    callback: (response: GoogleCredentialResponse) => void;
    auto_select: false;
  }): void;
  renderButton(element: HTMLElement, options: GoogleButtonOptions): void;
}

declare global {
  interface Window {
    google?: {
      accounts: {
        id: GoogleIdentityApi;
      };
    };
  }
}

let googleScriptPromise: Promise<void> | null = null;

function loadGoogleIdentityScript(): Promise<void> {
  if (window.google?.accounts?.id) {
    return Promise.resolve();
  }
  if (googleScriptPromise) {
    return googleScriptPromise;
  }

  googleScriptPromise = new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('Não foi possível carregar o login Google.'));
    document.head.appendChild(script);
  });
  return googleScriptPromise;
}

@Component({
  selector: 'app-google-sign-in',
  standalone: true,
  template: `
    @if (enabled()) {
      <div class="google-divider"><span>ou</span></div>
      <div #buttonHost class="google-button"></div>
      @if (errorMessage()) {
        <p class="google-error" role="alert">{{ errorMessage() }}</p>
      }
      <p class="google-note">
        O login Google não acessa sua caixa de entrada. Vagas de e-mail só serão sincronizadas
        após você configurar e autorizar essa integração.
      </p>
    } @else if (configurationMessage()) {
      <p class="google-unavailable">{{ configurationMessage() }}</p>
    }
  `,
  styles: [`
    .google-divider {
      display: flex;
      align-items: center;
      gap: 12px;
      margin: 20px 0 16px;
      color: var(--text-secondary);
      font-size: 12px;
    }

    .google-divider::before,
    .google-divider::after {
      content: '';
      height: 1px;
      flex: 1;
      background: var(--border-color);
    }

    .google-button {
      display: flex;
      justify-content: center;
      min-height: 40px;
    }

    .google-error,
    .google-unavailable {
      margin: 10px 0 0;
      color: var(--text-secondary);
      font-size: 12px;
      text-align: center;
    }

    .google-error {
      color: var(--color-danger, #b42318);
    }

    .google-note {
      margin: 12px 0 0;
      color: var(--text-secondary);
      font-size: 11px;
      line-height: 1.5;
      text-align: center;
    }
  `]
})
export class GoogleSignInComponent implements OnInit {
  @Output() readonly signedIn = new EventEmitter<AuthResponse>();
  @ViewChild('buttonHost') private readonly buttonHost?: ElementRef<HTMLElement>;

  private readonly authService = inject(AuthService);
  readonly enabled = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly configurationMessage = signal<string | null>(null);
  private isSigningIn = false;

  ngOnInit(): void {
    this.authService.getGoogleAuthConfig().pipe(timeout({ first: 10000 })).subscribe({
      next: (config) => {
        if (!config.enabled || !config.clientId) {
          this.configurationMessage.set('Login Google indisponível: configure GOOGLE_CLIENT_ID no servidor.');
          return;
        }
        void this.initializeGoogleButton(config.clientId);
      },
      error: () => this.configurationMessage.set('Não foi possível carregar as opções de login.')
    });
  }

  private async initializeGoogleButton(clientId: string): Promise<void> {
    try {
      await loadGoogleIdentityScript();
      this.enabled.set(true);
      setTimeout(() => {
        const host = this.buttonHost?.nativeElement;
        const googleIdentity = window.google?.accounts.id;
        if (!host || !googleIdentity) {
          this.configurationMessage.set('O login Google não ficou disponível. Tente recarregar a página.');
          this.enabled.set(false);
          return;
        }
        googleIdentity.initialize({
          client_id: clientId,
          callback: (response) => this.completeSignIn(response),
          auto_select: false
        });
        googleIdentity.renderButton(host, {
          theme: 'outline',
          size: 'large',
          text: 'continue_with',
          shape: 'rectangular',
          width: 336
        });
      });
    } catch {
      this.configurationMessage.set('Não foi possível carregar o login Google.');
    }
  }

  private completeSignIn(response: GoogleCredentialResponse): void {
    if (this.isSigningIn || !response.credential) {
      return;
    }
    this.isSigningIn = true;
    this.errorMessage.set(null);
    this.authService.loginWithGoogle(response.credential)
      .pipe(
        timeout({ first: 15000 }),
        finalize(() => this.isSigningIn = false)
      )
      .subscribe({
        next: (user) => this.signedIn.emit(user),
        error: (error: unknown) => {
          this.errorMessage.set(
            error instanceof TimeoutError
              ? 'A validação demorou demais. Tente novamente.'
              : error instanceof HttpErrorResponse && error.status === 401
                ? 'Não foi possível validar esta conta Google.'
                : 'O login Google falhou. Tente novamente.'
          );
        }
      });
  }
}
