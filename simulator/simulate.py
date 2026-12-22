#!/usr/bin/env python3
"""Fleet telemetry simulator: sends fake vehicle readings to the ingestion API."""
import argparse
import json
import math
import random
import time
from collections import Counter
from datetime import datetime, timedelta, timezone

import requests

PARKED, DRIVING, IDLING = "PARKED", "DRIVING", "IDLING"
KM_PER_DEG = 111.32


class Vehicle:
    """One simulated vehicle: PARKED -> DRIVING -> IDLING -> PARKED."""

    def __init__(self, vid, lat, lon, center_lat, center_lon, rng):
        self.id, self.lat, self.lon = vid, lat, lon
        self.center = (center_lat, center_lon)
        self.rng = rng
        self.state = PARKED
        self.timer = rng.uniform(0, 120)   # simulated seconds left in this state
        self.trip_left = 0.0               # simulated seconds left in this trip
        self.heading = rng.uniform(0, 360)
        self.speed = 0.0
        self.target = 0.0                  # speed the vehicle is steering towards
        self.fuel = rng.uniform(20, 95)
        self.temp = 30.0
        self.hot = 0.0                     # seconds of overheating left

    def _event(self, per_minute, dt):
        """True with a probability that scales with elapsed simulated time."""
        return self.rng.random() < per_minute * dt / 60

    def step(self, dt):
        """Advance by dt simulated seconds."""
        r = self.rng
        self.timer -= dt
        if self.state == PARKED:
            if self.timer <= 0:
                if self.fuel < 8:
                    self.fuel = 95.0       # refuel before leaving
                self.state = DRIVING
                self.trip_left = r.uniform(300, 900)
                self.target = r.uniform(30, 70)
        elif self.state == DRIVING:
            self._drive(dt)
            if self.trip_left > 0 and self.speed > 40 and self._event(0.03, dt):
                self.speed = 0.0           # sudden stop
                self.state, self.timer = IDLING, r.uniform(20, 120)
            elif self.trip_left <= 0 and self.speed < 5:
                self.speed = 0.0           # arrived
                self.state, self.timer = IDLING, r.uniform(30, 400)
        elif self.state == IDLING and self.timer <= 0:
            if self.trip_left > 0:
                self.state, self.target = DRIVING, r.uniform(30, 70)
            else:
                self.state, self.timer = PARKED, r.uniform(60, 300)
        self._update_fuel_and_temp(dt)

    def _drive(self, dt):
        r = self.rng
        self.trip_left -= dt
        if self.trip_left <= 0:
            self.target = 0.0                      # trip over: slow down smoothly
        elif self._event(0.06, dt):
            self.target = r.uniform(95, 120)       # rare overspeed spike
        elif self._event(0.45, dt):
            self.target = r.uniform(20, 80)        # new cruising speed
        max_change = 2.5 * dt                      # km/h per simulated second
        change = max(-max_change, min(max_change, self.target - self.speed))
        self.speed = max(0.0, self.speed + change)
        self.heading = (self.heading + r.gauss(0, 10)) % 360   # small random turn
        self._move(dt)

    def _move(self, dt):
        km = self.speed * dt / 3600
        rad = math.radians(self.heading)
        self.lat += km * math.cos(rad) / KM_PER_DEG
        self.lon += km * math.sin(rad) / (KM_PER_DEG * math.cos(math.radians(self.lat)))
        north = (self.lat - self.center[0]) * KM_PER_DEG
        east = (self.lon - self.center[1]) * KM_PER_DEG * math.cos(math.radians(self.lat))
        if math.hypot(north, east) > 8:            # drifted too far: head back
            self.heading = math.degrees(math.atan2(-east, -north)) % 360

    def _update_fuel_and_temp(self, dt):
        burn = {DRIVING: 0.01, IDLING: 0.002, PARKED: 0.0}[self.state]   # % per second
        self.fuel = max(0.0, self.fuel - burn * dt)
        if self.state == DRIVING and self._event(0.03, dt):
            self.hot = 120.0                       # rare overheating episode
        if self.hot > 0:
            self.hot -= dt
            target, tau = 115.0, 60.0
        elif self.state == DRIVING:
            target, tau = 92.0, 120.0
        elif self.state == IDLING:
            target, tau = 88.0, 120.0
        else:
            target, tau = 30.0, 600.0              # parked: cool down
        self.temp += (target - self.temp) * (1 - math.exp(-dt / tau)) + self.rng.gauss(0, 0.3)

    def reading(self, when):
        """Build the JSON body the API expects."""
        rpm = 0 if self.state == PARKED else int(800 + self.speed * 28 + self.rng.gauss(0, 40))
        return {
            "vehicleId": self.id,
            "timestamp": when.isoformat(timespec="milliseconds").replace("+00:00", "Z"),
            "lat": round(self.lat, 6),
            "lon": round(self.lon, 6),
            "speedKmh": round(self.speed, 1),
            "fuelPct": round(self.fuel, 2),
            "engineTempC": round(min(self.temp, 150.0), 1),
            "rpm": max(0, min(rpm, 10000)),
            "ignition": self.state != PARKED,
        }


