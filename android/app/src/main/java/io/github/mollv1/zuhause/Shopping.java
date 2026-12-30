package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Einkauf im Widget starten und beenden. Schreibt dieselben trips wie die Web-App, das Feld w sagt ihr, dass sie ihn übernehmen soll. */
final class Shopping {
    /** Der laufende Einkauf für die Anzeige: {sid, name, host} oder null. */
    static JSONObject current(Api.Session s) throws IOException, JSONException {
        JSONArray trips = Api.all(s, "trips");
        String sid = Trip.store(trips, s.uid, System.currentTimeMillis(), id -> Api.inStore(s, id));
        if (sid.isEmpty()) return null;
        JSONObject d = Api.get(s, Api.name("stores", sid)).get(Api.name("stores", sid));
        if (d == null) return null;
        return new JSONObject().put("sid", sid).put("name", Toggle.text(d.getJSONObject("fields"), "name")).put("host", Trip.byId(trips, s.uid).optString("host"));
    }

    /** Sucht den Laden und startet dort den Einkauf. Liefert seinen Namen oder null, wenn keiner erkannt wurde. */
    static String start(Context c, double lat, double lng, double acc, String list) throws IOException, JSONException {
        Api.Session s = Api.login(Store.prefs(c).getString(Store.TOKEN, ""));
        if (!RefreshJob.flush(c)) throw new IOException("offline"); // frühere Haken gehören noch zum vorherigen Einkauf
        JSONArray stores = Api.all(s, "stores"), trips = Api.all(s, "trips");
        JSONObject me = Trip.byId(trips, s.uid);
        List<Shops.Shop> shops = Shops.near(lat, lng);
        long now = System.currentTimeMillis();
        JSONObject x = Shops.choose(lat, lng, stores, shops, ended(s, me, now), acc);
        if (x == null) return null;
        for (int i = 0; !x.has("id") && i < stores.length(); i++) // gleichnamiger Laden, wie storeByName in der Web-App
            if (Shops.low(stores.getJSONObject(i).optString("name")).equals(Shops.low(x.getString("name")))) x = stores.getJSONObject(i);

        JSONArray w = new JSONArray();
        boolean fresh = !x.has("id");
        String name = x.getString("name"), id = fresh ? "l" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) : x.getString("id");
        if (fresh) {
            name = name.trim().substring(0, Math.min(40, name.trim().length()));
            w.put(set("stores", id, new JSONObject().put("id", Toggle.str(id)).put("name", Toggle.str(name)).put("lat", dbl(lat)).put("lng", dbl(lng))
                    .put("by", Toggle.str(s.uid)).put("ts", Toggle.num(now))));
        } else if (!x.has("lat")) {
            w.put(set("stores", id, new JSONObject().put("lat", dbl(lat)).put("lng", dbl(lng)))
                    .put("updateMask", new JSONObject().put("fieldPaths", new JSONArray().put("lat").put("lng"))));
        }

        // Der anderen Person höchstens alle zwei Stunden Bescheid geben
        String conf = Api.name("config", "github"), token = Overview.token(Api.get(s, conf).get(conf));
        long told = me == null ? 0 : Math.max(me.optLong("ts"), me.optLong("told"));
        boolean push = !token.isEmpty() && now - told >= Trip.SESSION;
        if (push) told = now;
        w.put(set("trips", s.uid, startFields(me, s.uid, id, name, list, now, told, fresh)));
        Api.commit(s, w);
        if (push) try {
            Overview.send(token);
        } catch (IOException e) {
            // Der Einkauf läuft trotzdem
        }
        return name;
    }

    /** Ein eben beendeter Laden zählt als weiter weg, falls dort etwas abgehakt wurde. */
    private static String ended(Api.Session s, JSONObject me, long now) throws IOException, JSONException {
        String was = me == null || !me.optString("sid").isEmpty() ? "" : me.optString("was");
        if (was.isEmpty() || now - me.optLong("to") >= Trip.SESSION) return "";
        JSONArray l = Api.inStore(s, was);
        for (int i = 0; i < l.length(); i++) if (l.getJSONObject(i).optLong("doneAt") > me.optLong("to") - Trip.SESSION) return was;
        return "";
    }

    static JSONObject startFields(JSONObject old, String uid, String sid, String name, String list, long now, long told, boolean fresh) throws JSONException {
        JSONObject f = base(old, uid, now, told).put("sid", Toggle.str(sid)).put("at", Toggle.num(now)).put("list", Toggle.str(list))
                .put("store", Toggle.str(name.matches("Laden \\d+") ? "" : name)).put("ts", Toggle.num(told));
        return fresh ? f.put("fresh", Toggle.val(true)) : f;
    }

    /** Gemeinsame Felder samt dem Abschnitt davor, wie shareTrip in der Web-App. */
    static JSONObject base(JSONObject old, String uid, long now, long told) throws JSONException {
        JSONObject f = new JSONObject().put("id", Toggle.str(uid)).put("by", Toggle.str(uid)).put("sid", Toggle.str(""))
                .put("told", Toggle.num(told)).put("w", Toggle.num(now));
        if (old == null) return f;
        String was = !old.optString("sid").isEmpty() ? old.optString("sid") : old.optString("shop");
        if (!was.isEmpty()) return f.put("was", Toggle.str(was)).put("from", Toggle.num(old.optLong("at"))).put("to", Toggle.num(now));
        if (!old.optString("was").isEmpty())
            f.put("was", Toggle.str(old.optString("was"))).put("from", Toggle.num(old.optLong("from"))).put("to", Toggle.num(old.optLong("to")));
        return f;
    }

    /** Beendet den Einkauf in der Anzeige und merkt das zum Übertragen vor. */
    static boolean end(Context c) {
        SharedPreferences p = Store.prefs(c);
        synchronized (Store.LOCK) {
            try {
                if (p.getString(Store.TRIP, "").isEmpty()) return false;
                JSONArray ops = new JSONArray(p.getString(Store.OPS, "[]")).put(new JSONObject().put("c", "trips").put("end", System.currentTimeMillis()));
                return p.edit().putString(Store.OPS, ops.toString()).remove(Store.TRIP).commit();
            } catch (JSONException e) {
                return false;
            }
        }
    }

    static void sendEnd(Api.Session s, long at) throws IOException, JSONException {
        JSONObject me = Trip.byId(Api.all(s, "trips"), s.uid);
        if (me == null || me.optString("sid").isEmpty() && me.optString("host").isEmpty() || me.optLong("at") > at) return;
        Api.commit(s, new JSONArray().put(set("trips", s.uid, base(me, s.uid, at, Math.max(me.optLong("ts"), me.optLong("told"))))));
    }

    private static JSONObject set(String coll, String id, JSONObject fields) throws JSONException {
        return new JSONObject().put("update", new JSONObject().put("name", Api.name(coll, id)).put("fields", fields));
    }

    private static JSONObject dbl(double d) throws JSONException { return new JSONObject().put("doubleValue", d); }

    private Shopping() {}
}
