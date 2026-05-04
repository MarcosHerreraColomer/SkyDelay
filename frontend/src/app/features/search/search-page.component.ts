import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { LiveFlight } from '../../core/models';
import { LiveFlightDetailComponent } from '../live-flight/live-flight-detail.component';

type LiveSearchMode = 'flightNumber' | 'route' | 'airline';

@Component({
  selector: 'sd-search-page',
  standalone: true,
  imports: [CommonModule, FormsModule, LiveFlightDetailComponent],
  template: `
    <section class="hero">
      <h1>Consulta vuelos en tiempo real</h1>
      <p class="muted">Busca por numero de vuelo, ruta o aerolinea y consulta el estado real con datos METAR.</p>

      <div class="card search-card">

        <!-- Cabecera En vivo -->
        <div class="live-header">
          <span class="live-label">🛫 En vivo</span>
          <span class="live-dot"></span>
        </div>

        <!-- Sub-pestanas -->
        <div class="subtabs">
          <button [class.active]="mode() === 'flightNumber'" (click)="setMode('flightNumber')" class="secondary">
            Numero de vuelo
          </button>
          <button [class.active]="mode() === 'route'" (click)="setMode('route')" class="secondary">
            Ruta
          </button>
          <button [class.active]="mode() === 'airline'" (click)="setMode('airline')" class="secondary">
            Aerolinea
          </button>
        </div>

        <!-- Aviso API no configurada -->
        <div *ngIf="!liveConfigured()" class="api-warning">
          <span>warning</span>
          <div>
            <strong>AviationStack no configurado.</strong>
            Añade tu API key en <code>application.yml</code> bajo
            <code>skydelay.external-apis.aviation-stack.access-key</code>.
            <a href="https://aviationstack.com/signup/free" target="_blank">Obtener key gratuita</a>
          </div>
        </div>

        <!-- Busqueda por numero de vuelo -->
        <div *ngIf="mode() === 'flightNumber'" class="row form-row">
          <input [(ngModel)]="liveFlightIata"
                 placeholder="Ej: IB3456, VY1234..."
                 style="text-transform:uppercase;flex:1"
                 (keydown.enter)="search()" />
          <select [(ngModel)]="liveStatus" style="min-width:150px">
            <option value="">Todos los estados</option>
            <option value="scheduled">Programado</option>
            <option value="active">En vuelo</option>
            <option value="landed">Aterrizado</option>
            <option value="cancelled">Cancelado</option>
          </select>
          <button (click)="search()" [disabled]="!liveFlightIata || loading()">
            {{ loading() ? 'Buscando...' : 'Buscar' }}
          </button>
        </div>

        <!-- Busqueda por ruta -->
        <div *ngIf="mode() === 'route'" class="row form-row">
          <input [(ngModel)]="liveDepIata"
                 placeholder="Origen (ej: MAD)"
                 style="text-transform:uppercase;max-width:130px"
                 (keydown.enter)="search()" />
          <span class="sep">to</span>
          <input [(ngModel)]="liveArrIata"
                 placeholder="Destino (ej: BCN)"
                 style="text-transform:uppercase;max-width:130px"
                 (keydown.enter)="search()" />
          <select [(ngModel)]="liveStatus" style="min-width:150px">
            <option value="">Todos los estados</option>
            <option value="scheduled">Programado</option>
            <option value="active">En vuelo</option>
            <option value="landed">Aterrizado</option>
            <option value="cancelled">Cancelado</option>
          </select>
          <button (click)="search()" [disabled]="!liveDepIata || loading()">
            {{ loading() ? 'Buscando...' : 'Buscar' }}
          </button>
        </div>

        <!-- Busqueda por aerolinea -->
        <div *ngIf="mode() === 'airline'" class="row form-row">
          <input [(ngModel)]="liveAirlineIata"
                 placeholder="Codigo IATA (ej: IB, VY, FR)"
                 style="text-transform:uppercase;max-width:180px"
                 (keydown.enter)="search()" />
          <select [(ngModel)]="liveStatus" style="min-width:150px">
            <option value="">Todos los estados</option>
            <option value="scheduled">Programado</option>
            <option value="active">En vuelo</option>
            <option value="landed">Aterrizado</option>
            <option value="cancelled">Cancelado</option>
          </select>
          <button (click)="search()" [disabled]="!liveAirlineIata || loading()">
            {{ loading() ? 'Buscando...' : 'Buscar' }}
          </button>
        </div>

      </div>
    </section>

    <!-- Resultados -->
    <section *ngIf="results().length > 0" class="card mt">
      <div class="results-header">
        <h2>{{ results().length }} vuelo(s) encontrado(s)</h2>
        <span class="live-badge">LIVE</span>
      </div>

      <div class="live-list">
        <div *ngFor="let f of results(); let i = index"
             class="live-row"
             [class.expanded]="expanded() === i">

          <div class="live-row-summary" (click)="toggle(i)">

            <div class="col-flight">
              <span class="flight-num">{{ f.flightIata ?? f.flightNumber }}</span>
              <span class="airline-name">{{ f.airlineName }}</span>
            </div>

            <div class="col-route">
              <span class="ap">{{ f.departureIata }}</span>
              <span class="arrow">to</span>
              <span class="ap">{{ f.arrivalIata }}</span>
            </div>

            <div class="col-times">
              <span class="t-dep">{{ fmtTime(f.departureScheduled) }}</span>
              <span class="t-arr muted">{{ fmtTime(f.arrivalScheduled) }}</span>
            </div>

            <div class="col-status">
              <span [class]="'status-pill s-' + (f.status ?? 'unknown')">{{ statusLabel(f.status) }}</span>
              <span *ngIf="maxDelay(f) > 0" [class]="'delay-pill d-' + delayClass(maxDelay(f))">
                +{{ maxDelay(f) }} min
              </span>
            </div>

            <span class="chevron">{{ expanded() === i ? 'v' : '>' }}</span>
          </div>

          <div *ngIf="expanded() === i" class="live-row-detail">
            <sd-live-flight-detail [flight]="f" [searchQuery]="currentQuery()" />
          </div>

        </div>
      </div>
    </section>

    <p *ngIf="searched() && !loading() && results().length === 0" class="empty-msg muted">
      No se encontraron vuelos. Prueba con otro criterio o estado.
    </p>

    <p *ngIf="error()" class="error-msg">{{ error() }}</p>
  `,
  styles: [`
    .hero { text-align: center; padding: 40px 0 28px; }
    .hero h1 { font-size: 30px; margin: 0 0 8px; }
    .hero .muted { margin: 0 0 28px; font-size: 15px; }

    .search-card { max-width: 820px; margin: 0 auto; text-align: left; display: flex; flex-direction: column; gap: 14px; }

    .live-header {
      display: flex;
      align-items: center;
      gap: 8px;
      padding-bottom: 12px;
      border-bottom: 1px solid var(--sd-border);
    }
    .live-label { font-size: 15px; font-weight: 700; color: var(--sd-text); }
    .live-dot {
      width: 9px; height: 9px;
      background: #22c55e;
      border-radius: 50%;
      animation: pulse 1.4s ease-in-out infinite;
    }
    @keyframes pulse {
      0%, 100% { opacity: 1; transform: scale(1); }
      50%       { opacity: .4; transform: scale(.75); }
    }

    .subtabs { display: flex; gap: 8px; flex-wrap: wrap; }
    .subtabs button { padding: 8px 16px; font-size: 13px; }
    .subtabs button.active { background: var(--sd-primary); color: white; border-color: transparent; }

    .form-row { gap: 10px; flex-wrap: wrap; align-items: center; }
    .form-row input { min-width: 100px; }
    .sep { color: var(--sd-muted); font-size: 15px; }

    .api-warning {
      display: flex; gap: 10px; align-items: flex-start;
      background: rgba(217,119,6,.08); border: 1px solid rgba(217,119,6,.3);
      border-radius: 10px; padding: 12px 14px; font-size: 13px;
    }
    .api-warning code { background: rgba(0,0,0,.06); padding: 1px 5px; border-radius: 4px; font-size: 12px; }

    /* Resultados */
    .mt { margin-top: 24px; }
    .results-header { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; }
    .results-header h2 { margin: 0; font-size: 17px; }
    .live-badge {
      font-size: 10px; font-weight: 800; letter-spacing: .1em;
      background: rgba(220,38,38,.12); color: #dc2626;
      padding: 3px 9px; border-radius: 999px;
    }

    .live-list { display: flex; flex-direction: column; gap: 6px; }

    .live-row { border: 1px solid var(--sd-border); border-radius: 10px; overflow: hidden; transition: border-color .15s; }
    .live-row:hover { border-color: rgba(37,99,235,.35); }
    .live-row.expanded { border-color: var(--sd-primary); }

    .live-row-summary {
      display: grid;
      grid-template-columns: 1.4fr 1.1fr 1fr 1fr auto;
      align-items: center;
      gap: 14px;
      padding: 13px 18px;
      cursor: pointer;
      background: white;
    }
    .live-row-summary:hover { background: rgba(37,99,235,.025); }

    .col-flight { display: flex; flex-direction: column; gap: 3px; }
    .flight-num { font-size: 15px; font-weight: 700; }
    .airline-name { font-size: 11px; color: var(--sd-muted); }

    .col-route { display: flex; align-items: center; gap: 7px; }
    .ap { font-size: 17px; font-weight: 700; }
    .arrow { color: var(--sd-muted); font-size: 13px; }

    .col-times { display: flex; flex-direction: column; gap: 3px; }
    .t-dep { font-size: 14px; font-weight: 600; }
    .t-arr { font-size: 12px; }

    .col-status { display: flex; flex-direction: column; gap: 4px; }

    .status-pill {
      display: inline-block; padding: 2px 9px; border-radius: 999px;
      font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: .05em; width: fit-content;
    }
    .s-active    { background: rgba(22,163,74,.15);   color: #15803d; }
    .s-scheduled { background: rgba(37,99,235,.12);   color: var(--sd-primary); }
    .s-landed    { background: rgba(107,114,128,.12); color: #374151; }
    .s-cancelled { background: rgba(220,38,38,.12);   color: #dc2626; }
    .s-diverted  { background: rgba(217,119,6,.12);   color: #d97706; }
    .s-unknown   { background: rgba(107,114,128,.1);  color: var(--sd-muted); }

    .delay-pill {
      display: inline-block; padding: 2px 8px; border-radius: 6px;
      font-size: 11px; font-weight: 700; width: fit-content;
    }
    .d-low    { background: rgba(22,163,74,.12);  color: #15803d; }
    .d-medium { background: rgba(217,119,6,.12);  color: #d97706; }
    .d-high   { background: rgba(220,38,38,.12);  color: #dc2626; }

    .chevron { color: var(--sd-muted); font-size: 13px; font-weight: 700; justify-self: center; }

    .live-row-detail { border-top: 1px solid var(--sd-border); padding: 18px; background: #fafbff; }

    .empty-msg { text-align: center; margin-top: 32px; font-size: 15px; }
    .error-msg { color: var(--sd-high); text-align: center; margin-top: 16px; }
  `],
})
export class SearchPageComponent implements OnInit {
  private api = inject(ApiService);

