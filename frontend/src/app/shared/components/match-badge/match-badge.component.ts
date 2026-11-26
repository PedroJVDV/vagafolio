import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-match-badge',
  standalone: true,
  template: `
    <span class="match-badge" [class.high]="normalizedScore >= 4" [class.medium]="normalizedScore === 3">
      Match {{ normalizedScore }}/5
    </span>
  `,
  styles: [`
    .match-badge {
      display: inline-flex;
      align-items: center;
      padding: 3px 9px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 500;
      border: 1px solid var(--border-color);
      background-color: var(--bg-subtle);
      color: var(--text-secondary);
      white-space: nowrap;
    }

    .match-badge.medium {
      background-color: var(--bg-surface);
      border-color: var(--border-strong);
      color: var(--text-primary);
    }

    .match-badge.high {
      background-color: var(--match-high-bg);
      border-color: var(--match-high-border);
      color: var(--match-high-text);
    }
  `]
})
export class MatchBadgeComponent {
  @Input() score = 0;

  get normalizedScore(): number {
    const rounded = Math.round(this.score ?? 0);
    return Math.max(0, Math.min(5, rounded));
  }
}
