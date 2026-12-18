#!/usr/bin/env python3
"""Put the fictional Linden Hill households on real OpenStreetMap buildings
in a real US neighbourhood, for the demo map.

The sample pack has street addresses but no coordinates. For the map we pick
four real streets that are close to each other (one per sample-pack street) and
place each sample address on a real building along that street, in house-number
order. The placement is illustrative and the app says so. Nothing else in the
data changes.

Usage:  python3 scripts/place_on_osm.py            (uses cached OSM data)
        python3 scripts/place_on_osm.py --refresh  (downloads again)
Output: web/public/data/placement.json
Map data (c) OpenStreetMap contributors, ODbL.
"""
import csv
import json
import math
import os
import sys
import time
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, "data", "osm_cache.json")
OUT = os.path.join(ROOT, "web", "public", "data", "placement.json")
HOUSEHOLDS = os.path.join(ROOT, "data", "sample-pack", "households.csv")

TOWN = {"name": "Fall Creek, Ithaca, New York", "bbox": (42.4500, -76.5040, 42.4620, -76.4890)}  # S, W, N, E

MIRRORS = [
    "https://overpass-api.de/api/interpreter",
    "https://overpass.private.coffee/api/interpreter",
    "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
]


def fetch():
    s, w, n, e = TOWN["bbox"]
    q = f"""[out:json][timeout:90];
(
  way["highway"~"^(primary|secondary|tertiary|residential|unclassified|living_street)$"]({s},{w},{n},{e});
  way["waterway"~"river|stream"]({s},{w},{n},{e});
  way["leisure"="park"]({s},{w},{n},{e});
  way["building"]({s},{w},{n},{e});
);
out tags geom;"""
    body = urllib.parse.urlencode({"data": q}).encode()
    delay = 5
    for attempt in range(9):
        url = MIRRORS[attempt % len(MIRRORS)]
        try:
            req = urllib.request.Request(url, data=body, headers={"User-Agent": "blackoutbuddy-hackathon/0.1"})
            with urllib.request.urlopen(req, timeout=120) as r:
                return json.loads(r.read())
        except Exception as ex:
            print(f"[{attempt + 1}] {url}: {ex}; retry in {delay}s", file=sys.stderr)
            time.sleep(delay)
            delay = min(delay * 2, 60)
    sys.exit("Overpass unavailable, try again later")


def xy(lat, lon, lat0):
    """Local metres (equirectangular, fine at neighbourhood scale)."""
    return lon * 111320 * math.cos(math.radians(lat0)), lat * 110540