  mode    = signal<LiveSearchMode>('flightNumber');
  loading = signal(false);
  searched = signal(false);
  results  = signal<LiveFlight[]>([]);
  expanded = signal<number | null>(null);
  error    = signal<string | null>(null);
  liveConfigured = signal(false);
  currentQuery   = signal('');

  liveFlightIata  = '';
  liveDepIata     = '';
  liveArrIata     = '';
  liveAirlineIata = '';
  liveStatus      = '';

  ngOnInit() {
    this.api.getLiveFlightStatus().subscribe({
      next:  s => this.liveConfigured.set(s.configured),
      error: () => this.liveConfigured.set(false),
    });
  }

  setMode(m: LiveSearchMode) {
    this.mode.set(m);
    this.results.set([]);
    this.searched.set(false);
    this.expanded.set(null);
    this.error.set(null);
  }

  search() {
    this.error.set(null);
    this.loading.set(true);
    this.results.set([]);
    this.expanded.set(null);
    this.searched.set(false);

    let obs$;
    let query = '';

    switch (this.mode()) {
      case 'flightNumber':
        query = this.liveFlightIata.trim().toUpperCase();
        obs$ = this.api.searchLiveFlightsByNumber(query, this.liveStatus || undefined);
        break;
      case 'route':
        query = `${this.liveDepIata.trim().toUpperCase()} a ${this.liveArrIata.trim().toUpperCase()}`;
        obs$ = this.api.searchLiveFlightsByRoute(
          this.liveDepIata.trim().toUpperCase(),
          this.liveArrIata.trim().toUpperCase(),
          this.liveStatus || undefined
        );
        break;
      case 'airline':
        query = `Aerolinea ${this.liveAirlineIata.trim().toUpperCase()}`;
        obs$ = this.api.searchLiveFlightsByAirline(this.liveAirlineIata.trim().toUpperCase(), this.liveStatus || undefined);
        break;
    }

    this.currentQuery.set(query);

    obs$.subscribe({
      next: r => {
        this.results.set(r);
        this.loading.set(false);
        this.searched.set(true);
      },
      error: e => {
        this.error.set(e.error?.error ?? e.message ?? 'Error al consultar');
        this.loading.set(false);
        this.searched.set(true);
      },
    });
  }

  toggle(i: number) {
    this.expanded.set(this.expanded() === i ? null : i);
  }

  maxDelay(f: LiveFlight): number {
    return Math.max(f.departureDelay ?? 0, f.arrivalDelay ?? 0);
  }

  delayClass(m: number): 'low' | 'medium' | 'high' {
    return m < 15 ? 'low' : m < 45 ? 'medium' : 'high';
  }

  statusLabel(s: string | null): string {
    const map: Record<string, string> = {
      active: 'En vuelo', scheduled: 'Programado', landed: 'Aterrizado',
      cancelled: 'Cancelado', diverted: 'Desviado', unknown: 'Desconocido',
    };
    return map[s ?? 'unknown'] ?? s ?? 'Desconocido';
  }

  fmtTime(iso: string | null): string {
    if (!iso) return '--:--';
    return new Date(iso).toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit' });
  }
}
