# Telemetry simulator

Simulates a small fleet and sends one reading per vehicle per round to the ingestion API.
Each vehicle moves through PARKED, DRIVING, and IDLING states, with smooth speed changes,
occasional overspeed spikes, sudden stops, fuel burn, engine heating, and RPM derived from speed.

## Setup
```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

## Usage
Start the API first, then:
```bash
python simulate.py --vehicles 5 --seed 42 --ticks 120
```

| Option | Default | Meaning |
|---|---|---|
| `--vehicles` | 5 | Number of vehicles |
| `--interval` | 1.0 | Real seconds between rounds |
| `--speedup` | 20 | Simulated seconds per real second |
| `--lat`, `--lon` | 12.9716, 77.5946 | Centre of the area |
| `--url` | http://localhost:8080 | API base URL |
| `--seed` | random | Fixed seed for repeatable data |
| `--start` | now | Simulated start time, e.g. `2026-12-18T10:00:00Z` |
| `--ticks` | 0 | Rounds to run (0 = until Ctrl+C) |
| `--dry-run` | off | Print readings instead of sending |

Repeatable data: the same `--seed` and `--start` produce identical readings, so re-sending
them returns `200 DUPLICATE` from the API.
