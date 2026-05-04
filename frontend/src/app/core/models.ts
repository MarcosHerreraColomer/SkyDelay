export interface Airport {
  iata: string;
  icao: string;
  name: string;
  city: string;
  country: string;
  latitude: number;
  longitude: number;
}

export interface Flight {
  id: number;
  flightNumber: string;
  airlineIata: string;
  airlineName: string;
  origin: Airport;
  destination: Airport;
  scheduledDeparture: string;
  scheduledArrival: string;
  actualDeparture?: string | null;
  delayMinutes?: number | null;
}

export interface Contribution {
  feature: string;
  value: number;
  weight: number;
  contribution: number;
}

export interface Prediction {
  probability: number;
  riskLabel: 'low' | 'medium' | 'high';
  explanation: Contribution[];
  modelVersion: number;
  computedAt: string;
}

export interface FlightDetail {
  flight: Flight;
  prediction: Prediction | null;
}

export interface ModelVersionDto {
  modelVersionId: number;
  version: number;
  trainingSamples: number;
  accuracy: number;
  auc: number;
  brierScore: number;
  active: boolean;
  trainedAt: string;
}

export type TrainingState = 'idle' | 'running' | 'completed' | 'error';

export interface TrainingProgressDto {
  state: TrainingState;
  progress: number;        // [0,1]
  stage: string;
  message: string;
  result: ModelVersionDto | null;
  error: string | null;
  startedAt: string | null;
}

// ─── Vuelos en tiempo real (AviationStack) ────────────────────────────────────

export type FlightStatus = 'scheduled' | 'active' | 'landed' | 'cancelled' | 'diverted' | 'unknown';

export interface LiveFlight {
  flightIata: string | null;
  flightIcao: string | null;
  flightNumber: string | null;
  flightDate: string | null;
  status: FlightStatus | null;

  // Aerolínea
  airlineName: string | null;
  airlineIata: string | null;

  // Origen
  departureAirport: string | null;
  departureIata: string | null;
  departureIcao: string | null;
  departureScheduled: string | null;
  departureEstimated: string | null;
  departureActual: string | null;
  departureTerminal: string | null;
  departureGate: string | null;
  departureDelay: number | null;   // minutos

  // Destino
  arrivalAirport: string | null;
  arrivalIata: string | null;
  arrivalIcao: string | null;
  arrivalScheduled: string | null;
  arrivalEstimated: string | null;
  arrivalActual: string | null;
  arrivalTerminal: string | null;
  arrivalGate: string | null;
  arrivalBaggage: string | null;
  arrivalDelay: number | null;     // minutos

  // Aeronave
  aircraftRegistration: string | null;
  aircraftIata: string | null;

  // Posición en vivo (si el vuelo está activo)
  liveLatitude: number | null;
  liveLongitude: number | null;
  liveAltitude: number | null;
  liveDirection: number | null;
  liveSpeedKts: number | null;
  liveIsGround: boolean | null;
}

export interface LiveFlightStatusResponse {
  configured: boolean;
  provider: string;
  docs: string;
}

// ─── METAR en tiempo real (aviationweather.gov) ───────────────────────────────

export interface LiveMetar {
  icaoId: string;
  iataId: string | null;
  stationName: string | null;
  rawMetar: string | null;
  observationTime: string | null;  // ISO 8601

  tempCelsius: number | null;
  dewpointCelsius: number | null;
  windDirection: string | null;    // grados o "VRB"
  windSpeedKts: number | null;
  windGustKts: number | null;
  visibilityMiles: string | null;
  altimeterInHg: number | null;
  qnhHpa: number | null;
  skyCover: string | null;
  presentWeather: string | null;

  cloudLayer1Coverage: string | null;
  cloudLayer1BaseFt: number | null;
  cloudLayer2Coverage: string | null;
  cloudLayer2BaseFt: number | null;
  cloudLayer3Coverage: string | null;
  cloudLayer3BaseFt: number | null;

  latitude: number | null;
  longitude: number | null;
  elevationM: number | null;
}
