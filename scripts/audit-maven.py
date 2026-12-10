import json, urllib.request
from pathlib import Path
tree=json.loads(Path("target/dependency-tree.json").read_text())
deps=set()
def collect(item):
    if item.get("scope") != "test":
        deps.add((item["groupId"]+":"+item["artifactId"],item["version"]))
        for c in item.get("children",[]): collect(c)
for child in tree.get("children",[]): collect(child)
packages=sorted(deps)
queries=[{"package":{"ecosystem":"Maven","name":name},"version":version} for name,version in packages]
req=urllib.request.Request("https://api.osv.dev/v1/querybatch",data=json.dumps({"queries":queries}).encode(),headers={"Content-Type":"application/json"})
with urllib.request.urlopen(req,timeout=60) as response: result=json.load(response)
findings=[]
for (name,version),entry in zip(packages,result["results"],strict=True):
    if entry.get("vulns"):
        findings.append({"name":name,"version":version,"advisories":[v["id"] for v in entry["vulns"]]})
print("MAVEN_AUDIT:"+json.dumps({"packages":len(packages),"findings":findings}))
# A nonzero exit indicates findings requiring review, not a broken build.
if findings: raise SystemExit(1)
