import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet, RouterLinkActive } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FlightHistoryService } from './core/flight-history.service';

@Component({
  selector: 'sd-app',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CommonModule],
  template: `
    <header class="topbar">
      <div class="container topbar-inner">
        <a routerLink="/" class="logo">✈️ <strong>SkyDelay</strong></a>
        <nav>
          <a routerLink="/"
             routerLinkActive="active"
             [routerLinkActiveOptions]="{ exact: true }">
            Búsqueda
          </a>
          <a routerLink="/historial" routerLinkActive="active" class="nav-history">
            Historial
            <span *ngIf="historyCount() > 0" class="history-count">{{ historyCount() }}</span>
          </a>
          <a routerLink="/admin" routerLinkActive="active">Admin</a>
        </nav>
      </div>
    </header>

    <main class="container">
      <router-outlet />
    </main>

    <footer class="container muted">
      <p>SkyDelay · TFG · Predicción de retrasos con regresión logística</p>
    </footer>
  `,
  styles: [`
    .topbar { background: white; border-bottom: 1px solid var(--sd-border); position: sticky; top: 0; z-index: 100; }
    .topbar-inner { display: flex; justify-content: space-between; align-items: center; padding: 14px 24px; }
    .logo { font-size: 18px; color: var(--sd-text); font-weight: 600; }

    nav { display: flex; align-items: center; gap: 4px; }
    nav a {
      padding: 6px 12px;
      border-radius: 8px;
      color: var(--sd-muted);
      font-weight: 500;
      font-size: 14px;
      transition: background .15s, color .15s;
    }
    nav a:hover { background: rgba(37,99,235,.07); color: var(--sd-text); text-decoration: none; }
    nav a.active { color: var(--sd-primary); background: rgba(37,99,235,.08); }

    .nav-history { position: relative; }
    .history-count {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 18px;
      height: 18px;
      padding: 0 5px;
      background: var(--sd-primary);
      color: white;
      border-radius: 999px;
      font-size: 10px;
      font-weight: 700;
      margin-left: 5px;
      vertical-align: middle;
    }

    footer { padding: 32px 24px; text-align: center; font-size: 13px; }
  `],
})
export class AppComponent {
  private history = inject(FlightHistoryService);
  historyCount = () => this.history.entries().length;
}
