"""What the app is made of and what its makers ask for, for the licences page.

    python licences.py > ../app/src/main/res/raw/licences.json

The Rust crates are those that are linked into the core for a phone, each with
the texts it brings. Texts that are the same are there once.
"""
import collections, json, pathlib, re, subprocess, sys

here = pathlib.Path(__file__).parent
meta = json.loads(subprocess.run(
    ["cargo", "metadata", "--format-version", "1", "--filter-platform", "aarch64-linux-android"],
    cwd=here, capture_output=True, check=True).stdout)
packages = {p["id"]: p for p in meta["packages"]}
nodes = {n["id"]: n for n in meta["resolve"]["nodes"]}

# Only what is linked in: neither what builds it nor what tests it.
linked, todo = set(), [meta["resolve"]["root"]]
while todo:
    i = todo.pop()
    if i in linked or any("proc-macro" in t["kind"] for t in packages[i]["targets"]):
        continue
    linked.add(i)
    todo += [d["pkg"] for d in nodes[i]["deps"] if any(k["kind"] is None for k in d["dep_kinds"])]

apache = (here.parent / "assets/licenses/APACHE-2.0.txt").read_text("utf-8").strip()
by_text = collections.defaultdict(list)
for i in linked:
    p = packages[i]
    if p["source"] is None:
        continue  # ours
    name = f'{p["name"]} {p["version"]} ({p["license"] or "see text"})'
    folder = pathlib.Path(p["manifest_path"]).parent
    texts = [f for f in sorted(folder.iterdir()) if f.is_file() and re.match(r"(LICEN[CS]E|COPYING|NOTICE|COPYRIGHT)", f.name, re.I)]
    # A choice of licences is ours to make: the shortest that is on offer.
    mit = [f for f in texts if "MIT" in f.name.upper()]
    for f in mit[:1] if mit and "MIT" in (p["license"] or "") else texts:
        by_text[re.sub(r"[ \t]+\n", "\n", f.read_text("utf-8", "replace").replace("\r\n", "\n")).strip()].append(name)
    if not texts:
        by_text[f'{p["license"]}\n\n{p["repository"] or ""}'.strip()].append(name)

by_text[apache] += ["AndroidX: Activity, Car App Library, Compose, Core, Lifecycle, Material 3, Window (Apache-2.0)", "Kotlin and kotlinx.coroutines (Apache-2.0)", "Material Icons (Apache-2.0)"]
by_text["MIT License\n\nCopyright (c) 2026 Jordon de Hoog\n\n" + "\n".join(next(t for t in by_text if t.startswith("Permission is hereby granted") or "Permission is hereby granted" in t).partition("Permission is")[1:])].append("MaterialKolor (MIT)")

out = [{"names": sorted(set(n), key=str.lower), "text": t} for t, n in by_text.items()]
out.sort(key=lambda e: (-len(e["names"]), e["names"][0].lower()))
sys.stdout.reconfigure(encoding="utf-8", newline="\n")
json.dump(out, sys.stdout, ensure_ascii=False, indent=0)
print(f"{len(linked)} crates, {len(out)} texts", file=sys.stderr)
