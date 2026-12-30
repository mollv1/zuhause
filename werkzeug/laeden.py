"""Ladenverzeichnis für die Ladenerkennung: liest einen OpenStreetMap-Auszug und schreibt Kacheln nach laeden/.

Aufruf: python werkzeug/laeden.py schweiz.osm.pbf laeden
Kachel laeden/{⌊Breite*4⌋}_{⌊Länge*4⌋}.json: [[Name, Art, [Breite, Länge, …]], …], Koordinaten mal 100000.
Art 1 = Lebensmittel und Warenhäuser, 2 = Tankstellen, 0 = übrige. Ein Punkt oder ein Umriss.
Daten © OpenStreetMap-Mitwirkende, ODbL.
"""
import json
import math
import os
import sys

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


def main(src, out):
    tiles = {}

    def add(tags, points):
        k = kind(tags)
        name = tags.get('name') or tags.get('brand') or tags.get('operator')
        if k is None or not name or not points:
            return
        row = [name[:40], k, [round(v * 1e5) for q in points for v in q]]
        lat, lng = [q[0] for q in points], [q[1] for q in points]
        for a in range(math.floor((min(lat) - EDGE) * 4), math.floor((max(lat) + EDGE) * 4) + 1):
            for o in range(math.floor((min(lng) - EDGE) * 4), math.floor((max(lng) + EDGE) * 4) + 1):
                tiles.setdefault((a, o), []).append(row)

    keys = osmium.filter.KeyFilter('shop', 'amenity')
    for o in osmium.FileProcessor(src).with_areas(keys).with_filter(keys):
        if o.is_node():
            add(o.tags, [(o.location.lat, o.location.lon)])
        elif o.is_area():
            for ring in o.outer_rings():
                add(o.tags, thin([(n.lat, n.lon) for n in ring]))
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
