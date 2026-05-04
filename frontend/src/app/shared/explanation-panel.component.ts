import { CommonModule } from '@angular/common';
import { Component, Input, computed, signal } from '@angular/core';
import { Contribution } from '../core/models';

/**
 * Pinta las features que más empujan la predicción, con barras horizontales:
 * a la derecha (rojo) → empujan hacia retraso, a la izquierda (verde) → hacia salir a tiempo.
 */
@Component({
  selector: 'sd-explanation-panel',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="panel">
      <h3>¿Por qué esta predicción?</h3>
      <p class="muted">Cada barra es la contribución de una variable al riesgo de retraso.</p>
      <ul>
        <li *ngFor="let c of top()">
          <div class="row">
            <span class="name">{{ pretty(c.feature) }}</span>
            <span class="muted small">valor: {{ c.value | number:'1.0-2' }}</span>
          </div>
          <div class="bar">
            <div class="zero"></div>
            <div class="fill"
                 [style.width.%]="width(c)"
                 [style.left.%]="left(c)"
                 [class.pos]="c.contribution > 0"
                 [class.neg]="c.contribution <= 0">
            </div>
          </div>
        </li>
      </ul>
    </div>
  `,
  styles: [`
    .panel h3 { margin: 0 0 4px; font-size: 18px; }
    .muted { color: var(--sd-muted); font-size: 13px; margin: 0 0 16px; }
    .small { font-size: 12px; }
    ul { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 14px; }
    .row { display: flex; justify-content: space-between; margin-bottom: 6px; }
    .name { font-weight: 500; font-size: 14px; }

    .bar {
      position: relative;
      height: 10px;
      background: #f1f5f9;
      border-radius: 999px;
    }
    .zero {
      position: absolute; left: 50%; top: 0; bottom: 0;
      width: 1px; background: #cbd5e1;
    }
    .fill {
      position: absolute; top: 0; bottom: 0;
      border-radius: 999px;
      &.pos { background: var(--sd-high); }
      &.neg { background: var(--sd-low); }
    }
  `],
})
export class ExplanationPanelComponent {
  private readonly _items = signal<Contribution[]>([]);
  @Input({ required: true }) set items(v: Contribution[]) { this._items.set(v ?? []); }

  readonly maxAbs = computed(() => {
    const xs = this._items().map(c => Math.abs(c.contribution));
    return xs.length ? Math.max(...xs) : 1;
  });

  top(): Contribution[] {
    return this._items().slice(0, 6);
  }

  width(c: Contribution): number {
    const max = this.maxAbs() || 1;
    return Math.min(50, (Math.abs(c.contribution) / max) * 50);
  }

  left(c: Contribution): number {
    return c.contribution > 0 ? 50 : 50 - this.width(c);
  }

  pretty(name: string): string {
    const map: Record<string, string> = {
      wind_speed_ms: 'Viento (m/s)',
      wind_gust_ms: 'Ráfagas (m/s)',
      visibility_km_inv: 'Visibilidad (peor → mayor)',
      precipitation_mmh: 'Precipitación (mm/h)',
      temperature_c: 'Temperatura (°C)',
      hour_sin: 'Hora (componente seno)',
      hour_cos: 'Hora (componente coseno)',
      is_peak_hour: 'Hora punta',
      airport_hour_delay_rate: 'Tasa histórica de retraso aeropuerto-hora',
      scheduled_congestion: 'Congestión programada (±30 min)',
    };
    if (name.startsWith('cond_')) return 'Condición meteo: ' + name.substring(5);
    if (name.startsWith('dow_'))  return 'Día de la semana: ' + name.substring(4);
    return map[name] ?? name;
  }
}