def seg_dist(p, a, b):
    (px, py), (ax, ay), (bx, by) = p, a, b
    dx, dy = bx - ax, by - ay
    t = 0 if dx == dy == 0 else max(0, min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    cx, cy = ax + t * dx, ay + t * dy
    return math.hypot(px - cx, py - cy), t


# Typical heights in metres, used only where OSM has no height or building:levels tag.
TYPICAL_H = {"garage": 3, "garages": 3, "shed": 2.5, "carport": 3, "apartments": 10, "school": 8, "commercial": 6, "retail": 5}


def height(t):
    """Height of a building for the 3D view, and whether OSM said so (True) or it is a typical value (False)."""
    try:
        if "height" in t:
            return [round(float(str(t["height"]).split()[0]), 1), True]
        if "building:levels" in t:
            levels = float(t["building:levels"]) + float(t.get("roof:levels", 0) or 0) * 0.6
            return [round(levels * 3 + 0.5, 1), True]
    except ValueError:
        pass
    return [TYPICAL_H.get(t.get("building"), 7), False]


def main():
    if os.path.exists(CACHE) and "--refresh" not in sys.argv:
        data = json.load(open(CACHE))
    else:
        data = fetch()
        os.makedirs(os.path.dirname(CACHE), exist_ok=True)
        json.dump(data, open(CACHE, "w"))

    lat0 = (TOWN["bbox"][0] + TOWN["bbox"][2]) / 2
    streets, buildings, all_roads, water, parks = {}, [], [], [], []
    for el in data["elements"]:
        if el["type"] != "way" or not el.get("geometry"):
            continue
        t = el.get("tags", {})
        pts = [(g["lat"], g["lon"]) for g in el["geometry"]]
        if "highway" in t:
            all_roads.append((t.get("name"), t["highway"], pts))
            if t.get("name"):
                streets.setdefault(t["name"], []).append(pts)
        elif "waterway" in t:
            water.append(pts)
        elif t.get("leisure") == "park":
            parks.append(pts)
        elif "building" in t and t["building"] in ("house", "residential", "yes", "detached", "apartments", "semidetached_house", "terrace"):
            clat = sum(p[0] for p in pts) / len(pts)
            clon = sum(p[1] for p in pts) / len(pts)
            buildings.append({"id": el["id"], "lat": clat, "lon": clon, "poly": pts, "street": t.get("addr:street"),
                              "num": t.get("addr:housenumber"), "h": height(t)})

    # buildings that front each street: centre within 35 m of the street line, with position along it
    def fronting(name):
        out = []
        for b in buildings:
            p = xy(b["lat"], b["lon"], lat0)
            best = None
            for way in streets[name]:
                acc = 0.0
                for (a, c) in zip(way, way[1:]):
                    A, C = xy(*a, lat0), xy(*c, lat0)
                    d, t = seg_dist(p, A, C)
                    seglen = math.hypot(C[0] - A[0], C[1] - A[1])
                    if best is None or d < best[0]:
                        best = (d, acc + t * seglen, id(way))
                    acc += seglen
            if best and best[0] < 35:
                out.append((best[1], best[2], b))
        # keep the longest single way's buildings, sorted along it
        if not out:
            return []
        main_way = max(set(o[1] for o in out), key=lambda w: sum(1 for o in out if o[1] == w))
        return [b for _, _, b in sorted((o for o in out if o[1] == main_way), key=lambda o: o[0])]

    front = {name: fronting(name) for name in streets}
    ranked = sorted(front, key=lambda n: -len(front[n]))
    print("streets by fronting buildings:", [(n, len(front[n])) for n in ranked[:12]])

    households = list(csv.DictReader(open(HOUSEHOLDS, encoding="utf-8")))
    need = {}
    for h in households:
        main = h["address"].split(",")[0].strip()
        num, street = main.split(" ", 1)
        need.setdefault(street, set()).add(int(num))
    # Keep the neighbourhood compact. The busiest sample street (Birch Lane) takes the
    # middle stretch of the real street with most houses; each other sample street takes
    # the street whose houses come nearest to that stretch, in house-number order.
    order = sorted(need, key=lambda s: -len(need[s]))
    mxy = lambda b: xy(b["lat"], b["lon"], lat0)
    real_for, mapping, used_b, placed = {}, {}, set(), []

    def place_run(s, r, centre):
        row = [b for b in front[r] if b["id"] not in used_b]
        # walk along the street from the point nearest the centre, outward both ways,
        # taking a building only if it is 25 m or more from every one already taken
        # (on any street), so no two markers overlap
        i0 = min(range(len(row)), key=lambda i: math.dist(mxy(row[i]), centre))
        taken = [mxy(b) for b in placed]
        chosen = set()
        for step in range(len(row)):
            for i in ((i0 + step, i0 - step) if step else (i0,)):
                if 0 <= i < len(row) and len(chosen) < len(need[s]) and all(math.dist(mxy(row[i]), t) >= 25 for t in taken):
                    chosen.add(i)
                    taken.append(mxy(row[i]))
        picks = [row[i] for i in sorted(chosen)]  # in order along the street = house-number order
        placed.extend(picks)
        for n, bld in zip(sorted(need[s]), picks):
            used_b.add(bld["id"])
            mapping[(s, n)] = bld
        return picks

    first = order[0]
    real_for[first] = ranked[0]
    row0 = front[ranked[0]]
    picks = place_run(first, ranked[0], mxy(row0[len(row0) // 2]))
    centre = (sum(mxy(p)[0] for p in picks) / len(picks), sum(mxy(p)[1] for p in picks) / len(picks))
    for s in order[1:]:
        cands = [r for r in ranked if r not in real_for.values() and len(front[r]) >= 2 * len(need[s])]
        r = min(cands, key=lambda r: min(math.dist(mxy(b), centre) for b in front[r]))
        real_for[s] = r
        place_run(s, r, centre)
    print("street mapping:", real_for)

    placement = {}
    for h in households:
        main = h["address"].split(",")[0].strip()
        num, street = main.split(" ", 1)
        b = mapping[(street, int(num))]
        placement[h["household_id"]] = {
            "lat": round(b["lat"], 6), "lon": round(b["lon"], 6), "osm_building": b["id"],
            "real_street": real_for[street], "polygon": [[round(lon, 6), round(lat, 6)] for lat, lon in b["poly"]],
            "h": b["h"],
        }

    # frame: the placed households plus 90 m, projected to local metres, north up
    lats = [p["lat"] for p in placement.values()]
    lons = [p["lon"] for p in placement.values()]
    cx, cy = xy((min(lats) + max(lats)) / 2, (min(lons) + max(lons)) / 2, lat0)
    def proj(lat, lon):
        x, y = xy(lat, lon, lat0)
        return [round(x - cx, 1), round(cy - y, 1)]
    xs = [proj(p["lat"], p["lon"]) for p in placement.values()]
    pad = 90
    frame = [min(p[0] for p in xs) - pad, min(p[1] for p in xs) - pad, max(p[0] for p in xs) + pad, max(p[1] for p in xs) + pad]
    # widen to a landscape 4:3 so the map fills a desktop panel with real streets, not blank ground
    w, h = frame[2] - frame[0], frame[3] - frame[1]
    if w < h * 4 / 3:
        grow = (h * 4 / 3 - w) / 2
        frame[0] -= grow
        frame[2] += grow
    frame = [round(v, 1) for v in frame]
    def inside(pts):
        return any(frame[0] - 300 <= q[0] <= frame[2] + 300 and frame[1] - 300 <= q[1] <= frame[3] + 300 for q in pts)
    placed_ids = {p["osm_building"] for p in placement.values()}
    ctx_buildings, ctx_heights = [], []
    for b in buildings:
        if b["id"] in placed_ids:
            continue
        pts = [proj(a, c) for a, c in b["poly"]]
        if inside(pts):
            ctx_buildings.append(pts)
            ctx_heights.append(b["h"])
    # also the non-residential buildings (shops, garages) for a full picture
    for el in data["elements"]:
        t = el.get("tags", {})
        if el["type"] == "way" and "building" in t and el["id"] not in placed_ids and el.get("geometry") and not any(b["id"] == el["id"] for b in buildings):
            pts = [proj(g["lat"], g["lon"]) for g in el["geometry"]]
            if inside(pts):
                ctx_buildings.append(pts)
                ctx_heights.append(height(t))
    roads = []
    sample_of = {v: k for k, v in real_for.items()}
    for name, kind, pts in all_roads:
        q = [proj(a, c) for a, c in pts]
        if inside(q):
            roads.append({"kind": kind, "sample": sample_of.get(name), "pts": q})
    for hid, p in placement.items():
        p["xy"] = proj(p["lat"], p["lon"])
        p["shape"] = [proj(lat, lon) for lon, lat in p["polygon"]]
        del p["polygon"]
    out = {
        "town": TOWN["name"],
        "note": "Linden Hill is fictional. For the demo its households are drawn on real buildings in this neighbourhood; the placement is illustrative.",
        "attribution": "Map data © OpenStreetMap contributors (ODbL)",
        "frame": frame,
        "street_mapping": real_for,
        "roads": roads,
        "water": [[proj(a, c) for a, c in w] for w in water if inside([proj(a, c) for a, c in w])],
        "parks": [[proj(a, c) for a, c in w] for w in parks if inside([proj(a, c) for a, c in w])],
        "buildings": ctx_buildings,
        "heights": ctx_heights,  # [metres, from_osm] per building, same order
        "households": placement,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    json.dump(out, open(OUT, "w"), ensure_ascii=False)
    print("placed", len(placement), "households ->", OUT)


if __name__ == "__main__":
    main()
