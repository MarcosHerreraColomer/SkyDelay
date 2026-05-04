import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

/**
 * Gauge semicircular (SVG) que pinta la probabilidad de retraso.
 * Cambia de color según el riesgo (low/medium/high).
 */
@Component({
  selector: 'sd-probability-gauge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="gauge">
      <svg viewBox="0 0 200 120" width="240" height="140" aria-hidden="true">
        <path d="M20,110 A80,80 0 0,1 180,110" fill="none" stroke="#e5e7eb" stroke-width="14" stroke-linecap="round" />
        <path [attr.d]="arcPath()" fill="none" [attr.stroke]="color()" stroke-width="14" stroke-linecap="round" />
      </svg>
      <div class="value">
        <span class="pct">{{ (probability * 100) | number:'1.0-0' }}%</span>
        <span class="label" [class]="risk">{{ labelText() }}</span>
      </div>
    </div>
  `,
  styles: [`
    .gauge { display: flex; flex-direction: column; align-items: center; gap: 4px; }
    .value { text-align: center; margin-top: -32px; }
    .pct { font-size: 36px; font-weight: 700; display: block; }
    .label { font-size: 13px; text-transform: uppercase; letter-spacing: .08em; }
    .label.low    { color: var(--sd-low); }
    .label.medium { color: var(--sd-medium); }
    .label.high   { color: var(--sd-high); }
  `],
})
export class ProbabilityGaugeComponent {
  @Input({ required: true }) probability = 0;
  @Input({ required: true }) risk: 'low' | 'medium' | 'high' = 'low';

  arcPath(): string {
    // Arco semicircular del 0% (izq) al p% (sentido horario)
    const p = Math.max(0, Math.min(1, this.probability));
    const angle = Math.PI * (1 - p);   // de PI a 0
    const cx = 100, cy = 110, r = 80;
    const x = cx + r * Math.cos(angle);
    const y = cy - r * Math.sin(angle);
    const largeArc = p > 0.5 ? 1 : 0;
    return `M20,110 A${r},${r} 0 ${largeArc},1 ${x.toFixed(2)},${y.toFixed(2)}`;
  }

  color(): string {
    return this.risk === 'high' ? '#dc2626'
         : this.risk === 'medium' ? '#d97706'
         : '#16a34a';
  }

  labelText(): string {
    return this.risk === 'high' ? 'Alto riesgo'
         : this.risk === 'medium' ? 'Riesgo medio'
         : 'Bajo riesgo';
  }
}
