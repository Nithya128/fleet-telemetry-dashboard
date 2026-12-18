CREATE TABLE vehicles (
    id          VARCHAR(36)  PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE TABLE telemetry_events (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id     VARCHAR(36) NOT NULL,
    ts             DATETIME(3) NOT NULL,
    lat            DOUBLE      NOT NULL,
    lon            DOUBLE      NOT NULL,
    speed_kmh      DOUBLE      NOT NULL,
    fuel_pct       DOUBLE      NOT NULL,
    engine_temp_c  DOUBLE      NOT NULL,
    rpm            INT         NOT NULL,
    ignition       BOOLEAN     NOT NULL,
    CONSTRAINT uq_vehicle_ts UNIQUE (vehicle_id, ts),
    CONSTRAINT fk_te_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
);

CREATE TABLE trips (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id     VARCHAR(36) NOT NULL,
    start_ts       DATETIME(3) NOT NULL,
    end_ts         DATETIME(3) NOT NULL,
    distance_km    DOUBLE      NOT NULL,
    max_speed_kmh  DOUBLE      NOT NULL,
    idle_seconds   INT         NOT NULL DEFAULT 0,
    KEY idx_trip_vehicle (vehicle_id, start_ts),
    CONSTRAINT fk_trip_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
);

CREATE TABLE alerts (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id  VARCHAR(36)  NOT NULL,
    ts          DATETIME(3)  NOT NULL,
    type        VARCHAR(30)  NOT NULL,
    severity    VARCHAR(10)  NOT NULL,
    message     VARCHAR(255) NOT NULL,
    KEY idx_alert_vehicle (vehicle_id, ts),
    CONSTRAINT uq_alert UNIQUE (vehicle_id, ts, type),
    CONSTRAINT fk_alert_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
);
