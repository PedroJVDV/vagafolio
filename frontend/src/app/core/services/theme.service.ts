import { DOCUMENT } from '@angular/common';
import { Injectable, inject, signal } from '@angular/core';

export type ThemeName = 'white' | 'black' | 'dracula' | 'coffee';

export interface AppTheme {
  id: ThemeName;
  name: string;
  description: string;
  swatch: string;
}

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private readonly storageKey = 'vagafolio-theme';

  readonly themes: AppTheme[] = [
    { id: 'white', name: 'Branco', description: 'Claro e minimalista', swatch: '#FAFAFA' },
    { id: 'black', name: 'Preto', description: 'Escuro e discreto', swatch: '#17181C' },
    { id: 'dracula', name: 'Dracula', description: 'Roxo e contrastado', swatch: '#282A36' },
    { id: 'coffee', name: 'Café', description: 'Tons quentes e suaves', swatch: '#2B211B' }
  ];

  readonly currentTheme = signal<ThemeName>(this.readSavedTheme());

  constructor() {
    this.applyTheme(this.currentTheme());
  }

  setTheme(theme: ThemeName, origin?: HTMLElement): void {
    if (theme === this.currentTheme()) {
      return;
    }

    const selectedTheme = this.themes.find((item) => item.id === theme);
    if (!selectedTheme) {
      return;
    }

    this.currentTheme.set(theme);
    this.applyTheme(theme);
    try {
      this.document.defaultView?.localStorage.setItem(this.storageKey, theme);
    } catch {
      // Theme selection still works when browser storage is unavailable.
    }

    if (origin && !this.prefersReducedMotion()) {
      this.playWave(origin, selectedTheme.swatch);
    }
  }

  private readSavedTheme(): ThemeName {
    try {
      const savedTheme = this.document.defaultView?.localStorage.getItem(this.storageKey);
      return this.themes.some((theme) => theme.id === savedTheme)
        ? savedTheme as ThemeName
        : 'white';
    } catch {
      return 'white';
    }
  }

  private applyTheme(theme: ThemeName): void {
    this.document.documentElement.setAttribute('data-theme', theme);
  }

  private prefersReducedMotion(): boolean {
    return this.document.defaultView?.matchMedia('(prefers-reduced-motion: reduce)').matches ?? false;
  }

  private playWave(origin: HTMLElement, color: string): void {
    const window = this.document.defaultView;
    const body = this.document.body;
    if (!window || !body) {
      return;
    }

    const bounds = origin.getBoundingClientRect();
    const x = bounds.left + bounds.width / 2;
    const y = bounds.top + bounds.height / 2;
    const radius = Math.hypot(
      Math.max(x, window.innerWidth - x),
      Math.max(y, window.innerHeight - y)
    );
    const wave = this.document.createElement('div');

    wave.className = 'theme-wave';
    wave.style.setProperty('--wave-x', `${x}px`);
    wave.style.setProperty('--wave-y', `${y}px`);
    wave.style.setProperty('--wave-radius', `${radius}px`);
    wave.style.setProperty('--wave-color', color);
    body.appendChild(wave);

    wave.addEventListener('animationend', () => wave.remove(), { once: true });
    window.setTimeout(() => wave.remove(), 900);
  }
}
