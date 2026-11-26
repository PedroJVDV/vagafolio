import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="navbar">
      <div class="navbar-inner">
        <a routerLink="/jobs" class="brand">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
            <rect x="3" y="4" width="18" height="16" rx="3" />
            <path d="M8 9h8M8 13h5" />
          </svg>
          <span>VagaFolio</span>
        </a>

        <nav class="nav-links" aria-label="Navegação principal">
          <a routerLink="/jobs" routerLinkActive="active" class="nav-link">Vagas</a>
          <a routerLink="/resume" routerLinkActive="active" class="nav-link">Currículo</a>
          <a routerLink="/agent" routerLinkActive="active" class="nav-link">Agente</a>
          <a routerLink="/integrations/email" routerLinkActive="active" class="nav-link">E-mail</a>
          @if (authService.isAdmin()) {
            <a routerLink="/admin/apis" routerLinkActive="active" class="nav-link nav-link-admin">Admin APIs</a>
          }
        </nav>

        <div class="nav-user">
          @if (authService.currentUser(); as user) {
            <span class="user-email">{{ user.email }}</span>
          }
          <button type="button" class="btn btn-ghost btn-logout" (click)="logout()">Sair</button>
        </div>
      </div>
    </header>
  `,
  styles: [`
    .navbar {
      background-color: var(--bg-surface);
      border-bottom: 1px solid var(--border-color);
      position: sticky;
      top: 0;
      z-index: 20;
    }

    .navbar-inner {
      max-width: 1120px;
      margin: 0 auto;
      padding: 0 24px;
      height: 58px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 24px;
    }

    .brand {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      color: var(--text-primary);
      font-weight: 600;
      font-size: 15px;
      letter-spacing: -0.01em;
      text-decoration: none;
    }

    .brand:hover {
      text-decoration: none;
    }

    .nav-links {
      display: flex;
      align-items: center;
      gap: 4px;
      flex: 1;
    }

    .nav-link {
      padding: 6px 12px;
      border-radius: var(--radius-sm);
      font-size: 13px;
      font-weight: 500;
      color: var(--text-secondary);
      text-decoration: none;
      transition: background-color 0.15s ease, color 0.15s ease;
    }

    .nav-link:hover {
      background-color: var(--bg-subtle);
      color: var(--text-primary);
      text-decoration: none;
    }

    .nav-link.active {
      background-color: var(--bg-subtle);
      color: var(--text-primary);
    }

    .nav-link-admin {
      border: 1px solid var(--border-color);
    }

    .nav-user {
      display: flex;
      align-items: center;
      gap: 12px;
    }

    .user-email {
      font-size: 12px;
      color: var(--text-secondary);
    }

    .btn-logout {
      height: 32px;
      padding: 0 10px;
      font-size: 12px;
    }

    @media (max-width: 768px) {
      .navbar-inner {
        flex-wrap: wrap;
        height: auto;
        padding: 12px 16px;
        gap: 10px;
      }

      .user-email {
        display: none;
      }

      .nav-links {
        order: 3;
        width: 100%;
        overflow-x: auto;
      }
    }
  `]
})
export class NavbarComponent {
  readonly authService = inject(AuthService);

  logout(): void {
    this.authService.logout(true);
  }
}
