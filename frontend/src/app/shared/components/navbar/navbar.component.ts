import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { ThemeName, ThemeService } from '../../../core/services/theme.service';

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
          <div class="theme-control">
            <button
              type="button"
              class="nav-link theme-trigger"
              [class.active]="themeMenuOpen"
              [attr.aria-expanded]="themeMenuOpen"
              aria-haspopup="dialog"
              aria-controls="theme-menu"
              (click)="themeMenuOpen = !themeMenuOpen"
            >
              Temas
              <svg width="14" height="14" viewBox="0 0 20 20" fill="none" aria-hidden="true">
                <path d="m5 7.5 5 5 5-5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            @if (themeMenuOpen) {
              <section id="theme-menu" class="theme-menu" role="dialog" aria-label="Escolha um tema">
                <p class="theme-menu-title">Aparência</p>
                <div class="theme-options">
                  @for (theme of themeService.themes; track theme.id) {
                    <button
                      type="button"
                      class="theme-option"
                      [class.selected]="themeService.currentTheme() === theme.id"
                      [attr.aria-pressed]="themeService.currentTheme() === theme.id"
                      (click)="selectTheme(theme.id, $event)"
                    >
                      <span class="theme-swatch" [style.background-color]="theme.swatch" aria-hidden="true"></span>
                      <span class="theme-copy">
                        <span class="theme-name">{{ theme.name }}</span>
                        <span class="theme-description">{{ theme.description }}</span>
                      </span>
                      @if (themeService.currentTheme() === theme.id) {
                        <svg class="theme-check" width="16" height="16" viewBox="0 0 20 20" fill="none" aria-label="Selecionado">
                          <path d="m4.5 10 3.5 3.5 7.5-7.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                        </svg>
                      }
                    </button>
                  }
                </div>
              </section>
            }
          </div>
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
      display: inline-flex;
      align-items: center;
      gap: 6px;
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

    .theme-control {
      position: relative;
    }

    .theme-trigger {
      border: 0;
      background: transparent;
      cursor: pointer;
      font-family: inherit;
    }

    .theme-menu {
      position: absolute;
      top: calc(100% + 10px);
      right: 0;
      z-index: 40;
      width: 264px;
      padding: 12px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-lg);
      background-color: var(--bg-surface);
      box-shadow: 0 12px 32px rgb(0 0 0 / 16%);
    }

    .theme-menu-title {
      margin: 2px 4px 8px;
      color: var(--text-secondary);
      font-size: 11px;
      font-weight: 600;
      letter-spacing: 0.06em;
      text-transform: uppercase;
    }

    .theme-options {
      display: grid;
      gap: 4px;
    }

    .theme-option {
      display: flex;
      align-items: center;
      gap: 10px;
      width: 100%;
      padding: 9px 8px;
      border: 1px solid transparent;
      border-radius: var(--radius-md);
      background: transparent;
      color: var(--text-primary);
      text-align: left;
      cursor: pointer;
      font-family: inherit;
      transition: background-color 180ms ease, border-color 180ms ease;
    }

    .theme-option:hover,
    .theme-option.selected {
      border-color: var(--border-color);
      background-color: var(--bg-subtle);
    }

    .theme-swatch {
      flex: 0 0 28px;
      width: 28px;
      height: 28px;
      border: 1px solid var(--border-strong);
      border-radius: 50%;
      box-shadow: inset 0 0 0 3px rgb(255 255 255 / 14%);
    }

    .theme-copy {
      display: grid;
      gap: 1px;
      flex: 1;
    }

    .theme-name {
      font-size: 13px;
      font-weight: 600;
    }

    .theme-description {
      color: var(--text-secondary);
      font-size: 11px;
    }

    .theme-check {
      color: var(--accent-blue);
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

      .theme-menu {
        right: auto;
        left: 0;
      }
    }
  `]
})
export class NavbarComponent {
  readonly authService = inject(AuthService);
  readonly themeService = inject(ThemeService);
  themeMenuOpen = false;

  selectTheme(theme: ThemeName, event: MouseEvent): void {
    this.themeService.setTheme(theme, event.currentTarget as HTMLElement);
    this.themeMenuOpen = false;
  }

  logout(): void {
    this.authService.logout(true);
  }
}
