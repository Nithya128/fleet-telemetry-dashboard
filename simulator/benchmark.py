"""Measure ingestion throughput: pre-generate readings, then POST them in batches."""
import argparse
import random
import time
from datetime import datetime, timedelta, timezone

import requests

import simulate


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--url", default="http://localhost:8080")
    p.add_argument("--vehicles", type=int, default=20)
    p.add_argument("--readings", type=int, default=500, help="readings per vehicle")
    p.add_argument("--batch-size", type=int, default=500)
    args = p.parse_args()

    rng = random.Random()
    start = datetime.now(timezone.utc).replace(microsecond=0)
    vehicles = [simulate.Vehicle(f"BENCH-{i:03d}", 12.97, 77.59, 12.97, 77.59, rng)
                for i in range(args.vehicles)]
    readings = []
    for tick in range(1, args.readings + 1):
        when = start + timedelta(seconds=20 * tick)
        for v in vehicles:
            v.step(20)
            readings.append(v.reading(when))

    session = requests.Session()
    began = time.perf_counter()
    for i in range(0, len(readings), args.batch_size):
        resp = session.post(f"{args.url}/api/telemetry/batch",
                            json=readings[i:i + args.batch_size], timeout=60)
        resp.raise_for_status()
    elapsed = time.perf_counter() - began
    print(f"{len(readings)} readings in {elapsed:.2f}s = {len(readings) / elapsed:,.0f} readings/second")


if __name__ == "__main__":
    main()