def post(session, url, path, body, counts):
    """POST JSON; returns the response, or None on a network error."""
    try:
        return session.post(f"{url}{path}", json=body, timeout=10)
    except requests.RequestException as exc:
        counts["network_error"] += 1
        if counts["network_error"] == 1:
            print(f"Cannot reach the API: {exc}")
        return None


def send(session, url, payload, counts, dry_run):
    if dry_run:
        print(json.dumps(payload))
        return
    resp = post(session, url, "/api/telemetry", payload, counts)
    if resp is None:
        return
    counts[resp.status_code] += 1
    if resp.status_code >= 400 and counts[resp.status_code] == 1:
        print(f"First {resp.status_code} response: {resp.text}")


def send_batch(session, url, payloads, counts, dry_run):
    if dry_run:
        print(json.dumps(payloads))
        return
    resp = post(session, url, "/api/telemetry/batch", payloads, counts)
    if resp is None:
        return
    if resp.status_code != 200:
        counts[resp.status_code] += 1
        print(f"Batch failed with {resp.status_code}: {resp.text}")
        return
    body = resp.json()
    for key in ("stored", "duplicates", "rejected"):
        counts[key] += body[key]
    if body["rejected"]:
        print("Rejected readings:", body["errors"])


def parse_args():
    p = argparse.ArgumentParser(description="Fleet telemetry simulator")
    p.add_argument("--vehicles", type=int, default=5, help="number of vehicles")
    p.add_argument("--interval", type=float, default=1.0, help="real seconds between rounds of readings")
    p.add_argument("--speedup", type=float, default=20.0, help="simulated seconds per real second")
    p.add_argument("--lat", type=float, default=12.9716, help="centre latitude")
    p.add_argument("--lon", type=float, default=77.5946, help="centre longitude")
    p.add_argument("--url", default="http://localhost:8080", help="API base URL")
    p.add_argument("--seed", type=int, help="random seed for repeatable data")
    p.add_argument("--start", help="simulated start time ending in Z, e.g. 2026-12-18T10:00:00Z (default: now)")
    p.add_argument("--ticks", type=int, default=0, help="rounds to run (0 = until Ctrl+C)")
    p.add_argument("--batch-size", type=int, default=5,
                   help="readings per request for each vehicle (1 = use the single-reading endpoint)")
    p.add_argument("--dry-run", action="store_true", help="print readings instead of sending them")
    return p.parse_args()


def main():
    args = parse_args()
    rng = random.Random(args.seed)
    if args.start:
        sim_time = datetime.fromisoformat(args.start.replace("Z", "+00:00"))
    else:
        sim_time = datetime.now(timezone.utc).replace(microsecond=0)
    vehicles = [
        Vehicle(f"VEH-{i:03d}",
                args.lat + rng.uniform(-0.03, 0.03), args.lon + rng.uniform(-0.03, 0.03),
                args.lat, args.lon, rng)
        for i in range(1, args.vehicles + 1)
    ]
    dt = args.interval * args.speedup
    session, counts, tick = requests.Session(), Counter(), 0
    buffers = {v.id: [] for v in vehicles}
    if not args.dry_run:
        print(f"Simulating {args.vehicles} vehicles: a reading every {dt:.0f} simulated seconds "
              f"(every {args.interval}s real), batches of {args.batch_size}. Ctrl+C to stop.")
    try:
        while args.ticks == 0 or tick < args.ticks:
            sim_time += timedelta(seconds=dt)
            for v in vehicles:
                v.step(dt)
                reading = v.reading(sim_time)
                if args.batch_size <= 1:
                    send(session, args.url, reading, counts, args.dry_run)
                else:
                    buf = buffers[v.id]
                    buf.append(reading)
                    if len(buf) >= args.batch_size:
                        send_batch(session, args.url, buf, counts, args.dry_run)
                        buf.clear()
            tick += 1
            if not args.dry_run and tick % 10 == 0:
                print(f"tick {tick}: " + " ".join(f"{v.id[-3:]}={v.state[0]}{v.speed:.0f}" for v in vehicles))
            time.sleep(args.interval)
    except KeyboardInterrupt:
        pass
    for buf in buffers.values():
        if buf:
            send_batch(session, args.url, buf, counts, args.dry_run)
    if not args.dry_run:
        print("Done. Responses:", dict(counts))


if __name__ == "__main__":
    main()
