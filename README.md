# Fleet Telemetry Dashboard

A backend platform that ingests raw vehicle telemetry (speed, GPS, fuel, engine data) and turns it into trips, idle time, and safety alerts, with a live dashboard.

**Status:** work in progress

## Tech stack
Java, Spring Boot, MySQL, Flyway, Python (simulator), Docker

## Roadmap
- [ ] Database schema and entities
- [ ] Telemetry ingestion API (single and batch)
- [ ] Python vehicle simulator
- [ ] Trip and idle detection
- [ ] Alert engine
- [ ] Query APIs
- [ ] Live dashboard (map, trips, alerts)
- [ ] Docker, CI, screenshots, demo

## Performance
Batch ingestion (500 readings per request, local MySQL): about 316 readings/second with
per-reading inserts, about 24,730 readings/second with JDBC batching.
