import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { FlightDetail } from '../../core/models';
import { ProbabilityGaugeComponent } from '../../shared/probability-gauge.component';
import { ExplanationPanelComponent } from '../../shared/explanation-panel.component';

@Component({
  selector: 'sd-flight-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, ProbabilityGaugeComponent, ExplanationPanelComponent],
  template: `
    <a routerLink="/" class="back">← Volver</a>

    <ng-container *ngIf="data() as d; else loading">
      <header class="head card">
        <div>
          <h1>{{ d.flight.flightNumber }} <span class="muted">· {{ d.flight.airlineName }}</span></h1>
          <p class="route">
            <strong>{{ d.flight.origin.iata }}</strong> {{ d.flight.origin.city }}
            <span class="arrow">→</span>
            <strong>{{ d.flight.destination.iata }}</strong> {{ d.flight.destination.city }}
          </p>
          <p class="muted">
            Salida programada: {{ d.flight.scheduledDeparture | date:'medium' }}
          </p>
          <p *ngIf="d.flight.delayMinutes != null" class="muted">
            Resultado real: <strong>{{ d.flight.delayMinutes }} min</strong> de retraso
          </p>
        </div>

        <div class="gauge-wrap" *ngIf="d.prediction; else noModel">
          <sd-probability-gauge [probability]="d.prediction.probability" [risk]="d.prediction.riskLabel" />
          <p class="version muted">Modelo v{{ d.prediction.modelVersion }}</p>
        </div>
        <ng-template #noModel>
          <div class="gauge-wrap muted">
            <p>No hay modelo activo todavía.</p>
            <p>Entrena uno desde <a routerLink="/admin">Admin</a>.</p>
          </div>
        </ng-template>
      </header>

      <section *ngIf="d.prediction" class="card mt">
        <sd-explanation-panel [items]="d.prediction.explanation" />
      </section>
    </ng-container>

    <ng-template #loading>
      <p class="muted">Cargando…</p>
    </ng-template>

    <p *ngIf="error()" class="error">{{ error() }}</p>
  `,
  styles: [`
    .back { display: inline-block; margin-bottom: 12px; }
    .head { display: flex; justify-content: space-between; align-items: flex-start; gap: 24px; flex-wrap: wrap; }
    h1 { margin: 0 0 4px; font-size: 24px; }
    .route { font-size: 18px; margin: 4px 0; }
    .arrow { margin: 0 8px; color: var(--sd-muted); }
    .gauge-wrap { text-align: center; }
    .version { margin-top: 4px; font-size: 12px; }
    .mt { margin-top: 16px; }
  `],
})
export class FlightDetailComponent implements OnInit {
  // Con withComponentInputBinding la ruta /:id se enlaza automáticamente
  @Input() id!: string;

  private api = inject(ApiService);
  data = signal<FlightDetail | null>(null);
  error = signal<string | null>(null);

  ngOnInit() {
    this.api.getFlightDetail(Number(this.id)).subscribe({
      next: d => this.data.set(d),
      error: e => this.error.set('No se pudo cargar el vuelo: ' + (e.message || e.statusText)),
    });
  }
}
