-- =========================================================
-- SkyDelay - esquema inicial
-- =========================================================

CREATE TABLE airports (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    iata        VARCHAR(3)   NOT NULL,
    icao        VARCHAR(4)   NOT NULL,
    name        VARCHAR(120) NOT NULL,
    city        VARCHAR(80)  NOT NULL,
    country     VARCHAR(60)  NOT NULL,
    latitude    DOUBLE NOT NULL,
    longitude   DOUBLE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY idx_airports_iata (iata)
) ENGINE=InnoDB;

CREATE TABLE airlines (
    id     BIGINT NOT NULL AUTO_INCREMENT,
    iata   VARCHAR(3)   NOT NULL,
    icao   VARCHAR(4)   NOT NULL,
    name   VARCHAR(120) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY idx_airlines_iata (iata)
) ENGINE=InnoDB;

CREATE TABLE flights (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    flight_number       VARCHAR(8) NOT NULL,
    airline_id          BIGINT NOT NULL,
    origin_id           BIGINT NOT NULL,
    destination_id      BIGINT NOT NULL,
    scheduled_departure DATETIME NOT NULL,
    scheduled_arrival   DATETIME NOT NULL,
    actual_departure    DATETIME NULL,
    delay_minutes       INT NULL,
    PRIMARY KEY (id),
    KEY idx_flights_number_date (flight_number, scheduled_departure),
    KEY idx_flights_origin_dep (origin_id, scheduled_departure),
    KEY idx_flights_dest_dep (destination_id, scheduled_departure),
    CONSTRAINT fk_flights_airline FOREIGN KEY (airline_id) REFERENCES airlines (id),
    CONSTRAINT fk_flights_origin  FOREIGN KEY (origin_id)  REFERENCES airports (id),
    CONSTRAINT fk_flights_dest    FOREIGN KEY (destination_id) REFERENCES airports (id)
) ENGINE=InnoDB;

CREATE TABLE weather_observations (
    id                BIGINT NOT NULL AUTO_INCREMENT,
    airport_id        BIGINT NOT NULL,
    observed_at       DATETIME NOT NULL,
    temperature_c     DOUBLE NOT NULL,
    wind_speed_ms     DOUBLE NOT NULL,
    wind_gust_ms      DOUBLE NOT NULL,
    visibility_km     DOUBLE NOT NULL,
    precipitation_mmh DOUBLE NOT NULL,
    weather_condition VARCHAR(16) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_weather_airport_time (airport_id, observed_at),
    CONSTRAINT fk_weather_airport FOREIGN KEY (airport_id) REFERENCES airports (id)
) ENGINE=InnoDB;

CREATE TABLE model_versions (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    version             INT NOT NULL,
    trained_at          DATETIME NOT NULL,
    training_samples    INT NOT NULL,
    accuracy            DOUBLE NOT NULL,
    auc                 DOUBLE NOT NULL,
    brier_score         DOUBLE NOT NULL,
    weights_json        LONGTEXT NOT NULL,
    feature_names_json  TEXT NOT NULL,
    active              TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE predictions (
    id                BIGINT NOT NULL AUTO_INCREMENT,
    flight_id         BIGINT NOT NULL,
    model_version_id  BIGINT NOT NULL,
    probability       DOUBLE NOT NULL,
    explanation_json  TEXT NOT NULL,
    created_at        DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_predictions_flight (flight_id, created_at),
    CONSTRAINT fk_predictions_flight  FOREIGN KEY (flight_id) REFERENCES flights (id),
    CONSTRAINT fk_predictions_version FOREIGN KEY (model_version_id) REFERENCES model_versions (id)
) ENGINE=InnoDB;
