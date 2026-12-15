CREATE TABLE flight (
    id              BIGSERIAL PRIMARY KEY,
    flight_number   VARCHAR(10)    NOT NULL,
    airline         VARCHAR(50)    NOT NULL,
    origin          VARCHAR(3)     NOT NULL,
    destination     VARCHAR(3)     NOT NULL,
    departure_time  TIMESTAMP      NOT NULL,
    arrival_time    TIMESTAMP      NOT NULL,
    price           NUMERIC(10, 2) NOT NULL,
    CONSTRAINT uq_flight_number_departure UNIQUE (flight_number, departure_time)
);

CREATE INDEX idx_flight_route_departure ON flight (origin, destination, departure_time);

CREATE TABLE seat (
    id           BIGSERIAL PRIMARY KEY,
    flight_id    BIGINT      NOT NULL REFERENCES flight (id),
    seat_number  VARCHAR(4)  NOT NULL,
    status       VARCHAR(10) NOT NULL,
    CONSTRAINT uq_seat_per_flight UNIQUE (flight_id, seat_number)
);

CREATE TABLE booking (
    id               BIGSERIAL PRIMARY KEY,
    booking_ref      VARCHAR(12)    NOT NULL UNIQUE,
    idempotency_key  VARCHAR(64)    NOT NULL UNIQUE,
    flight_id        BIGINT         NOT NULL REFERENCES flight (id),
    seat_id          BIGINT         NOT NULL REFERENCES seat (id),
    passenger_name   VARCHAR(100)   NOT NULL,
    email            VARCHAR(150)   NOT NULL,
    amount           NUMERIC(10, 2) NOT NULL,
    status           VARCHAR(20)    NOT NULL,
    created_at       TIMESTAMP      NOT NULL
);
