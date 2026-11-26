import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AgentService } from '../../core/services/agent.service';
import { AgentSummary } from '../../core/models/vagafolio.models';
import { MatchBadgeComponent } from '../../shared/components/match-badge/match-badge.component';

interface ChatMessage {
  sender: 'user' | 'agent';
  text: string;
}

@Component({
  selector: 'app-agent-page',
  standalone: true,
  imports: [FormsModule, MatchBadgeComponent],
  template: `
    <div class="page-container">
      <div class="page-header">
        <h1 class="page-title">Agente Personalizado</h1>
        <p class="page-subtitle">Resumo do radar de oportunidades, recomendações justificadas e consulta direta.</p>
      </div>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      <div class="metrics-grid">
        <div class="card metric-card">
          <span class="metric-label">Vagas no radar</span>
          <strong class="metric-value">{{ summary()?.totalJobs ?? 0 }}</strong>
        </div>

        <div class="card metric-card">
          <span class="metric-label">Vagas com Match (score >= 3)</span>
          <strong class="metric-value">{{ summary()?.matchedJobsCount ?? 0 }}</strong>
        </div>
      </div>

      @if (summary()) {
        <div class="card summary-banner">
          <span class="section-caption">Síntese do agente</span>
          <p>
            Seu radar tem {{ summary()!.totalJobs }} vaga(s), com Match médio de
            {{ summary()!.averageScore }}/5 e {{ summary()!.matchedJobsCount }} recomendada(s).
          </p>
        </div>
      }

      <div class="agent-layout">
        <section class="card suggestions-section">
          <h2 class="section-title">Sugestões personalizadas</h2>

          @if (loadingSummary()) {
            <p class="muted-text">Analisando radar e compatibilidade...</p>
          } @else if (!summary()?.recommendations || summary()!.recommendations.length === 0) {
            <div class="empty-inline">
              Nenhuma sugestão disponível no momento. Envie seu currículo e aguarde novas vagas no radar.
            </div>
          } @else {
            <div class="suggestions-list">
              @for (item of summary()!.recommendations; track item.jobId) {
                <article class="suggestion-item">
                  <div class="suggestion-header">
                    <div>
                      <h3 class="suggestion-title">{{ item.title }}</h3>
                      <span class="suggestion-company">{{ item.company }}</span>
                    </div>
                    <app-match-badge [score]="item.score" />
                  </div>
                  <p class="suggestion-justification">{{ item.reason || 'Recomendação baseada na compatibilidade do perfil.' }}</p>
                  @if (item.applyUrl) {
                    <a [href]="item.applyUrl" target="_blank" rel="noopener noreferrer" class="suggestion-link">
                      Ver detalhes da vaga
                    </a>
                  }
                </article>
              }
            </div>
          }
        </section>

        <section class="card chat-section">
          <h2 class="section-title">Consulta ao agente</h2>
          <p class="section-desc">Pergunte sobre aderência, lacunas técnicas ou priorização das vagas.</p>

          <div class="chat-history">
            @if (messages().length === 0) {
              <div class="chat-placeholder">
                Faça uma pergunta, por exemplo: "Quais vagas de estágio em São Paulo têm melhor aderência ao meu perfil?"
              </div>
            } @else {
              @for (msg of messages(); track $index) {
                <div class="chat-bubble" [class.user-bubble]="msg.sender === 'user'" [class.agent-bubble]="msg.sender === 'agent'">
                  <span class="bubble-author">{{ msg.sender === 'user' ? 'Você' : 'Agente' }}</span>
                  <p class="bubble-text">{{ msg.text }}</p>
                </div>
              }
            }
          </div>

          <form class="chat-form" (ngSubmit)="sendQuestion()">
            <input
              type="text"
              class="form-input"
              placeholder="Digite sua pergunta para o agente..."
              [ngModel]="question()"
              (ngModelChange)="question.set($event)"
              name="question"
              [disabled]="sendingQuestion()"
            />
            <button
              type="submit"
              class="btn btn-primary"
              [disabled]="sendingQuestion() || question().trim().length === 0"
            >
              {{ sendingQuestion() ? 'Enviando...' : 'Perguntar' }}
            </button>
          </form>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .metrics-grid {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }

    .metric-card {
      display: flex;
      flex-direction: column;
      gap: 6px;
    }

    .metric-label {
      font-size: 12px;
      color: var(--text-secondary);
      font-weight: 500;
    }

    .metric-value {
      font-size: 28px;
      font-weight: 600;
      letter-spacing: -0.02em;
      color: var(--text-primary);
    }

    .summary-banner {
      margin-bottom: 20px;
    }

    .summary-banner p {
      margin: 6px 0 0;
      font-size: 14px;
      color: var(--text-primary);
    }

    .section-caption {
      font-size: 11px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--text-secondary);
    }

    .agent-layout {
      display: grid;
      grid-template-columns: 1.1fr 0.9fr;
      gap: 20px;
      align-items: start;
    }

    .section-title {
      margin: 0 0 6px;
      font-size: 16px;
      font-weight: 600;
    }

    .section-desc {
      margin: 0 0 14px;
      font-size: 13px;
      color: var(--text-secondary);
    }

    .suggestions-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
      margin-top: 14px;
    }

    .suggestion-item {
      padding: 14px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      background-color: var(--bg-page);
    }

    .suggestion-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 12px;
      margin-bottom: 8px;
    }

    .suggestion-title {
      margin: 0 0 2px;
      font-size: 14px;
      font-weight: 600;
    }

    .suggestion-company {
      font-size: 12px;
      color: var(--text-secondary);
    }

    .suggestion-justification {
      margin: 0 0 8px;
      font-size: 13px;
      color: var(--text-primary);
    }

    .suggestion-link {
      font-size: 12px;
      font-weight: 500;
    }

    .chat-history {
      display: flex;
      flex-direction: column;
      gap: 10px;
      min-height: 240px;
      max-height: 380px;
      overflow-y: auto;
      padding: 14px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      background-color: var(--bg-page);
      margin-bottom: 12px;
    }

    .chat-placeholder {
      font-size: 13px;
      color: var(--text-secondary);
      margin: auto 0;
      text-align: center;
      padding: 16px;
    }

    .chat-bubble {
      padding: 10px 12px;
      border-radius: var(--radius-md);
      max-width: 90%;
    }

    .user-bubble {
      align-self: flex-end;
      background-color: var(--accent-primary);
      color: #FFFFFF;
    }

    .agent-bubble {
      align-self: flex-start;
      background-color: var(--bg-surface);
      border: 1px solid var(--border-color);
      color: var(--text-primary);
    }

    .bubble-author {
      display: block;
      font-size: 11px;
      font-weight: 600;
      opacity: 0.75;
      margin-bottom: 3px;
    }

    .bubble-text {
      margin: 0;
      font-size: 13px;
      white-space: pre-line;
    }

    .chat-form {
      display: flex;
      gap: 8px;
    }

    .muted-text,
    .empty-inline {
      font-size: 13px;
      color: var(--text-secondary);
      margin-top: 12px;
    }

    @media (max-width: 900px) {
      .agent-layout,
      .metrics-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class AgentPageComponent implements OnInit {
  private readonly agentService = inject(AgentService);

  readonly summary = signal<AgentSummary | null>(null);
  readonly loadingSummary = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly question = signal('');
  readonly sendingQuestion = signal(false);
  readonly messages = signal<ChatMessage[]>([]);

  ngOnInit(): void {
    this.loadSummary();
  }

  sendQuestion(): void {
    const q = this.question().trim();
    if (!q) {
      return;
    }

    this.messages.update((prev) => [...prev, { sender: 'user', text: q }]);
    this.question.set('');
    this.sendingQuestion.set(true);
    this.errorMessage.set(null);

    this.agentService.askAgent(q).subscribe({
      next: (res) => {
        this.messages.update((prev) => [...prev, { sender: 'agent', text: res.reply }]);
        this.sendingQuestion.set(false);
      },
      error: (err) => {
        this.sendingQuestion.set(false);
        this.errorMessage.set(err?.error?.message || 'Não foi possível consultar o agente.');
      }
    });
  }

  private loadSummary(): void {
    this.loadingSummary.set(true);
    this.agentService.getSummary().subscribe({
      next: (data) => {
        this.summary.set(data);
        this.loadingSummary.set(false);
      },
      error: () => {
        this.loadingSummary.set(false);
        this.errorMessage.set('Não foi possível carregar o resumo do agente.');
      }
    });
  }
}
