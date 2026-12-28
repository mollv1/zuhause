package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

/** Abhaken im Widget: zuerst sofort sichtbar, dann im Hintergrund in Firestore. Gleiche Regeln wie in der Web-App. */
final class Toggle {
    static String today() {
        return LocalDate.now(ZoneId.of("Europe/Zurich")).toString();
    }

    /** Hakt eine Zeile ab oder macht das rückgängig und merkt die Änderung vor. */
    static boolean tap(Context c, String view, String id) {
        if (view == null || id == null || id.isEmpty()) return false;
        SharedPreferences p = Store.prefs(c);
        synchronized (Store.LOCK) {
            try {
                JSONArray rows = new JSONArray(p.getString(Store.ROWS, "[]")), ops = new JSONArray(p.getString(Store.OPS, "[]"));
                JSONObject r = find(rows, view, id);
                if (r == null) return false;
                boolean done = !r.optBoolean("d");
                r.put("d", done).put("a", System.currentTimeMillis());
                if (done) r.put("n", "w" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
                ops.put(new JSONObject().put("c", coll(view)).put("id", id).put("done", done)
                        .put("at", System.currentTimeMillis()).put("n", r.optString("n")));
                return p.edit().putString(Store.ROWS, rows.toString()).putString(Store.OPS, ops.toString()).commit();
            } catch (JSONException e) {
                return false;
            }
        }
    }

    /** Zeigt noch nicht übertragene Haken auch in frisch geladenen Zeilen. */
    static void reapply(JSONArray rows, JSONArray ops) throws JSONException {
        for (int i = 0; i < ops.length(); i++) {
            JSONObject op = ops.getJSONObject(i);
            if (op.has("end")) continue;
            JSONObject r = find(rows, "todos".equals(op.getString("c")) ? Widget.TODOS : Widget.SHOP, op.getString("id"));
            if (op.has("due")) {
                if (r != null) Shift.show(r, op.getString("due"));
                continue;
            }
            if (r != null) r.put("d", op.getBoolean("done")).put("a", op.getLong("at")).put("n", op.optString("n"));
        }
    }

    static JSONObject find(JSONArray rows, String view, String id) {
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r != null && "item".equals(r.optString("k")) && view.equals(r.optString("v")) && id.equals(r.optString("id"))) return r;
        }
        return null;
    }

    private static String coll(String view) {
        return Widget.TODOS.equals(view) ? "todos" : "shopping";
    }

    static void send(Api.Session s, JSONObject op) throws IOException, JSONException {
        if (op.has("end")) {
            Shopping.sendEnd(s, op.getLong("end"));
            return;
        }
        String name = Api.name(op.getString("c"), op.getString("id")), next = Api.name(op.getString("c"), op.optString("n", "-"));
        if (op.optBoolean("done") && "shopping".equals(op.getString("c"))) op.put("store", Trip.find(s, op.getLong("at")));
        for (int attempt = 0; ; attempt++) {
            try {
                Map<String, JSONObject> docs = Api.get(s, name, next);
                JSONObject doc = docs.get(name);
                if (doc == null) return; // inzwischen gelöscht
                JSONArray w = writes(doc, docs.containsKey(next), op, s.uid, today());
                if (w.length() > 0) Api.commit(s, w);
                return;
            } catch (Api.HttpException e) {
                // 400/409: jemand hat den Eintrag gerade geändert, also neu lesen. Danach aufgeben statt ewig zu blockieren.
                if (e.code != 400 && e.code != 403 && e.code != 404 && e.code != 409) throw e;
                if (e.code == 403 || attempt >= 2) return;
            }
        }
    }

    /** Die Schreibzugriffe zu einem Haken. Leer, wenn der Eintrag schon so ist. */
    static JSONArray writes(JSONObject doc, boolean nextExists, JSONObject op, String uid, String today) throws JSONException {
        JSONArray w = new JSONArray();
        JSONObject f = doc.getJSONObject("fields");
        if (op.has("due")) {
            if (bool(f, "done") || op.getString("due").equals(text(f, "due"))) return w;
            return w.put(update(op, doc, new JSONObject().put("due", str(op.getString("due"))), new JSONArray().put("due")));
        }
        boolean done = op.getBoolean("done"), todo = "todos".equals(op.getString("c"));
        if (bool(f, "done") == done) return w;

        JSONObject set = new JSONObject().put("done", val(done)).put("doneAt", done ? num(op.getLong("at")) : none());
        JSONArray mask = new JSONArray().put("done").put("doneAt");
        set.put("doneBy", done ? str(uid) : none());
        mask.put("doneBy");
        if (!todo) {
            String store = op.optString("store");
            set.put("store", done && !store.isEmpty() ? str(store) : none());
            mask.put("store");
        }
        String repeat = text(f, "repeat"), next = Api.name("todos", op.optString("n"));
        boolean spawn = todo && done && !repeat.isEmpty() && !bool(f, "spawned"), unspawn = todo && !done && nextExists;
        if (spawn || unspawn) {
            set.put("spawned", val(spawn));
            mask.put("spawned");
        }
        w.put(update(op, doc, set, mask));
        if (spawn) {
            JSONObject n = new JSONObject().put("id", str(op.getString("n"))).put("done", val(false)).put("ts", num(op.getLong("at")))
                    .put("shared", val(bool(f, "shared"))).put("due", str(nextDue(text(f, "due"), repeat, today)));
            for (String k : new String[]{"text", "owner", "prio", "list", "repeat"}) if (f.has(k)) n.put(k, f.getJSONObject(k));
            w.put(new JSONObject().put("update", new JSONObject().put("name", next).put("fields", n)));
        }
        if (unspawn) w.put(new JSONObject().put("delete", next));
        return w;
    }

    /** Ändert nur die genannten Felder und nur, wenn seit dem Lesen niemand etwas geändert hat. */
    private static JSONObject update(JSONObject op, JSONObject doc, JSONObject set, JSONArray mask) throws JSONException {
        return new JSONObject()
                .put("update", new JSONObject().put("name", Api.name(op.getString("c"), op.getString("id"))).put("fields", set))
                .put("updateMask", new JSONObject().put("fieldPaths", mask))
                .put("currentDocument", new JSONObject().put("updateTime", doc.getString("updateTime")));
    }

    static String nextDue(String due, String repeat, String today) {
        LocalDate t = LocalDate.parse(today), d = due.isEmpty() ? t : LocalDate.parse(due);
        int n = 0;
        do d = "d".equals(repeat) ? d.plusDays(1) : "w".equals(repeat) ? d.plusWeeks(1) : d.plusMonths(1);
        while (d.isBefore(t) && n++ < 400);
        return d.toString();
    }

    static boolean bool(JSONObject f, String k) {
        JSONObject v = f.optJSONObject(k);
        return v != null && v.optBoolean("booleanValue");
    }

    static String text(JSONObject f, String k) {
        JSONObject v = f.optJSONObject(k);
        return v == null ? "" : v.optString("stringValue");
    }

    static JSONObject val(boolean b) throws JSONException { return new JSONObject().put("booleanValue", b); }
    static JSONObject num(long n) throws JSONException { return new JSONObject().put("integerValue", String.valueOf(n)); }
    static JSONObject str(String s) throws JSONException { return new JSONObject().put("stringValue", s); }
    static JSONObject none() throws JSONException { return new JSONObject().put("nullValue", "NULL_VALUE"); }

    private Toggle() {}
}
