import { CommonModule } from '@angular/common';
import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ModelVersionDto, TrainingProgressDto } from '../../core/models';

@Component({
  selector: 'sd-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <h1>Administración del modelo</h1>

    <section class="card">
      <p class="muted">Necesitas la admin key configurada en el backend.</p>
      <div class="row" style="gap:8px">
        <input type="password" [(ngModel)]="adminKey" placeholder="X-Admin-Key" />
        <button (click)="loadModels()">Cargar versiones</button>
        <button class="secondary" (click)="train()" [disabled]="isRunning()">
          {{ isRunning() ? 'Entrenando…' : 'Reentrenar' }}
        </button>
      </div>

      <!-- Barra de progreso -->
      <div *ngIf="progress() as p" class="progress-block">
        <ng-container *ngIf="p.state !== 'idle'">
          <div class="progress-head">
            <span class="stage">{{ stageLabel(p.stage) }}</span>
            <span class="muted small">{{ p.message }}</span>
            <span class="pct">{{ (p.progress * 100) | number:'1.0-0' }}%</span>
          </div>
          <div class="progress-bar">
            <div class="fill"
                 [style.width.%]="p.progress * 100"
                 [class.error-fill]="p.state === 'error'"
                 [class.done-fill]="p.state === 'completed'">
            </div>
          </div>
          <p *ngIf="p.state === 'completed' && p.result" class="muted small mt">
            ✅ Modelo v{{ p.result.version }} entrenado · accuracy {{ p.result.accuracy | number:'1.3-3' }} ·
            AUC {{ p.result.auc | number:'1.3-3' }} · Brier {{ p.result.brierScore | number:'1.3-3' }}
          </p>
          <p *ngIf="p.state === 'error'" class="error small mt">❌ {{ p.error }}</p>
        </ng-container>
      </div>

      <p *ngIf="error()" class="error">{{ error() }}</p>
    </section>

    <section *ngIf="models().length > 0" class="card mt">
      <h2>Versiones</h2>
      <table class="flights">
        <thead>
          <tr>
            <th>v</th>
            <th>Entrenado</th>
            <th>Muestras</th>
            <th>Accuracy</th>
            <th>AUC</th>
            <th>Brier</th>
            <th>Activo</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let m of models()">
            <td><strong>v{{ m.version }}</strong></td>
            <td>{{ m.trainedAt | date:'short' }}</td>
            <td>{{ m.trainingSamples }}</td>
            <td>{{ m.accuracy | number:'1.3-3' }}</td>
            <td>{{ m.auc | number:'1.3-3' }}</td>
            <td>{{ m.brierScore | number:'1.3-3' }}</td>
            <td>
              <span *ngIf="m.active" class="badge low">activo</span>
            </td>
            <td>
              <button *ngIf="!m.active" class="secondary" (click)="activate(m)">Activar</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>
  `,
  styles: [`
    h1 { margin-bottom: 12px; }
    h2 { margin: 0 0 12px; font-size: 18px; }
    .mt { margin-top: 16px; }
    input { flex: 1; }

    .progress-block { margin-top: 18px; }
    .progress-head {
      display: flex; align-items: baseline; gap: 12px; margin-bottom: 6px;
    }
    .progress-head .stage { font-weight: 600; font-size: 14px; }
    .progress-head .pct { margin-left: auto; font-weight: 700; font-size: 14px; color: var(--sd-primary); }
    .small { font-size: 12px; }

    .progress-bar {
      width: 100%; height: 10px;
      background: #eef2ff;
      border-radius: 999px;
      overflow: hidden;
    }
    .fill {
      height: 100%;
      background: var(--sd-primary);
      transition: width .25s ease-out;
    }
    .fill.done-fill  { background: var(--sd-low); }
    .fill.error-fill { background: var(--sd-high); }
  `],
})
export class AdminComponent implements OnDestroy {
  private api = inject(ApiService);
  adminKey = '';
  models = signal<ModelVersionDto[]>([]);
  progress = signal<TrainingProgressDto | null>(null);
  error = signal<string | null>(null);

  private pollHandle: ReturnType<typeof setInterval> | null = null;

  ngOnDestroy() { this.stopPolling(); }

  isRunning(): boolean {
    return this.progress()?.state === 'running';
  }

  loadModels() {
    this.error.set(null);
    this.api.listModels(this.adminKey).subscribe({
      next: r => this.models.set(r),
      error: () => this.error.set('No autorizado o backend caído.'),
    });
  }

  train() {
    if (!this.adminKey) { this.error.set('Introduce la admin key.'); return; }
    this.error.set(null);
    this.api.train(this.adminKey).subscribe({
      next: p => {
        this.progress.set(p);
        this.startPolling();
      },
      error: e => this.error.set('Error iniciando entrenamiento: ' + (e.error?.error || e.message)),
    });
  }

  activate(m: ModelVersionDto) {
    this.api.activateModel(this.adminKey, m.modelVersionId).subscribe({
      next: () => this.loadModels(),
      error: () => this.error.set('No se pudo activar.'),
    });
  }

  // ---------- polling ----------

  private startPolling() {
    this.stopPolling();
    this.pollHandle = setInterval(() => this.tick(), 500);
  }

  private stopPolling() {
    if (this.pollHandle) { clearInterval(this.pollHandle); this.pollHandle = null; }
  }

  private tick() {
    this.api.getTrainingProgress(this.adminKey).subscribe({
      next: p => {
        this.progress.set(p);
        if (p.state === 'completed' || p.state === 'error') {
          this.stopPolling();
          if (p.state === 'completed') this.loadModels();
        }
      },
      error: () => { /* el siguiente tick volverá a intentarlo */ },
    });
  }

  stageLabel(stage: string): string {
    return ({
      idle: 'En espera',
      loading: 'Cargando histórico',
      'features-train': 'Extrayendo features (entrenamiento)',
      training: 'Entrenando modelo',
      'features-test': 'Evaluando en test',
      metrics: 'Calculando métricas',
      saving: 'Guardando modelo',
      done: 'Completado',
    } as Record<string, string>)[stage] ?? stage;
  }
}
