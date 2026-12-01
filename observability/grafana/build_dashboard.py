"""Generates dashboards/load-test.json. Edit panels here, then: python3 observability/grafana/build_dashboard.py"""
import json
from pathlib import Path

DS = {"type": "prometheus", "uid": "prometheus"}
APP = 'uri!~"/actuator.*"'

PANELS = [
    # (title, unit, [(expr, legend)])
    ("k6: requests / sec", "reqps", [("sum(rate(k6_http_reqs_total[$__rate_interval]))", "total")]),
    ("k6: p95 response time by scenario (client side)", "s",
     [("histogram_quantile(0.95, sum by (scenario) (rate(k6_http_req_duration_seconds[$__rate_interval])))", "{{scenario}} p95"),
      ("histogram_quantile(0.99, sum(rate(k6_http_req_duration_seconds[$__rate_interval])))", "all p99")]),
    ("k6: virtual users", "short", [("sum(k6_vus)", "VUs")]),
    ("k6: failed requests / sec", "reqps", [("sum(rate(k6_http_reqs_total{expected_response=\"false\"}[$__rate_interval])) or vector(0)", "failed")]),
    ("App: p95 latency by endpoint", "s", [(f'histogram_quantile(0.95, sum by (le, method, uri) (rate(http_server_requests_seconds_bucket{{{APP}}}[$__rate_interval])))', "{{method}} {{uri}}")]),
    ("App: requests / sec by status", "reqps", [(f'sum by (status) (rate(http_server_requests_seconds_count{{{APP}}}[$__rate_interval]))', "{{status}}")]),
    ("JVM: heap used", "bytes", [('sum(jvm_memory_used_bytes{area="heap"})', "heap used"),
]),
    ("App: CPU & DB pool", "short", [("process_cpu_usage", "process CPU (0-1)"),
                                     ("hikaricp_connections_active", "DB connections active"),
                                     ("hikaricp_connections_pending", "DB connections waiting")]),
]

panels = []
for i, (title, unit, targets) in enumerate(PANELS):
    panels.append({
        "id": i + 1, "type": "timeseries", "title": title, "datasource": DS, "interval": "5s",
        "gridPos": {"h": 8, "w": 12, "x": (i % 2) * 12, "y": (i // 2) * 8},
        "fieldConfig": {"defaults": {"unit": unit, "min": 0, "custom": {"lineWidth": 2, "fillOpacity": 10}}, "overrides": []},
        "options": {"legend": {"displayMode": "list", "placement": "bottom"}, "tooltip": {"mode": "multi"}},
        "targets": [{"refId": chr(65 + j), "datasource": DS, "expr": e, "legendFormat": l} for j, (e, l) in enumerate(targets)],
    })

dashboard = {
    "uid": "load-test", "title": "Load test", "schemaVersion": 39, "version": 1,
    "time": {"from": "now-15m", "to": "now"}, "refresh": "5s", "tags": ["k6"], "panels": panels,
}
out = Path(__file__).parent / "dashboards" / "load-test.json"
out.write_text(json.dumps(dashboard, indent=2) + "\n")
print(f"wrote {out}")
