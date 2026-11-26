import { Component, OnInit, inject, signal } from '@angular/core';
import { ResumeService } from '../../core/services/resume.service';
import { ResumeInfo } from '../../core/models/vagafolio.models';

@Component({
  selector: 'app-resume-page',
  standalone: true,
  template: `
    <div class="page-container">
      <div class="page-header">
        <h1 class="page-title">Currículo</h1>
        <p class="page-subtitle">Envie seu currículo para gerar o resumo de perfil e calcular o Match das vagas.</p>
      </div>

      @if (errorMessage()) {
        <div class="alert alert-error">{{ errorMessage() }}</div>
      }

      @if (successMessage()) {
        <div class="alert alert-success">{{ successMessage() }}</div>
      }

      <div class="resume-grid">
        <section class="card upload-card">
          <h2 class="section-title">Enviar arquivo</h2>
          <p class="section-desc">Formatos aceitos: .pdf, .docx e .txt (máximo 5 MB).</p>

          <label class="dropzone" for="resume-file-input">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
              <path d="M12 16V4M12 4l-4 4M12 4l4 4" />
              <path d="M4 16v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2" />
            </svg>
            <span class="dropzone-label">
              {{ selectedFile() ? selectedFile()!.name : 'Selecionar arquivo de currículo' }}
            </span>
            <input
              id="resume-file-input"
              type="file"
              accept=".pdf,.docx,.txt,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,text/plain"
              class="file-input"
              (change)="onFileSelected($event)"
            />
          </label>

          <button
            type="button"
            class="btn btn-primary upload-btn"
            [disabled]="!selectedFile() || uploading()"
            (click)="upload()"
          >
            {{ uploading() ? 'Processando...' : 'Enviar currículo' }}
          </button>
        </section>

        <section class="card summary-card">
          <h2 class="section-title">Resumo extraído</h2>

          @if (loading()) {
            <p class="muted-text">Carregando informações do currículo...</p>
          } @else if (resume()) {
            <div class="resume-meta">
              <span class="file-pill">{{ resume()!.fileName }}</span>
            </div>

            <div class="summary-content">
              {{ resume()!.skillsSummary || resume()!.extractedText || 'Arquivo recebido. A análise está em andamento.' }}
            </div>
          } @else {
            <div class="empty-inline">
              Nenhum currículo enviado ainda. Faça o upload ao lado para iniciar a análise.
            </div>
          }
        </section>
      </div>
    </div>
  `,
  styles: [`
    .resume-grid {
      display: grid;
      grid-template-columns: 360px 1fr;
      gap: 20px;
      align-items: start;
    }

    .section-title {
      margin: 0 0 6px;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }

    .section-desc {
      margin: 0 0 16px;
      font-size: 13px;
      color: var(--text-secondary);
    }

    .dropzone {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 10px;
      padding: 28px 16px;
      border: 1px dashed var(--border-strong);
      border-radius: var(--radius-md);
      background-color: var(--bg-page);
      color: var(--text-secondary);
      cursor: pointer;
      text-align: center;
      transition: border-color 0.15s ease, background-color 0.15s ease;
    }

    .dropzone:hover {
      border-color: var(--accent-blue);
      background-color: var(--bg-surface);
      color: var(--text-primary);
    }

    .dropzone-label {
      font-size: 13px;
      font-weight: 500;
      word-break: break-word;
    }

    .file-input {
      display: none;
    }

    .upload-btn {
      width: 100%;
      margin-top: 14px;
    }

    .resume-meta {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin: 12px 0 16px;
    }

    .file-pill,
    .level-pill {
      display: inline-flex;
      align-items: center;
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 500;
      border: 1px solid var(--border-color);
      background-color: var(--bg-subtle);
      color: var(--text-primary);
    }

    .summary-content {
      font-size: 14px;
      line-height: 1.6;
      color: var(--text-primary);
      white-space: pre-line;
    }

    .skills-block {
      margin-top: 20px;
      padding-top: 16px;
      border-top: 1px solid var(--border-color);
    }

    .skills-title {
      display: block;
      font-size: 12px;
      font-weight: 500;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--text-secondary);
      margin-bottom: 10px;
    }

    .skills-list {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
    }

    .skill-tag {
      padding: 4px 10px;
      border-radius: var(--radius-sm);
      border: 1px solid var(--border-color);
      background-color: var(--bg-page);
      font-size: 12px;
      color: var(--text-primary);
    }

    .muted-text,
    .empty-inline {
      font-size: 13px;
      color: var(--text-secondary);
      margin-top: 12px;
    }

    @media (max-width: 840px) {
      .resume-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ResumePageComponent implements OnInit {
  private readonly resumeService = inject(ResumeService);

  readonly selectedFile = signal<File | null>(null);
  readonly resume = signal<ResumeInfo | null>(null);
  readonly loading = signal(false);
  readonly uploading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.loadResume();
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.errorMessage.set(null);
    this.successMessage.set(null);

    if (!file) {
      this.selectedFile.set(null);
      return;
    }

    const validExtensions = ['.pdf', '.docx', '.txt'];
    const lowerName = file.name.toLowerCase();
    const isValid = validExtensions.some((ext) => lowerName.endsWith(ext));

    if (!isValid) {
      this.selectedFile.set(null);
      this.errorMessage.set('Formato inválido. Envie apenas arquivos .pdf, .docx ou .txt.');
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      this.selectedFile.set(null);
      this.errorMessage.set('O arquivo excede o limite máximo de 5 MB.');
      return;
    }

    this.selectedFile.set(file);
  }

  upload(): void {
    const file = this.selectedFile();
    if (!file) {
      return;
    }

    this.uploading.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.resumeService.uploadResume(file).subscribe({
      next: (info) => {
        this.resume.set(info);
        this.selectedFile.set(null);
        this.uploading.set(false);
        this.successMessage.set('Currículo enviado e processado com sucesso.');
      },
      error: (err) => {
        this.uploading.set(false);
        this.errorMessage.set(err?.error?.message || 'Erro ao processar o currículo.');
      }
    });
  }

  private loadResume(): void {
    this.loading.set(true);
    this.resumeService.getResume().subscribe({
      next: (info) => {
        this.resume.set(info);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        if (err?.status !== 404) {
          this.errorMessage.set('Não foi possível carregar o currículo atual.');
        }
      }
    });
  }
}
