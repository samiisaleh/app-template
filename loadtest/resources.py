"""After a load test: pull exact resource + latency numbers from Prometheus for the test window.
Writes results/resources.md (table for humans and the AI reviewer) and results/resources.json.
Usage: python3 loadtest/resources.py <start_epoch_ms> <end_epoch_ms>"""
import json, sys, urllib.parse, urllib.request
from pathlib import Path

PROM = "http://localhost:9090"
start_ms, end_ms = int(sys.argv[1]), int(sys.argv[2])
window = f"{max(30, (end_ms - start_ms) // 1000)}s"
at = end_ms / 1000
APP = 'uri!~"/actuator.*"'


def query(q):
    url = f"{PROM}/api/v1/query?" + urllib.parse.urlencode({"query": q, "time": at})
    with urllib.request.urlopen(url, timeout=10) as r:
        return json.load(r)["data"]["result"]


def scalar(q):
    res = query(q)
    return float(res[0]["value"][1]) if res else None


metrics = {
    "peak_cpu_percent": scalar(f"max_over_time(process_cpu_usage[{window}]) * 100"),
    "avg_cpu_percent": scalar(f"avg_over_time(process_cpu_usage[{window}]) * 100"),
    "peak_heap_mb": scalar(f'max_over_time(sum(jvm_memory_used_bytes{{area="heap"}})[{window}:5s]) / 1048576'),
    "heap_max_mb": scalar('sum(jvm_memory_max_bytes{area="heap"}) / 1048576'),
    "gc_pause_ms_total": scalar(f"sum(increase(jvm_gc_pause_seconds_sum[{window}])) * 1000"),
    "peak_db_connections_active": scalar(f"max_over_time(hikaricp_connections_active[{window}])"),
    "peak_db_connections_waiting": scalar(f"max_over_time(hikaricp_connections_pending[{window}])"),
    "peak_threads": scalar(f"max_over_time(jvm_threads_live_threads[{window}])"),
}
endpoints = {
    f'{r["metric"].get("method")} {r["metric"].get("uri")}': float(r["value"][1]) * 1000
    for r in query(f"histogram_quantile(0.95, sum by (le, method, uri) "
                   f"(increase(http_server_requests_seconds_bucket{{{APP}}}[{window}])))")
    if r["value"][1] not in ("NaN", "+Inf")
}

fmt = lambda v, unit="": "n/a" if v is None else f"{v:,.1f}{unit}"
lines = [
    "| Resource (peak during test) | Value |", "|---|---|",
    f"| CPU (peak / average) | {fmt(metrics['peak_cpu_percent'], '%')} / {fmt(metrics['avg_cpu_percent'], '%')} |",
    f"| Memory: Java heap used (peak / limit) | {fmt(metrics['peak_heap_mb'], ' MB')} / {fmt(metrics['heap_max_mb'], ' MB')} |",
    f"| Garbage-collection pauses (total) | {fmt(metrics['gc_pause_ms_total'], ' ms')} |",
    f"| DB connections busy (peak, pool of 10) | {fmt(metrics['peak_db_connections_active'])} |",
    f"| Requests waiting for a DB connection (peak) | {fmt(metrics['peak_db_connections_waiting'])} |",
    f"| Threads (peak) | {fmt(metrics['peak_threads'])} |",
    "", "| Endpoint (server side) | p95 |", "|---|---|",
    *[f"| `{k}` | {v:,.1f} ms |" for k, v in sorted(endpoints.items())],
]
out = Path(__file__).parent / "results"
out.mkdir(exist_ok=True)
(out / "resources.md").write_text("\n".join(lines) + "\n")
(out / "resources.json").write_text(json.dumps({"resources": metrics, "endpoint_p95_ms": endpoints}, indent=2))
print("\n".join(lines))
