package io.github.mollv1.zuhause;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

/** In welchem Laden wurde abgehakt? Massgebend ist der Einkauf, der in der Web-App läuft (trips, siehe shareTrip in index.html). */
final class Trip {
    /** So lange läuft ein Einkauf weiter, wenn niemand etwas abhakt. Wie SESSION in der Web-App. */
    static final long SESSION = 2 * 3600_000L;

    interface Ticks { JSONArray of(String store) throws IOException, JSONException; }

    /** Laden zur Zeit des Tippens oder leer. Ein unlesbarer Einkauf darf das Abhaken selbst nicht verhindern. */
    static String find(Api.Session s, long at) throws IOException, JSONException {
        try {
            String store = store(Api.all(s, "trips"), s.uid, at, id -> Api.inStore(s, id));
            return store.isEmpty() || Api.get(s, Api.name("stores", store)).isEmpty() ? "" : store;
        } catch (Api.HttpException e) {
            if (e.code == 400 || e.code == 403 || e.code == 404) return "";
            throw e;
        }
    }

    static String store(JSONArray trips, String uid, long at, Ticks ticks) throws IOException, JSONException {
        JSONObject me = byId(trips, uid);
        if (me == null) return "";
        String own = own(me, at, ticks), host = me.optString("host");
        if (!own.isEmpty() || host.isEmpty() || me.optLong("at") > at) return own;
        // Beigetreten: Es gilt der Laden der anderen Person, solange deren Einkauf läuft
        JSONObject h = byId(trips, host);
        String store = h == null ? "" : own(h, at, ticks);
        return !store.isEmpty() && running(store, me.optLong("at"), at, ticks) ? store : "";
    }

    /** Der laufende Einkauf oder der Abschnitt davor, wenn der Haken erst nachträglich übertragen wird. */
    private static String own(JSONObject t, long at, Ticks ticks) throws IOException, JSONException {
        String sid = t.optString("sid"), was = t.optString("was");
        if (!sid.isEmpty() && t.optLong("at") <= at && running(sid, t.optLong("at"), at, ticks)) return sid;
        if (!was.isEmpty() && t.optLong("from") <= at && at <= t.optLong("to") && running(was, t.optLong("from"), at, ticks)) return was;
        return "";
    }

    /** Wie lastAct in der Web-App: Jeder Haken in diesem Laden verlängert den Einkauf. */
    private static boolean running(String store, long from, long at, Ticks ticks) throws IOException, JSONException {
        if (at - from < SESSION) return true;
        java.util.List<Long> l = new java.util.ArrayList<>();
        JSONArray all = ticks.of(store);
        for (int i = 0; i < all.length(); i++) {
            long d = all.getJSONObject(i).optLong("doneAt");
            if (d > from && d <= at) l.add(d);
        }
        java.util.Collections.sort(l);
        for (long d : l) {
            if (d - from >= SESSION) return false;
            from = d;
        }
        return at - from < SESSION;
    }

    private static JSONObject byId(JSONArray a, String id) {
        for (int i = 0; i < a.length(); i++) if (id.equals(a.optJSONObject(i).optString("id"))) return a.optJSONObject(i);
        return null;
    }

    private Trip() {}
}
