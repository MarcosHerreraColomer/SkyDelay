import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { Flight } from '../../core/models';

@Component({
  selector: 'sd-airport-view',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <a routerLink="/" class="back">← Volver</a>

    <header class="head">
      <h1>Salidas de <strong>{{ iata }}</strong></h1>
      <p class="muted">Vuelos del día. Pulsa una fila para ver la predicción.</p>
    </header>

    <section class="card">
      <table class="flights" *ngIf="flights().length > 0; else empty">
        <thead>
          <tr>
            <th>Hora</th>
            <th>Vuelo</th>
            <th>Aerolínea</th>
            <th>Destino</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody>
          <tr *ngFor="let f of flights()" (click)="open(f)">
            <td>{{ f.scheduledDeparture | date:'HH:mm' }}</td>
            <td><strong>{{ f.flightNumber }}</strong></td>
            <td>{{ f.airlineName }}</td>
            <td>{{ f.destination.iata }} <span class="muted">— {{ f.destination.city }}</span></td>
            <td>
              <span *ngIf="f.delayMinutes != null" [class]="'badge ' + delayClass(f.delayMinutes)">
                {{ f.delayMinutes }} min
              </span>
              <span *ngIf="f.delayMinutes == null" class="muted">Programado</span>
            </td>
          </tr>
        </tbody>
      </table>
      <ng-template #empty>
        <p class="muted">No hay vuelos hoy para este aeropuerto.</p>
      </ng-template>
    </section>
  `,
  styles: [`
    .back { display: inline-block; margin-bottom: 12px; }
    .head { margin-bottom: 16px; }
    h1 { margin: 0 0 4px; font-size: 24px; }
  `],
})
export class AirportViewComponent implements OnInit {
  @Input() iata!: string;
  private api = inject(ApiService);
  private router = inject(Router);
  flights = signal<Flight[]>([]);

  ngOnInit() {
    this.api.getDeparturesByAirport(this.iata.toUpperCase()).subscribe(r => this.flights.set(r));
  }

  open(f: Flight) { this.router.navigate(['/flight', f.id]); }

  delayClass(m: number): 'low' | 'medium' | 'high' {
    if (m < 15) return 'low';
    if (m < 45) return 'medium';
    return 'high';
  }
}
