import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { FlightHistoryService, HistoryEntry } from '../../core/flight-history.service';

@Component({
  selector: 'sd-history-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Historial de consultas</h1>
        <p class="muted">Vuelos que has consultado en esta sesion y sesiones anteriores.</p>
      </div>
      <button *ngIf="entries().length > 0"
              class="secondary btn-clear"
              (click)="confirmClear()">
        Borrar todo
      </button>
    </div>

    <!-- Estado vacío -->
    <div *ngIf="entries().length === 0" class="empty-state card">
      <span class="empty-icon">🗂</span>
      <p class="empty-title">Todavía no hay vuelos consultados</p>
      <p class="muted">Cuando abras el detalle de un vuelo en la búsqueda, aparecerá aquí.</p>
    </div>

    <!-- Tabla de historial -->
    <div *ngIf="entries().length > 0" class="card">

      <!-- Resumen rápido -->
      <div class="summary-bar">
        <span class="summary-item">
          <strong>{{ entries().length }}</strong> consulta(s) registrada(s)
        </span>
        <span class="summary-item">
          <strong>{{ countByStatus('active') }}</strong> en vuelo
        </span>
        <span class="summary-item">
          <strong>{{ countByStatus('cancelled') }}</strong> cancelado(s)
        </span>
        <span class="summary-item">
          <strong>{{ avgDelay() }}</strong> min retraso medio
        </span>
      </div>

      <!-- Filtro rápido -->
      <div class="filter-bar">
        <button *ngFor="let f of filters"
                [class.active]="activeFilter() === f.value"
                (click)="activeFilter.set(f.value)"
                class="secondary filter-btn">
          {{ f.label }}
        </button>
        <input [(ngModel)]="searchText"
               placeholder="Filtrar por vuelo, ruta..."
               class="filter-input" />
      </div>

      <!-- Lista -->
      <div class="history-list">
        <div *ngFor="let e of filtered(); let i = index" class="history-row">

          <!-- Hora de consulta -->
          <div class="col-time">
            <span class="date">{{ e.consultedAt | date:'dd/MM' }}</span>
            <span class="time">{{ e.consultedAt | date:'HH:mm' }}</span>
          </div>

          <!-- Vuelo -->
          <div class="col-flight">
            <span class="flight-num">{{ e.flight.flightIata ?? e.flight.flightNumber ?? '—' }}</span>
            <span class="airline muted">{{ e.flight.airlineName ?? '—' }}</span>
          </div>

          <!-- Ruta -->
          <div class="col-route">
            <div class="route-line">
              <span class="ap-code">{{ e.flight.departureIata ?? '—' }}</span>
              <span class="route-arrow">→</span>
              <span class="ap-code">{{ e.flight.arrivalIata ?? '—' }}</span>
            </div>
            <span class="airport-names muted">
              {{ e.flight.departureAirport ?? '' }}
              <span *ngIf="e.flight.arrivalAirport"> → {{ e.flight.arrivalAirport }}</span>
            </span>
          </div>

          <!-- Horarios -->
          <div class="col-times">
            <div class="time-row">
              <span class="label">Salida</span>
              <span class="t">{{ fmtTime(e.flight.departureScheduled) }}</span>
              <span *ngIf="e.flight.departureActual" class="t-actual">(real: {{ fmtTime(e.flight.departureActual) }})</span>
            </div>
            <div class="time-row">
              <span class="label">Llegada</span>
              <span class="t">{{ fmtTime(e.flight.arrivalScheduled) }}</span>
              <span *ngIf="e.flight.arrivalEstimated" class="t-actual">(est: {{ fmtTime(e.flight.arrivalEstimated) }})</span>
            </div>
          </div>

          <!-- Estado y retraso -->
          <div class="col-status">
            <span [class]="'status-pill s-' + (e.flight.status ?? 'unknown')">
              {{ statusLabel(e.flight.status) }}
            </span>
            <span *ngIf="maxDelay(e) > 0"
                  [class]="'delay-pill d-' + delayClass(maxDelay(e))">
              +{{ maxDelay(e) }} min
            </span>
            <span *ngIf="maxDelay(e) === 0 && e.flight.status !== 'cancelled'" class="on-time">
              A tiempo
            </span>
          </div>

          <!-- Búsqueda que originó la consulta -->
          <div class="col-query">
            <span class="query-chip">{{ e.searchQuery }}</span>
          </div>

          <!-- Borrar entrada -->
          <button class="btn-remove" (click)="remove(i)" title="Eliminar">✕</button>

        </div>
      </div>

      <p *ngIf="filtered().length === 0" class="no-match muted">
        Ninguna consulta coincide con el filtro.
      </p>
    </div>
  `,
  styles: [`
    .page-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 20px;
      gap: 16px;
      flex-wrap: wrap;
    }
    h1 { margin: 0 0 4px; font-size: 24px; }
    .muted { color: var(--sd-muted); margin: 0; font-size: 14px; }

    .btn-clear { color: var(--sd-high); border-color: rgba(220,38,38,.3); font-size: 13px; padding: 8px 14px; }
    .btn-clear:hover { background: rgba(220,38,38,.06); }

    /* Estado vacío */
    .empty-state {
      text-align: center;
      padding: 52px 24px;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
    }
    .empty-icon { font-size: 48px; }
    .empty-title { font-size: 18px; font-weight: 600; margin: 0; }

    /* Resumen */
    .summary-bar {
      display: flex;
      gap: 24px;
      flex-wrap: wrap;
      padding-bottom: 14px;
      border-bottom: 1px solid var(--sd-border);
      margin-bottom: 14px;
    }
    .summary-item { font-size: 13px; color: var(--sd-muted); }
    .summary-item strong { color: var(--sd-text); font-size: 16px; }

    /* Filtros */
    .filter-bar {
      display: flex;
      gap: 8px;
      align-items: center;
      flex-wrap: wrap;
      margin-bottom: 14px;
    }
    .filter-btn { padding: 5px 12px; font-size: 12px; }
    .filter-btn.active { background: var(--sd-primary); color: white; border-color: transparent; }
    .filter-input {
      margin-left: auto;
      max-width: 220px;
      padding: 6px 10px;
      font-size: 13px;
    }

    /* Lista */
    .history-list { display: flex; flex-direction: column; gap: 0; }

    .history-row {
      display: grid;
      grid-template-columns: 60px 120px 1fr 1fr 120px 110px auto;
      align-items: center;
      gap: 14px;
      padding: 12px 6px;
      border-bottom: 1px solid var(--sd-border);
      transition: background .1s;
    }
    .history-row:last-child { border-bottom: none; }
    .history-row:hover { background: rgba(37,99,235,.03); }

    /* Columna: hora */
    .col-time { display: flex; flex-direction: column; align-items: center; gap: 2px; }
    .col-time .date { font-size: 11px; color: var(--sd-muted); }
    .col-time .time { font-size: 13px; font-weight: 600; }

    /* Columna: vuelo */
    .col-flight { display: flex; flex-direction: column; gap: 3px; }
    .flight-num { font-size: 15px; font-weight: 700; }
    .airline { font-size: 11px; }

    /* Columna: ruta */
    .col-route { display: flex; flex-direction: column; gap: 3px; }
    .route-line { display: flex; align-items: center; gap: 6px; }
    .ap-code { font-size: 15px; font-weight: 700; }
    .route-arrow { color: var(--sd-muted); }
    .airport-names { font-size: 11px; }

    /* Columna: horarios */
    .col-times { display: flex; flex-direction: column; gap: 4px; }
    .time-row { display: flex; align-items: center; gap: 6px; font-size: 12px; }
    .time-row .label { color: var(--sd-muted); width: 42px; flex-shrink: 0; }
    .time-row .t { font-weight: 600; }
    .time-row .t-actual { color: var(--sd-primary); font-size: 11px; }

    /* Columna: estado */
    .col-status { display: flex; flex-direction: column; gap: 4px; align-items: flex-start; }
    .on-time { font-size: 11px; font-weight: 600; color: #15803d; }

    .status-pill {
      display: inline-block; padding: 2px 8px; border-radius: 999px;
      font-size: 10px; font-weight: 700; text-transform: uppercase;
      letter-spacing: .05em; white-space: nowrap;
    }
    .s-active    { background: rgba(22,163,74,.15);   color: #15803d; }
    .s-scheduled { background: rgba(37,99,235,.12);   color: var(--sd-primary); }
    .s-landed    { background: rgba(107,114,128,.12); color: #374151; }
    .s-cancelled { background: rgba(220,38,38,.12);   color: #dc2626; }
    .s-diverted  { background: rgba(217,119,6,.12);   color: #d97706; }
    .s-unknown   { background: rgba(107,114,128,.1);  color: var(--sd-muted); }

    .delay-pill {
      display: inline-block; padding: 2px 7px; border-radius: 6px;
      font-size: 11px; font-weight: 700;
    }
    .d-low    { background: rgba(22,163,74,.12);  color: #15803d; }
    .d-medium { background: rgba(217,119,6,.12);  color: #d97706; }
    .d-high   { background: rgba(220,38,38,.12);  color: #dc2626; }

    /* Columna: búsqueda origen */
    .col-query { }
    .query-chip {
      display: inline-block;
      background: rgba(37,99,235,.08);
      color: var(--sd-primary);
      padding: 2px 8px;
      border-radius: 6px;
      font-size: 11px;
      font-weight: 600;
      white-space: nowrap;
    }

    /* Botón eliminar */
    .btn-remove {
      background: none;
      border: none;
      color: var(--sd-muted);
      font-size: 13px;
      padding: 4px 6px;
      cursor: pointer;
      border-radius: 6px;
      line-height: 1;
    }
    .btn-remove:hover { background: rgba(220,38,38,.1); color: #dc2626; }

    .no-match { text-align: center; padding: 24px; }
  `],
})
export class HistoryPageComponent {
  private historyService = inject(FlightHistoryService);

  entries      = this.historyService.entries;
  activeFilter = signal<string>('all');
  searchText   = '';

  readonly filters = [
    { label: 'Todos',      value: 'all'       },
    { label: 'En vuelo',   value: 'active'    },
    { label: 'Programado', value: 'scheduled' },
    { label: 'Aterrizado', value: 'landed'    },
    { label: 'Cancelado',  value: 'cancelled' },
    { label: 'Con retraso',value: 'delayed'   },
  ];

  filtered(): HistoryEntry[] {
    let list = this.entries();

    // Filtro por estado
    const f = this.activeFilter();
    if (f !== 'all') {
      if (f === 'delayed') {
        list = list.filter(e => this.maxDelay(e) > 0);
      } else {
        list = list.filter(e => e.flight.status === f);
      }
    }

    // Filtro por texto libre
    const txt = this.searchText.trim().toLowerCase();
    if (txt) {
      list = list.filter(e =>
        (e.flight.flightIata  ?? '').toLowerCase().includes(txt) ||
        (e.flight.flightNumber ?? '').toLowerCase().includes(txt) ||
        (e.flight.airlineName  ?? '').toLowerCase().includes(txt) ||
        (e.flight.departureIata ?? '').toLowerCase().includes(txt) ||
        (e.flight.arrivalIata   ?? '').toLowerCase().includes(txt) ||
        (e.flight.departureAirport ?? '').toLowerCase().includes(txt) ||
        (e.flight.arrivalAirport   ?? '').toLowerCase().includes(txt) ||
        (e.searchQuery ?? '').toLowerCase().includes(txt)
      );
    }

    return list;
  }

  remove(index: number): void {
    // El índice en filtered() no corresponde al de entries(); hay que buscar por objeto
    const entry = this.filtered()[index];
    const realIndex = this.entries().indexOf(entry);
    if (realIndex >= 0) this.historyService.remove(realIndex);
  }

  confirmClear(): void {
    if (confirm('¿Borrar todo el historial de consultas?')) {
      this.historyService.clear();
    }
  }

  // ── Estadísticas del resumen ─────────────────────────────────

  countByStatus(status: string): number {
    return this.entries().filter(e => e.flight.status === status).length;
  }

  avgDelay(): string {
    const withDelay = this.entries().filter(e => this.maxDelay(e) > 0);
    if (withDelay.length === 0) return '0';
    const sum = withDelay.reduce((acc, e) => acc + this.maxDelay(e), 0);
    return (sum / withDelay.length).toFixed(0);
  }

  // ── Helpers ──────────────────────────────────────────────────

  maxDelay(e: HistoryEntry): number {
    return Math.max(e.flight.departureDelay ?? 0, e.flight.arrivalDelay ?? 0);
  }

  delayClass(m: number): 'low' | 'medium' | 'high' {
    return m < 15 ? 'low' : m < 45 ? 'medium' : 'high';
  }

  statusLabel(s: string | null): string {
    const map: Record<string, string> = {
      active: 'En vuelo', scheduled: 'Programado', landed: 'Aterrizado',
      cancelled: 'Cancelado', diverted: 'Desviado', unknown: 'Desconocido',
    };
    return map[s ?? 'unknown'] ?? s ?? '—';
  }

  fmtTime(iso: string | null): string {
    if (!iso) return '--:--';
    return new Date(iso).toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit' });
  }
}
