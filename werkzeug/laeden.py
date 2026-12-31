"""Ladenverzeichnis für die Ladenerkennung: liest einen OpenStreetMap-Auszug und schreibt Kacheln nach laeden/.

Aufruf: python werkzeug/laeden.py schweiz.osm.pbf laeden
Kachel laeden/{⌊Breite*4⌋}_{⌊Länge*4⌋}.json: [[Name, Art, [Breite, Länge, …], Ort], …], Koordinaten mal 100000.
Der Ort steht nur bei Namen mit mehreren Filialen, damit die App «Coop Heimberg» statt «Coop» schreibt.
Art 1 = Lebensmittel und Warenhäuser, 2 = Tankstellen, 0 = übrige. Ein Punkt oder ein Umriss.
Daten © OpenStreetMap-Mitwirkende, ODbL.
"""
import json
import math
import os
import re
import sys
from collections import Counter

import osmium

MAIN = set('supermarket convenience greengrocer health_food organic bakery general department_store'.split())
MORE = set('butcher farm kiosk chemist doityourself hardware garden_centre pet beverages cheese deli confectionery '
           'variety_store houseware frozen_food wholesale stationery electronics furniture toys books'.split())
EDGE = 0.003  # Läden am Rand stehen in beiden Kacheln


def kind(tags):
    shop = tags.get('shop', '')
    if shop in MAIN:
        return 1
    if tags.get('amenity') == 'fuel':
        return 2
    return 0 if shop in MORE or tags.get('amenity') == 'pharmacy' else None


def thin(ring, most=12):
    """Umriss vereinfachen: die unwichtigsten Ecken weglassen."""
    p = ring[:-1] if len(ring) > 1 and ring[0] == ring[-1] else list(ring)
    while len(p) > most:
        area = [abs((p[i - 1][0] - p[i][0]) * (p[(i + 1) % len(p)][1] - p[i][1])
                    - (p[(i + 1) % len(p)][0] - p[i][0]) * (p[i - 1][1] - p[i][1])) for i in range(len(p))]
        p.pop(area.index(min(area)))
    return p + p[:1]


def tidy(place):
    """«3627 Heimberg», «Wil (SG)», «Biel/Bienne», «Buchs SG»: nur der Ortsname."""
    place = re.sub(r'^\d{4}\s+', '', (place or '').split('/')[0].split('(')[0].strip())
    return re.sub(r'\s+[A-Z]{2}$', '', place).strip()


def inside(lat, lng, ring):
    hit = False
    for (a, b), (c, d) in zip(ring, ring[1:]):
        if (a > lat) != (c > lat) and lng < (d - b) * (lat - a) / (c - a) + b:
            hit = not hit
    return hit


def town(lat, lng, towns):
    """Gemeinde, in der ein Punkt liegt."""
    for name, (s, w, n, e), ring in towns:
        if s <= lat <= n and w <= lng <= e and inside(lat, lng, ring):
            return name
    return ''


def main(src, out):
    tiles, towns, rows = {}, [], []

    def add(tags, points):
        k = kind(tags)
        name = tags.get('name') or tags.get('brand') or tags.get('operator')
        if k is None or not name or not points:
            return
        rows.append((name[:40], k, points, tidy(tags.get('addr:city'))))

    def spread(name, k, points, place):
        row = [name, k, [round(v * 1e5) for q in points for v in q]] + ([place] if place else [])
        lat, lng = [q[0] for q in points], [q[1] for q in points]
        for a in range(math.floor((min(lat) - EDGE) * 4), math.floor((max(lat) + EDGE) * 4) + 1):
            for o in range(math.floor((min(lng) - EDGE) * 4), math.floor((max(lng) + EDGE) * 4) + 1):
                tiles.setdefault((a, o), []).append(row)

    keys = osmium.filter.KeyFilter('shop', 'amenity', 'boundary')
    for o in osmium.FileProcessor(src).with_areas(keys).with_filter(keys):
        if o.is_node():
            add(o.tags, [(o.location.lat, o.location.lon)])
        elif o.is_area():
            if o.tags.get('boundary') == 'administrative':
                if o.tags.get('admin_level') == '8' and o.tags.get('name'):
                    for r in o.outer_rings():
                        p = [(n.lat, n.lon) for n in r]
                        a, b = [q[0] for q in p], [q[1] for q in p]
                        towns.append((tidy(o.tags['name']), (min(a), min(b), max(a), max(b)), p))
                continue
            if kind(o.tags) is None:  # grosse Gebiete gar nicht erst vereinfachen
                continue
            for ring in o.outer_rings():
                add(o.tags, thin([(n.lat, n.lon) for n in ring]))
    many = Counter(name.lower() for name, *_ in rows)
    for name, k, points, place in rows:
        lat, lng = (sum(q[i] for q in points) / len(points) for i in (0, 1))
        spread(name, k, points, (place or town(lat, lng, towns)) if many[name.lower()] > 2 else '')
    os.makedirs(out, exist_ok=True)
    for f in os.listdir(out):
        if f.endswith('.json'):
            os.remove(os.path.join(out, f))
    for (a, o), rows in tiles.items():
        with open(os.path.join(out, f'{a}_{o}.json'), 'w', encoding='utf-8') as f:
            json.dump(sorted(rows, key=lambda r: (r[0], r[2])), f, ensure_ascii=False, separators=(',', ':'))
    print(len(tiles), 'Kacheln', sum(map(len, tiles.values())), 'Einträge')


if __name__ == '__main__':
    main(*sys.argv[1:3])
