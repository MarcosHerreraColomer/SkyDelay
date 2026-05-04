# SkyDelay

Predicción de retraso de vuelos con regresión logística, integrada en el backend Java.

## Stack

- Backend: Java 21 + Spring Boot 3.3 + JPA + Flyway
- BD: MySQL 8 (Docker)
- ML: regresión logística propia (gradiente descendente con regularización L2)
- Frontend: Angular 18 (standalone components) + TypeScript + SCSS

## Estructura

```
SkyDelay/
├── docker-compose.yml          # MySQL local
├── backend/                    # Spring Boot
│   ├── pom.xml
│   └── src/main/java/com/skydelay/
│       ├── controller/         # REST
│       ├── service/            # lógica de negocio
│       ├── repository/         # JPA
│       ├── model/              # entidades
│       ├── dto/                # API DTOs
│       ├── ml/                 # regresión logística + features
│       └── seed/               # generador de datos sintéticos
└── frontend/                   # Angular
    └── src/app/
        ├── core/               # servicios, modelos
        ├── features/           # search, flight-detail, airport, admin
        └── shared/             # gauge, explicación
```

## Arrancar en local

### 1. MySQL

```bash
docker compose up -d
```

### 2. Backend

```bash
cd backend
./mvnw spring-boot:run
```

La primera vez Flyway crea las tablas y `SyntheticDataSeeder` genera ~5000 vuelos
históricos con patrones realistas (más retrasos por la noche, viento, hora punta).

Para entrenar el modelo:

```bash
curl -X POST http://localhost:8080/api/admin/train \
  -H "X-Admin-Key: change-me-please"
```

### 3. Frontend

```bash
cd frontend
npm install
npm start
```

Abre http://localhost:4200.

## API principal

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/airports?query=mad` | autocompletar aeropuerto |
| GET | `/api/flights/search?flightNumber=IB3170&date=YYYY-MM-DD` | buscar vuelo |
| GET | `/api/flights/by-airport/{iata}` | salidas de un aeropuerto |
| GET | `/api/flights/{id}` | detalle + predicción + explicación |
| POST | `/api/admin/train` | entrenar nueva versión del modelo |
| GET | `/api/admin/models` | versiones del modelo y métricas |

## Modelo

- **Algoritmo**: regresión logística binaria, gradiente descendente con L2.
- **Etiqueta**: `delay_minutes >= 15`.
- **Features**: viento, ráfagas, visibilidad, precipitación, condición meteo (one-hot),
  hora del día (sin/cos), día de la semana (one-hot), franja pico, tasa histórica de
  retraso del aeropuerto/aerolínea/ruta, congestión en la franja.
- **Explicación**: contribución `peso_i × valor_i` por feature, ordenada por valor absoluto.

## Auth admin

Header `X-Admin-Key`. Configurable en `application.yml` (`skydelay.admin-key`).
