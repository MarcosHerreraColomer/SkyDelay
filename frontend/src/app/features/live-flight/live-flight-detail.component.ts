import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../core/api.service';
import { FlightHistoryService } from '../../core/flight-history.service';
import { LiveFlight, LiveMetar } from '../../core/models';

@Component({
  selector: 'sd-live-flight-detail',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="detail-panel">

      <!-- Cabecera: número + estado -->
      <div class="detail-header">
        <div class="flight-id">
          <span class="flight-number">{{ flight.flightIata ?? flight.flightNumber }}</span>
          <span class="airline">{{ flight.airlineName }}</span>
        </div>
        <span class="status-badge" [class]="'status-' + (flight.status ?? 'unknown')">
          {{ statusLabel(flight.status) }}
        </span>
      </div>

      <!-- Ruta principal -->
      <div class="route-block">
        <div class="endpoint">
          <span class="iata">{{ flight.departureIata }}</span>
          <span class="airport-name">{{ flight.departureAirport }}</span>
          <span class="time sched">{{ formatTime(flight.departureScheduled) }}</span>
          <span *ngIf="flight.departureActual" class="time actual">Real: {{ formatTime(flight.departureActual) }}</span>
          <span *ngIf="flight.departureTerminal" class="detail-chip">Terminal {{ flight.departureTerminal }}</span>
          <span *ngIf="flight.departureGate"     class="detail-chip">Puerta {{ flight.departureGate }}</span>
        </div>

        <div class="route-line">
          <span class="route-arrow">✈</span>
          <div *ngIf="flight.departureDelay != null || flight.arrivalDelay != null" class="delay-summary">
            <ng-container *ngIf="(flight.departureDelay ?? 0) > 0">
              <span class="delay-chip dep" [class]="delayClass(flight.departureDelay!)">
                +{{ flight.departureDelay }} min salida
              </span>
            </ng-container>
            <ng-container *ngIf="(flight.arrivalDelay ?? 0) > 0">
              <span class="delay-chip arr" [class]="delayClass(flight.arrivalDelay!)">
                +{{ flight.arrivalDelay }} min llegada
              </span>
            </ng-container>
          </div>
          <span *ngIf="flight.aircraftIata" class="aircraft-chip">{{ flight.aircraftIata }}
            <span *ngIf="flight.aircraftRegistration" class="reg"> · {{ flight.aircraftRegistration }}</span>
          </span>
        </div>

        <div class="endpoint right">
          <span class="iata">{{ flight.arrivalIata }}</span>
          <span class="airport-name">{{ flight.arrivalAirport }}</span>
          <span class="time sched">{{ formatTime(flight.arrivalScheduled) }}</span>
          <span *ngIf="flight.arrivalEstimated" class="time actual">Est: {{ formatTime(flight.arrivalEstimated) }}</span>
          <span *ngIf="flight.arrivalTerminal" class="detail-chip">Terminal {{ flight.arrivalTerminal }}</span>
          <span *ngIf="flight.arrivalGate"     class="detail-chip">Puerta {{ flight.arrivalGate }}</span>
          <span *ngIf="flight.arrivalBaggage"  class="detail-chip">Recogida {{ flight.arrivalBaggage }}</span>
        </div>
      </div>

      <!-- Posición en vivo (solo si el vuelo está en el aire) -->
      <div *ngIf="flight.liveLatitude != null" class="live-pos card-inner">
        <span class="section-title">📡 Posición en tiempo real</span>
        <div class="live-grid">
          <div class="live-item">
            <span class="label">Latitud</span>
            <span class="value">{{ flight.liveLatitude | number:'1.4-4' }}°</span>
          </div>
          <div class="live-item">
            <span class="label">Longitud</span>
            <span class="value">{{ flight.liveLongitude | number:'1.4-4' }}°</span>
          </div>
          <div class="live-item">
            <span class="label">Altitud</span>
            <span class="value">{{ flight.liveAltitude | number:'1.0-0' }} ft</span>
          </div>
          <div class="live-item">
            <span class="label">Rumbo</span>
            <span class="value">{{ flight.liveDirection | number:'1.0-0' }}°</span>
          </div>
          <div class="live-item">
            <span class="label">Velocidad</span>
            <span class="value">{{ flight.liveSpeedKts | number:'1.0-0' }} kts</span>
          </div>
          <div class="live-item">
            <span class="label">En tierra</span>
            <span class="value">{{ flight.liveIsGround ? 'Sí' : 'No' }}</span>
          </div>
        </div>
      </div>

      <!-- Bloque METAR del aeropuerto de salida -->
      <div class="metar-block card-inner">
        <div class="section-title-row">
          <span class="section-title">🌦 METAR real · {{ flight.departureIata }}</span>
          <button class="btn-refresh secondary small" (click)="loadMetar()" [disabled]="metarLoading()">
            {{ metarLoading() ? 'Cargando…' : '↻ Actualizar' }}
          </button>
        </div>

        <ng-container *ngIf="metar() as m; else metarPlaceholder">
          <!-- Raw METAR -->
          <code class="raw-metar">{{ m.rawMetar }}</code>

          <!-- Grid de datos decodificados -->
          <div class="metar-grid">
            <div class="metar-item">
              <span class="label">🌡 Temperatura</span>
              <span class="value">{{ m.tempCelsius != null ? (m.tempCelsius + ' °C') : '—' }}</span>
            </div>
            <div class="metar-item">
              <span class="label">💧 Punto de rocío</span>
              <span class="value">{{ m.dewpointCelsius != null ? (m.dewpointCelsius + ' °C') : '—' }}</span>
            </div>
            <div class="metar-item">
              <span class="label">🌬 Viento</span>
              <span class="value">
                {{ m.windDirection ?? '—' }}° / {{ m.windSpeedKts ?? '—' }} kts
                <span *ngIf="m.windGustKts"> (ráfagas {{ m.windGustKts }} kts)</span>
              </span>
            </div>
            <div class="metar-item">
              <span class="label">👁 Visibilidad</span>
              <span class="value">{{ m.visibilityMiles ? (m.visibilityMiles + ' mi') : '—' }}</span>
            </div>
            <div class="metar-item">
              <span class="label">📊 QNH</span>
              <span class="value">{{ m.qnhHpa != null ? (m.qnhHpa + ' hPa') : '—' }}</span>
            </div>
            <div class="metar-item">
              <span class="label">☁ Cielo</span>
              <span class="value">{{ m.skyCover ?? '—' }}</span>
            </div>
            <ng-container *ngIf="m.cloudLayer1Coverage">
              <div class="metar-item">
                <span class="label">Capa 1</span>
                <span class="value">{{ m.cloudLayer1Coverage }} {{ m.cloudLayer1BaseFt != null ? ('@ ' + m.cloudLayer1BaseFt + ' ft') : '' }}</span>
              </div>
            </ng-container>
            <ng-container *ngIf="m.cloudLayer2Coverage">
              <div class="metar-item">
                <span class="label">Capa 2</span>
                <span class="value">{{ m.cloudLayer2Coverage }} {{ m.cloudLayer2BaseFt != null ? ('@ ' + m.cloudLayer2BaseFt + ' ft') : '' }}</span>
              </div>
            </ng-container>
            <ng-container *ngIf="m.cloudLayer3Coverage">
              <div class="metar-item">
                <span class="label">Capa 3</span>
                <span class="value">{{ m.cloudLayer3Coverage }} {{ m.cloudLayer3BaseFt != null ? ('@ ' + m.cloudLayer3BaseFt + ' ft') : '' }}</span>
              </div>
            </ng-container>
            <div class="metar-item" *ngIf="m.presentWeather">
              <span class="label">⛈ Tiempo presente</span>
              <span class="value">{{ m.presentWeather }}</span>
            </div>
            <div class="metar-item" *ngIf="m.observationTime">
              <span class="label">🕐 Observación</span>
              <span class="value">{{ m.observationTime | date:'HH:mm' }} UTC</span>
            </div>
          </div>
        </ng-container>

        <ng-template #metarPlaceholder>
          <p *ngIf="!metarLoading() && !metarError()" class="muted small">Haz clic en "Actualizar" para cargar el METAR en tiempo real.</p>
          <p *ngIf="metarError()" class="error small">{{ metarError() }}</p>
        </ng-template>
      </div>

    </div>
  `,
  styles: [`
    .detail-panel {
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }

    /* Cabecera */
    .detail-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .flight-id { display: flex; align-items: baseline; gap: 10px; }
    .flight-number { font-size: 22px; font-weight: 700; }
    .airline { color: var(--sd-muted); font-size: 14px; }

    /* Badge de estado */
    .status-badge {
      padding: 4px 12px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: .04em;
    }
    .status-active    { background: rgba(22,163,74,.15);   color: #15803d; }
    .status-scheduled { background: rgba(37,99,235,.12);   color: var(--sd-primary); }
    .status-landed    { background: rgba(107,114,128,.12); color: #374151; }
    .status-cancelled { background: rgba(220,38,38,.12);   color: #dc2626; }
    .status-diverted  { background: rgba(217,119,6,.12);   color: #d97706; }
    .status-unknown   { background: rgba(107,114,128,.1);  color: var(--sd-muted); }

    /* Ruta */
    .route-block {
      display: grid;
      grid-template-columns: 1fr auto 1fr;
      gap: 12px;
      align-items: start;
    }
    .endpoint { display: flex; flex-direction: column; gap: 4px; }
    .endpoint.right { align-items: flex-end; text-align: right; }
    .iata { font-size: 28px; font-weight: 700; line-height: 1; }
    .airport-name { font-size: 12px; color: var(--sd-muted); }
    .time { font-size: 13px; }
    .time.sched { font-weight: 600; }
    .time.actual { color: var(--sd-primary); font-size: 12px; }
    .detail-chip {
      display: inline-block;
      background: rgba(37,99,235,.08);
      color: var(--sd-primary);
      border-radius: 6px;
      padding: 2px 8px;
      font-size: 11px;
      font-weight: 600;
      width: fit-content;
    }
    .route-line {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 6px;
      padding-top: 4px;
    }
    .route-arrow { font-size: 20px; color: var(--sd-muted); }
    .delay-chip {
      font-size: 11px;
      font-weight: 700;
      padding: 3px 8px;
      border-radius: 6px;
    }
    .delay-chip.low    { background: rgba(22,163,74,.12);  color: #15803d; }
    .delay-chip.medium { background: rgba(217,119,6,.12);  color: #d97706; }
    .delay-chip.high   { background: rgba(220,38,38,.12);  color: #dc2626; }
    .aircraft-chip {
      font-size: 11px;
      color: var(--sd-muted);
      background: rgba(107,114,128,.1);
      padding: 2px 8px;
      border-radius: 6px;
    }
    .reg { font-size: 10px; }

    /* Card interna */
    .card-inner {
      background: rgba(37,99,235,.03);
      border: 1px solid var(--sd-border);
      border-radius: 10px;
      padding: 14px 16px;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    .section-title { font-size: 13px; font-weight: 700; color: var(--sd-text); }
    .section-title-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .small { font-size: 12px; }
    button.small { padding: 5px 10px; font-size: 12px; }

    /* Grid posición en vivo */
    .live-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 8px;
    }
    .live-item { display: flex; flex-direction: column; gap: 2px; }

    /* METAR */
    .raw-metar {
      display: block;
      background: #1e293b;
      color: #94d2bd;
      font-family: 'Courier New', monospace;
      font-size: 12px;
      padding: 10px 14px;
      border-radius: 8px;
      white-space: pre-wrap;
      word-break: break-all;
    }
    .metar-grid {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: 8px;
    }
    .metar-item { display: flex; flex-direction: column; gap: 2px; }
    .label { font-size: 11px; color: var(--sd-muted); font-weight: 500; }
    .value { font-size: 13px; font-weight: 600; }

    .error { color: var(--sd-high); }
  `],
})
export class LiveFlightDetailComponent implements OnInit {
  @Input() flight!: LiveFlight;
  @Input() searchQuery = '';

  private api     = inject(ApiService);
  private history = inject(FlightHistoryService);

  metar        = signal<LiveMetar | null>(null);
  metarLoading = signal(false);
  metarError   = signal<string | null>(null);

  ngOnInit() {
    // Registrar en historial al abrir el detalle
    this.history.add(this.flight, this.searchQuery);
    // Cargar METAR automáticamente
    this.loadMetar();
  }

  loadMetar() {
    const icao = this.flight.departureIata;
    if (!icao) return;

    this.metarLoading.set(true);
    this.metarError.set(null);

    // El backend acepta IATA (3 letras) y convierte a ICAO automáticamente
    this.api.getMetar(icao).subscribe({
      next: m => {
        this.metar.set(m);
        this.metarLoading.set(false);
      },
      error: e => {
        this.metarError.set(
          e.status === 404
            ? `No hay datos METAR disponibles para ${icao}.`
            : `Error al cargar METAR: ${e.statusText ?? e.message}`
        );
        this.metarLoading.set(false);
      },
    });
  }

  statusLabel(status: string | null): string {
    const map: Record<string, string> = {
      active:    'En vuelo',
      scheduled: 'Programado',
      landed:    'Aterrizado',
      cancelled: 'Cancelado',
      diverted:  'Desviado',
      unknown:   'Desconocido',
    };
    return map[status ?? 'unknown'] ?? status ?? '—';
  }

  formatTime(iso: string | null): string {
    if (!iso) return '—';
    return new Date(iso).toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Madrid' });
  }

  delayClass(min: number): 'low' | 'medium' | 'high' {
    if (min < 15) return 'low';
    if (min < 45) return 'medium';
    return 'high';
  }
}
