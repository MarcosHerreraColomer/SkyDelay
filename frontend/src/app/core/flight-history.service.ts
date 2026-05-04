import { Injectable, signal } from '@angular/core';
import { LiveFlight } from './models';

export interface HistoryEntry {
  flight: LiveFlight;
  consultedAt: string;   // ISO 8601
  searchQuery: string;   // lo que el usuario buscó (ej. "IB3456", "MAD→BCN")
}

const STORAGE_KEY = 'skydelay_flight_history';
const MAX_ENTRIES  = 50;

@Injectable({ providedIn: 'root' })
export class FlightHistoryService {

  private _entries = signal<HistoryEntry[]>(this.load());

  /** Lista de vuelos consultados, el más reciente primero. */
  readonly entries = this._entries.asReadonly();

  /** Registra un vuelo cuando el usuario abre su panel de detalle. */
  add(flight: LiveFlight, searchQuery: string): void {
    const current = this._entries();

    // Evitar duplicados exactos en los últimos 5 minutos del mismo vuelo
    const fiveMinAgo = new Date(Date.now() - 5 * 60 * 1000).toISOString();
    const isDuplicate = current.some(
      e => e.flight.flightIata === flight.flightIata
        && e.consultedAt > fiveMinAgo
    );
    if (isDuplicate) return;

    const entry: HistoryEntry = {
      flight,
      consultedAt: new Date().toISOString(),
      searchQuery,
    };

    const updated = [entry, ...current].slice(0, MAX_ENTRIES);
    this._entries.set(updated);
    this.save(updated);
  }

  /** Elimina una entrada por índice. */
  remove(index: number): void {
    const updated = this._entries().filter((_, i) => i !== index);
    this._entries.set(updated);
    this.save(updated);
  }

  /** Borra todo el historial. */
  clear(): void {
    this._entries.set([]);
    localStorage.removeItem(STORAGE_KEY);
  }

  // ── Persistencia ────────────────────────────────────────────

  private load(): HistoryEntry[] {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as HistoryEntry[]) : [];
    } catch {
      return [];
    }
  }

  private save(entries: HistoryEntry[]): void {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
    } catch {
      // cuota excedida — ignorar
    }
  }
}
