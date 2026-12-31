package io.github.mollv1.zuhause;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bei welchem Laden steht man? Gleiche Regeln wie findShops, shopFor und chooseStore in der Web-App. */
final class Shops {
    static final class Shop {
        final String name, place; final double dist; final boolean main;
        Shop(String name, double dist, boolean main) { this(name, "", dist, main); }
        Shop(String name, String place, double dist, boolean main) { this.name = name; this.place = place; this.dist = dist; this.main = main; }

        /** «Coop» in Heimberg heisst «Coop Heimberg», damit man die Filialen unterscheiden kann. */
        String full() { return words(name).containsAll(words(place)) ? name : name + " " + place; }
    }

    /** Läden in der Nähe: zuerst aus dem eigenen Verzeichnis der Web-App, sonst vom Kartendienst. */
    static List<Shop> near(double lat, double lng) {
        List<Shop> l = new ArrayList<>();
        try {
            l = tile(new JSONArray(Api.text("https://mollv1.github.io/zuhause/laeden/" + (int) Math.floor(lat * 4) + "_" + (int) Math.floor(lng * 4) + ".json", 5000)), lat, lng);
            for (Shop s : l) if (s.dist <= 80) return l;
        } catch (IOException | JSONException e) {
            // ausserhalb des Verzeichnisses oder ohne Verbindung
        }
        l.addAll(ask(lat, lng));
        return l;
    }

