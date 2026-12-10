"""Small local smoke benchmark; not a capacity or production load test."""
import concurrent.futures
import json
import os
import platform
import statistics
import time
import urllib.request
import uuid
from pathlib import Path

base = os.getenv("BENCHMARK_URL", "http://127.0.0.1:3000/api")

def request(path, token=None, body=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(base + path, data=None if body is None else json.dumps(body).encode(), headers=headers)
    with urllib.request.urlopen(req, timeout=15) as resp:
        return json.load(resp)

session = request("/auth/register", body={"name":"Benchmark", "email":f"bench-{uuid.uuid4()}@example.test", "password":"local-benchmark-only"})
token = session["token"]
wid = request("/workspaces", token, {"name":"Benchmark", "description":"Disposable dataset"})["id"]
pid = request(f"/workspaces/{wid}/projects", token, {"name":"Benchmark board","description":""})["id"]
for i in range(25):
    request(f"/projects/{pid}/tasks", token, {"title":f"Task {i}", "description":"","labels":"","status":"TODO","priority":"MEDIUM","version":0})
path = f"/projects/{pid}/tasks"
for _ in range(5):
    assert len(request(path, token)) == 25

def sample(_):
    start = time.perf_counter()
    assert len(request(path, token)) == 25
    return (time.perf_counter() - start) * 1000

with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    start = time.perf_counter()
    timings = sorted(pool.map(sample, range(80)))
    elapsed = time.perf_counter()-start
result = {"endpoint":"GET /api/projects/{id}/tasks via Nginx", "tasks":25, "requests":80, "concurrency":4, "warmup":5, "errors":0,
          "median_ms":round(statistics.median(timings),2), "p95_ms":round(timings[75],2), "max_ms":round(timings[-1],2),
          "requests_per_second":round(80/elapsed,2), "runner":platform.platform(), "cpu_count":os.cpu_count()}
print("BENCHMARK_RESULT:"+json.dumps(result))
Path("frontend/test-results").mkdir(parents=True,exist_ok=True)
Path("frontend/test-results/benchmark.json").write_text(json.dumps(result,indent=2)+"\n")
