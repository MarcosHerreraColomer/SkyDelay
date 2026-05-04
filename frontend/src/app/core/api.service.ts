import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Airport, Flight, FlightDetail,
  LiveFlight, LiveFlightStatusResponse, LiveMetar,
  ModelVersionDto, TrainingProgressDto
} from './models';

const API = 'http://localhost:8080/api';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // Aeropuertos
  searchAirports(query: string): Observable<Airport[]> {
    return this.http.get<Airport[]>(`${API}/airports`, { params: new HttpParams().set('query', query) });
  }

  // Vuelos internos (BD local)
  searchFlightsByNumber(flightNumber: string, date?: string): Observable<Flight[]> {
    let params = new HttpParams().set('flightNumber', flightNumber);
    if (date) params = params.set('date', date);
    return this.http.get<Flight[]>(`${API}/flights/search`, { params });
  }

  getDeparturesByAirport(iata: string, from?: string, to?: string): Observable<Flight[]> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to)   params = params.set('to', to);
    return this.http.get<Flight[]>(`${API}/flights/by-airport/${iata}`, { params });
  }

  getFlightDetail(id: number): Observable<FlightDetail> {
    return this.http.get<FlightDetail>(`${API}/flights/${id}`);
  }

  // Vuelos en tiempo real - AviationStack
  getLiveFlightStatus(): Observable<LiveFlightStatusResponse> {
    return this.http.get<LiveFlightStatusResponse>(`${API}/flights/live/status`);
  }

  searchLiveFlightsByNumber(flightIata: string, status?: string): Observable<LiveFlight[]> {
    let params = new HttpParams().set('flightIata', flightIata.replace(/\s/g, '').toUpperCase());
    if (status) params = params.set('status', status);
    return this.http.get<LiveFlight[]>(`${API}/flights/live`, { params });
  }

  searchLiveFlightsByRoute(depIata: string, arrIata: string, status?: string): Observable<LiveFlight[]> {
    let params = new HttpParams().set('depIata', depIata.toUpperCase()).set('arrIata', arrIata.toUpperCase());
    if (status) params = params.set('status', status);
    return this.http.get<LiveFlight[]>(`${API}/flights/live`, { params });
  }

  searchLiveFlightsByAirline(airlineIata: string, status?: string): Observable<LiveFlight[]> {
    let params = new HttpParams().set('airlineIata', airlineIata.toUpperCase());
    if (status) params = params.set('status', status);
    return this.http.get<LiveFlight[]>(`${API}/flights/live`, { params });
  }

  // METAR en tiempo real - aviationweather.gov (sin key)
  getMetar(icaoOrIata: string): Observable<LiveMetar> {
    return this.http.get<LiveMetar>(`${API}/weather/${icaoOrIata.toUpperCase()}/metar`);
  }

  getMetarBatch(icaoCodes: string[]): Observable<LiveMetar[]> {
    const params = new HttpParams().set('icaos', icaoCodes.join(','));
    return this.http.get<LiveMetar[]>(`${API}/weather/metar/batch`, { params });
  }

  // Admin - requieren X-Admin-Key
  train(adminKey: string): Observable<TrainingProgressDto> {
    return this.http.post<TrainingProgressDto>(`${API}/admin/train`, {}, { headers: this.adminHeaders(adminKey) });
  }

  getTrainingProgress(adminKey: string): Observable<TrainingProgressDto> {
    return this.http.get<TrainingProgressDto>(`${API}/admin/train/progress`, { headers: this.adminHeaders(adminKey) });
  }

  listModels(adminKey: string): Observable<ModelVersionDto[]> {
    return this.http.get<ModelVersionDto[]>(`${API}/admin/models`, { headers: this.adminHeaders(adminKey) });
  }

  activateModel(adminKey: string, id: number): Observable<void> {
    return this.http.post<void>(`${API}/admin/models/${id}/activate`, {}, { headers: this.adminHeaders(adminKey) });
  }

  private adminHeaders(adminKey: string): HttpHeaders {
    return new HttpHeaders({ 'X-Admin-Key': adminKey });
  }
}