    /** Kachel aus werkzeug/laeden.py: [[Name, Art, [Breite, Länge, …], Ort], …], Koordinaten mal 100000. */
    static List<Shop> tile(JSONArray rows, double lat, double lng) throws JSONException {
        List<Shop> l = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONArray c = rows.getJSONArray(i).getJSONArray(2), pts = new JSONArray();
            for (int k = 0; k < c.length(); k += 2) pts.put(new JSONObject().put("lat", c.getInt(k) / 1e5).put("lon", c.getInt(k + 1) / 1e5));
            double d = pts.length() > 1 ? shape(lat, lng, pts)
                    : Math.max(0, dist(lat, lng, c.getInt(0) / 1e5, c.getInt(1) / 1e5) - 15); // Punkt mitten im Laden
            if (d <= 200) l.add(new Shop(rows.getJSONArray(i).getString(0), rows.getJSONArray(i).optString(3), d, rows.getJSONArray(i).getInt(1) > 0));
        }
        return l;
    }

    /** Kartendienst: alle Läden im Umkreis von 200 m. Leer, wenn er nicht antwortet. */
    private static List<Shop> ask(double lat, double lng) {
        String at = "(around:200," + lat + "," + lng + ")";
        String q = "[out:json][timeout:8];(nwr" + at + "[shop][name];nwr" + at + "[amenity=fuel][name];);out geom 80;";
        for (String host : new String[]{"overpass-api.de", "overpass.private.coffee"}) // Ersatz, wenn die erste Karte nicht antwortet
            try {
                return parse(new JSONObject(Api.post("https://" + host + "/api/interpreter", "application/x-www-form-urlencoded",
                        "data=" + URLEncoder.encode(q, "UTF-8"), null, 6000)), lat, lng);
            } catch (IOException | JSONException e) {
                // nächste versuchen
            }
        return new ArrayList<>();
    }

    static List<Shop> parse(JSONObject r, double lat, double lng) throws JSONException {
        List<Shop> l = new ArrayList<>();
        JSONArray els = r.optJSONArray("elements");
        for (int i = 0; els != null && i < els.length(); i++) {
            JSONObject e = els.getJSONObject(i), tags = e.getJSONObject("tags");
            double d = 1e9;
            if (e.has("lat")) d = Math.max(0, dist(lat, lng, e.getDouble("lat"), e.getDouble("lon")) - 15); // Punkt mitten im Laden
            else if (e.has("geometry")) d = shape(lat, lng, e.getJSONArray("geometry"));
            else {
                JSONArray m = e.optJSONArray("members");
                for (int k = 0; m != null && k < m.length(); k++) {
                    JSONObject o = m.getJSONObject(k);
                    if (o.has("geometry") && !"inner".equals(o.optString("role"))) d = Math.min(d, shape(lat, lng, o.getJSONArray("geometry")));
                }
            }
            l.add(new Shop(tags.getString("name"), d, tags.optString("shop")
                    .matches("supermarket|convenience|greengrocer|health_food|organic|bakery|general|department_store") || "fuel".equals(tags.optString("amenity"))));
        }
        return l;
    }

    /** {id, …} für einen gespeicherten Laden, {name} für einen neuen aus der Karte oder null. */
    static JSONObject choose(double lat, double lng, JSONArray stores, List<Shop> shops, String ended, double acc) throws JSONException {
        JSONObject best = null;
        double sum = 1e9, far = 80 + Math.max(0, Math.min(100, acc - 20)); // ungenauer Standort: gespeicherte Läden dürfen weiter weg sein
        Set<String> used = new HashSet<>();
        for (int i = 0; i < stores.length(); i++) {
            JSONObject x = stores.getJSONObject(i);
            boolean placed = x.has("lat") && x.has("lng");
            double own = placed ? dist(lat, lng, x.getDouble("lat"), x.getDouble("lng")) : 1e9;
            Shop hit = !placed || own <= 300 ? match(x.optString("name"), shops) : null; // ohne Standort zählt nur die Karte
            if (hit != null) used.add(low(hit.name));
            double d = hit != null ? Math.min(hit.dist, own + 40) : own;
            // gelernte Punkte früherer Einkäufe
            List<Double> l = points(x.optString("pts"), lat, lng);
            int n = Math.min(3, l.size()), near = 0;
            double mean = 0;
            for (int k = 0; k < n; k++) mean += l.get(k) / n;
            for (double q : l) if (q <= 30) near++;
            if (n > 0) d = Math.min(d, mean);
            double p = d + (x.optString("id").equals(ended) ? 60 : 0) - 8 * Math.min(5, near);
            if (d <= far && p < sum) {
                best = x;
                sum = p;
            }
        }
        for (Shop s : shops) {
            double p = s.dist + (s.main ? 0 : 80);
            if (used.contains(low(s.name)) || s.dist > (s.main ? 60 : 25) || p >= sum) continue;
            best = new JSONObject().put("name", s.full());
            sum = p;
        }
        return best;
    }

    /** Hat der Laden einen bekannten Ort und ist der weiter als 300 m weg? Wie farAway in der Web-App. */
    static boolean far(JSONObject x, double lat, double lng) throws JSONException {
        List<Double> l = points(x.optString("pts"), lat, lng);
        if (x.has("lat") && x.has("lng")) l.add(dist(lat, lng, x.getDouble("lat"), x.getDouble("lng")));
        for (double d : l) if (d <= 300) return false;
        return !l.isEmpty();
    }

    /** Gleichnamiger gespeicherter Laden oder {name} für einen neuen, wie startNamed in der Web-App. */
    static JSONObject named(String name, JSONArray stores, double lat, double lng) throws JSONException {
        name = name.trim().substring(0, Math.min(40, name.trim().length()));
        String base = name.substring(0, Math.min(37, name.length()));
        for (int i = 2; ; i++) {
            JSONObject x = null;
            for (int k = 0; x == null && k < stores.length(); k++)
                if (low(stores.getJSONObject(k).optString("name")).equals(low(name))) x = stores.getJSONObject(k);
            if (x == null) return new JSONObject().put("name", name);
            if (!far(x, lat, lng)) return x;
            name = base + " " + i; // gleicher Name, aber eine andere Filiale
        }
    }

    /** Abstände zu den Punkten «Breite,Länge,Genauigkeit;…», der nächste zuerst. */
    private static List<Double> points(String pts, double lat, double lng) {
        List<Double> l = new ArrayList<>();
        for (String t : pts.split(";")) {
            String[] q = t.split(",");
            try {
                if (q.length > 1) l.add(dist(lat, lng, Double.parseDouble(q[0]), Double.parseDouble(q[1])));
            } catch (NumberFormatException e) {
                // unlesbarer Punkt
            }
        }
        java.util.Collections.sort(l);
        return l;
    }

    /** Der Laden der Karte, der zum gespeicherten Namen passt: möglichst viele gleiche Wörter, dann der nächste. */
    private static Shop match(String name, List<Shop> shops) {
        List<String> w = words(name);
        Shop hit = null;
        int n = 0;
        for (Shop s : shops) {
            List<String> sw = words(s.name);
            if (sw.isEmpty() || !w.containsAll(sw)) continue;
            if (sw.size() > n || (sw.size() == n && s.dist < hit.dist)) {
                hit = s;
                n = sw.size();
            }
        }
        return hit;
    }

    private static List<String> words(String t) {
        List<String> l = new ArrayList<>();
        for (String s : low(t).split("[^a-z0-9äöüàéèêâçœ]+")) if (!s.isEmpty()) l.add(s);
        return l;
    }

    static String low(String s) { return s.toLowerCase(Locale.ROOT); }

    private static double dist(double a, double b, double c, double d) {
        double r = Math.PI / 180, dl = (c - a) * r, dn = (d - b) * r;
        double x = Math.pow(Math.sin(dl / 2), 2) + Math.cos(a * r) * Math.cos(c * r) * Math.pow(Math.sin(dn / 2), 2);
        return 2 * 6371000 * Math.asin(Math.sqrt(x));
    }

    /** Abstand in Metern zu einem Umriss aus der Karte, 0 wenn man darin steht. */
    private static double shape(double lat, double lng, JSONArray pts) throws JSONException {
        double k = 111320, m = k * Math.cos(lat * Math.PI / 180), best = 1e9;
        boolean inside = false;
        for (int i = 1; i < pts.length(); i++) {
            JSONObject p = pts.optJSONObject(i - 1), q = pts.optJSONObject(i);
            if (p == null || q == null) continue;
            double ax = (p.getDouble("lon") - lng) * m, ay = (p.getDouble("lat") - lat) * k;
            double bx = (q.getDouble("lon") - lng) * m, by = (q.getDouble("lat") - lat) * k;
            double dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy;
            double t = l > 0 ? Math.max(0, Math.min(1, -(ax * dx + ay * dy) / l)) : 0;
            best = Math.min(best, Math.hypot(ax + t * dx, ay + t * dy));
            if ((ay > 0) != (by > 0) && 0 < ax - ay * dx / dy) inside = !inside;
        }
        return inside ? 0 : best;
    }

    private Shops() {}
}
